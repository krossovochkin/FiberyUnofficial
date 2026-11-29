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
package com.krossovochkin.filelist.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.FiberyFileData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetFileListInteractorTest {

    private val fileType = typeSchema("fibery/file")
    private val parentEntityData = ParentEntityData(
        fieldSchema = fieldSchema("Files/Files", "fibery/file", isCollection = true),
        parentEntity = entityData(typeSchema("App/Parent"), id = "parent-id")
    )

    private val api = FakeFiberyServiceApi()
    private val interactor = GetFileListInteractor(fiberyServiceApi = api)

    @Test
    fun `requests a page of files of the parent`() = runTest {
        api.entities = listOf(mapOf("Files/Files" to emptyList<Any>()))

        loadFiles()

        val expectedRequest = FiberyCommandBody(
            command = "fibery.entity/query",
            args = FiberyCommandArgsDto(
                query = FiberyCommandArgsQueryDto(
                    from = "App/Parent",
                    select = mapOf(
                        "Files/Files" to FiberyCommandArgsQueryDto(
                            from = "Files/Files",
                            select = listOf("fibery/name", "fibery/secret", "fibery/id"),
                            offset = 20,
                            limit = 10
                        )
                    ),
                    where = listOf("=", listOf("fibery/id"), "\$id"),
                    limit = 1
                ),
                params = mapOf("\$id" to "parent-id")
            )
        )
        assertThat(api.entityRequests).isEqualTo(listOf(listOf(expectedRequest)))
    }

    @Test
    fun `returns loaded files`() = runTest {
        api.entities = listOf(
            mapOf(
                "Files/Files" to listOf(
                    mapOf("fibery/name" to "a.txt", "fibery/secret" to "a-secret", "fibery/id" to "a-id"),
                    mapOf("fibery/name" to "b.txt", "fibery/secret" to "b-secret", "fibery/id" to "b-id")
                )
            )
        )

        assertThat(loadFiles()).containsExactly(
            FiberyFileData(id = "a-id", title = "a.txt", secret = "a-secret", schema = fileType),
            FiberyFileData(id = "b-id", title = "b.txt", secret = "b-secret", schema = fileType)
        ).inOrder()
    }

    @Test
    fun `fails if secret of a file is missing`() = runTest {
        api.entities = listOf(
            mapOf("Files/Files" to listOf(mapOf("fibery/name" to "a.txt", "fibery/id" to "a-id")))
        )

        val result = runCatching { loadFiles() }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    private suspend fun loadFiles() = interactor.execute(
        entityType = fileType,
        parentEntityData = parentEntityData,
        offset = 20,
        pageSize = 10
    )
}
