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
package com.krossovochkin.fiberyunofficial.screenshots

import android.content.res.Configuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.krossovochkin.commentlist.presentation.CommentListContent
import com.krossovochkin.commentlist.presentation.CommentListItem
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarAction
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyCommentData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.domain.FiberyFileData
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.entitycreate.presentation.EntityCreateContent
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.EntityDetailsContent
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldCheckboxItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldCollectionItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldEmailItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldHeaderItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldMultiSelectItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldRelationItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldSingleSelectItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldTextItem
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.FieldUrlItem
import com.krossovochkin.fiberyunofficial.entitylist.presentation.EntityListContent
import com.krossovochkin.fiberyunofficial.entitylist.presentation.EntityListItem
import com.krossovochkin.fiberyunofficial.entitypicker.presentation.EntityPickerContent
import com.krossovochkin.fiberyunofficial.entitypicker.presentation.EntityPickerItem
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterCondition
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterMergeType
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.AddFilterItem
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.EmptyFilterItem
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.FilterMergeTypeItem
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.PickerFilterContent
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.PickerFilterUiState
import com.krossovochkin.fiberyunofficial.pickerfilter.presentation.SingleSelectFilterItem
import com.krossovochkin.fiberyunofficial.pickermultiselect.presentation.PickerMultiSelectScreen
import com.krossovochkin.fiberyunofficial.pickersingleselect.presentation.PickerSingleSelectScreen
import com.krossovochkin.fiberyunofficial.pickersort.domain.SortCondition
import com.krossovochkin.fiberyunofficial.pickersort.presentation.AddSortItem
import com.krossovochkin.fiberyunofficial.pickersort.presentation.EmptySortItem
import com.krossovochkin.fiberyunofficial.pickersort.presentation.PickerSortContent
import com.krossovochkin.fiberyunofficial.pickersort.presentation.PickerSortUiState
import com.krossovochkin.fiberyunofficial.pickersort.presentation.SelectedSortItem
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import com.krossovochkin.filelist.presentation.FileListContent
import com.krossovochkin.filelist.presentation.FileListItem
import io.noties.markwon.Markwon
import org.threeten.bp.LocalDateTime

private val taskSchema = typeSchema("Projects/Task")
private val statusField = fieldSchema("Status", "Projects/Task State")
private val nameField = fieldSchema("Name", "fibery/text")
private val priorityField = fieldSchema("Priority", "fibery/int")
private val taskEntity = entityData(taskSchema, title = "Write the release notes")

private val greenToolbar = ToolbarViewState(
    title = NativeText.Simple("Task"),
    bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
    hasBackButton = true,
)
private val greenFab = NativeColor.Simple(0xFF2E7D32.toInt())

private val states = listOf("Open", "In progress", "Done").mapIndexed { index, title ->
    FieldData.EnumItemData(id = "state-$index", title = title)
}

private val taskEntities: List<FiberyEntityData> = listOf(
    "Write the release notes",
    "Fix the login screen",
    "Update dependencies",
).mapIndexed { index, title -> entityData(taskSchema, id = "task-$index", title = title) }

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntityListScreenWithItemsPreview() {
    val items = taskEntities.mapIndexed { index, entity ->
        EntityListItem(entityData = entity, title = entity.title, isRemoveAvailable = index == 1)
    }
    FiberyTheme {
        EntityListContent(
            toolbarViewState = greenToolbar.copy(actions = listOf(ToolbarAction.FILTER, ToolbarAction.SORT)),
            fabColor = greenFab,
            itemCount = { items.size },
            itemAt = { items[it] },
            isRefreshing = { false },
            isAppending = { false },
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onFilter = {},
            onSort = {},
            onCreate = {},
            onEntitySelected = {},
            onRemoveRelation = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntityListScreenLoadingPreview() {
    FiberyTheme {
        EntityListContent(
            toolbarViewState = greenToolbar,
            fabColor = greenFab,
            itemCount = { 0 },
            itemAt = { null },
            isRefreshing = { true },
            isAppending = { false },
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onFilter = {},
            onSort = {},
            onCreate = {},
            onEntitySelected = {},
            onRemoveRelation = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun FileListScreenPreview() {
    val items = listOf("report.pdf", "diagram.png", "notes.txt").map { title ->
        FileListItem(
            title = title,
            fileData = FiberyFileData(
                id = title,
                title = title,
                secret = "secret",
                schema = taskSchema
            )
        )
    }
    FiberyTheme {
        FileListContent(
            toolbarViewState = greenToolbar.copy(title = NativeText.Simple("Files")),
            itemCount = { items.size },
            itemAt = { items[it] },
            isRefreshing = { false },
            isAppending = { false },
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onDownload = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntityPickerScreenSearchPreview() {
    val items = taskEntities.take(2).map { EntityPickerItem(entityData = it, title = it.title) }
    FiberyTheme {
        EntityPickerContent(
            toolbarViewState = greenToolbar,
            searchQuery = "Re",
            isSearchExpanded = true,
            focusRequester = remember { FocusRequester() },
            itemCount = { items.size },
            itemAt = { items[it] },
            isRefreshing = { false },
            isAppending = { false },
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onSearchQueryChange = {},
            onSearchExpandedChange = {},
            onCreateEntity = {},
            onEntityPicked = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntityPickerScreenListPreview() {
    val items = taskEntities.map { EntityPickerItem(entityData = it, title = it.title) }
    FiberyTheme {
        EntityPickerContent(
            toolbarViewState = greenToolbar,
            searchQuery = "",
            isSearchExpanded = false,
            focusRequester = remember { FocusRequester() },
            itemCount = { items.size },
            itemAt = { items[it] },
            isRefreshing = { false },
            isAppending = { false },
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onSearchQueryChange = {},
            onSearchExpandedChange = {},
            onCreateEntity = {},
            onEntityPicked = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun CommentListScreenPreview() {
    val items = listOf(
        "Alice" to "Looks good, let's ship it.",
        "Bob" to "Please check the failing test first.",
    ).mapIndexed { index, (author, text) ->
        CommentListItem(
            authorName = author,
            createDate = "2026-01-1$index 10:30",
            text = text,
            commentData = FiberyCommentData(
                id = "comment-$index",
                authorName = author,
                text = text,
                createDate = LocalDateTime.parse("2026-01-1${index}T10:30"),
                schema = taskSchema
            )
        )
    }
    FiberyTheme {
        CommentListContent(
            toolbarViewState = greenToolbar.copy(title = NativeText.Simple("Comments")),
            itemCount = { items.size },
            itemAt = { items[it] },
            markwon = null,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntityDetailsScreenPreview() {
    val singleSelect = FieldData.SingleSelectFieldData(
        title = "State",
        selectedValue = states[1],
        values = states,
        schema = statusField
    )
    val multiSelect = FieldData.MultiSelectFieldData(
        title = "Labels",
        selectedValues = states.take(2),
        values = states,
        schema = statusField
    )
    val items = listOf(
        FieldHeaderItem(title = "Write the release notes"),
        FieldTextItem(title = "Description", text = "Summarise the changes"),
        FieldUrlItem(title = "Link", url = "https://example.com"),
        FieldEmailItem(title = "Contact", email = "dev@example.com"),
        FieldSingleSelectItem(
            title = "State",
            text = "In progress",
            values = states,
            fieldSchema = statusField,
            singleSelectData = singleSelect
        ),
        FieldMultiSelectItem(
            title = "Labels",
            text = "Open, In progress",
            values = states,
            fieldSchema = statusField,
            multiSelectData = multiSelect
        ),
        FieldRelationItem(
            title = "Project",
            entityName = "Release 1.0",
            entityData = entityData(typeSchema("Projects/Project"), title = "Release 1.0"),
            fieldSchema = nameField
        ),
        FieldRelationItem(
            title = "Assignee",
            entityName = "",
            entityData = null,
            fieldSchema = nameField
        ),
        FieldCollectionItem(
            title = "Subtasks",
            countText = "3",
            entityTypeSchema = taskSchema,
            fieldSchema = nameField
        ),
        FieldCheckboxItem(title = "Done", value = true),
        FieldCheckboxItem(title = "Blocked", value = false),
    )
    FiberyTheme {
        EntityDetailsContent(
            toolbarViewState = greenToolbar.copy(actions = listOf(ToolbarAction.DELETE)),
            entityData = taskEntity,
            items = items,
            isLoading = false,
            markwon = Markwon.create(LocalContext.current),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onDelete = {},
            onEntitySelected = {},
            onEntityFieldEdit = { _, _ -> },
            onEntityTypeSelected = { _, _ -> },
            onSingleSelectFieldEdit = { _, _ -> },
            onMultiSelectFieldEdit = { _, _ -> },
            onEntityFieldClear = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntityCreateScreenPreview() {
    FiberyTheme {
        EntityCreateContent(
            toolbarViewState = greenToolbar.copy(title = NativeText.Simple("Create Task")),
            entityName = "New task",
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onEntityNameChange = {},
            onCreate = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PickerSortScreenPreview() {
    val fields = listOf(nameField, priorityField)
    FiberyTheme {
        PickerSortContent(
            toolbarViewState = greenToolbar.copy(title = NativeText.Simple("Sort")),
            uiState = PickerSortUiState(
                rows = listOf(
                    SelectedSortItem(
                        key = 1L,
                        order = 1,
                        fields = fields,
                        field = nameField,
                        conditions = SortCondition.entries,
                        condition = SortCondition.ASCENDING,
                        isDuplicateField = false,
                        showConditionError = false
                    ),
                    AddSortItem
                ),
                validSortCount = 1,
                isApplyEnabled = true
            ),
            onBack = {},
            onFieldSelected = { _, _ -> },
            onConditionSelected = { _, _ -> },
            onDeleteClicked = {},
            onAddSortClicked = {},
            onApply = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PickerSortScreenEmptyPreview() {
    FiberyTheme {
        PickerSortContent(
            toolbarViewState = greenToolbar.copy(title = NativeText.Simple("Sort")),
            uiState = PickerSortUiState(
                rows = listOf(EmptySortItem(key = 1L, fields = listOf(nameField, priorityField))),
                hasIncompleteRows = true
            ),
            onBack = {},
            onFieldSelected = { _, _ -> },
            onConditionSelected = { _, _ -> },
            onDeleteClicked = {},
            onAddSortClicked = {},
            onApply = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PickerFilterScreenPreview() {
    FiberyTheme {
        PickerFilterContent(
            toolbarViewState = greenToolbar.copy(title = NativeText.Simple("Filter")),
            uiState = PickerFilterUiState(
                mergeType = FilterMergeType.ALL,
                rows = listOf(
                    FilterMergeTypeItem(FilterMergeType.ALL),
                    SingleSelectFilterItem(
                        key = 1L,
                        order = 1,
                        fields = listOf(statusField),
                        field = statusField,
                        conditions = FilterCondition.entries,
                        condition = FilterCondition.EQUALS,
                        values = states,
                        selectedValue = states[0],
                        showConditionError = false,
                        showValueError = false
                    ),
                    AddFilterItem
                ),
                validFilterCount = 1,
                isApplyEnabled = true
            ),
            onBack = {},
            onMergeTypeSelected = {},
            onFieldSelected = { _, _ -> },
            onConditionSelected = { _, _ -> },
            onValueSelected = { _, _ -> },
            onDeleteClicked = {},
            onAddFilterClicked = {},
            onApply = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PickerFilterScreenEmptyPreview() {
    FiberyTheme {
        PickerFilterContent(
            toolbarViewState = greenToolbar.copy(title = NativeText.Simple("Filter")),
            uiState = PickerFilterUiState(
                rows = listOf(
                    FilterMergeTypeItem(FilterMergeType.ANY),
                    EmptyFilterItem(key = 1L, fields = listOf(statusField))
                ),
                hasIncompleteRows = true
            ),
            onBack = {},
            onMergeTypeSelected = {},
            onFieldSelected = { _, _ -> },
            onConditionSelected = { _, _ -> },
            onValueSelected = { _, _ -> },
            onDeleteClicked = {},
            onAddFilterClicked = {},
            onApply = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PickerSingleSelectScreenPreview() {
    FiberyTheme {
        PickerSingleSelectScreen(
            item = FieldData.SingleSelectFieldData(
                title = "State",
                selectedValue = states[1],
                values = states,
                schema = statusField
            ),
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PickerMultiSelectScreenPreview() {
    FiberyTheme {
        PickerMultiSelectScreen(
            item = FieldData.MultiSelectFieldData(
                title = "Labels",
                selectedValues = states.take(2),
                values = states,
                schema = statusField
            ),
            onConfirm = { _, _ -> },
            onDismiss = {}
        )
    }
}
