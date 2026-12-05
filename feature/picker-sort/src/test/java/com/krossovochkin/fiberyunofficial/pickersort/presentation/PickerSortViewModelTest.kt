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
package com.krossovochkin.fiberyunofficial.pickersort.presentation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntitySortData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.navigation.PickerSortNavKey
import com.krossovochkin.fiberyunofficial.pickersort.domain.SortCondition
import com.krossovochkin.test.core.MainDispatcherRule
import org.junit.Rule
import org.junit.Test

class PickerSortViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val name = fieldSchema("App/Name", "fibery/text")
    private val rank = fieldSchema("App/Rank", "fibery/int")
    private val schema = typeSchema("App/Task", fields = listOf(name, rank))

    @Test
    fun `starts with one empty row that does not block applying`() {
        val state = viewModel().uiState.value

        assertThat(state.rows).containsExactly(EmptySortItem(0, listOf(name, rank)), AddSortItem)
        assertThat(state.isApplyEnabled).isTrue()
        assertThat(state.validSortCount).isEqualTo(0)
    }

    @Test
    fun `restores rows of an existing sort`() {
        val sort = FiberyEntitySortData(
            listOf(
                FiberyEntitySortData.Item(name, FiberyEntitySortData.Item.Condition.DESCENDING),
                FiberyEntitySortData.Item(rank, FiberyEntitySortData.Item.Condition.ASCENDING)
            )
        )

        val state = viewModel(sort).uiState.value

        val rows = state.rows.filterIsInstance<SelectedSortItem>()
        assertThat(rows.map { it.field }).containsExactly(name, rank).inOrder()
        assertThat(rows.map { it.order }).containsExactly(1, 2).inOrder()
        assertThat(rows.map { it.condition })
            .containsExactly(SortCondition.DESCENDING, SortCondition.ASCENDING).inOrder()
        assertThat(state.validSortCount).isEqualTo(2)
        assertThat(state.isApplyEnabled).isTrue()
    }

    @Test
    fun `blocks applying while a selected field has no condition`() {
        val viewModel = viewModel()

        viewModel.onFieldSelected(0, name)

        val state = viewModel.uiState.value
        val row = state.rows.filterIsInstance<SelectedSortItem>().single()
        assertThat(row.showConditionError).isTrue()
        assertThat(state.hasIncompleteRows).isTrue()
        assertThat(state.isApplyEnabled).isFalse()
        assertThat(applied(viewModel)).isEqualTo(null)
    }

    @Test
    fun `applies sort of completed rows`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)
        viewModel.onConditionSelected(0, SortCondition.DESCENDING)

        val applied = applied(viewModel)

        assertThat(applied?.first).isEqualTo(schema)
        assertThat(applied?.second).isEqualTo(
            FiberyEntitySortData(
                listOf(
                    FiberyEntitySortData.Item(
                        name,
                        FiberyEntitySortData.Item.Condition.DESCENDING
                    )
                )
            )
        )
    }

    @Test
    fun `blocks applying if a field is selected twice`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)
        viewModel.onConditionSelected(0, SortCondition.ASCENDING)
        viewModel.onAddSortClicked()
        viewModel.onFieldSelected(1, name)
        viewModel.onConditionSelected(1, SortCondition.ASCENDING)

        val state = viewModel.uiState.value

        assertThat(state.rows.filterIsInstance<SelectedSortItem>().map { it.isDuplicateField })
            .containsExactly(true, true)
        assertThat(state.isApplyEnabled).isFalse()
    }

    @Test
    fun `adds only one empty row at a time`() {
        val viewModel = viewModel()

        viewModel.onAddSortClicked()

        assertThat(viewModel.uiState.value.rows.filterIsInstance<EmptySortItem>().size)
            .isEqualTo(1)
    }

    @Test
    fun `adds a row after the previous one is filled`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)

        viewModel.onAddSortClicked()

        assertThat(viewModel.uiState.value.rows.map { it::class })
            .containsExactly(
                SelectedSortItem::class,
                EmptySortItem::class,
                AddSortItem::class
            ).inOrder()
    }

    @Test
    fun `keeps one empty row after deleting the last one`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)
        viewModel.onConditionSelected(0, SortCondition.ASCENDING)

        viewModel.onDeleteClicked(0)

        val state = viewModel.uiState.value
        assertThat(state.rows.filterIsInstance<EmptySortItem>().size).isEqualTo(1)
        assertThat(state.validSortCount).isEqualTo(0)
        assertThat(state.isApplyEnabled).isTrue()
    }

    @Test
    fun `removes a row if its field is cleared`() {
        val viewModel = viewModel()
        viewModel.onFieldSelected(0, name)

        viewModel.onFieldSelected(0, null)

        assertThat(viewModel.uiState.value.rows.filterIsInstance<SelectedSortItem>()).isEmpty()
    }

    @Test
    fun `ignores positions out of range`() {
        val viewModel = viewModel()
        val before = viewModel.uiState.value

        viewModel.onFieldSelected(5, name)
        viewModel.onConditionSelected(5, SortCondition.ASCENDING)
        viewModel.onDeleteClicked(5)

        assertThat(viewModel.uiState.value).isEqualTo(before)
    }

    private fun viewModel(sort: FiberyEntitySortData? = null) = PickerSortViewModel(
        pickerSortArgs = PickerSortNavKey(entityTypeSchema = schema, sort = sort)
    )

    private fun applied(
        viewModel: PickerSortViewModel
    ): Pair<FiberyEntityTypeSchema, FiberyEntitySortData>? {
        var result: Pair<FiberyEntityTypeSchema, FiberyEntitySortData>? = null
        viewModel.applySort { type, sort -> result = type to sort }
        return result
    }
}
