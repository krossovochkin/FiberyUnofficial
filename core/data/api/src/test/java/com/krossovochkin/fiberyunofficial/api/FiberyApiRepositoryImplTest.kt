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
package com.krossovochkin.fiberyunofficial.api

import android.content.Context
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.api.mapper.FiberyEntityTypeMapper
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.serialization.KotlinxSerializer
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

private const val MINUTE = 60 * 1000L
private const val HOUR = 60 * MINUTE

class FiberyApiRepositoryImplTest {

    @get:Rule
    val cacheDir = TemporaryFolder()

    private val api = FakeSchemaServiceApi()
    private var now = 0L

    @Test
    fun `loads type schemas from the server`() = runTest {
        api.typeNames = listOf("App/Task", "App/Bug")

        val names = repository().getTypeSchemas().map { it.name }

        assertThat(names).containsExactly("App/Task", "App/Bug").inOrder()
        assertThat(api.schemaRequests)
            .containsExactly(listOf(FiberyCommandBody(command = "fibery.schema/query")))
    }

    @Test
    fun `keeps type schemas in memory`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()

        val first = repository.getTypeSchemas()
        val second = repository.getTypeSchemas()

        assertThat(second).isEqualTo(first)
        assertThat(api.schemaRequests.size).isEqualTo(1)
    }

    @Test
    fun `reloads saved type schemas on a cold start`() = runTest {
        api.typeNames = listOf("App/Task")
        repository().getTypeSchemas()
        api.typeNames = listOf("App/Task", "App/New")

        val names = repository().getTypeSchemas().map { it.name }

        assertThat(names).containsExactly("App/Task", "App/New").inOrder()
        assertThat(api.schemaRequests.size).isEqualTo(2)
    }

    @Test
    fun `uses saved type schemas if the server fails on a cold start`() = runTest {
        api.typeNames = listOf("App/Task")
        val saved = repository().getTypeSchemas()
        api.schemaError = IOException()

        val restored = repository().getTypeSchemas()

        assertThat(restored).isEqualTo(saved)
    }

    @Test
    fun `fails if the server fails and nothing is saved`() = runTest {
        api.schemaError = IOException()

        val result = runCatching { repository().getTypeSchemas() }

        assertThat(result.exceptionOrNull() is IOException).isTrue()
    }

    @Test
    fun `requests type schemas again after a failure with nothing saved`() = runTest {
        val repository = repository()
        api.schemaError = IOException()
        runCatching { repository.getTypeSchemas() }
        api.schemaError = null
        api.typeNames = listOf("App/Task")

        val names = repository.getTypeSchemas().map { it.name }

        assertThat(names).containsExactly("App/Task")
    }

    @Test
    fun `keeps type schemas until they expire`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchemas()
        api.typeNames = listOf("App/New")
        now += HOUR - 1

        val names = repository.getTypeSchemas().map { it.name }

        assertThat(names).containsExactly("App/Task")
        assertThat(api.schemaRequests.size).isEqualTo(1)
    }

    @Test
    fun `reloads expired type schemas`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchemas()
        api.typeNames = listOf("App/New")
        now += HOUR

        val names = repository.getTypeSchemas().map { it.name }

        assertThat(names).containsExactly("App/New")
        assertThat(api.schemaRequests.size).isEqualTo(2)
    }

    @Test
    fun `reloads expired type schemas if a single type is requested`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchema("App/Task")
        now += HOUR

        repository.getTypeSchema("App/Task")

        assertThat(api.schemaRequests.size).isEqualTo(2)
    }

    @Test
    fun `retries a failed reload only after a delay`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchemas()
        api.typeNames = listOf("App/New")
        api.schemaError = IOException()
        now += HOUR

        val afterFailure = repository.getTypeSchemas().map { it.name }
        api.schemaError = null
        now += MINUTE - 1
        val beforeRetry = repository.getTypeSchemas().map { it.name }
        now += 1
        val afterRetry = repository.getTypeSchemas().map { it.name }

        assertThat(afterFailure).containsExactly("App/Task")
        assertThat(beforeRetry).containsExactly("App/Task")
        assertThat(afterRetry).containsExactly("App/New")
        assertThat(api.schemaRequests.size).isEqualTo(3)
    }

    @Test
    fun `does not replace a cancellation with saved type schemas`() = runTest {
        api.typeNames = listOf("App/Task")
        repository().getTypeSchemas()
        api.schemaError = CancellationException()

        val result = runCatching { repository().getTypeSchemas() }

        assertThat(result.exceptionOrNull() is CancellationException).isTrue()
    }

    @Test
    fun `loads type schemas once for simultaneous requests`() = runTest {
        api.typeNames = listOf("App/Task")
        val gate = CompletableDeferred<Unit>()
        api.schemaGate = gate
        val repository = repository()
        val first = async(start = CoroutineStart.UNDISPATCHED) { repository.getTypeSchemas() }
        val second = async(start = CoroutineStart.UNDISPATCHED) { repository.getTypeSchemas() }

        gate.complete(Unit)

        assertThat(second.await()).isEqualTo(first.await())
        assertThat(api.schemaRequests.size).isEqualTo(1)
    }

    @Test
    fun `loads type schemas from the server if the saved file is empty`() = runTest {
        cacheDir.newFile("type_schemas.json")
        api.typeNames = listOf("App/Task")

        val names = repository().getTypeSchemas().map { it.name }

        assertThat(names).containsExactly("App/Task")
        assertThat(api.schemaRequests.size).isEqualTo(1)
    }

    @Test
    fun `replaces an unreadable saved file with schemas from the server`() = runTest {
        cacheDir.newFile("type_schemas.json").writeText("not a schema")
        api.typeNames = listOf("App/Task")

        val names = repository().getTypeSchemas().map { it.name }

        assertThat(names).containsExactly("App/Task")
        api.schemaError = IOException()
        assertThat(repository().getTypeSchemas().map { it.name }).containsExactly("App/Task")
    }

    @Test
    fun `loads schemas if a single type is requested and nothing is saved`() = runTest {
        api.typeNames = listOf("App/Task")

        val type = repository().getTypeSchema("App/Task")

        assertThat(type.name).isEqualTo("App/Task")
        assertThat(api.schemaRequests.size).isEqualTo(1)
    }

    @Test
    fun `returns a loaded type schema without reloading`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchemas()

        val type = repository.getTypeSchema("App/Task")

        assertThat(type.name).isEqualTo("App/Task")
        assertThat(api.schemaRequests.size).isEqualTo(1)
    }

    @Test
    fun `reloads type schemas if a type is unknown`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchemas()
        api.typeNames = listOf("App/Task", "App/New")

        val type = repository.getTypeSchema("App/New")

        assertThat(type.name).isEqualTo("App/New")
        assertThat(api.schemaRequests.size).isEqualTo(2)
        api.schemaError = IOException()
        assertThat(repository().getTypeSchemas().map { it.name })
            .containsExactly("App/Task", "App/New")
    }

    @Test
    fun `keeps saved type schemas if reloading for an unknown type fails`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchemas()
        api.schemaError = IOException()

        val result = runCatching { repository.getTypeSchema("App/New") }

        assertThat(result.exceptionOrNull() is IOException).isTrue()
        assertThat(repository.getTypeSchema("App/Task").name).isEqualTo("App/Task")
        assertThat(repository().getTypeSchema("App/Task").name).isEqualTo("App/Task")
    }

    @Test
    fun `fails if a type is unknown to the server`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()

        val result = runCatching { repository.getTypeSchema("App/Missing") }

        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `loads options of a select type`() = runTest {
        api.entities = listOf(
            mapOf("fibery/id" to "open-id", "enum/name" to "Open"),
            mapOf("fibery/id" to "done-id", "enum/name" to "Done")
        )

        val values = repository().getEnumValues("App/State")

        assertThat(values).containsExactly(
            FieldData.EnumItemData(id = "open-id", title = "Open"),
            FieldData.EnumItemData(id = "done-id", title = "Done")
        ).inOrder()
        assertThat(api.entityRequests).containsExactly(listOf(enumRequest("App/State")))
    }

    @Test
    fun `keeps options of each select type in memory`() = runTest {
        val repository = repository()

        repository.getEnumValues("App/State")
        repository.getEnumValues("App/State")
        repository.getEnumValues("App/Priority")

        assertThat(api.entityRequests)
            .containsExactly(
                listOf(enumRequest("App/State")),
                listOf(enumRequest("App/Priority"))
            )
            .inOrder()
    }

    @Test
    fun `forgets saved and kept type schemas`() = runTest {
        api.typeNames = listOf("App/Task")
        val repository = repository()
        repository.getTypeSchemas()
        api.schemaError = IOException()

        repository.clearCache()

        assertThat(runCatching { repository.getTypeSchemas() }.isFailure).isTrue()
        assertThat(runCatching { repository().getTypeSchemas() }.isFailure).isTrue()
    }

    @Test
    fun `forgets options of select types`() = runTest {
        val repository = repository()
        repository.getEnumValues("App/State")

        repository.clearCache()
        repository.getEnumValues("App/State")

        assertThat(api.entityRequests.size).isEqualTo(2)
    }

    @Test
    fun `notifies about updated entity`() = runTest {
        val repository = repository()
        val update = async(start = CoroutineStart.UNDISPATCHED) { repository.entityUpdates.first() }

        repository.notifyEntityUpdated("entity-id")

        assertThat(update.await()).isEqualTo("entity-id")
    }

    private fun repository(): FiberyApiRepository {
        val context: Context = mock()
        whenever(context.cacheDir).thenReturn(cacheDir.root)
        return FiberyApiRepositoryImpl(
            context = context,
            serializer = KotlinxSerializer(),
            fiberyServiceApi = api,
            fiberyEntityTypeMapper = FiberyEntityTypeMapper(),
            elapsedRealtime = { now }
        )
    }

    private fun enumRequest(typeName: String) = FiberyCommandBody(
        command = "fibery.entity/query",
        args = FiberyCommandArgsDto(
            query = FiberyCommandArgsQueryDto(
                from = typeName,
                select = listOf("enum/name", "fibery/id"),
                limit = "q/no-limit"
            )
        )
    )
}
