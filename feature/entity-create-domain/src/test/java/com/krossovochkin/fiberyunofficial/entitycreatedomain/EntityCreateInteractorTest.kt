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
package com.krossovochkin.fiberyunofficial.entitycreatedomain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import kotlinx.coroutines.test.runTest
import org.junit.Test

class EntityCreateInteractorTest {

    private val entityType = typeSchema(
        name = "App/Task",
        fields = listOf(fieldSchema("App/Name", "fibery/text", isUiTitle = true))
    )

    private val api = FakeFiberyServiceApi()
    private val repository = FakeFiberyApiRepository()
    private val interactor = EntityCreateInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = repository
    )

    @Test
    fun `creates entity with generated id`() = runTest {
        val entity = interactor.execute(entityType, "New task")

        val expectedCommand = FiberyCommandBody(
            command = "fibery.entity/create",
            args = FiberyCommandArgsDto(
                type = "App/Task",
                entity = mapOf("App/Name" to "New task", "fibery/id" to entity.id)
            )
        )
        assertThat(api.commandRequests).isEqualTo(listOf(listOf(expectedCommand)))
        assertThat(entity).isEqualTo(
            FiberyEntityData(id = entity.id, publicId = "", title = "New task", schema = entityType)
        )
        assertThat(repository.updatedEntityIds).containsExactly(entity.id)
    }

    @Test
    fun `generates new id for every entity`() = runTest {
        val first = interactor.execute(entityType, "First")
        val second = interactor.execute(entityType, "Second")

        assertThat(first.id).isNotEqualTo(second.id)
    }

    @Test
    fun `does not create entity without name`() = runTest {
        val result = runCatching { interactor.execute(entityType, "") }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
        assertThat(api.commandRequests).isEmpty()
    }

    @Test
    fun `does not create entity of type without title field`() = runTest {
        val result = runCatching { interactor.execute(typeSchema("App/Task"), "New task") }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
        assertThat(api.commandRequests).isEmpty()
    }

    @Test
    fun `fails without notification if the server rejects the creation`() = runTest {
        api.isCommandSuccess = false

        val result = runCatching { interactor.execute(entityType, "New task") }

        assertThat(result.exceptionOrNull()).isInstanceOf(RuntimeException::class.java)
        assertThat(repository.updatedEntityIds).isEmpty()
    }
}
