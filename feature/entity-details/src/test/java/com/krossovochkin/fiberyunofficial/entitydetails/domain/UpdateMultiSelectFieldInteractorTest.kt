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

private const val ADD = "fibery.entity/add-collection-items"
private const val REMOVE = "fibery.entity/remove-collection-items"

class UpdateMultiSelectFieldInteractorTest {

    private val parent = entityData(typeSchema("App/Parent"), id = "parent-id")
    private val field = fieldSchema("App/Tags", "App/Tag", relationId = "tags", isCollection = true)
    private val parentEntityData = ParentEntityData(field, parent)
    private val first = FieldData.EnumItemData(id = "first-id", title = "First")
    private val second = FieldData.EnumItemData(id = "second-id", title = "Second")

    private val api = FakeFiberyServiceApi()
    private val repository = FakeFiberyApiRepository()
    private val interactor = UpdateMultiSelectFieldInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = repository
    )

    @Test
    fun `adds and removes options in one request`() = runTest {
        interactor.execute(parentEntityData, addedItems = listOf(first), removedItems = listOf(second))

        assertThat(api.commandRequests).isEqualTo(
            listOf(listOf(command(ADD, "first-id"), command(REMOVE, "second-id")))
        )
        assertThat(repository.updatedEntityIds).containsExactly("parent-id")
    }

    @Test
    fun `only adds options if nothing is removed`() = runTest {
        interactor.execute(parentEntityData, addedItems = listOf(first), removedItems = emptyList())

        assertThat(api.commandRequests).isEqualTo(listOf(listOf(command(ADD, "first-id"))))
    }

    @Test
    fun `only removes options if nothing is added`() = runTest {
        interactor.execute(parentEntityData, addedItems = emptyList(), removedItems = listOf(second))

        assertThat(api.commandRequests).isEqualTo(listOf(listOf(command(REMOVE, "second-id"))))
    }

    @Test
    fun `does nothing if selection is unchanged`() = runTest {
        interactor.execute(parentEntityData, addedItems = emptyList(), removedItems = emptyList())

        assertThat(api.commandRequests).isEmpty()
        assertThat(repository.updatedEntityIds).isEmpty()
    }

    @Test
    fun `fails without notification if the server rejects the update`() = runTest {
        api.isCommandSuccess = false

        val result = runCatching {
            interactor.execute(parentEntityData, addedItems = listOf(first), removedItems = emptyList())
        }

        assertThat(result.exceptionOrNull()).isInstanceOf(RuntimeException::class.java)
        assertThat(repository.updatedEntityIds).isEmpty()
    }

    private fun command(name: String, itemId: String): FiberyCommandBody {
        return FiberyCommandBody(
            command = name,
            args = FiberyCommandArgsDto(
                type = "App/Parent",
                field = "App/Tags",
                items = listOf(mapOf("fibery/id" to itemId)),
                entity = mapOf("fibery/id" to "parent-id")
            )
        )
    }
}
