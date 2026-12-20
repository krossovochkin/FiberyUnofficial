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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterCondition
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterKind
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterMergeType
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.AddFilterItem
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.FilterMergeTypeItem
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.PickerFilterContent
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.PickerFilterUiState
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.SingleSelectFilterItem
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.VALUE_INPUT_TEST_TAG
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.ValueError
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.ValueFilterItem
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Tall screen so the whole card is on screen and clicks/assertions reach every field.
@Config(qualifiers = "w411dp-h1200dp")
@RunWith(AndroidJUnit4::class)
class PickerFilterContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val field = fieldSchema("App/Name", "fibery/text")

    private var typed: Pair<Int, String>? = null
    private var condition: Pair<Int, FilterCondition?>? = null
    private var deleted: Int? = null
    private var applyClicks = 0
    private var toggled: Pair<Int, FieldData.EnumItemData>? = null

    private fun row(
        kind: FilterKind = FilterKind.TEXT,
        condition: FilterCondition? = FilterCondition.CONTAINS,
        text: String = "",
        textError: ValueError? = null,
    ) = ValueFilterItem(
        key = 1L,
        order = 1,
        fields = listOf(field),
        field = field,
        kind = kind,
        conditions = FilterCondition.forKind(kind),
        condition = condition,
        text = text,
        showConditionError = condition == null,
        textError = textError
    )

    private fun setContent(item: ListItem, isApplyEnabled: Boolean = true) {
        composeRule.setContent {
            FiberyTheme {
                PickerFilterContent(
                    toolbarViewState = ToolbarViewState(
                        title = NativeText.Simple("Filter"),
                        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
                        hasBackButton = true
                    ),
                    uiState = PickerFilterUiState(
                        mergeType = FilterMergeType.ALL,
                        rows = listOf(FilterMergeTypeItem(FilterMergeType.ALL), item, AddFilterItem),
                        validFilterCount = 1,
                        isApplyEnabled = isApplyEnabled
                    ),
                    onBack = {},
                    onMergeTypeSelected = {},
                    onFieldSelected = { _, _ -> },
                    onConditionSelected = { position, selected -> condition = position to selected },
                    onValueSelected = { _, _ -> },
                    onDeleteClicked = { deleted = it },
                    onAddFilterClicked = {},
                    onApply = { applyClicks++ },
                    onTextChanged = { position, text -> typed = position to text },
                    onValueToggled = { position, value -> toggled = position to value }
                )
            }
        }
    }

    @Test
    fun `shows field, condition and value input`() {
        setContent(row(text = "rel"))

        composeRule.onAllNodesWithText("Name").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("contains").assertIsDisplayed()
        composeRule.onNodeWithTag(VALUE_INPUT_TEST_TAG).assertExists()
    }

    @Test
    fun `typing reports position and text`() {
        setContent(row())

        composeRule.onNodeWithTag(VALUE_INPUT_TEST_TAG).performTextReplacement("rel")

        assertThat(typed).isEqualTo(0 to "rel")
    }

    @Test
    fun `emptiness condition hides the value input`() {
        setContent(row(condition = FilterCondition.IS_EMPTY))

        composeRule.onNodeWithTag(VALUE_INPUT_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `picking a condition reports it`() {
        setContent(row())

        composeRule.onNodeWithText("contains").performClick()
        composeRule.onNodeWithText("does not contain").performClick()

        assertThat(condition).isEqualTo(0 to FilterCondition.NOT_CONTAINS)
    }

    @Test
    fun `shows number and date errors`() {
        setContent(row(FilterKind.NUMBER, FilterCondition.GREATER, "abc", ValueError.INVALID_NUMBER))

        composeRule.onNodeWithText("Enter a number").assertIsDisplayed()
    }

    @Test
    fun `shows date format error`() {
        setContent(row(FilterKind.DATE, FilterCondition.LESS, "x", ValueError.INVALID_DATE))

        composeRule.onNodeWithText("Use format yyyy-MM-dd").assertIsDisplayed()
    }

    @Test
    fun `multi-value row shows the selection and reports toggles`() {
        val red = FieldData.EnumItemData(id = "1", title = "Red")
        val blue = FieldData.EnumItemData(id = "2", title = "Blue")
        setContent(
            SingleSelectFilterItem(
                key = 1L,
                order = 1,
                fields = listOf(field),
                field = field,
                conditions = FilterCondition.forKind(FilterKind.MULTI_SELECT),
                condition = FilterCondition.IN,
                values = listOf(red, blue),
                selectedValue = null,
                showConditionError = false,
                showValueError = false,
                selectedValues = listOf(red),
                isMultiValue = true
            )
        )

        composeRule.onNodeWithText("Red").performClick()
        composeRule.onNodeWithText("Blue").performClick()

        assertThat(toggled).isEqualTo(0 to blue)
    }

    @Test
    fun `delete reports position`() {
        setContent(row())

        composeRule.onNodeWithContentDescription("Remove filter").performClick()

        assertThat(deleted).isEqualTo(0)
    }

    @Test
    fun `apply click is reported`() {
        setContent(row())

        composeRule.onNodeWithText("Apply (1)").performClick()

        assertThat(applyClicks).isEqualTo(1)
    }
}
