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
package com.krossovochkin.fiberyunofficial.entitypicker.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetEntityListInteractorTest {

    private val userType = typeSchema(
        name = "App/User",
        fields = listOf(fieldSchema("App/Name", "fibery/text", isUiTitle = true))
    )
    private val parentEntityData = ParentEntityData(
        fieldSchema = fieldSchema("App/Owner", "App/User", relationId = "owner"),
        parentEntity = entityData(typeSchema("App/Parent"))
    )
    private val userValues = mapOf(
        "App/Name" to "Alice",
        "fibery/id" to "user-id",
        "fibery/public-id" to "7"
    )

    private val api = FakeFiberyServiceApi()
    private val interactor = GetEntityListInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = FakeFiberyApiRepository(typeSchemas = listOf(userType))
    )

    @Test
    fun `searches a page of entities of the field type by title`() = runTest {
        search("Ali")

        val expectedRequest = FiberyCommandBody(
            command = "fibery.entity/query",
            args = FiberyCommandArgsDto(
                query = FiberyCommandArgsQueryDto(
                    from = "App/User",
                    select = listOf("App/Name", "fibery/id", "fibery/public-id"),
                    where = listOf("q/contains", listOf("App/Name"), "\$where1"),
                    offset = 20,
                    limit = 10
                ),
                params = mapOf("\$where1" to "Ali")
            )
        )
        assertThat(api.entityRequests).isEqualTo(listOf(listOf(expectedRequest)))
    }

    @Test
    fun `returns found entities`() = runTest {
        api.entities = listOf(userValues)

        assertThat(search("Ali")).containsExactly(
            entityData(userType, id = "user-id", publicId = "7", title = "Alice")
        )
    }

    @Test
    fun `fails if title of an entity is missing`() = runTest {
        api.entities = listOf(userValues - "App/Name")

        val result = runCatching { search("Ali") }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    private suspend fun search(query: String) = interactor.execute(
        parentEntityData = parentEntityData,
        offset = 20,
        pageSize = 10,
        searchQuery = query
    )
}
