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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyunofficial.api.FiberyApiConstants
import com.krossovochkin.fiberyunofficial.api.FiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.ignoreUnauthorized
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyFieldSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.navigation.PickerFilterNavKey
import com.krossovochkin.fiberyunofficial.pickerfilter.R
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.EmptyFilterItemData
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterCondition
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterItemData
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterKind
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterMergeType
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.SingleSelectFilterItemData
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.ValueFilterItemData
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = PickerFilterViewModel.Factory::class)
class PickerFilterViewModel @AssistedInject constructor(
    private val fiberyApiRepository: FiberyApiRepository,
    @Assisted private val pickerFilterArgs: PickerFilterNavKey,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PickerFilterUiState())
    val uiState: StateFlow<PickerFilterUiState> = _uiState.asStateFlow()

    private data class RowEntry(
        val id: Long,
        var data: FilterItemData,
    )

    private val rows: MutableList<RowEntry> = mutableListOf()
    private var nextId: Long = 0L

    private var mergeType: FilterMergeType = FilterMergeType.ALL

    private var supportedFields = listOf<FiberyFieldSchema>()
    private val fieldKinds = mutableMapOf<String, FilterKind>()

    val toolbarViewState: ToolbarViewState
        get() = ToolbarViewState(
            title = NativeText.Resource(R.string.picker_filter_toolbar_title),
            bgColor = NativeColor.Hex(pickerFilterArgs.entityTypeSchema.meta.uiColorHex),
            hasBackButton = true
        )

    init {
        viewModelScope.launch {
            ignoreUnauthorized {
                supportedFields = pickerFilterArgs.entityTypeSchema.fields
                    .filter { field ->
                        val kind = resolveKind(field)
                        if (kind != null) {
                            fieldKinds[field.name] = kind
                        }
                        kind != null
                    }

                pickerFilterArgs.filter?.let { filter ->
                    mergeType = FilterMergeType.fromMergeType(filter.mergeType)
                    rows.clear()
                    rows.addAll(
                        filter.items.map { item ->
                            RowEntry(id = nextId++, data = item.toRowData())
                        }
                    )
                }

                if (rows.isEmpty()) {
                    rows.add(RowEntry(id = nextId++, data = EmptyFilterItemData))
                }

                refresh()
            }
        }
    }

    fun onMergeTypeSelected(type: FilterMergeType) {
        if (mergeType == type) return
        mergeType = type
        refresh()
    }

    fun onFieldSelected(position: Int, field: FiberyFieldSchema?) {
        if (position !in rows.indices) return
        if (field == null) {
            rows.removeAt(position)
            if (rows.isEmpty()) {
                rows.add(RowEntry(id = nextId++, data = EmptyFilterItemData))
            }
            refresh()
            return
        }

        val kind = fieldKinds[field.name] ?: return
        if (kind != FilterKind.SINGLE_SELECT) {
            val entry = rows.getOrNull(position) ?: return
            entry.data = ValueFilterItemData(field = field, kind = kind, condition = null)
            refresh()
            return
        }

        viewModelScope.launch {
            ignoreUnauthorized {
                val values = fiberyApiRepository.getEnumValues(field.type)
                val entry = rows.getOrNull(position) ?: return@launch
                entry.data = SingleSelectFilterItemData(
                    field = field,
                    condition = null,
                    items = values,
                    selectedItem = null
                )
                refresh()
            }
        }
    }

    fun onConditionSelected(position: Int, condition: FilterCondition?) {
        val entry = rows.getOrNull(position) ?: return
        when (val item = entry.data) {
            is SingleSelectFilterItemData -> entry.data = item.copy(condition = condition)
            is ValueFilterItemData -> entry.data = item.copy(condition = condition)
            else -> return
        }
        refresh()
    }

    fun onTextChanged(position: Int, text: String) {
        val entry = rows.getOrNull(position) ?: return
        val item = entry.data as? ValueFilterItemData ?: return
        entry.data = item.copy(text = text)
        refresh()
    }

    fun onSingleSelectValueSelected(position: Int, value: FieldData.EnumItemData?) {
        val entry = rows.getOrNull(position) ?: return
        val item = entry.data as? SingleSelectFilterItemData ?: return
        entry.data = item.copy(selectedItem = value)
        refresh()
    }

    fun onDeleteClicked(position: Int) {
        if (position !in rows.indices) return
        rows.removeAt(position)
        if (rows.isEmpty()) {
            rows.add(RowEntry(id = nextId++, data = EmptyFilterItemData))
        }
        refresh()
    }

    fun onAddFilterClicked() {
        if (rows.any { it.data === EmptyFilterItemData }) return
        rows.add(RowEntry(id = nextId++, data = EmptyFilterItemData))
        refresh()
    }

    fun applyFilter(onFilterApply: (FiberyEntityTypeSchema, FiberyEntityFilterData) -> Unit) {
        if (!_uiState.value.isApplyEnabled) return
        val filter = FiberyEntityFilterData(
            mergeType = mergeType.value,
            items = rows.mapNotNull { entry ->
                when (val item = entry.data) {
                    is SingleSelectFilterItemData -> {
                        val condition = item.condition?.value ?: return@mapNotNull null
                        val param = item.selectedItem ?: return@mapNotNull null
                        FiberyEntityFilterData.Item.SingleSelectItem(
                            field = item.field,
                            condition = condition,
                            param = param
                        )
                    }
                    is ValueFilterItemData -> item.toDomainItem()
                    else -> null
                }
            }
        )
        onFilterApply(pickerFilterArgs.entityTypeSchema, filter)
    }

    private fun refresh() {
        var order = 0
        val uiRows = rows.map { entry ->
            when (val data = entry.data) {
                is SingleSelectFilterItemData -> {
                    order++
                    SingleSelectFilterItem(
                        key = entry.id,
                        order = order,
                        fields = supportedFields,
                        field = data.field,
                        conditions = FilterCondition.forKind(FilterKind.SINGLE_SELECT),
                        condition = data.condition,
                        values = data.items,
                        selectedValue = data.selectedItem,
                        showConditionError = data.condition == null,
                        showValueError = data.condition != null && data.selectedItem == null,
                    )
                }
                is ValueFilterItemData -> {
                    order++
                    ValueFilterItem(
                        key = entry.id,
                        order = order,
                        fields = supportedFields,
                        field = data.field,
                        kind = data.kind,
                        conditions = FilterCondition.forKind(data.kind),
                        condition = data.condition,
                        text = data.text,
                        showConditionError = data.condition == null,
                        textError = data.textError(),
                    )
                }
                else -> {
                    EmptyFilterItem(
                        key = entry.id,
                        fields = supportedFields
                    )
                }
            }
        }

        val selectedRows = uiRows.filterIsInstance<SingleSelectFilterItem>()
        val valueRows = uiRows.filterIsInstance<ValueFilterItem>()
        val validCount = selectedRows.count { it.condition != null && it.selectedValue != null } +
            valueRows.count { it.isComplete() }
        // Untouched empty slots are just the add affordance and never block;
        // only half-filled rows (missing condition or value) do.
        val hasIncomplete = selectedRows.any { it.condition == null || it.selectedValue == null } ||
            valueRows.any { !it.isComplete() }

        _uiState.value = PickerFilterUiState(
            mergeType = mergeType,
            rows = listOf(FilterMergeTypeItem(mergeType)) + uiRows + AddFilterItem,
            validFilterCount = validCount,
            hasIncompleteRows = hasIncomplete,
            isApplyEnabled = !hasIncomplete,
        )
    }

    private suspend fun resolveKind(field: FiberyFieldSchema): FilterKind? {
        if (field.meta.isCollection) return null
        return when (field.type) {
            FiberyApiConstants.FieldType.TEXT.value,
            FiberyApiConstants.FieldType.URL.value,
            FiberyApiConstants.FieldType.EMAIL.value -> FilterKind.TEXT

            FiberyApiConstants.FieldType.NUMBER_INT.value,
            FiberyApiConstants.FieldType.NUMBER_DECIMAL.value -> FilterKind.NUMBER

            FiberyApiConstants.FieldType.DATE.value,
            FiberyApiConstants.FieldType.DATE_TIME.value -> FilterKind.DATE

            FiberyApiConstants.FieldType.CHECKBOX.value -> FilterKind.CHECKBOX

            else -> if (fiberyApiRepository.getTypeSchema(field.type).meta.isEnum) {
                FilterKind.SINGLE_SELECT
            } else {
                null
            }
        }
    }

    private suspend fun FiberyEntityFilterData.Item.toRowData(): FilterItemData {
        return when (this) {
            is FiberyEntityFilterData.Item.SingleSelectItem -> SingleSelectFilterItemData(
                field = field,
                condition = FilterCondition.fromCondition(condition),
                items = fiberyApiRepository.getEnumValues(field.type),
                selectedItem = param
            )
            is FiberyEntityFilterData.Item.TextItem ->
                ValueFilterItemData(
                    field,
                    FilterKind.TEXT,
                    FilterCondition.fromCondition(condition),
                    param.orEmpty()
                )
            is FiberyEntityFilterData.Item.NumberItem ->
                ValueFilterItemData(
                    field,
                    FilterKind.NUMBER,
                    FilterCondition.fromCondition(condition),
                    param.orEmpty()
                )
            is FiberyEntityFilterData.Item.DateItem ->
                ValueFilterItemData(
                    field,
                    FilterKind.DATE,
                    FilterCondition.fromCondition(condition),
                    param.orEmpty()
                )
            is FiberyEntityFilterData.Item.CheckboxItem ->
                ValueFilterItemData(
                    field,
                    FilterKind.CHECKBOX,
                    if (param) FilterCondition.CHECKED else FilterCondition.UNCHECKED
                )
        }
    }

    private fun ValueFilterItemData.toDomainItem(): FiberyEntityFilterData.Item? {
        val condition = condition ?: return null
        if (textError() != null) return null
        val value = if (condition.isValueless) null else text.trim()
        return when (kind) {
            FilterKind.TEXT ->
                FiberyEntityFilterData.Item.TextItem(field, condition.value, value)
            FilterKind.NUMBER ->
                FiberyEntityFilterData.Item.NumberItem(field, condition.value, value)
            FilterKind.DATE ->
                FiberyEntityFilterData.Item.DateItem(field, condition.value, value)
            FilterKind.CHECKBOX ->
                FiberyEntityFilterData.Item.CheckboxItem(field, condition == FilterCondition.CHECKED)
            FilterKind.SINGLE_SELECT -> null
        }
    }

    /** Null when no input is needed or the input is acceptable (or no condition is chosen yet). */
    private fun ValueFilterItemData.textError(): ValueError? {
        val condition = condition ?: return null
        if (condition.isValueless) return null
        val value = text.trim()
        return when {
            value.isEmpty() -> ValueError.REQUIRED
            kind == FilterKind.NUMBER && value.toBigDecimalOrNull() == null ->
                ValueError.INVALID_NUMBER
            kind == FilterKind.DATE && !value.isValidDate() -> ValueError.INVALID_DATE
            else -> null
        }
    }

    private fun String.isValidDate(): Boolean {
        val match = DATE_REGEX.matchEntire(this) ?: return false
        val year = match.groupValues[1].toInt()
        val month = match.groupValues[2].toInt()
        val day = match.groupValues[3].toInt()
        if (month !in 1..MONTHS) return false
        val isLeap = year % LEAP_YEAR_STEP == 0 &&
            (year % CENTURY != 0 || year % LEAP_CENTURY == 0)
        val daysInMonth = when (month) {
            2 -> if (isLeap) FEBRUARY_LEAP_DAYS else FEBRUARY_DAYS
            4, 6, 9, 11 -> SHORT_MONTH_DAYS
            else -> LONG_MONTH_DAYS
        }
        return day in 1..daysInMonth
    }

    private fun ValueFilterItem.isComplete(): Boolean {
        return condition != null && textError == null
    }

    @AssistedFactory
    interface Factory {
        fun create(
            args: PickerFilterNavKey,
        ): PickerFilterViewModel
    }
}

private val DATE_REGEX = Regex("""(\d{4})-(\d{2})-(\d{2})""")
private const val MONTHS = 12
private const val LEAP_YEAR_STEP = 4
private const val CENTURY = 100
private const val LEAP_CENTURY = 400
private const val FEBRUARY_DAYS = 28
private const val FEBRUARY_LEAP_DAYS = 29
private const val SHORT_MONTH_DAYS = 30
private const val LONG_MONTH_DAYS = 31
