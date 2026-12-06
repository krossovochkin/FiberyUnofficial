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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarAction
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.entitylist.presentation.EntityListContent
import com.krossovochkin.fiberyunofficial.entitylist.presentation.EntityListItem
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntityListContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val taskType = typeSchema("Projects/Task")
    private val items = listOf("First task", "Second task", "Third task").mapIndexed { index, title ->
        EntityListItem(
            entityData = entityData(taskType, id = "task-$index", title = title),
            title = title,
            isRemoveAvailable = index == 1
        )
    }
    private val toolbar = ToolbarViewState(
        title = NativeText.Simple("Task"),
        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
        hasBackButton = true,
        actions = listOf(ToolbarAction.FILTER, ToolbarAction.SORT)
    )

    private val progress = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private var selected: FiberyEntityData? = null
    private var removed: EntityListItem? = null
    private var backClicks = 0
    private var filterClicks = 0
    private var sortClicks = 0
    private var createClicks = 0

    private fun setContent(
        toolbarViewState: ToolbarViewState = toolbar,
        isRefreshing: Boolean = false,
        isAppending: Boolean = false
    ) {
        composeRule.setContent {
            FiberyTheme {
                EntityListContent(
                    toolbarViewState = toolbarViewState,
                    fabColor = NativeColor.Simple(0xFF2E7D32.toInt()),
                    itemCount = { items.size },
                    itemAt = { items[it] },
                    isRefreshing = { isRefreshing },
                    isAppending = { isAppending },
                    snackbarHostState = SnackbarHostState(),
                    onBack = { backClicks++ },
                    onFilter = { filterClicks++ },
                    onSort = { sortClicks++ },
                    onCreate = { createClicks++ },
                    onEntitySelected = { selected = it },
                    onRemoveRelation = { removed = it }
                )
            }
        }
    }

    @Test
    fun `shows title and entities`() {
        setContent()

        composeRule.onNodeWithText("Task").assertIsDisplayed()
        items.forEach { composeRule.onNodeWithText(it.title).assertIsDisplayed() }
    }

    @Test
    fun `click on entity selects it`() {
        setContent()

        composeRule.onNodeWithText("Second task").performClick()

        assertThat(selected).isEqualTo(items[1].entityData)
    }

    @Test
    fun `toolbar and create buttons call their callbacks`() {
        setContent()

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Filter").performClick()
        composeRule.onNodeWithContentDescription("Sort").performClick()
        composeRule.onNodeWithContentDescription("Create").performClick()

        assertThat(listOf(backClicks, filterClicks, sortClicks, createClicks)).containsExactly(1, 1, 1, 1)
    }

    @Test
    fun `toolbar without actions has no filter and sort`() {
        setContent(toolbarViewState = toolbar.copy(actions = emptyList()))

        composeRule.onNodeWithContentDescription("Filter").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Sort").assertDoesNotExist()
    }

    @Test
    fun `remove relation is shown only for removable items`() {
        setContent()

        composeRule.onAllNodesWithContentDescription("Remove relation").assertCountEquals(1)
        composeRule.onNodeWithContentDescription("Remove relation").performClick()

        assertThat(removed).isEqualTo(items[1])
    }

    @Test
    fun `shows progress while refreshing`() {
        setContent(isRefreshing = true)

        composeRule.onNode(progress).assertIsDisplayed()
    }

    @Test
    fun `shows progress while appending`() {
        setContent(isAppending = true)

        composeRule.onNode(progress).assertExists()
    }

    @Test
    fun `shows no progress when idle`() {
        setContent()

        composeRule.onNode(progress).assertDoesNotExist()
    }
}
