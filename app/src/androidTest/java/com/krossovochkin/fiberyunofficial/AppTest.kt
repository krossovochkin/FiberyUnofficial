package com.krossovochkin.fiberyunofficial

import androidx.compose.ui.test.assertIsDisplayed
import com.krossovochkin.fiberyunofficial.pageobjects.EntityDetailsScreen
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class AppTest : FiberyTest() {

    @Test
    fun goldenPathTest() {
        openFullParent()

        await(EntityDetailsScreen.title).assertIsDisplayed()
    }
}
