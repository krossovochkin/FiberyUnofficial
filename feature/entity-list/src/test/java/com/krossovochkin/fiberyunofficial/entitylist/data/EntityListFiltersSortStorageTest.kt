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
package com.krossovochkin.fiberyunofficial.entitylist.data

import android.content.Context
import android.content.SharedPreferences
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntitySortData
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.serialization.KotlinxSerializer
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class EntityListFiltersSortStorageTest {

    private val filterValues = mutableMapOf<String, String>()
    private val sortValues = mutableMapOf<String, String>()

    private val field = fieldSchema("App/State", "App/State", relationId = "state")
    private val filter = FiberyEntityFilterData(
        mergeType = FiberyEntityFilterData.MergeType.ANY,
        items = listOf(
            FiberyEntityFilterData.Item.SingleSelectItem(
                field = field,
                condition = FiberyEntityFilterData.Item.Condition.NOT_EQUALS,
                param = FieldData.EnumItemData(id = "open-id", title = "Open")
            )
        )
    )
    private val sort = FiberyEntitySortData(
        items = listOf(
            FiberyEntitySortData.Item(field, FiberyEntitySortData.Item.Condition.DESCENDING)
        )
    )

    @Test
    fun `has no filter and sort by default`() {
        val storage = storage()

        assertThat(storage.getFilter("App/Task")).isEqualTo(null)
        assertThat(storage.getSort("App/Task")).isEqualTo(null)
    }

    @Test
    fun `restores filter saved by a previous instance`() {
        storage().setFilter("App/Task", filter)

        assertThat(storage().getFilter("App/Task")).isEqualTo(filter)
    }

    @Test
    fun `restores every kind of filter item`() {
        val everyKind = FiberyEntityFilterData(
            mergeType = FiberyEntityFilterData.MergeType.ALL,
            items = listOf(
                FiberyEntityFilterData.Item.TextItem(
                    fieldSchema("App/Name", "fibery/text"),
                    FiberyEntityFilterData.Item.Condition.CONTAINS,
                    "rel"
                ),
                FiberyEntityFilterData.Item.NumberItem(
                    fieldSchema("App/Size", "fibery/decimal"),
                    FiberyEntityFilterData.Item.Condition.LESS_OR_EQUALS,
                    "2.5"
                ),
                FiberyEntityFilterData.Item.DateItem(
                    fieldSchema("App/Due", "fibery/date"),
                    FiberyEntityFilterData.Item.Condition.GREATER,
                    "2026-01-31"
                ),
                FiberyEntityFilterData.Item.TextItem(
                    fieldSchema("App/Note", "fibery/text"),
                    FiberyEntityFilterData.Item.Condition.IS_EMPTY
                ),
                FiberyEntityFilterData.Item.CheckboxItem(
                    fieldSchema("App/Done", "fibery/bool"),
                    true
                ),
                FiberyEntityFilterData.Item.MultiSelectItem(
                    fieldSchema("App/Tags", "App/Tag", isCollection = true),
                    FiberyEntityFilterData.Item.Condition.NOT_IN,
                    listOf(FieldData.EnumItemData(id = "1", title = "Red"))
                )
            )
        )

        storage().setFilter("App/Task", everyKind)

        assertThat(storage().getFilter("App/Task")).isEqualTo(everyKind)
    }

    @Test
    fun `restores sort saved by a previous instance`() {
        storage().setSort("App/Task", sort)

        assertThat(storage().getSort("App/Task")).isEqualTo(sort)
    }

    @Test
    fun `stores values per entity type`() {
        val storage = storage()

        storage.setFilter("App/Task", filter)
        storage.setSort("App/Task", sort)

        assertThat(storage.getFilter("App/Bug")).isEqualTo(null)
        assertThat(storage.getSort("App/Bug")).isEqualTo(null)
    }

    @Test
    fun `empty filter removes the saved one but keeps sort`() {
        val storage = storage()
        storage.setFilter("App/Task", filter)
        storage.setSort("App/Task", sort)

        storage.setFilter("App/Task", filter.copy(items = emptyList()))

        assertThat(storage.getFilter("App/Task")).isEqualTo(null)
        assertThat(storage.getSort("App/Task")).isEqualTo(sort)
        assertThat(filterValues.keys).isEmpty()
    }

    @Test
    fun `empty sort removes the saved one but keeps filter`() {
        val storage = storage()
        storage.setFilter("App/Task", filter)
        storage.setSort("App/Task", sort)

        storage.setSort("App/Task", FiberyEntitySortData(emptyList()))

        assertThat(storage.getSort("App/Task")).isEqualTo(null)
        assertThat(storage.getFilter("App/Task")).isEqualTo(filter)
        assertThat(sortValues.keys).isEmpty()
    }

    @Test
    fun `ignores unreadable saved values`() {
        filterValues["App/Task"] = "{"
        sortValues["App/Task"] = "{"
        val storage = storage()

        assertThat(storage.getFilter("App/Task")).isEqualTo(null)
        assertThat(storage.getSort("App/Task")).isEqualTo(null)
    }

    private fun storage(): EntityListFiltersSortStorage {
        val filterPreferences = preferences(filterValues)
        val sortPreferences = preferences(sortValues)
        val context: Context = mock()
        whenever(context.getSharedPreferences("ENTITY_LIST_FILTERS", Context.MODE_PRIVATE))
            .thenReturn(filterPreferences)
        whenever(context.getSharedPreferences("ENTITY_LIST_SORT", Context.MODE_PRIVATE))
            .thenReturn(sortPreferences)
        return EntityListFiltersSortStorage(context, KotlinxSerializer())
    }

    private fun preferences(values: MutableMap<String, String>): SharedPreferences {
        val editor: SharedPreferences.Editor = mock()
        whenever(editor.putString(any(), any())).thenAnswer {
            values[it.getArgument(0)] = it.getArgument(1)
            editor
        }
        whenever(editor.remove(any())).thenAnswer {
            values.remove(it.getArgument<String>(0))
            editor
        }
        val preferences: SharedPreferences = mock()
        whenever(preferences.edit()).thenReturn(editor)
        whenever(preferences.getString(any(), any())).thenAnswer {
            values[it.getArgument<String>(0)] ?: it.getArgument<String>(1)
        }
        return preferences
    }
}
