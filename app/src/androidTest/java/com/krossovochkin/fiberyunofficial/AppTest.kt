package com.krossovochkin.fiberyunofficial

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.jakewharton.threetenabp.AndroidThreeTen
import com.krossovochkin.fiberyunofficial.pageobjects.AppListScreen
import com.krossovochkin.fiberyunofficial.pageobjects.EntityDetailsScreen
import com.krossovochkin.fiberyunofficial.pageobjects.EntityListScreen
import com.krossovochkin.fiberyunofficial.pageobjects.EntityTypeListScreen
import com.krossovochkin.fiberyunofficial.pageobjects.LoginScreen
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val TIMEOUT_MILLIS = 30_000L

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class AppTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        // HiltTestApplication replaces App, so App.onCreate initialization has to be repeated here
        AndroidThreeTen.init(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext)
    }

    @Test
    fun goldenPathTest() {
        val accountName = "krossovochkin"
        val token = requireNotNull(InstrumentationRegistry.getArguments().getString("FIBERY_API_TOKEN")) {
            "FIBERY_API_TOKEN instrumentation argument is missing"
        }

        // login
        await(LoginScreen.accountTextField).performTextInput(accountName)
        await(LoginScreen.tokenTextField).performTextInput(token)
        await(LoginScreen.signInButton).performClick()

        // open test app
        await(AppListScreen.testAppItem).performClick()

        // open entity type
        await(EntityTypeListScreen.parentItem).performClick()

        // open entity
        await(EntityListScreen.fullParentItem).performClick()

        // verify entity details displayed
        await(EntityDetailsScreen.deleteButton)
        await(EntityDetailsScreen.title).assertIsDisplayed()
    }

    private fun await(matcher: SemanticsMatcher) = composeRule.run {
        waitUntilAtLeastOneExists(matcher, TIMEOUT_MILLIS)
        onAllNodes(matcher).onFirst()
    }
}
