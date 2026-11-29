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
package com.krossovochkin.fiberyunofficial.entitylist.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.entitylist.data.EntityListFiltersSortStorage
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class GetEntityListFilterInteractorTest {

    private val entityType = typeSchema("App/Task")

    private val storage: EntityListFiltersSortStorage = mock()
    private val interactor = GetEntityListFilterInteractor(entityListFiltersSortStorage = storage)

    @Test
    fun `returns stored filter of the entity type`() {
        val filter = FiberyEntityFilterData(
            mergeType = FiberyEntityFilterData.MergeType.ANY,
            items = listOf(
                FiberyEntityFilterData.Item.SingleSelectItem(
                    field = fieldSchema("App/State", "App/State"),
                    condition = FiberyEntityFilterData.Item.Condition.EQUALS,
                    param = FieldData.EnumItemData(id = "open-id", title = "Open")
                )
            )
        )
        whenever(storage.getFilter("App/Task")).thenReturn(filter)

        assertThat(interactor.execute(entityType)).isEqualTo(filter)
    }

    @Test
    fun `returns empty filter if nothing is stored`() {
        assertThat(interactor.execute(entityType)).isEqualTo(
            FiberyEntityFilterData(
                mergeType = FiberyEntityFilterData.MergeType.ALL,
                items = emptyList()
            )
        )
    }
}
