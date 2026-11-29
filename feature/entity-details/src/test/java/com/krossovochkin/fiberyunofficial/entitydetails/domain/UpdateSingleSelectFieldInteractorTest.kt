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
package com.krossovochkin.fiberyunofficial.entitydetails.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UpdateSingleSelectFieldInteractorTest {

    private val parent = entityData(typeSchema("App/Parent"), id = "parent-id")
    private val field = fieldSchema("App/State", "App/State", relationId = "state")
    private val parentEntityData = ParentEntityData(field, parent)
    private val option = FieldData.EnumItemData(id = "done-id", title = "Done")

    private val api = FakeFiberyServiceApi()
    private val repository = FakeFiberyApiRepository()
    private val interactor = UpdateSingleSelectFieldInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = repository
    )

    @Test
    fun `sets selected option and notifies about the update`() = runTest {
        interactor.execute(parentEntityData, option)

        val expectedCommand = FiberyCommandBody(
            command = "fibery.entity/update",
            args = FiberyCommandArgsDto(
                type = "App/Parent",
                entity = mapOf(
                    "fibery/id" to "parent-id",
                    "App/State" to mapOf("fibery/id" to "done-id")
                ),
                field = "App/State"
            )
        )
        assertThat(api.commandRequests).isEqualTo(listOf(listOf(expectedCommand)))
        assertThat(repository.updatedEntityIds).containsExactly("parent-id")
    }

    @Test
    fun `fails without notification if the server rejects the update`() = runTest {
        api.isCommandSuccess = false

        val result = runCatching { interactor.execute(parentEntityData, option) }

        assertThat(result.exceptionOrNull()).isInstanceOf(RuntimeException::class.java)
        assertThat(repository.updatedEntityIds).isEmpty()
    }
}
