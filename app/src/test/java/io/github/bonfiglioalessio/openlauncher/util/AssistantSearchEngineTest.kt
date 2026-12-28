package io.github.bonfiglioalessio.openlauncher.util

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantSearchEngineTest {

    @Test
    fun `fromId resolves every provider and falls back to Gemini`() {
        for (engine in AssistantSearchEngine.entries) {
            assertEquals(engine, AssistantSearchEngine.fromId(engine.id))
        }
        assertEquals(AssistantSearchEngine.GEMINI, AssistantSearchEngine.fromId(null))
        assertEquals(AssistantSearchEngine.GEMINI, AssistantSearchEngine.fromId(""))
        assertEquals(AssistantSearchEngine.GEMINI, AssistantSearchEngine.fromId("unknown"))
    }

    @Test
    fun `buildSearchUrl encodes queries cleanly for every provider`() {
        assertEquals(
            "https://www.google.com/search?udm=50&q=ciao%20mondo",
            AssistantSearchEngine.GEMINI.buildSearchUrl("  ciao mondo  "),
        )
        assertEquals(
            "https://chatgpt.com/?q=ciao%20mondo",
            AssistantSearchEngine.CHATGPT.buildSearchUrl("ciao mondo"),
        )
        assertEquals(
            "https://www.perplexity.ai/search?q=ciao%20mondo",
            AssistantSearchEngine.PERPLEXITY.buildSearchUrl("ciao mondo"),
        )
        assertEquals(
            "https://claude.ai/new?q=ciao%20mondo",
            AssistantSearchEngine.CLAUDE.buildSearchUrl("ciao mondo"),
        )
        assertEquals(
            "https://duckduckgo.com/?ia=chat&prompt=1&q=ciao%20mondo",
            AssistantSearchEngine.DUCK_AI.buildSearchUrl("ciao mondo"),
        )
        assertEquals(
            "https://chat.mistral.ai/chat?q=ciao%20mondo",
            AssistantSearchEngine.MISTRAL.buildSearchUrl("ciao mondo"),
        )
        assertEquals("com.google.android.apps.bard", AssistantSearchEngine.GEMINI.sharePackage)
        assertNull(AssistantSearchEngine.CHATGPT.sharePackage)
    }

    @Test
    fun `fromPackage maps known assistant packages`() {
        assertEquals(AssistantSearchEngine.GEMINI, AssistantSearchEngine.fromPackage("com.google.android.apps.bard"))
        assertEquals(AssistantSearchEngine.CHATGPT, AssistantSearchEngine.fromPackage("com.openai.chatgpt"))
        assertEquals(AssistantSearchEngine.PERPLEXITY, AssistantSearchEngine.fromPackage("ai.perplexity.app.android"))
        assertEquals(AssistantSearchEngine.CLAUDE, AssistantSearchEngine.fromPackage("com.anthropic.claude"))
        assertEquals(AssistantSearchEngine.MISTRAL, AssistantSearchEngine.fromPackage("ai.mistral.chat"))
        assertNull(AssistantSearchEngine.fromPackage("com.example.other"))
    }

    @Test
    fun `resolveInstalledApp prefers personal profile and excludes private space`() {
        val handle = Process.myUserHandle()
        val workChatGpt = AppInfo(
            appLabel = "ChatGPT",
            packageName = "com.openai.chatgpt",
            activityClassName = "MainActivity",
            userHandle = handle,
            userSerialNumber = 10L,
            isWorkProfile = true,
        )
        val personalChatGpt = AppInfo(
            appLabel = "ChatGPT",
            packageName = "com.openai.chatgpt",
            activityClassName = "MainActivity",
            userHandle = handle,
            userSerialNumber = 0L,
        )
        val privateClaude = AppInfo(
            appLabel = "Claude",
            packageName = "com.anthropic.claude",
            activityClassName = "MainActivity",
            userHandle = handle,
            userSerialNumber = 12L,
            isPrivateSpace = true,
        )

        assertEquals(
            personalChatGpt,
            AssistantSearchEngine.CHATGPT.resolveInstalledApp(listOf(workChatGpt, personalChatGpt)),
        )
        assertEquals(
            workChatGpt,
            AssistantSearchEngine.CHATGPT.resolveInstalledApp(listOf(workChatGpt)),
        )
        assertNull(AssistantSearchEngine.CLAUDE.resolveInstalledApp(listOf(privateClaude)))
        assertNull(AssistantSearchEngine.DUCK_AI.resolveInstalledApp(listOf(personalChatGpt)))
    }
}
