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
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DeleteEntityInteractorTest {

    private val entity = entityData(typeSchema("App/Task"), id = "task-id")

    private val api = FakeFiberyServiceApi()
    private val repository = FakeFiberyApiRepository()
    private val interactor = DeleteEntityInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = repository
    )

    @Test
    fun `deletes entity and notifies about the update`() = runTest {
        interactor.execute(entity)

        val expectedCommand = FiberyCommandBody(
            command = "fibery.entity/delete",
            args = FiberyCommandArgsDto(
                type = "App/Task",
                entity = mapOf("fibery/id" to "task-id")
            )
        )
        assertThat(api.commandRequests).isEqualTo(listOf(listOf(expectedCommand)))
        assertThat(repository.updatedEntityIds).containsExactly("task-id")
    }

    @Test
    fun `fails without notification if the server rejects the deletion`() = runTest {
        api.isCommandSuccess = false

        val result = runCatching { interactor.execute(entity) }

        assertThat(result.exceptionOrNull()).isInstanceOf(RuntimeException::class.java)
        assertThat(repository.updatedEntityIds).isEmpty()
    }
}
