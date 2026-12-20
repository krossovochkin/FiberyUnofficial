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

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.pickermultiselect.presentation.PickerMultiSelectScreen
import com.krossovochkin.fiberyunofficial.pickersingleselect.presentation.PickerSingleSelectScreen
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SelectPickersTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val schema = fieldSchema("Projects/State", "Projects/State Enum")
    private val open = FieldData.EnumItemData(id = "open", title = "Open")
    private val progress = FieldData.EnumItemData(id = "progress", title = "In progress")
    private val done = FieldData.EnumItemData(id = "done", title = "Done")

    private var confirmedSingle: FieldData.EnumItemData? = null
    private var confirmedMulti: Pair<List<FieldData.EnumItemData>, List<FieldData.EnumItemData>>? = null
    private var dismissed = 0

    private fun setSingle(selected: FieldData.EnumItemData? = open) {
        composeRule.setContent {
            FiberyTheme {
                PickerSingleSelectScreen(
                    item = FieldData.SingleSelectFieldData(
                        title = "State",
                        selectedValue = selected,
                        values = listOf(open, progress, done),
                        schema = schema
                    ),
                    onConfirm = { confirmedSingle = it },
                    onDismiss = { dismissed++ }
                )
            }
        }
    }

    private fun setMulti() {
        composeRule.setContent {
            FiberyTheme {
                PickerMultiSelectScreen(
                    item = FieldData.MultiSelectFieldData(
                        title = "Labels",
                        selectedValues = listOf(open, progress),
                        values = listOf(open, progress, done),
                        schema = schema
                    ),
                    onConfirm = { added, removed -> confirmedMulti = added to removed },
                    onDismiss = { dismissed++ }
                )
            }
        }
    }

    @Test
    fun `single select confirms the changed choice`() {
        setSingle()

        composeRule.onNodeWithText("Done").performClick()
        composeRule.onNodeWithText("OK").performClick()

        assertThat(confirmedSingle).isEqualTo(done)
    }

    @Test
    fun `single select confirms the initial choice when untouched`() {
        setSingle()

        composeRule.onNodeWithText("OK").performClick()

        assertThat(confirmedSingle).isEqualTo(open)
    }

    @Test
    fun `single select without a selection confirms nothing`() {
        setSingle(selected = null)

        composeRule.onNodeWithText("OK").performClick()

        assertThat(confirmedSingle).isNull()
    }

    @Test
    fun `single select cancel dismisses`() {
        setSingle()

        composeRule.onNodeWithText("State").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()

        assertThat(dismissed).isEqualTo(1)
    }

    @Test
    fun `multi select starts with the current values ticked`() {
        setMulti()

        composeRule.onNodeWithText("Labels").assertExists()
        composeRule.onNodeWithText("Open").assertIsOn()
        composeRule.onNodeWithText("In progress").assertIsOn()
        composeRule.onNodeWithText("Done").assertIsOff()
    }

    @Test
    fun `multi select reports added and removed values`() {
        setMulti()

        composeRule.onNodeWithText("Open").performClick()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.onNodeWithText("OK").performClick()

        assertThat(confirmedMulti).isEqualTo(listOf(done) to listOf(open))
    }

    @Test
    fun `multi select cancel dismisses`() {
        setMulti()

        composeRule.onNodeWithText("Cancel").performClick()

        assertThat(dismissed).isEqualTo(1)
    }
}
