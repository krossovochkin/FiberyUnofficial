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
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntitySortData
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.entitylist.data.EntityListFiltersSortStorage
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.math.BigDecimal

class GetEntityListInteractorTest {

    private val nameField = fieldSchema("App/Name", "fibery/text", isUiTitle = true)
    private val stateField = fieldSchema("App/State", "App/State", relationId = "state")
    private val priorityField = fieldSchema("App/Priority", "App/Priority", relationId = "priority")
    private val taskType = typeSchema("App/Task", listOf(nameField, stateField, priorityField))
    private val tasksField = fieldSchema("App/Tasks", "App/Task", relationId = "tasks", isCollection = true)

    private val taskValues = mapOf(
        "App/Name" to "Task",
        "fibery/id" to "task-id",
        "fibery/public-id" to "5"
    )
    private val task = entityData(taskType, id = "task-id", publicId = "5", title = "Task")

    private val api = FakeFiberyServiceApi()
    private val storage: EntityListFiltersSortStorage = mock()
    private val interactor = GetEntityListInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = FakeFiberyApiRepository(typeSchemas = listOf(taskType)),
        entityListFiltersSortStorage = storage
    )

    @Test
    fun `requests a page of entities`() = runTest {
        loadRootList()

        assertThat(api.entityRequests).isEqualTo(listOf(listOf(rootRequest())))
    }

    @Test
    fun `returns loaded entities`() = runTest {
        api.entities = listOf(taskValues)

        assertThat(loadRootList()).containsExactly(task)
    }

    @Test
    fun `fails if title of an entity is missing`() = runTest {
        api.entities = listOf(taskValues - "App/Name")

        val result = runCatching { loadRootList() }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `applies stored sort`() = runTest {
        whenever(storage.getSort("App/Task")).thenReturn(
            FiberyEntitySortData(
                items = listOf(
                    FiberyEntitySortData.Item(stateField, FiberyEntitySortData.Item.Condition.ASCENDING),
                    FiberyEntitySortData.Item(nameField, FiberyEntitySortData.Item.Condition.DESCENDING)
                )
            )
        )

        loadRootList()

        val expectedOrder = listOf(
            listOf(listOf("App/State"), "q/asc"),
            listOf(listOf("App/Name"), "q/desc")
        )
        assertThat(api.entityRequests).isEqualTo(listOf(listOf(rootRequest(orderBy = expectedOrder))))
    }

    @Test
    fun `applies single stored filter`() = runTest {
        whenever(storage.getFilter("App/Task")).thenReturn(
            FiberyEntityFilterData(
                mergeType = FiberyEntityFilterData.MergeType.ALL,
                items = listOf(stateFilter())
            )
        )

        loadRootList()

        val expectedRequest = rootRequest(
            where = listOf("=", listOf("App/State", "enum/name"), "\$where1"),
            params = mapOf("\$where1" to "Open")
        )
        assertThat(api.entityRequests).isEqualTo(listOf(listOf(expectedRequest)))
    }

    @Test
    fun `builds text filter`() = runTest {
        storeFilter(
            FiberyEntityFilterData.Item.TextItem(
                nameField,
                FiberyEntityFilterData.Item.Condition.CONTAINS,
                "rel"
            )
        )

        loadRootList()

        assertThat(api.entityRequests).isEqualTo(
            listOf(
                listOf(
                    rootRequest(
                        where = listOf("q/contains", listOf("App/Name"), "\$where1"),
                        params = mapOf("\$where1" to "rel")
                    )
                )
            )
        )
    }

    @Test
    fun `builds multi-select filter with q-in and titles`() = runTest {
        storeFilter(
            FiberyEntityFilterData.Item.MultiSelectItem(
                fieldSchema("App/Tags", "App/Tag", isCollection = true),
                FiberyEntityFilterData.Item.Condition.IN,
                listOf(
                    FieldData.EnumItemData(id = "1", title = "Red"),
                    FieldData.EnumItemData(id = "2", title = "Blue")
                )
            )
        )

        loadRootList()

        assertThat(api.entityRequests).isEqualTo(
            listOf(
                listOf(
                    rootRequest(
                        where = listOf("q/in", listOf("App/Tags", "enum/name"), "\$where1"),
                        params = mapOf("\$where1" to listOf("Red", "Blue"))
                    )
                )
            )
        )
    }

    @Test
    fun `builds number filter with numeric param`() = runTest {
        storeFilter(
            FiberyEntityFilterData.Item.NumberItem(
                priorityField,
                FiberyEntityFilterData.Item.Condition.GREATER_OR_EQUALS,
                "2.5"
            )
        )

        loadRootList()

        assertThat(api.entityRequests).isEqualTo(
            listOf(
                listOf(
                    rootRequest(
                        where = listOf(">=", listOf("App/Priority"), "\$where1"),
                        params = mapOf("\$where1" to BigDecimal("2.5"))
                    )
                )
            )
        )
    }

    @Test
    fun `builds emptiness check as null check`() = runTest {
        storeFilter(
            FiberyEntityFilterData.Item.TextItem(
                nameField,
                FiberyEntityFilterData.Item.Condition.IS_NOT_EMPTY
            )
        )

        loadRootList()

        assertThat(api.entityRequests).isEqualTo(
            listOf(
                listOf(
                    rootRequest(
                        where = listOf("=", listOf("q/null?", listOf("App/Name")), "\$where1"),
                        params = mapOf("\$where1" to false)
                    )
                )
            )
        )
    }

    @Test
    fun `builds date filter, widening date to date-time for date-time fields`() = runTest {
        val dateTimeField = fieldSchema("App/Created", "fibery/date-time")
        storeFilter(
            FiberyEntityFilterData.Item.DateItem(
                dateTimeField,
                FiberyEntityFilterData.Item.Condition.LESS,
                "2026-01-31"
            )
        )

        loadRootList()

        assertThat(api.entityRequests).isEqualTo(
            listOf(
                listOf(
                    rootRequest(
                        where = listOf("<", listOf("App/Created"), "\$where1"),
                        params = mapOf("\$where1" to "2026-01-31T00:00:00.000Z")
                    )
                )
            )
        )
    }

    @Test
    fun `builds checkbox filter`() = runTest {
        storeFilter(
            FiberyEntityFilterData.Item.CheckboxItem(fieldSchema("App/Done", "fibery/bool"), true)
        )

        loadRootList()

        assertThat(api.entityRequests).isEqualTo(
            listOf(
                listOf(
                    rootRequest(
                        where = listOf("=", listOf("App/Done"), "\$where1"),
                        params = mapOf("\$where1" to true)
                    )
                )
            )
        )
    }

    private fun storeFilter(item: FiberyEntityFilterData.Item) {
        whenever(storage.getFilter("App/Task")).thenReturn(
            FiberyEntityFilterData(FiberyEntityFilterData.MergeType.ALL, listOf(item))
        )
    }

    @Test
    fun `merges several stored filters`() = runTest {
        val priorityFilter = FiberyEntityFilterData.Item.SingleSelectItem(
            field = priorityField,
            condition = FiberyEntityFilterData.Item.Condition.NOT_EQUALS,
            param = FieldData.EnumItemData(id = "low-id", title = "Low")
        )
        whenever(storage.getFilter("App/Task")).thenReturn(
            FiberyEntityFilterData(
                mergeType = FiberyEntityFilterData.MergeType.ANY,
                items = listOf(stateFilter(), priorityFilter)
            )
        )

        loadRootList()

        val expectedRequest = rootRequest(
            where = listOf(
                "q/or",
                listOf("=", listOf("App/State", "enum/name"), "\$where1"),
                listOf("!=", listOf("App/Priority", "enum/name"), "\$where2")
            ),
            params = mapOf("\$where1" to "Open", "\$where2" to "Low")
        )
        assertThat(api.entityRequests).isEqualTo(listOf(listOf(expectedRequest)))
    }

    @Test
    fun `ignores empty filter and sort`() = runTest {
        whenever(storage.getFilter("App/Task")).thenReturn(
            FiberyEntityFilterData(FiberyEntityFilterData.MergeType.ALL, emptyList())
        )
        whenever(storage.getSort("App/Task")).thenReturn(FiberyEntitySortData(emptyList()))

        loadRootList()

        assertThat(api.entityRequests).isEqualTo(listOf(listOf(rootRequest())))
    }

    @Test
    fun `requests a page of related entities of the parent`() = runTest {
        api.entities = listOf(mapOf("App/Tasks" to emptyList<Any>()))

        loadInnerList()

        val expectedRequest = FiberyCommandBody(
            command = "fibery.entity/query",
            args = FiberyCommandArgsDto(
                query = FiberyCommandArgsQueryDto(
                    from = "App/Parent",
                    select = mapOf(
                        "App/Tasks" to FiberyCommandArgsQueryDto(
                            from = "App/Tasks",
                            select = listOf("App/Name", "fibery/id", "fibery/public-id"),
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
    fun `returns related entities without applying stored filter and sort`() = runTest {
        api.entities = listOf(mapOf("App/Tasks" to listOf(taskValues)))

        assertThat(loadInnerList()).containsExactly(task)
        verifyNoInteractions(storage)
    }

    private suspend fun loadRootList() = interactor.execute(
        entityType = taskType,
        offset = 20,
        pageSize = 10,
        parentEntityData = null
    )

    private suspend fun loadInnerList() = interactor.execute(
        entityType = taskType,
        offset = 20,
        pageSize = 10,
        parentEntityData = ParentEntityData(
            fieldSchema = tasksField,
            parentEntity = entityData(typeSchema("App/Parent"), id = "parent-id")
        )
    )

    private fun stateFilter() = FiberyEntityFilterData.Item.SingleSelectItem(
        field = stateField,
        condition = FiberyEntityFilterData.Item.Condition.EQUALS,
        param = FieldData.EnumItemData(id = "open-id", title = "Open")
    )

    private fun rootRequest(
        where: List<Any>? = null,
        orderBy: List<Any>? = null,
        params: Map<String, Any>? = null
    ) = FiberyCommandBody(
        command = "fibery.entity/query",
        args = FiberyCommandArgsDto(
            query = FiberyCommandArgsQueryDto(
                from = "App/Task",
                select = listOf("App/Name", "fibery/id", "fibery/public-id"),
                where = where,
                orderBy = orderBy,
                offset = 20,
                limit = 10
            ),
            params = params
        )
    )
}
