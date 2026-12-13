package com.example.mobileproject.agent

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class GeminiMapperTest {

    private val addCall = ToolCall("add_task", JSONObject().put("title", "Study"))

    @Test
    fun `request maps history roles and re-attaches the thought signature`() {
        val history = listOf(
            ChatMessage.User("add study"),
            ChatMessage.ModelCalls(listOf(addCall)),
            ChatMessage.ToolResults(listOf(addCall to """{"ok":true}""")),
            ChatMessage.Model("Done")
        )

        val body = GeminiMapper.buildRequest(history, AgentTools.specs) { if (it === addCall) "SIG" else null }
        val contents = body.getJSONArray("contents")

        assertEquals(4, contents.length())
        assertEquals("user", contents.getJSONObject(0).getString("role"))
        val callPart = contents.getJSONObject(1).getJSONArray("parts").getJSONObject(0)
        assertEquals("model", contents.getJSONObject(1).getString("role"))
        assertEquals("add_task", callPart.getJSONObject("functionCall").getString("name"))
        assertEquals("SIG", callPart.getString("thoughtSignature"))
        val responsePart = contents.getJSONObject(2).getJSONArray("parts").getJSONObject(0)
        assertTrue(responsePart.getJSONObject("functionResponse").getJSONObject("response").getBoolean("ok"))
        assertEquals("model", contents.getJSONObject(3).getString("role"))
    }

    @Test
    fun `request declares all six tools with uppercase schema types`() {
        val body = GeminiMapper.buildRequest(listOf(ChatMessage.User("hi")), AgentTools.specs)
        val declarations = body.getJSONArray("tools").getJSONObject(0).getJSONArray("functionDeclarations")

        assertEquals(6, declarations.length())
        val add = (0 until declarations.length()).map { declarations.getJSONObject(it) }
            .first { it.getString("name") == "add_task" }
        val params = add.getJSONObject("parameters")
        assertEquals("OBJECT", params.getString("type"))
        assertEquals("INTEGER", params.getJSONObject("properties").getJSONObject("priority").getString("type"))
        assertEquals("title", params.getJSONArray("required").getString(0))
    }

    @Test
    fun `reply with functionCall becomes Calls and reports the signature`() {
        val json = JSONObject(
            """{"candidates":[{"content":{"role":"model","parts":[
                {"functionCall":{"name":"list_tasks","args":{"filter":"active"}},"thoughtSignature":"abc"}
            ]}}]}"""
        )
        var saved: Pair<ToolCall, String>? = null

        val reply = GeminiMapper.parseReply(json) { call, sig -> saved = call to sig }

        val calls = (reply as LlmReply.Calls).calls
        assertEquals("list_tasks", calls.single().name)
        assertEquals("active", calls.single().args.getString("filter"))
        assertSame(calls.single(), saved!!.first)
        assertEquals("abc", saved!!.second)
    }

    @Test
    fun `reply with text becomes Text and ignores thought parts`() {
        val json = JSONObject(
            """{"candidates":[{"content":{"parts":[
                {"text":"thinking...","thought":true},
                {"text":"All done."}
            ]}}]}"""
        )

        val reply = GeminiMapper.parseReply(json) { _, _ -> }

        assertEquals("All done.", (reply as LlmReply.Text).text)
    }

    @Test
    fun `empty or blocked reply throws LlmException`() {
        try {
            GeminiMapper.parseReply(JSONObject("""{"promptFeedback":{"blockReason":"SAFETY"}}""")) { _, _ -> }
            fail("Expected LlmException")
        } catch (e: LlmException) {
            assertTrue(e.message!!.contains("SAFETY"))
        }
        assertFalse(SYSTEM_PROMPT.isBlank())
    }
}
