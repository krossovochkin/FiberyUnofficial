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
package com.krossovochkin.fiberyunofficial.entitytypelist.presentation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyAppData
import com.krossovochkin.fiberyunofficial.entitytypelist.domain.GetEntityTypeListInteractor
import com.krossovochkin.fiberyunofficial.navigation.EntityTypeListNavKey
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class EntityTypeListViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val app = FiberyAppData("App")
    private val interactor: GetEntityTypeListInteractor = mock()

    @Test
    fun `lists types of the app`() = runTest {
        val task = typeSchema("App/Task", isDomain = true)
        val bug = typeSchema("App/Bug", isDomain = true)
        whenever(interactor.execute(app)).thenReturn(listOf(task, bug))

        val items = viewModel().entityTypeItems.first().filterIsInstance<EntityTypeListItem>()

        assertThat(items.map { it.entityTypeData }).containsExactly(task, bug).inOrder()
        assertThat(items.map { it.title }).containsExactly("Task", "Bug").inOrder()
    }

    @Test
    fun `finishes loading`() = runTest {
        whenever(interactor.execute(app)).thenReturn(emptyList())

        assertThat(viewModel().progress.value).isFalse()
    }

    @Test
    fun `provides failure of loading`() = runTest {
        val failure = IllegalStateException("failed")
        whenever(interactor.execute(app)).thenThrow(failure)

        val viewModel = viewModel()

        assertThat(viewModel.error.first()).isEqualTo(failure)
        assertThat(viewModel.progress.value).isFalse()
    }

    @Test
    fun `shows toolbar with back button`() = runTest {
        whenever(interactor.execute(app)).thenReturn(emptyList())

        val toolbar = viewModel().getToolbarViewState()

        assertThat(toolbar.hasBackButton).isTrue()
        assertThat(toolbar.bgColor).isEqualTo(NativeColor.Hex("#FDDA65"))
    }

    private fun viewModel() = EntityTypeListViewModel(
        getEntityTypeListInteractor = interactor,
        args = EntityTypeListNavKey(app)
    )
}
