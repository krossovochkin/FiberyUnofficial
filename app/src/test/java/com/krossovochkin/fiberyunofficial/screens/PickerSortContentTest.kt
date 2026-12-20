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

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyunofficial.pickersort.domain.SortCondition
import com.krossovochkin.fiberyunofficial.pickersort.presentation.AddSortItem
import com.krossovochkin.fiberyunofficial.pickersort.presentation.EmptySortItem
import com.krossovochkin.fiberyunofficial.pickersort.presentation.PickerSortContent
import com.krossovochkin.fiberyunofficial.pickersort.presentation.PickerSortUiState
import com.krossovochkin.fiberyunofficial.pickersort.presentation.SelectedSortItem
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Tall screen so the whole list is on screen and clicks reach every field.
@Config(qualifiers = "w411dp-h1200dp")
@RunWith(AndroidJUnit4::class)
class PickerSortContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val name = fieldSchema("App/Name", "fibery/text")
    private val size = fieldSchema("App/Size", "fibery/decimal")

    private var backClicks = 0
    private var applyClicks = 0
    private var addClicks = 0
    private var deleted: Int? = null
    private var field: Pair<Int, Any?>? = null
    private var condition: Pair<Int, SortCondition?>? = null

    private fun selected(
        condition: SortCondition? = SortCondition.ASCENDING,
        isDuplicateField: Boolean = false,
    ) = SelectedSortItem(
        key = 1L,
        order = 1,
        fields = listOf(name, size),
        field = name,
        conditions = SortCondition.entries,
        condition = condition,
        isDuplicateField = isDuplicateField,
        showConditionError = condition == null
    )

    private fun setContent(
        rows: List<ListItem>,
        validSortCount: Int = 1,
        isApplyEnabled: Boolean = true,
    ) {
        composeRule.setContent {
            FiberyTheme {
                PickerSortContent(
                    toolbarViewState = ToolbarViewState(
                        title = NativeText.Simple("Sort"),
                        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
                        hasBackButton = true
                    ),
                    uiState = PickerSortUiState(
                        rows = rows,
                        validSortCount = validSortCount,
                        isApplyEnabled = isApplyEnabled
                    ),
                    onBack = { backClicks++ },
                    onFieldSelected = { position, selected -> field = position to selected },
                    onConditionSelected = { position, selected -> condition = position to selected },
                    onDeleteClicked = { deleted = it },
                    onAddSortClicked = { addClicks++ },
                    onApply = { applyClicks++ }
                )
            }
        }
    }

    @Test
    fun `empty slot explains itself and blocks apply`() {
        setContent(
            rows = listOf(EmptySortItem(key = 1L, fields = listOf(name, size)), AddSortItem),
            validSortCount = 0,
            isApplyEnabled = false
        )

        composeRule.onNodeWithText("No sorts yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add your first sort to order entities").assertIsDisplayed()
        composeRule.onNodeWithText("Complete or remove incomplete sorts to apply").assertIsDisplayed()
        composeRule.onNodeWithText("Add sort").assertDoesNotExist()
    }

    @Test
    fun `selected sort shows order, field and direction`() {
        setContent(listOf(selected(), AddSortItem))

        composeRule.onNodeWithText("Sort 1").assertIsDisplayed()
        composeRule.onAllNodesWithText("Name").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Ascending").assertIsDisplayed()
        composeRule.onNodeWithText("Sorts apply in order — 1 has the highest priority").assertIsDisplayed()
        composeRule.onNodeWithText("Apply (1)").assertIsDisplayed()
    }

    @Test
    fun `apply, back, add and delete are reported`() {
        setContent(listOf(selected(), AddSortItem))

        composeRule.onNodeWithText("Apply (1)").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("Add sort").performClick()
        composeRule.onNodeWithContentDescription("Remove sort").performClick()

        assertThat(applyClicks).isEqualTo(1)
        assertThat(backClicks).isEqualTo(1)
        assertThat(addClicks).isEqualTo(1)
        assertThat(deleted).isEqualTo(0)
    }

    @Test
    fun `picking a direction reports it`() {
        setContent(listOf(selected(), AddSortItem))

        composeRule.onNodeWithText("Ascending").performClick()
        composeRule.onNodeWithText("Descending").performClick()

        assertThat(condition).isEqualTo(0 to SortCondition.DESCENDING)
    }

    @Test
    fun `picking a field for an empty slot reports it`() {
        setContent(
            rows = listOf(EmptySortItem(key = 1L, fields = listOf(name, size)), AddSortItem),
            validSortCount = 0,
            isApplyEnabled = false
        )

        composeRule.onNodeWithText("Field").performClick()
        composeRule.onNodeWithText("Size").performClick()

        assertThat(field).isEqualTo(0 to size)
    }

    @Test
    fun `flags a duplicate field`() {
        setContent(listOf(selected(isDuplicateField = true), AddSortItem), isApplyEnabled = false)

        composeRule.onAllNodesWithText("Field already added").onFirst().assertIsDisplayed()
    }

    @Test
    fun `flags a missing direction`() {
        setContent(listOf(selected(condition = null), AddSortItem), isApplyEnabled = false)

        composeRule.onNodeWithText("Select a direction").assertIsDisplayed()
    }

    @Test
    fun `applying with no sorts says it clears sorting`() {
        setContent(rows = listOf(AddSortItem), validSortCount = 0, isApplyEnabled = true)

        composeRule.onNodeWithText("No sorts — applying clears sorting").assertIsDisplayed()
        composeRule.onNodeWithText("Apply").performClick()

        assertThat(applyClicks).isEqualTo(1)
    }
}
