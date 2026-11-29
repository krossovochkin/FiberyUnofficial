package com.krossovochkin.fiberyunofficial

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.jakewharton.threetenabp.AndroidThreeTen
import com.krossovochkin.fiberyunofficial.pageobjects.AppListScreen
import com.krossovochkin.fiberyunofficial.pageobjects.EntityDetailsScreen
import com.krossovochkin.fiberyunofficial.pageobjects.EntityListScreen
import com.krossovochkin.fiberyunofficial.pageobjects.EntityTypeListScreen
import com.krossovochkin.fiberyunofficial.pageobjects.LoginScreen
import dagger.hilt.android.testing.HiltAndroidRule
import org.junit.After
import org.junit.Before
import org.junit.Rule

private const val TIMEOUT_MILLIS = 30_000L
private const val ACCOUNT_NAME = "krossovochkin"
private const val TOKEN_ARGUMENT = "FIBERY_API_TOKEN"

/**
 * Base for tests running against the live Fibery workspace.
 * Starts every test logged in, on the app list.
 */
@Suppress("UnnecessaryAbstractClass")
@OptIn(ExperimentalTestApi::class)
abstract class FiberyTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun logIn() {
        // HiltTestApplication replaces App, so App.onCreate initialization has to be repeated here
        AndroidThreeTen.init(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext)
        val token = requireNotNull(InstrumentationRegistry.getArguments().getString(TOKEN_ARGUMENT)) {
            "$TOKEN_ARGUMENT instrumentation argument is missing"
        }

        scenario = ActivityScenario.launch(MainActivity::class.java)
        await(LoginScreen.accountTextField).performTextInput(ACCOUNT_NAME)
        await(LoginScreen.tokenTextField).performTextInput(token)
        await(LoginScreen.signInButton).performClick()
        await(AppListScreen.testAppItem)
    }

    @After
    fun closeApp() {
        scenario?.close()
    }

    protected fun await(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MILLIS)
        return composeRule.onAllNodes(matcher).onFirst()
    }

    /** Navigates from the app list to the "Full parent" details and waits for its content. */
    protected fun openFullParent() {
        await(AppListScreen.testAppItem).performClick()
        await(EntityTypeListScreen.parentItem).performClick()
        await(EntityListScreen.fullParentItem).performClick()
        await(EntityDetailsScreen.deleteButton)
        // lets the transition finish, so that the list item with the same text is gone
        composeRule.waitForIdle()
        await(EntityDetailsScreen.title)
    }

    /** Restarts the activity, so that the details are loaded from the server again. */
    protected fun reopenFullParent() {
        scenario?.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        openFullParent()
    }

    protected fun scrollTo(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(matcher)
        return composeRule.onNode(matcher)
    }

    protected fun fieldValue(field: String): String {
        val prefix = "$field: "
        return scrollTo(EntityDetailsScreen.field(field))
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .first { text -> text.text.startsWith(prefix) }
            .text
            .removePrefix(prefix)
    }

    protected fun awaitFieldValue(field: String, expected: String) {
        composeRule.waitUntil("'$field' becomes '$expected'", TIMEOUT_MILLIS) {
            runCatching { fieldValue(field) }.getOrNull() == expected
        }
    }

    /**
     * Runs [block] and then, even if it failed, reopens "Full parent" and runs [restore].
     * The failure of [block] is reported first.
     */
    protected fun runRestoring(restore: () -> Unit, block: () -> Unit) {
        val outcome = runCatching(block)
        val restoration = runCatching {
            reopenFullParent()
            restore()
        }
        outcome.exceptionOrNull()?.let { failure ->
            restoration.exceptionOrNull()?.let { suppressed -> failure.addSuppressed(suppressed) }
            throw failure
        }
        restoration.getOrThrow()
    }
}
