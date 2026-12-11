package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.MessageEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.domain.ai.LocalGroundedAiRepository
import com.example.domain.digest.DigestGenerator
import com.example.domain.parser.ParsedMessageItem
import com.example.domain.processing.MessageProcessingPipeline
import com.example.security.KeystoreCryptoManager
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var context: Context
    private lateinit var inMemoryDb: AppDatabase
    private lateinit var preferences: AppPreferencesRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        inMemoryDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = AppPreferencesRepository(context, KeystoreCryptoManager())
    }

    @After
    fun tearDown() {
        runBlocking {
            preferences.resetThemeAppearance()
            preferences.clearProviderByokKey("gemini_firebase")
        }
        inMemoryDb.close()
    }

    @Test
    fun `app label matches WhatsApp AI Assistant`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("WhatsApp AI Assistant", appName)
    }

    @Test
    fun `pipeline saves deduplicated notifications, extracts files and tasks, and supports grounded AI retrieval`() = runTest {
        val pipeline = MessageProcessingPipeline(inMemoryDb, preferences, speechQueueManager = null)
        val now = System.currentTimeMillis()
        val item = ParsedMessageItem(
            packageName = "com.whatsapp",
            conversationKey = "com.whatsapp:cs101",
            conversationName = "CS101 Group",
            isGroup = true,
            senderName = "Rahul",
            text = "Submit Project_Proposal.pdf tomorrow at 5:00 PM https://meet.google.com/xyz-abcd-efg",
            timestamp = now,
            extractionQuality = "COMPLETE",
            dedupHash = "dedup_cs101_1"
        )

        val savedFirst = pipeline.processBatch(listOf(item), markAsDemo = false)
        val savedDuplicate = pipeline.processBatch(listOf(item), markAsDemo = false)

        assertEquals(1, savedFirst)
        assertEquals(0, savedDuplicate)

        val conversations = inMemoryDb.conversationDao().getAllOnce()
        assertEquals(1, conversations.size)
        assertEquals("CS101 Group", conversations.first().name)

        val searchResults = inMemoryDb.messageDao().searchMessages("Project_Proposal.pdf")
        assertEquals(1, searchResults.size)

        val pendingTasks = inMemoryDb.taskReminderDao().getPendingTasksOnce()
        assertEquals(1, pendingTasks.size)
        assertTrue(pendingTasks.first().isAiSuggested)

        val aiRepo = LocalGroundedAiRepository(inMemoryDb, preferences)
        val grounded = aiRepo.answerQuestion("Which group shared Project_Proposal.pdf?")
        assertTrue(grounded.answer.contains("CS101 Group"))
        assertTrue(grounded.citations.isNotEmpty())

        val missing = aiRepo.answerQuestion("What did my dentist say about anesthesia?")
        assertTrue(missing.answer.contains("Not found in your available WhatsApp notification history"))
    }

    @Test
    fun `digest generator deduplicates repeated messages and tracks decisions and questions`() = runTest {
        val now = System.currentTimeMillis()
        val msg1 = MessageEntity(
            conversationId = 5L,
            conversationName = "Product Ops",
            senderName = "Meera",
            rawText = "Launch checklist approved for Friday",
            redactedText = "Launch checklist approved for Friday",
            packageName = "com.whatsapp",
            timestamp = now - 2000L,
            priority = "P2",
            classification = "Action Item",
            isFiltered = false,
            isMarkedImportant = true,
            hasDeadline = true,
            dedupHash = "ops_1"
        )
        val msg2 = msg1.copy(id = 0, timestamp = now - 1000L, dedupHash = "ops_2")
        val msg3 = MessageEntity(
            conversationId = 5L,
            conversationName = "Product Ops",
            senderName = "Vikram",
            rawText = "Should we invite QA?",
            redactedText = "Should we invite QA?",
            packageName = "com.whatsapp",
            timestamp = now,
            priority = "P3",
            classification = "Question",
            isFiltered = false,
            isMarkedImportant = false,
            hasDeadline = false,
            dedupHash = "ops_3"
        )
        inMemoryDb.messageDao().insert(msg1)
        inMemoryDb.messageDao().insert(msg2)
        inMemoryDb.messageDao().insert(msg3)

        val generator = DigestGenerator(inMemoryDb)
        val summaries = generator.generateConsolidatedDigest("Manual", now - 60_000L)
        assertEquals(1, summaries.size)
        val summary = summaries.first()
        assertEquals("Product Ops", summary.groupName)
        assertTrue(summary.decisionsText.contains("approved"))
        assertTrue(summary.deadlinesText.contains("Friday"))
        assertTrue(summary.unansweredQuestionsText.contains("QA"))
        assertNotNull(summary.summaryText)
    }

    @Test
    fun `compose CUJ navigates across primary bottom tabs and loads clearly labeled demo data`() {
        composeTestRule.waitForIdle()

        // Home screen renders branding, monitoring card, and permission status banner
        composeTestRule.onNodeWithTag("listener_status_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_monitoring_switch").assertIsDisplayed()

        // Load sample demo data cleanly from empty state inside LazyColumn
        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_load_demo_btn"))
        composeTestRule.onNodeWithTag("home_load_demo_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_list").performScrollToIndex(0)
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithText("Sample Demo Data Active", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate bottom bar tabs: Chats -> Tasks -> Files -> More -> Home
        composeTestRule.onNodeWithTag("nav_chats").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("groups_topbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("groups_add_fab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tasks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Tasks & Reminders")[0].assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_files").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Files & Links")[0].assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Privacy & Security").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()

        // Open Ask AI from Home grid tile
        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("tile_search"))
        composeTestRule.onNodeWithTag("tile_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Ask Your WhatsApp")[0].assertIsDisplayed()

        // Open Notification Setup Wizard from Home banner
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("listener_status_banner").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("WhatsApp Connection Setup").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
    fun `theme studio switches presets and AI providers dialog saves and removes masked BYOK key`() {
        composeTestRule.waitForIdle()

        // Open Theme Studio via top bar palette icon
        composeTestRule.onNodeWithTag("home_theme_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_card_FRESH_LIME").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_card_FOREST_ORGANIC").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_card_SKY_TASK_FLOW").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_card_MONOCHROME_MINIMAL").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_reset_btn"))
        composeTestRule.onNodeWithTag("theme_reset_btn").performClick()
        composeTestRule.waitForIdle()
        val dismissMatcher = SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)
        if (composeTestRule.onAllNodes(dismissMatcher).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onAllNodes(dismissMatcher)[0].performSemanticsAction(SemanticsActions.Dismiss)
            composeTestRule.waitForIdle()
        }

        // Navigate Home -> Setup Wizard -> Step 5 AI Providers (BYOK)
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("listener_status_banner").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wizard_list")
            .performScrollToNode(hasTestTag("wizard_open_providers_btn"))
        composeTestRule.waitForIdle()
        if (composeTestRule.onAllNodes(dismissMatcher).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onAllNodes(dismissMatcher)[0].performSemanticsAction(SemanticsActions.Dismiss)
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("wizard_open_providers_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("providers_topbar").assertIsDisplayed()

        // Scroll to Gemini card and open full-width BYOK configuration sheet
        composeTestRule.onNodeWithTag("providers_list")
            .performScrollToNode(hasTestTag("provider_card_gemini_firebase"))
        composeTestRule.onNodeWithTag("provider_configure_btn_gemini_firebase").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("byok_key_input").performScrollTo().performTextInput("AIzaExampleKey12345678")
        composeTestRule.onNodeWithTag("byok_save_btn").performScrollTo().performClick()
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithText("AIza••••5678", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Clean up saved test key so singleton DataStore stays default
        if (composeTestRule.onAllNodes(dismissMatcher).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onAllNodes(dismissMatcher)[0].performSemanticsAction(SemanticsActions.Dismiss)
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("provider_configure_btn_gemini_firebase").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("byok_remove_btn").performScrollTo().performClick()
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithText("AIza••••5678", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }
    }
}
