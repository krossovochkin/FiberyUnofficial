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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.entitypicker.presentation.EntityPickerContent
import com.krossovochkin.fiberyunofficial.entitypicker.presentation.EntityPickerItem
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntityPickerContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val taskType = typeSchema("Projects/Task")
    private val items = listOf("First task", "Second task").mapIndexed { index, title ->
        EntityPickerItem(entityData(taskType, id = "task-$index", title = title), title)
    }
    private val toolbar = ToolbarViewState(
        title = NativeText.Simple("Pick task"),
        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
        hasBackButton = true
    )
    private val focusRequester = FocusRequester()
    private val progress = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private var picked: FiberyEntityData? = null
    private var backClicks = 0
    private var createClicks = 0
    private var query: String? = null
    private var searchExpanded: Boolean? = null

    private fun setContent(
        searchQuery: String = "",
        isSearchExpanded: Boolean = false,
        entities: List<EntityPickerItem> = items,
        isRefreshing: Boolean = false,
        isAppending: Boolean = false,
    ) {
        composeRule.setContent {
            FiberyTheme {
                EntityPickerContent(
                    toolbarViewState = toolbar,
                    searchQuery = searchQuery,
                    isSearchExpanded = isSearchExpanded,
                    focusRequester = focusRequester,
                    itemCount = { entities.size },
                    itemAt = { entities[it] },
                    isRefreshing = { isRefreshing },
                    isAppending = { isAppending },
                    snackbarHostState = SnackbarHostState(),
                    onBack = { backClicks++ },
                    onSearchQueryChange = { query = it },
                    onSearchExpandedChange = { searchExpanded = it },
                    onCreateEntity = { createClicks++ },
                    onEntityPicked = { picked = it }
                )
            }
        }
    }

    @Test
    fun `shows title and entities, and reports a pick`() {
        setContent()

        composeRule.onNodeWithText("Pick task").assertIsDisplayed()
        composeRule.onNodeWithText("First task").assertIsDisplayed()
        composeRule.onNodeWithText("Second task").performClick()

        assertThat(picked).isEqualTo(items[1].entityData)
    }

    @Test
    fun `back and search buttons report`() {
        setContent()

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Search").performClick()

        assertThat(backClicks).isEqualTo(1)
        assertThat(searchExpanded).isTrue()
    }

    @Test
    fun `expanded search offers creating the typed entity and clearing`() {
        setContent(searchQuery = "New one", isSearchExpanded = true)

        composeRule.onNodeWithText("Create \u201cNew one\u201d").performClick()
        composeRule.onNodeWithContentDescription("Clear search").performClick()

        assertThat(createClicks).isEqualTo(1)
        assertThat(query).isEqualTo("")
    }

    @Test
    fun `closing the search resets the query`() {
        setContent(searchQuery = "abc", isSearchExpanded = true)

        composeRule.onNodeWithContentDescription("Close search").performClick()

        assertThat(query).isEqualTo("")
        assertThat(searchExpanded).isFalse()
    }

    @Test
    fun `blank query hides the create row`() {
        setContent(isSearchExpanded = true)

        composeRule.onNodeWithText("Create", substring = true).assertDoesNotExist()
    }

    @Test
    fun `shows progress while refreshing an empty list and while appending`() {
        setContent(entities = emptyList(), isRefreshing = true)
        composeRule.onNode(progress).assertIsDisplayed()
    }

    @Test
    fun `shows progress while appending`() {
        setContent(isAppending = true)
        composeRule.onNode(progress).assertExists()
    }
}
