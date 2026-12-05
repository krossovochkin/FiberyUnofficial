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
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterMergeType
import com.krossovochkin.test.core.MainDispatcherRule
import org.junit.Rule
import org.junit.Test

class PickerFilterViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val open = FieldData.EnumItemData(id = "open-id", title = "Open")
    private val done = FieldData.EnumItemData(id = "done-id", title = "Done")

    private val state = fieldSchema("App/State", "App/TaskState")
    private val priority = fieldSchema("App/Priority", "App/Priority")
    private val name = fieldSchema("App/Name", "fibery/text")
    private val tags = fieldSchema("App/Tags", "App/Tag", isCollection = true)
    private val schema = typeSchema("App/Task", fields = listOf(state, priority, name, tags))

    private val repository = FakeFiberyApiRepository(
        typeSchemas = listOf(
            schema,
            typeSchema("App/TaskState", isEnum = true),
            typeSchema("App/Priority", isEnum = true),
            typeSchema("App/Tag", isEnum = true),
            typeSchema("fibery/text", isPrimitive = true)
        ),
        enumValues = mapOf(
            "App/TaskState" to listOf(open, done),
            "App/Priority" to listOf(open)
        )
    )

    @Test
    fun `offers only single select fields`() {
        val rows = viewModel().uiState.value.rows

        assertThat(rows.filterIsInstance<EmptyFilterItem>().single().fields)
            .containsExactly(state, priority).inOrder()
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
        assertThat(row.values).containsExactly(open, done).inOrder()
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
        viewModel.onSingleSelectValueSelected(0, done)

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
                        param = done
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
        assertThat(row.values).containsExactly(open, done).inOrder()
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
