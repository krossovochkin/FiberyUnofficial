package com.krossovochkin.fiberyunofficial.smoke

import android.widget.EditText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val PACKAGE = "com.krossovochkin.fiberyunofficial.smoke"
private const val TIMEOUT_MILLIS = 30_000L
private const val ACCOUNT_NAME = "krossovochkin"
private const val MAX_SCROLLS = 20
private const val GESTURE_MARGIN_DIVIDER = 5
private const val SCROLL_PERCENT = 0.5f
private const val TOKEN_ARGUMENT = "FIBERY_API_TOKEN"

/**
 * Golden path on the installed release-like build of the app (R8 applied),
 * driven only through its UI, the same way as AppTest of :app does it on the debug build.
 */
@RunWith(AndroidJUnit4::class)
class GoldenPathTest {

    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun entityDetailsOpen() {
        val token = requireNotNull(InstrumentationRegistry.getArguments().getString(TOKEN_ARGUMENT)) {
            "$TOKEN_ARGUMENT instrumentation argument is missing"
        }

        device.pressHome()
        device.executeShellCommand("monkey -p $PACKAGE -c android.intent.category.LAUNCHER 1")

        // the fields are the only editable texts of the login screen, from top to bottom
        awaitCount(By.clazz(EditText::class.java), 2)
        val fields = device.findObjects(By.clazz(EditText::class.java)).sortedBy { it.visibleBounds.top }
        fields[0].text = ACCOUNT_NAME
        fields[1].text = token
        await(By.text("Sign in")).click()

        await(By.text("Test App")).click()
        await(By.text("Parent")).click()
        await(By.text("Full parent")).click()

        // the toolbar of the details screen, a crash of the app would leave the test here
        await(By.desc("Delete"))

        // The details are a lazy list: a field is composed only when it gets on the screen.
        // The rich text field is rendered by an AndroidView (Markwon), so it has to be scrolled to.
        val list = await(By.scrollable(true))
        list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVIDER)
        var scrolls = 0
        while (!device.hasObject(By.text("Rich Text")) && scrolls++ < MAX_SCROLLS) {
            list.scroll(Direction.DOWN, SCROLL_PERCENT)
        }
        await(By.text("Rich Text"))
        assertTrue("the app is not in the foreground", device.hasObject(By.pkg(PACKAGE)))
    }

    private fun await(selector: BySelector): UiObject2 {
        return requireNotNull(device.wait(Until.findObject(selector), TIMEOUT_MILLIS)) {
            "Not found in $TIMEOUT_MILLIS ms: $selector"
        }
    }

    private fun awaitCount(selector: BySelector, count: Int) {
        val found = device.wait(Until.findObjects(selector), TIMEOUT_MILLIS)
        require(found != null && found.size >= count) {
            "Expected at least $count of $selector, found ${found?.size ?: 0}"
        }
    }
}
