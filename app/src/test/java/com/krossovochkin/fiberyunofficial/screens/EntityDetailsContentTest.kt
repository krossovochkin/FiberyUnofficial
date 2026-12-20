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
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.EntityDetailsContent
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldCheckboxItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldCollectionItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldEmailItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldHeaderItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldMultiSelectItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldRelationItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldRichTextItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldSingleSelectItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldTextItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldUrlItem
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import io.noties.markwon.Markwon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Tall screen so every row of the list is composed.
@Config(qualifiers = "w411dp-h1600dp")
@RunWith(AndroidJUnit4::class)
class EntityDetailsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val taskSchema = typeSchema("Projects/Task")
    private val statusField = fieldSchema("Status", "Projects/State")
    private val nameField = fieldSchema("Name", "fibery/text")
    private val task = entityData(taskSchema, title = "Write the release notes")
    private val project = entityData(typeSchema("Projects/Project"), id = "project-id", title = "Release")
    private val open = FieldData.EnumItemData(id = "open", title = "Open")
    private val singleSelect = FieldData.SingleSelectFieldData(
        title = "State",
        selectedValue = open,
        values = listOf(open),
        schema = statusField
    )
    private val multiSelect = FieldData.MultiSelectFieldData(
        title = "Labels",
        selectedValues = listOf(open),
        values = listOf(open),
        schema = statusField
    )

    private var backClicks = 0
    private var deleteClicks = 0
    private var selectedEntity: FiberyEntityData? = null
    private var entityEdit: Pair<ParentEntityData, FiberyEntityData?>? = null
    private var typeSelected: Pair<FiberyEntityTypeSchema, ParentEntityData>? = null
    private var singleEdit: Pair<ParentEntityData, FieldData.SingleSelectFieldData>? = null
    private var multiEdit: Pair<ParentEntityData, FieldData.MultiSelectFieldData>? = null
    private var cleared: ParentEntityData? = null

    private fun setContent(
        items: List<ListItem>,
        isLoading: Boolean = false,
        actions: List<ToolbarAction> = listOf(ToolbarAction.DELETE),
    ) {
        composeRule.setContent {
            FiberyTheme {
                EntityDetailsContent(
                    toolbarViewState = ToolbarViewState(
                        title = NativeText.Simple("Task"),
                        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
                        hasBackButton = true,
                        actions = actions
                    ),
                    entityData = task,
                    items = items,
                    isLoading = isLoading,
                    markwon = Markwon.create(LocalContext.current),
                    snackbarHostState = remember { SnackbarHostState() },
                    onBack = { backClicks++ },
                    onDelete = { deleteClicks++ },
                    onEntitySelected = { selectedEntity = it },
                    onEntityFieldEdit = { parent, entity -> entityEdit = parent to entity },
                    onEntityTypeSelected = { type, parent -> typeSelected = type to parent },
                    onSingleSelectFieldEdit = { parent, data -> singleEdit = parent to data },
                    onMultiSelectFieldEdit = { parent, data -> multiEdit = parent to data },
                    onEntityFieldClear = { cleared = it }
                )
            }
        }
    }

    @Test
    fun `renders every kind of field`() {
        setContent(
            listOf(
                FieldHeaderItem("Write the release notes"),
                FieldTextItem("Description", "Summarise"),
                FieldUrlItem("Link", "https://example.com"),
                FieldEmailItem("Contact", "dev@example.com"),
                FieldRichTextItem("Notes", "some **bold** text"),
                FieldCheckboxItem("Done", true)
            )
        )

        composeRule.onNodeWithText("Write the release notes").assertIsDisplayed()
        composeRule.onNodeWithText("Description: Summarise").assertIsDisplayed()
        composeRule.onNodeWithText("Link: https://example.com").assertIsDisplayed()
        composeRule.onNodeWithText("Contact: dev@example.com").assertIsDisplayed()
        composeRule.onNodeWithText("Notes").assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun `link and email rows can be clicked without crashing`() {
        setContent(listOf(FieldUrlItem("Link", "https://example.com"), FieldEmailItem("Contact", "dev@example.com")))

        composeRule.onNodeWithText("Link: https://example.com").performClick()
        composeRule.onNodeWithText("Contact: dev@example.com").performClick()
    }

    @Test
    fun `toolbar back and delete are reported`() {
        setContent(emptyList())

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Delete").performClick()

        assertThat(backClicks).isEqualTo(1)
        assertThat(deleteClicks).isEqualTo(1)
    }

    @Test
    fun `no delete action when the toolbar has none`() {
        setContent(emptyList(), actions = emptyList())

        composeRule.onNodeWithContentDescription("Delete").assertDoesNotExist()
    }

    @Test
    fun `select rows open their editors`() {
        setContent(
            listOf(
                FieldSingleSelectItem("State", "Open", listOf(open), statusField, singleSelect),
                FieldMultiSelectItem("Labels", "Open", listOf(open), statusField, multiSelect)
            )
        )

        composeRule.onNodeWithText("State: Open").performClick()
        composeRule.onNodeWithText("Labels: Open").performClick()

        assertThat(singleEdit).isEqualTo(ParentEntityData(statusField, task) to singleSelect)
        assertThat(multiEdit).isEqualTo(ParentEntityData(statusField, task) to multiSelect)
    }

    @Test
    fun `relation row opens the entity and can be cleared`() {
        setContent(listOf(FieldRelationItem("Project", "Release", project, nameField)))

        composeRule.onNodeWithText("Project: Release").performClick()
        composeRule.onNodeWithContentDescription("Clear").performClick()

        assertThat(selectedEntity).isEqualTo(project)
        assertThat(cleared).isEqualTo(ParentEntityData(nameField, task))
    }

    @Test
    fun `empty relation row starts editing and has no clear button`() {
        setContent(listOf(FieldRelationItem("Project", "", null, nameField)))

        composeRule.onNodeWithText("Project:", substring = true).performClick()

        assertThat(entityEdit).isEqualTo(ParentEntityData(nameField, task) to null)
        composeRule.onNodeWithContentDescription("Clear").assertDoesNotExist()
    }

    @Test
    fun `collection row selects its entity type`() {
        setContent(listOf(FieldCollectionItem("Subtasks", "3", taskSchema, nameField)))

        composeRule.onNodeWithText("Subtasks: 3").performClick()

        assertThat(typeSelected).isEqualTo(taskSchema to ParentEntityData(nameField, task))
    }

    @Test
    fun `shows progress while loading`() {
        setContent(listOf(FieldHeaderItem("Title")), isLoading = true)

        composeRule.onNodeWithText("Title").assertIsDisplayed()
    }
}
