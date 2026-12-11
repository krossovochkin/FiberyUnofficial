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

import com.krossovochkin.fiberyunofficial.domain.FiberyFieldSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterCondition
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterKind
import com.krossovochkin.fiberyunofficial.pickerfilter.domain.FilterMergeType
import com.krossovochkin.fiberyunofficial.ui.list.ListItem

object AddFilterItem : ListItem

data class FilterMergeTypeItem(
    val type: FilterMergeType
) : ListItem

data class EmptyFilterItem(
    val key: Long,
    val fields: List<FiberyFieldSchema>
) : ListItem

data class SingleSelectFilterItem(
    val key: Long,
    val order: Int,
    val fields: List<FiberyFieldSchema>,
    val field: FiberyFieldSchema,
    val conditions: List<FilterCondition>,
    val condition: FilterCondition?,
    val values: List<FieldData.EnumItemData>,
    val selectedValue: FieldData.EnumItemData?,
    val showConditionError: Boolean,
    val showValueError: Boolean,
    /** Selection used instead of [selectedValue] when [isMultiValue]. */
    val selectedValues: List<FieldData.EnumItemData> = emptyList(),
    val isMultiValue: Boolean = false,
) : ListItem

data class ValueFilterItem(
    val key: Long,
    val order: Int,
    val fields: List<FiberyFieldSchema>,
    val field: FiberyFieldSchema,
    val kind: FilterKind,
    val conditions: List<FilterCondition>,
    val condition: FilterCondition?,
    val text: String,
    val showConditionError: Boolean,
    /** Null when the input is fine or not needed, otherwise the reason it is rejected. */
    val textError: ValueError?,
) : ListItem

enum class ValueError {
    REQUIRED,
    INVALID_NUMBER,
    INVALID_DATE
}

data class PickerFilterUiState(
    val mergeType: FilterMergeType = FilterMergeType.ALL,
    val rows: List<ListItem> = emptyList(),
    val validFilterCount: Int = 0,
    val hasIncompleteRows: Boolean = false,
    val isApplyEnabled: Boolean = false,
)
