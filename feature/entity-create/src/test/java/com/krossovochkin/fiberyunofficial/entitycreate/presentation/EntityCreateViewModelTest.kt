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
package com.krossovochkin.fiberyunofficial.entitycreate.presentation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.entitycreatedomain.EntityCreateInteractor
import com.krossovochkin.fiberyunofficial.navigation.EntityCreateNavKey
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class EntityCreateViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val schema = typeSchema("App/Task")
    private val interactor: EntityCreateInteractor = mock()
    private val viewModel = EntityCreateViewModel(
        entityCreateInteractor = interactor,
        entityCreateArgs = EntityCreateNavKey(entityType = schema)
    )

    @Test
    fun `provides created entity`() = runTest {
        val entity = entityData(schema, id = "new-id")
        whenever(interactor.execute(schema, "New task")).thenReturn(entity)
        var created: FiberyEntityData? = null

        viewModel.createEntity("New task") { created = it }

        assertThat(created).isEqualTo(entity)
    }

    @Test
    fun `provides failure and creates nothing`() = runTest {
        val failure = IllegalStateException("failed")
        whenever(interactor.execute(schema, "New task")).thenThrow(failure)
        var created: FiberyEntityData? = null

        viewModel.createEntity("New task") { created = it }

        assertThat(viewModel.error.first()).isEqualTo(failure)
        assertThat(created).isEqualTo(null)
    }

    @Test
    fun `shows type in toolbar`() {
        val toolbar = viewModel.toolbarViewState

        assertThat((toolbar.title as NativeText.Arguments).args).containsExactly("Task")
        assertThat(toolbar.bgColor).isEqualTo(NativeColor.Hex("#000000"))
        assertThat(toolbar.hasBackButton).isTrue()
    }
}
