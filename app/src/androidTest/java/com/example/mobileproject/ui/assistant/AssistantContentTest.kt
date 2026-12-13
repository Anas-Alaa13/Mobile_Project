package com.example.mobileproject.ui.assistant

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.mobileproject.agent.UiMessage
import com.example.mobileproject.ui.theme.TodoAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AssistantContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        messages: List<UiMessage> = emptyList(),
        isLoading: Boolean = false,
        onSend: (String) -> Unit = {}
    ) {
        composeRule.setContent {
            TodoAppTheme { AssistantContent(messages, isLoading, onSend) }
        }
    }

    @Test
    fun showsMessageText() {
        setContent(messages = listOf(UiMessage("Hello assistant", fromUser = true)))

        composeRule.onNodeWithText("Hello assistant").assertIsDisplayed()
    }

    @Test
    fun showsExamplesWhenEmpty() {
        setContent()

        composeRule.onNodeWithText(ExamplePrompts.first()).assertIsDisplayed()
    }

    @Test
    fun sendButtonIsDisabledWhileLoading() {
        setContent(
            messages = listOf(UiMessage("Show my tasks", fromUser = true)),
            isLoading = true
        )

        composeRule.onNodeWithTag(TAG_LOADING).assertIsDisplayed()
        composeRule.onNodeWithTag(TAG_INPUT).performTextInput("something")
        composeRule.onNodeWithContentDescription(DESC_SEND).assertIsNotEnabled()
    }

    @Test
    fun sendButtonIsDisabledWhenInputIsEmpty() {
        setContent()

        composeRule.onNodeWithContentDescription(DESC_SEND).assertIsNotEnabled()
        composeRule.onNodeWithTag(TAG_INPUT).performTextInput("Hi")
        composeRule.onNodeWithContentDescription(DESC_SEND).assertIsEnabled()
    }

    @Test
    fun clickingSendCallsOnSendWithTypedText() {
        var sent: String? = null
        setContent(onSend = { sent = it })

        composeRule.onNodeWithTag(TAG_INPUT).performTextInput("Add a task")
        composeRule.onNodeWithContentDescription(DESC_SEND).performClick()

        assertEquals("Add a task", sent)
    }

    @Test
    fun clickingAnExampleSendsIt() {
        var sent: String? = null
        setContent(onSend = { sent = it })

        composeRule.onNodeWithText(ExamplePrompts.first()).performClick()

        assertEquals(ExamplePrompts.first(), sent)
    }
}
