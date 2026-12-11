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
package com.krossovochkin.fiberyunofficial.pickerfilter.presentation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.navigation.PickerFilterNavKey
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterCondition
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterKind
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterMergeType
import com.krossovochkin.test.core.MainDispatcherRule
import org.junit.Rule
import org.junit.Test

class PickerFilterViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val open = FieldData.EnumItemData(id = "open-id", title = "Open")
    private val doneValue = FieldData.EnumItemData(id = "done-id", title = "Done")

    private val state = fieldSchema("App/State", "App/TaskState")
    private val priority = fieldSchema("App/Priority", "App/Priority")
    private val name = fieldSchema("App/Name", "fibery/text")
    private val size = fieldSchema("App/Size", "fibery/decimal")
    private val due = fieldSchema("App/Due", "fibery/date")
    private val done = fieldSchema("App/Done", "fibery/bool")
    private val tags = fieldSchema("App/Tags", "App/Tag", isCollection = true)
    private val schema = typeSchema(
        "App/Task",
        fields = listOf(state, priority, name, size, due, done, tags)
    )

    private val repository = FakeFiberyApiRepository(
        typeSchemas = listOf(
            schema,
            typeSchema("App/TaskState", isEnum = true),
            typeSchema("App/Priority", isEnum = true),
            typeSchema("App/Tag", isEnum = true),
            typeSchema("fibery/text", isPrimitive = true)
        ),
        enumValues = mapOf(
            "App/TaskState" to listOf(open, doneValue),
            "App/Priority" to listOf(open),
            "App/Tag" to listOf(open, doneValue)
        )
    )

    @Test
    fun `offers select, multi-select and primitive fields`() {
        val rows = viewModel().uiState.value.rows

        assertThat(rows.filterIsInstance<EmptyFilterItem>().single().fields)
            .containsExactly(state, priority, name, size, due, done, tags).inOrder()
    }

    @Test
    fun `offers conditions matching the field kind`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, size)

        val row = viewModel.uiState.value.rows.filterIsInstance<ValueFilterItem>().single()

        assertThat(row.kind).isEqualTo(FilterKind.NUMBER)
        assertThat(row.conditions).containsExactlyElementsIn(FilterCondition.forKind(FilterKind.NUMBER))
        assertThat(row.conditions).doesNotContain(FilterCondition.CONTAINS)
    }

    @Test
    fun `text filter needs a condition and a value`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)
        assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()

        viewModel.onConditionSelected(0, FilterCondition.CONTAINS)
        assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()

        viewModel.onTextChanged(0, " rel ")
        assertThat(viewModel.uiState.value.isApplyEnabled).isTrue()
        assertThat(applied(viewModel)?.second?.items).containsExactly(
            FiberyEntityFilterData.Item.TextItem(
                name,
                FiberyEntityFilterData.Item.Condition.CONTAINS,
                "rel"
            )
        )
    }

    @Test
    fun `emptiness condition needs no value`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)
        viewModel.onConditionSelected(0, FilterCondition.IS_EMPTY)

        assertThat(viewModel.uiState.value.isApplyEnabled).isTrue()
        assertThat(applied(viewModel)?.second?.items).containsExactly(
            FiberyEntityFilterData.Item.TextItem(
                name,
                FiberyEntityFilterData.Item.Condition.IS_EMPTY,
                null
            )
        )
    }

    @Test
    fun `rejects a non numeric number`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, size)
        viewModel.onConditionSelected(0, FilterCondition.GREATER)

        viewModel.onTextChanged(0, "abc")
        val row = viewModel.uiState.value.rows.filterIsInstance<ValueFilterItem>().single()
        assertThat(row.textError).isEqualTo(ValueError.INVALID_NUMBER)
        assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()

        viewModel.onTextChanged(0, "2.5")
        assertThat(applied(viewModel)?.second?.items).containsExactly(
            FiberyEntityFilterData.Item.NumberItem(
                size,
                FiberyEntityFilterData.Item.Condition.GREATER,
                "2.5"
            )
        )
    }

    @Test
    fun `validates dates`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, due)
        viewModel.onConditionSelected(0, FilterCondition.LESS)

        listOf("2026-02-30", "2026-13-01", "26-01-01", "tomorrow").forEach { input ->
            viewModel.onTextChanged(0, input)
            assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()
        }

        viewModel.onTextChanged(0, "2024-02-29")
        assertThat(viewModel.uiState.value.isApplyEnabled).isTrue()
        assertThat(applied(viewModel)?.second?.items).containsExactly(
            FiberyEntityFilterData.Item.DateItem(
                due,
                FiberyEntityFilterData.Item.Condition.LESS,
                "2024-02-29"
            )
        )
    }

    @Test
    fun `checkbox filter is checked or unchecked`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, done)
        viewModel.onConditionSelected(0, FilterCondition.UNCHECKED)

        assertThat(applied(viewModel)?.second?.items)
            .containsExactly(FiberyEntityFilterData.Item.CheckboxItem(done, false))
    }

    @Test
    fun `restores number and date filters and re-applies them`() {
        val filter = FiberyEntityFilterData(
            mergeType = FiberyEntityFilterData.MergeType.ANY,
            items = listOf(
                FiberyEntityFilterData.Item.NumberItem(
                    size,
                    FiberyEntityFilterData.Item.Condition.LESS_OR_EQUALS,
                    "10"
                ),
                FiberyEntityFilterData.Item.DateItem(
                    due,
                    FiberyEntityFilterData.Item.Condition.IS_NOT_EMPTY
                )
            )
        )
        val viewModel = viewModel(filter)

        assertThat(applied(viewModel)?.second).isEqualTo(filter)
    }

    @Test
    fun `changing the condition keeps the typed text`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)
        viewModel.onConditionSelected(0, FilterCondition.CONTAINS)
        viewModel.onTextChanged(0, "rel")

        viewModel.onConditionSelected(0, FilterCondition.ENDS_WITH)

        val row = viewModel.uiState.value.rows.filterIsInstance<ValueFilterItem>().single()
        assertThat(row.text).isEqualTo("rel")
        assertThat(row.condition).isEqualTo(FilterCondition.ENDS_WITH)
    }

    @Test
    fun `switching a row to another field kind resets it`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)
        viewModel.onConditionSelected(0, FilterCondition.CONTAINS)
        viewModel.onTextChanged(0, "rel")

        viewModel.onFieldSelected(0, size)

        val row = viewModel.uiState.value.rows.filterIsInstance<ValueFilterItem>().single()
        assertThat(row.kind).isEqualTo(FilterKind.NUMBER)
        assertThat(row.condition).isNull()
        assertThat(row.text).isEmpty()
    }

    @Test
    fun `mixes single select and value rows`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, state)
        viewModel.onConditionSelected(0, FilterCondition.EQUALS)
        viewModel.onSingleSelectValueSelected(0, open)
        viewModel.onAddFilterClicked()
        viewModel.onFieldSelected(1, name)
        viewModel.onConditionSelected(1, FilterCondition.IS_NOT_EMPTY)

        assertThat(viewModel.uiState.value.validFilterCount).isEqualTo(2)
        assertThat(applied(viewModel)?.second?.items).hasSize(2)

        viewModel.onDeleteClicked(1)
        assertThat(viewModel.uiState.value.validFilterCount).isEqualTo(1)
    }

    @Test
    fun `ignores text for rows without a text input`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, state)

        viewModel.onTextChanged(0, "x")
        viewModel.onTextChanged(5, "x")

        assertThat(viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>()).hasSize(1)
    }

    @Test
    fun `multi-select field only offers any of and none of`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, tags)

        val row = viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>().single()

        assertThat(row.conditions).containsExactly(FilterCondition.IN, FilterCondition.NOT_IN).inOrder()
        assertThat(row.values).containsExactly(open, doneValue).inOrder()
    }

    @Test
    fun `multi-value row needs at least one value and toggles values`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, tags)
        viewModel.onConditionSelected(0, FilterCondition.IN)
        assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()

        viewModel.onValueToggled(0, open)
        viewModel.onValueToggled(0, doneValue)
        assertThat(applied(viewModel)?.second?.items).containsExactly(
            FiberyEntityFilterData.Item.MultiSelectItem(
                tags,
                FiberyEntityFilterData.Item.Condition.IN,
                listOf(open, doneValue)
            )
        )

        viewModel.onValueToggled(0, open)
        val row = viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>().single()
        assertThat(row.selectedValues).containsExactly(doneValue)
        assertThat(row.isMultiValue).isTrue()

        viewModel.onValueToggled(0, doneValue)
        assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()
    }

    @Test
    fun `single-select field can match any of several values`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, state)
        viewModel.onConditionSelected(0, FilterCondition.NOT_IN)
        viewModel.onValueToggled(0, open)

        assertThat(applied(viewModel)?.second?.items).containsExactly(
            FiberyEntityFilterData.Item.MultiSelectItem(
                state,
                FiberyEntityFilterData.Item.Condition.NOT_IN,
                listOf(open)
            )
        )
    }

    @Test
    fun `switching between single and multi value conditions keeps the pick`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, state)
        viewModel.onConditionSelected(0, FilterCondition.EQUALS)
        viewModel.onSingleSelectValueSelected(0, open)

        viewModel.onConditionSelected(0, FilterCondition.IN)
        var row = viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>().single()
        assertThat(row.selectedValues).containsExactly(open)

        viewModel.onValueToggled(0, doneValue)
        viewModel.onConditionSelected(0, FilterCondition.NOT_EQUALS)
        row = viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>().single()
        assertThat(row.selectedValue).isEqualTo(open)
        assertThat(applied(viewModel)?.second?.items).containsExactly(
            FiberyEntityFilterData.Item.SingleSelectItem(
                state,
                FiberyEntityFilterData.Item.Condition.NOT_EQUALS,
                open
            )
        )
    }

    @Test
    fun `restores multi-select filters`() {
        val filter = FiberyEntityFilterData(
            mergeType = FiberyEntityFilterData.MergeType.ALL,
            items = listOf(
                FiberyEntityFilterData.Item.MultiSelectItem(
                    tags,
                    FiberyEntityFilterData.Item.Condition.IN,
                    listOf(open)
                ),
                FiberyEntityFilterData.Item.MultiSelectItem(
                    state,
                    FiberyEntityFilterData.Item.Condition.NOT_IN,
                    listOf(doneValue)
                )
            )
        )
        val viewModel = viewModel(filter)

        val rows = viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>()

        assertThat(rows.map { it.selectedValues }).containsExactly(listOf(open), listOf(doneValue)).inOrder()
        assertThat(rows.map { it.conditions.size }).containsExactly(2, 4).inOrder()
        assertThat(applied(viewModel)?.second).isEqualTo(filter)
    }

    @Test
    fun `toggling a value on a non select row does nothing`() {
        val viewModel = viewModel()

        viewModel.onValueToggled(0, open)
        viewModel.onValueToggled(7, open)

        assertThat(viewModel.uiState.value.validFilterCount).isEqualTo(0)
    }

    @Test
    fun `restores text and checkbox filters`() {
        val viewModel = viewModel(
            FiberyEntityFilterData(
                mergeType = FiberyEntityFilterData.MergeType.ALL,
                items = listOf(
                    FiberyEntityFilterData.Item.TextItem(
                        name,
                        FiberyEntityFilterData.Item.Condition.STARTS_WITH,
                        "Re"
                    ),
                    FiberyEntityFilterData.Item.CheckboxItem(done, true)
                )
            )
        )

        val rows = viewModel.uiState.value.rows.filterIsInstance<ValueFilterItem>()

        assertThat(rows.map { it.condition })
            .containsExactly(FilterCondition.STARTS_WITH, FilterCondition.CHECKED).inOrder()
        assertThat(rows.first().text).isEqualTo("Re")
        assertThat(viewModel.uiState.value.validFilterCount).isEqualTo(2)
    }

    @Test
    fun `starts with merge type, one empty row and add row`() {
        val uiState = viewModel().uiState.value

        assertThat(uiState.rows.map { it::class })
            .containsExactly(
                FilterMergeTypeItem::class,
                EmptyFilterItem::class,
                AddFilterItem::class
            ).inOrder()
        assertThat(uiState.mergeType).isEqualTo(FilterMergeType.ALL)
        assertThat(uiState.isApplyEnabled).isTrue()
    }

    @Test
    fun `loads options of a selected field`() {
        val viewModel = viewModel()

        viewModel.onFieldSelected(0, state)

        val row = viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>().single()
        assertThat(row.field).isEqualTo(state)
        assertThat(row.values).containsExactly(open, doneValue).inOrder()
        assertThat(row.showConditionError).isTrue()
        assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()
    }

    @Test
    fun `asks for a value once the condition is selected`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, state)

        viewModel.onConditionSelected(0, FilterCondition.EQUALS)

        val row = viewModel.uiState.value.rows.filterIsInstance<SingleSelectFilterItem>().single()
        assertThat(row.showConditionError).isFalse()
        assertThat(row.showValueError).isTrue()
        assertThat(viewModel.uiState.value.isApplyEnabled).isFalse()
    }

    @Test
    fun `applies filter of completed rows`() {
        val viewModel = viewModel()
        viewModel.onMergeTypeSelected(FilterMergeType.ANY)
        viewModel.onFieldSelected(0, state)
        viewModel.onConditionSelected(0, FilterCondition.NOT_EQUALS)
        viewModel.onSingleSelectValueSelected(0, doneValue)

        val applied = applied(viewModel)

        assertThat(viewModel.uiState.value.validFilterCount).isEqualTo(1)
        assertThat(applied?.first).isEqualTo(schema)
        assertThat(applied?.second).isEqualTo(
            FiberyEntityFilterData(
                mergeType = FiberyEntityFilterData.MergeType.ANY,
                items = listOf(
                    FiberyEntityFilterData.Item.SingleSelectItem(
                        field = state,
                        condition = FiberyEntityFilterData.Item.Condition.NOT_EQUALS,
                        param = doneValue
                    )
                )
            )
        )
    }

    @Test
    fun `does not apply an incomplete filter`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, state)
        viewModel.onConditionSelected(0, FilterCondition.EQUALS)

        assertThat(applied(viewModel)).isEqualTo(null)
    }

    @Test
    fun `restores an existing filter`() {
        val filter = FiberyEntityFilterData(
            mergeType = FiberyEntityFilterData.MergeType.ANY,
            items = listOf(
                FiberyEntityFilterData.Item.SingleSelectItem(
                    field = state,
                    condition = FiberyEntityFilterData.Item.Condition.EQUALS,
                    param = open
                )
            )
        )

        val uiState = viewModel(filter).uiState.value

        val row = uiState.rows.filterIsInstance<SingleSelectFilterItem>().single()
        assertThat(uiState.mergeType).isEqualTo(FilterMergeType.ANY)
        assertThat(row.condition).isEqualTo(FilterCondition.EQUALS)
        assertThat(row.selectedValue).isEqualTo(open)
        assertThat(row.values).containsExactly(open, doneValue).inOrder()
        assertThat(uiState.isApplyEnabled).isTrue()
    }

    @Test
    fun `adds only one empty row at a time`() {
        val viewModel = viewModel()

        viewModel.onAddFilterClicked()

        assertThat(viewModel.uiState.value.rows.filterIsInstance<EmptyFilterItem>().size)
            .isEqualTo(1)
    }

    @Test
    fun `keeps one empty row after deleting the last one`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, state)

        viewModel.onDeleteClicked(0)

        val rows = viewModel.uiState.value.rows
        assertThat(rows.filterIsInstance<EmptyFilterItem>().size).isEqualTo(1)
        assertThat(rows.filterIsInstance<SingleSelectFilterItem>()).isEmpty()
    }

    private fun viewModel(filter: FiberyEntityFilterData? = null) = PickerFilterViewModel(
        fiberyApiRepository = repository,
        pickerFilterArgs = PickerFilterNavKey(entityTypeSchema = schema, filter = filter)
    )

    private fun applied(
        viewModel: PickerFilterViewModel
    ): Pair<FiberyEntityTypeSchema, FiberyEntityFilterData>? {
        var result: Pair<FiberyEntityTypeSchema, FiberyEntityFilterData>? = null
        viewModel.applyFilter { type, filter -> result = type to filter }
        return result
    }
}
