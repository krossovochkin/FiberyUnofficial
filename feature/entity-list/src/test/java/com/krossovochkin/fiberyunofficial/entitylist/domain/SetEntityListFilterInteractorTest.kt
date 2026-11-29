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

import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.entitylist.data.EntityListFiltersSortStorage
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class SetEntityListFilterInteractorTest {

    private val storage: EntityListFiltersSortStorage = mock()
    private val interactor = SetEntityListFilterInteractor(entityListFiltersSortStorage = storage)

    @Test
    fun `stores filter for the entity type`() {
        val filter = FiberyEntityFilterData(
            mergeType = FiberyEntityFilterData.MergeType.ANY,
            items = emptyList()
        )

        interactor.execute(typeSchema("App/Task"), filter)

        verify(storage).setFilter("App/Task", filter)
    }
}
