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

package com.krossovochkin.fiberyunofficial.pickerfilter.domain

import androidx.annotation.StringRes
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyFieldSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.pickerfilter.R

enum class FilterMergeType(
    @StringRes
    val displayNameResId: Int,
    val value: FiberyEntityFilterData.MergeType,
) {
    ALL(R.string.picker_filter_all, FiberyEntityFilterData.MergeType.ALL),
    ANY(R.string.picker_filter_any, FiberyEntityFilterData.MergeType.ANY)

    ;

    companion object {
        fun fromMergeType(mergeType: FiberyEntityFilterData.MergeType): FilterMergeType {
            return when (mergeType) {
                FiberyEntityFilterData.MergeType.ALL -> ALL
                FiberyEntityFilterData.MergeType.ANY -> ANY
            }
        }
    }
}

enum class FilterKind {
    SINGLE_SELECT,
    MULTI_SELECT,
    TEXT,
    NUMBER,
    DATE,
    CHECKBOX
}

enum class FilterCondition(
    @StringRes
    val displayStringResId: Int,
    val value: FiberyEntityFilterData.Item.Condition
) {
    EQUALS(R.string.picker_filter_equals, FiberyEntityFilterData.Item.Condition.EQUALS),
    NOT_EQUALS(R.string.picker_filter_not_equals, FiberyEntityFilterData.Item.Condition.NOT_EQUALS),
    LESS(R.string.picker_filter_less, FiberyEntityFilterData.Item.Condition.LESS),
    LESS_OR_EQUALS(
        R.string.picker_filter_less_or_equals,
        FiberyEntityFilterData.Item.Condition.LESS_OR_EQUALS
    ),
    GREATER(R.string.picker_filter_greater, FiberyEntityFilterData.Item.Condition.GREATER),
    GREATER_OR_EQUALS(
        R.string.picker_filter_greater_or_equals,
        FiberyEntityFilterData.Item.Condition.GREATER_OR_EQUALS
    ),
    CONTAINS(R.string.picker_filter_contains, FiberyEntityFilterData.Item.Condition.CONTAINS),
    NOT_CONTAINS(
        R.string.picker_filter_not_contains,
        FiberyEntityFilterData.Item.Condition.NOT_CONTAINS
    ),
    EQUALS_IGNORING_CASE(
        R.string.picker_filter_equals,
        FiberyEntityFilterData.Item.Condition.EQUALS_IGNORING_CASE
    ),
    NOT_EQUALS_IGNORING_CASE(
        R.string.picker_filter_not_equals,
        FiberyEntityFilterData.Item.Condition.NOT_EQUALS_IGNORING_CASE
    ),
    STARTS_WITH(
        R.string.picker_filter_starts_with,
        FiberyEntityFilterData.Item.Condition.STARTS_WITH
    ),
    ENDS_WITH(R.string.picker_filter_ends_with, FiberyEntityFilterData.Item.Condition.ENDS_WITH),
    IN(R.string.picker_filter_in, FiberyEntityFilterData.Item.Condition.IN),
    NOT_IN(R.string.picker_filter_not_in, FiberyEntityFilterData.Item.Condition.NOT_IN),
    IS_EMPTY(R.string.picker_filter_is_empty, FiberyEntityFilterData.Item.Condition.IS_EMPTY),
    IS_NOT_EMPTY(
        R.string.picker_filter_is_not_empty,
        FiberyEntityFilterData.Item.Condition.IS_NOT_EMPTY
    ),

    // Checkbox only: both map to `= <bool>`, the boolean is carried by the item's param.
    CHECKED(R.string.picker_filter_checked, FiberyEntityFilterData.Item.Condition.EQUALS),
    UNCHECKED(R.string.picker_filter_unchecked, FiberyEntityFilterData.Item.Condition.EQUALS)

    ;

    /** Whether the condition takes several selected values. */
    val isMultiValue: Boolean
        get() = this == IN || this == NOT_IN

    /** Whether the condition needs no user-entered value. */
    val isValueless: Boolean
        get() = this == IS_EMPTY || this == IS_NOT_EMPTY || this == CHECKED || this == UNCHECKED

    companion object {
        /** First match wins, so [EQUALS] is returned for the equals condition (not [CHECKED]). */
        fun fromCondition(condition: FiberyEntityFilterData.Item.Condition): FilterCondition {
            return entries.first { it.value == condition }
        }

        fun forKind(kind: FilterKind): List<FilterCondition> {
            return when (kind) {
                FilterKind.SINGLE_SELECT -> listOf(EQUALS, NOT_EQUALS, IN, NOT_IN)
                FilterKind.MULTI_SELECT -> listOf(IN, NOT_IN)
                FilterKind.TEXT -> listOf(
                    CONTAINS,
                    NOT_CONTAINS,
                    EQUALS_IGNORING_CASE,
                    NOT_EQUALS_IGNORING_CASE,
                    STARTS_WITH,
                    ENDS_WITH,
                    IS_EMPTY,
                    IS_NOT_EMPTY
                )
                FilterKind.NUMBER, FilterKind.DATE -> listOf(
                    EQUALS,
                    NOT_EQUALS,
                    LESS,
                    LESS_OR_EQUALS,
                    GREATER,
                    GREATER_OR_EQUALS,
                    IS_EMPTY,
                    IS_NOT_EMPTY
                )
                FilterKind.CHECKBOX -> listOf(CHECKED, UNCHECKED)
            }
        }
    }
}

interface FilterItemData

object EmptyFilterItemData : FilterItemData

data class SingleSelectFilterItemData(
    val field: FiberyFieldSchema,
    val condition: FilterCondition?,
    val items: List<FieldData.EnumItemData>,
    val selectedItem: FieldData.EnumItemData?,
    /** Selection for multi-value conditions ([FilterCondition.isMultiValue]). */
    val selectedItems: List<FieldData.EnumItemData> = emptyList(),
    /** [FilterKind.SINGLE_SELECT] or [FilterKind.MULTI_SELECT] (collection field). */
    val kind: FilterKind = FilterKind.SINGLE_SELECT
) : FilterItemData {

    /** Whether the row has the value its condition requires. */
    val hasValue: Boolean
        get() = if (condition?.isMultiValue == true) selectedItems.isNotEmpty() else selectedItem != null
}

/** Text, number, date and checkbox rows; [text] is the raw user input. */
data class ValueFilterItemData(
    val field: FiberyFieldSchema,
    val kind: FilterKind,
    val condition: FilterCondition?,
    val text: String = ""
) : FilterItemData
