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
package com.krossovochkin.fiberyunofficial.navigation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyAppData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntitySortData
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.entitydetails.domain.UpdateEntityFieldInteractor
import com.krossovochkin.fiberyunofficial.entitydetails.domain.UpdateMultiSelectFieldInteractor
import com.krossovochkin.fiberyunofficial.entitydetails.domain.UpdateSingleSelectFieldInteractor
import com.krossovochkin.fiberyunofficial.entitylist.domain.AddEntityRelationInteractor
import com.krossovochkin.fiberyunofficial.entitylist.domain.SetEntityListFilterInteractor
import com.krossovochkin.fiberyunofficial.entitylist.domain.SetEntityListSortInteractor
import com.krossovochkin.fiberyunofficial.login.domain.LoginInteractor
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import retrofit2.HttpException
import retrofit2.Response

class NavigationViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val loginInteractor: LoginInteractor = mock()
    private val updateSingleSelect: UpdateSingleSelectFieldInteractor = mock()
    private val updateMultiSelect: UpdateMultiSelectFieldInteractor = mock()
    private val updateEntityField: UpdateEntityFieldInteractor = mock()
    private val addEntityRelation: AddEntityRelationInteractor = mock()
    private val setFilter: SetEntityListFilterInteractor = mock()
    private val setSort: SetEntityListSortInteractor = mock()
    private val loginExpirations = MutableSharedFlow<Unit>()

    private val taskType = typeSchema("App/Task")
    private val task = entityData(taskType)
    private val childrenField = fieldSchema("App/Children", "App/Task", isCollection = true)
    private val parentField = fieldSchema("App/Parent", "App/Task")
    private val children = ParentEntityData(childrenField, task)
    private val parent = ParentEntityData(parentField, task)

    @Test
    fun `starts with login if there is no saved login`() = runTest {
        assertThat(viewModel(isLoggedIn = false).backstack.value).containsExactly(LoginNavKey)
    }

    @Test
    fun `starts with app list if there is saved login`() = runTest {
        assertThat(viewModel(isLoggedIn = true).backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `shows only app list after login`() = runTest {
        val viewModel = viewModel(isLoggedIn = false)

        viewModel.onLoginSuccess()

        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `returns to login if saved login expires`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        viewModel.onAppSelected(FiberyAppData("App"))
        viewModel.onEntityTypeSelected(taskType)

        loginExpirations.emit(Unit)

        assertThat(viewModel.backstack.value).containsExactly(LoginNavKey)
    }

    @Test
    fun `opens screens on top of each other`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        val app = FiberyAppData("App")

        viewModel.onAppSelected(app)
        viewModel.onEntityTypeSelected(taskType)
        viewModel.onEntitySelected(task)

        assertThat(viewModel.backstack.value).containsExactly(
            AppListNavKey,
            EntityTypeListNavKey(app),
            EntityListNavKey(taskType, null),
            EntityDetailsNavKey(task)
        ).inOrder()
    }

    @Test
    fun `opens list of a collection by its type`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        val fileType = typeSchema("fibery/file")
        val commentType = typeSchema("comments/comment")

        viewModel.onEntityTypeSelected(taskType, children)
        viewModel.onEntityTypeSelected(fileType, children)
        viewModel.onEntityTypeSelected(commentType, children)

        assertThat(viewModel.backstack.value.drop(1)).containsExactly(
            EntityListNavKey(taskType, children),
            FileListNavKey(fileType, children),
            CommentListNavKey(commentType, children)
        ).inOrder()
    }

    @Test
    fun `opens create screen for a top level type and picker for a relation`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)

        viewModel.onAddEntityRequested(taskType, null)
        viewModel.onAddEntityRequested(taskType, children)

        assertThat(viewModel.backstack.value.drop(1)).containsExactly(
            EntityCreateNavKey(taskType),
            EntityPickerNavKey(children, null)
        ).inOrder()
    }

    @Test
    fun `closes create screen after success`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        viewModel.onAddEntityRequested(taskType, null)

        viewModel.onEntityCreateSuccess()

        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `never closes the last screen`() = runTest {
        val viewModel = viewModel(isLoggedIn = false)

        viewModel.pop()

        assertThat(viewModel.backstack.value).containsExactly(LoginNavKey)
    }

    @Test
    fun `adds picked entity to a collection and closes picker`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        viewModel.onEntityFieldEdit(children, null)

        viewModel.onEntityPicked(children, task)

        verify(addEntityRelation).execute(children, task)
        verify(updateEntityField, never()).execute(children, task)
        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `sets picked entity to a single relation`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        viewModel.onEntityFieldEdit(parent, null)

        viewModel.onEntityPicked(parent, task)

        verify(updateEntityField).execute(parent, task)
        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `clears a relation when nothing is picked for a collection`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)

        viewModel.onEntityPicked(children, null)

        verify(updateEntityField).execute(children, null)
    }

    @Test
    fun `clears a relation`() = runTest {
        viewModel(isLoggedIn = true).onEntityFieldCleared(parent)

        verify(updateEntityField).execute(parent, null)
    }

    @Test
    fun `saves selected single select value and closes picker`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        val value = FieldData.EnumItemData("id", "Open")
        val item = FieldData.SingleSelectFieldData("State", null, listOf(value), parentField)
        viewModel.onSingleSelectFieldEdit(parent, item)

        viewModel.onSingleSelectPicked(parent, value)

        verify(updateSingleSelect).execute(parent, value)
        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `saves nothing if no single select value is picked`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)

        viewModel.onSingleSelectPicked(parent, null)

        verifyNoInteractions(updateSingleSelect)
        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `saves multi select changes and closes picker`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        val added = listOf(FieldData.EnumItemData("a", "A"))
        val removed = listOf(FieldData.EnumItemData("b", "B"))
        val item = FieldData.MultiSelectFieldData("Tags", removed, added + removed, childrenField)
        viewModel.onMultiSelectFieldEdit(children, item)

        viewModel.onMultiSelectPicked(children, added, removed)

        verify(updateMultiSelect).execute(children, added, removed)
        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `saves selected filter and closes picker`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        val filter = FiberyEntityFilterData(FiberyEntityFilterData.MergeType.ALL, emptyList())
        viewModel.onFilterEdit(taskType, null)

        viewModel.onFilterSelected(taskType, filter)

        verify(setFilter).execute(taskType, filter)
        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `saves selected sort and closes picker`() = runTest {
        val viewModel = viewModel(isLoggedIn = true)
        val sort = FiberyEntitySortData(emptyList())
        viewModel.onSortEdit(taskType, null)

        viewModel.onSortSelected(taskType, sort)

        verify(setSort).execute(taskType, sort)
        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    @Test
    fun `does not fail if saving is rejected as unauthorized`() = runTest {
        whenever(updateEntityField.execute(parent, task))
            .thenThrow(HttpException(Response.error<Any>(401, "".toResponseBody())))
        val viewModel = viewModel(isLoggedIn = true)

        viewModel.onEntityPicked(parent, task)

        assertThat(viewModel.backstack.value).containsExactly(AppListNavKey)
    }

    private suspend fun viewModel(isLoggedIn: Boolean): NavigationViewModel {
        whenever(loginInteractor.isLoggedIn()).thenReturn(isLoggedIn)
        whenever(loginInteractor.observeLoginExpiration()).thenReturn(loginExpirations)
        return NavigationViewModel(
            loginInteractor = loginInteractor,
            updateSingleSelectFieldInteractor = updateSingleSelect,
            updateMultiSelectFieldInteractor = updateMultiSelect,
            updateEntityFieldInteractor = updateEntityField,
            addEntityRelationInteractor = addEntityRelation,
            setEntityListFilterInteractor = setFilter,
            setEntityListSortInteractor = setSort
        )
    }
}
