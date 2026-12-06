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
package com.krossovochkin.fiberyunofficial.entitylist.presentation

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarAction
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FiberyApiRepository
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.entitylist.domain.GetEntityListFilterInteractor
import com.krossovochkin.fiberyunofficial.entitylist.domain.GetEntityListInteractor
import com.krossovochkin.fiberyunofficial.entitylist.domain.GetEntityListSortInteractor
import com.krossovochkin.fiberyunofficial.entitylist.domain.RemoveEntityRelationInteractor
import com.krossovochkin.fiberyunofficial.navigation.EntityListNavKey
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class EntityListViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val getEntityList: GetEntityListInteractor = mock()
    private val getFilter: GetEntityListFilterInteractor = mock()
    private val getSort: GetEntityListSortInteractor = mock()
    private val removeRelation: RemoveEntityRelationInteractor = mock()
    private val repository: FiberyApiRepository = mock {
        on { entityUpdates } doReturn MutableSharedFlow<String>()
    }

    private val taskType = typeSchema("App/Task", isDomain = true)
    private val tasks = listOf("First", "Second", "Third").mapIndexed { index, title ->
        entityData(taskType, id = "task-$index", title = title)
    }
    private val parent = ParentEntityData(
        fieldSchema("App/Children", "App/Task", isCollection = true),
        entityData(taskType, id = "parent")
    )

    private fun viewModel(parentEntityData: ParentEntityData? = null) = EntityListViewModel(
        getEntityListInteractor = getEntityList,
        getEntityListFilterInteractor = getFilter,
        getEntityListSortInteractor = getSort,
        removeEntityRelationInteractor = removeRelation,
        fiberyApiRepository = repository,
        entityListArgs = EntityListNavKey(taskType, parentEntityData)
    )

    private suspend fun stubTasks() {
        whenever(getEntityList.execute(any(), any(), any(), anyOrNull())).thenReturn(tasks)
    }

    @Test
    fun `root list shows entities without remove action`() = runTest {
        stubTasks()

        val items = viewModel().entityItems.asSnapshot().filterIsInstance<EntityListItem>()

        assertThat(items.map { it.title }).containsExactly("First", "Second", "Third").inOrder()
        assertThat(items.map { it.entityData }).containsExactlyElementsIn(tasks).inOrder()
        assertThat(items.map { it.isRemoveAvailable }).containsExactly(false, false, false)
    }

    @Test
    fun `root list is requested from the start without parent`() = runTest {
        stubTasks()

        viewModel().entityItems.asSnapshot()

        verify(getEntityList).execute(any(), eq(0), any(), isNull())
    }

    @Test
    fun `inner list allows removing relation`() = runTest {
        stubTasks()

        val items = viewModel(parent).entityItems.asSnapshot().filterIsInstance<EntityListItem>()

        assertThat(items.map { it.isRemoveAvailable }).containsExactly(true, true, true)
    }

    @Test
    fun `root toolbar has filter and sort`() {
        val toolbar = viewModel().toolbarViewState

        assertThat(toolbar.title).isEqualTo(NativeText.Simple("Task"))
        assertThat(toolbar.actions).containsExactly(ToolbarAction.FILTER, ToolbarAction.SORT)
    }

    @Test
    fun `inner toolbar has no actions`() {
        assertThat(viewModel(parent).toolbarViewState.actions).isEmpty()
    }

    @Test
    fun `removes relation of child`() = runTest {
        val viewModel = viewModel(parent)
        val item = EntityListItem(tasks[0], "First", isRemoveAvailable = true)

        viewModel.removeRelation(item)

        verify(removeRelation).execute(parent, tasks[0])
    }

    @Test
    fun `provides failure of removing relation`() = runTest {
        val failure = IllegalStateException("failed")
        whenever(removeRelation.execute(any(), any())).thenThrow(failure)
        val viewModel = viewModel(parent)

        viewModel.removeRelation(EntityListItem(tasks[0], "First", isRemoveAvailable = true))

        assertThat(viewModel.error.first()).isEqualTo(failure)
    }

    @Test
    fun `provides paging errors but ignores cancellation`() = runTest {
        val failure = IllegalStateException("failed")
        val viewModel = viewModel()

        viewModel.onError(CancellationException("cancelled"))
        viewModel.onError(failure)

        assertThat(viewModel.error.first()).isEqualTo(failure)
    }
}
