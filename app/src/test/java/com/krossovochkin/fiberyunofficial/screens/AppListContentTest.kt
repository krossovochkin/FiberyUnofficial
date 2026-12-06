/*
   Copyright 2020 Vasya Drobushkov

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.

 */
package com.krossovochkin.fiberyunofficial.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyunofficial.applist.presentation.AppListContent
import com.krossovochkin.fiberyunofficial.applist.presentation.AppListItem
import com.krossovochkin.fiberyunofficial.domain.FiberyAppData
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppListContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val apps = listOf("Projects", "CRM", "Wiki").map {
        AppListItem(appData = FiberyAppData(it), title = it)
    }
    private var selected: FiberyAppData? = null

    private fun setContent(items: List<AppListItem> = apps, isLoading: Boolean = false) {
        composeRule.setContent {
            FiberyTheme {
                AppListContent(
                    title = "Spaces",
                    apps = items,
                    isLoading = isLoading,
                    snackbarHostState = SnackbarHostState(),
                    onAppSelected = { selected = it }
                )
            }
        }
    }

    @Test
    fun `shows title and all apps`() {
        setContent()

        composeRule.onNodeWithText("Spaces").assertIsDisplayed()
        apps.forEach { composeRule.onNodeWithText(it.title).assertIsDisplayed() }
    }

    @Test
    fun `click on app selects it`() {
        setContent()

        composeRule.onNodeWithText("CRM").performClick()

        assertThat(selected).isEqualTo(FiberyAppData("CRM"))
    }

    @Test
    fun `shows progress while loading`() {
        setContent(items = emptyList(), isLoading = true)

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }

    @Test
    fun `hides progress when loaded`() {
        setContent()

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }
}
