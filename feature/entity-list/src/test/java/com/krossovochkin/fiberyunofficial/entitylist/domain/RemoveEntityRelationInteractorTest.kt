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
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RemoveEntityRelationInteractorTest {

    private val parentEntityData = ParentEntityData(
        fieldSchema = fieldSchema("App/Tasks", "App/Task", relationId = "tasks", isCollection = true),
        parentEntity = entityData(typeSchema("App/Parent"), id = "parent-id")
    )
    private val child = entityData(typeSchema("App/Task"), id = "task-id")

    private val api = FakeFiberyServiceApi()
    private val repository = FakeFiberyApiRepository()
    private val interactor = RemoveEntityRelationInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = repository
    )

    @Test
    fun `removes entity from the collection and notifies about parent update`() = runTest {
        interactor.execute(parentEntityData, child)

        val expectedCommand = FiberyCommandBody(
            command = "fibery.entity/remove-collection-items",
            args = FiberyCommandArgsDto(
                type = "App/Parent",
                field = "App/Tasks",
                items = listOf(mapOf("fibery/id" to "task-id")),
                entity = mapOf("fibery/id" to "parent-id")
            )
        )
        assertThat(api.commandRequests).isEqualTo(listOf(listOf(expectedCommand)))
        assertThat(repository.updatedEntityIds).containsExactly("parent-id")
    }

    @Test
    fun `fails without notification if the server rejects the change`() = runTest {
        api.isCommandSuccess = false

        val result = runCatching { interactor.execute(parentEntityData, child) }

        assertThat(result.exceptionOrNull()).isInstanceOf(RuntimeException::class.java)
        assertThat(repository.updatedEntityIds).isEmpty()
    }
}
