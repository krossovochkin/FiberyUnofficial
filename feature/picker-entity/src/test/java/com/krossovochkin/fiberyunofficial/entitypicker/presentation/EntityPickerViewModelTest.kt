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
package com.krossovochkin.fiberyunofficial.entitypicker.presentation

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.entitycreatedomain.EntityCreateInteractor
import com.krossovochkin.fiberyunofficial.entitypicker.domain.GetEntityListInteractor
import com.krossovochkin.fiberyunofficial.entitypicker.domain.GetEntityTypeSchemaInteractor
import com.krossovochkin.fiberyunofficial.navigation.EntityPickerNavKey
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class EntityPickerViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val getEntityTypeSchema: GetEntityTypeSchemaInteractor = mock()
    private val getEntityList: GetEntityListInteractor = mock()
    private val entityCreate: EntityCreateInteractor = mock()

    private val taskType = typeSchema("App/Task", isDomain = true)
    private val tasks = listOf("First", "Second").mapIndexed { index, title ->
        entityData(taskType, id = "task-$index", title = title)
    }
    private val parent = ParentEntityData(
        fieldSchema("App/Children", "App/Task", isCollection = true),
        entityData(taskType, id = "parent")
    )

    private fun viewModel() = EntityPickerViewModel(
        getEntityTypeSchemaInteractor = getEntityTypeSchema,
        getEntityListInteractor = getEntityList,
        entityCreateInteractor = entityCreate,
        entityPickerArgs = EntityPickerNavKey(parent)
    )

    @Test
    fun `lists entities of the picked type`() = runTest {
        whenever(getEntityList.execute(any(), any(), any(), any())).thenReturn(tasks)

        val items = viewModel().entityItems.asSnapshot().filterIsInstance<EntityPickerItem>()

        assertThat(items.map { it.title }).containsExactly("First", "Second").inOrder()
        assertThat(items.map { it.entityData }).containsExactlyElementsIn(tasks).inOrder()
    }

    @Test
    fun `search starts empty and create is disabled`() {
        val viewModel = viewModel()

        assertThat(viewModel.searchQuery.value).isEmpty()
        assertThat(viewModel.entityCreateEnabled.value).isFalse()
    }

    @Test
    fun `search query is passed to the next load`() = runTest {
        whenever(getEntityList.execute(any(), any(), any(), any())).thenReturn(emptyList())
        val viewModel = viewModel()

        viewModel.onSearchQueryChanged("abc")
        viewModel.entityItems.asSnapshot()

        assertThat(viewModel.searchQuery.value).isEqualTo("abc")
        verify(getEntityList).execute(any(), any(), any(), eq("abc"))
    }

    @Test
    fun `create is enabled only for non empty query`() {
        val viewModel = viewModel()

        viewModel.onSearchQueryChanged("abc")
        assertThat(viewModel.entityCreateEnabled.value).isTrue()

        viewModel.onSearchQueryChanged("")
        assertThat(viewModel.entityCreateEnabled.value).isFalse()
    }

    @Test
    fun `creates entity with search query as name`() = runTest {
        val created = entityData(taskType, id = "new", title = "New one")
        whenever(getEntityTypeSchema.execute(parent.fieldSchema)).thenReturn(taskType)
        whenever(entityCreate.execute(taskType, "New one")).thenReturn(created)
        val viewModel = viewModel()
        viewModel.onSearchQueryChanged("New one")
        var picked: Pair<ParentEntityData, FiberyEntityData?>? = null

        viewModel.createEntity { parentData, entity -> picked = parentData to entity }

        assertThat(picked).isEqualTo(parent to created)
    }

    @Test
    fun `create without query is rejected`() {
        val result = runCatching { viewModel().createEntity { _, _ -> } }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `provides failure of creating entity`() = runTest {
        val failure = IllegalStateException("failed")
        whenever(getEntityTypeSchema.execute(parent.fieldSchema)).thenReturn(taskType)
        whenever(entityCreate.execute(taskType, "abc")).thenThrow(failure)
        val viewModel = viewModel()
        viewModel.onSearchQueryChanged("abc")

        viewModel.createEntity { _, _ -> }

        assertThat(viewModel.error.first()).isEqualTo(failure)
    }

    @Test
    fun `toolbar uses picked type`() = runTest {
        whenever(getEntityTypeSchema.execute(parent.fieldSchema)).thenReturn(taskType)

        val toolbar = viewModel().toolbarViewState.first()

        assertThat(toolbar.title).isEqualTo(NativeText.Simple("Task"))
        assertThat(toolbar.bgColor).isEqualTo(NativeColor.Hex("#000000"))
        assertThat(toolbar.hasBackButton).isTrue()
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
