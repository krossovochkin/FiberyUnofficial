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
package com.krossovochkin.commentlist.presentation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.commentlist.domain.GetCommentListInteractor
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.navigation.CommentListNavKey
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock

// Mapping of loaded comments is not covered here: it formats dates with the system time zone,
// whose data ThreeTenABP loads from Android assets.
class CommentListViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val getCommentList: GetCommentListInteractor = mock()

    private val taskType = typeSchema("App/Task", isDomain = true)
    private val parent = ParentEntityData(
        fieldSchema("App/Comments", "comments/comment", isCollection = true),
        entityData(taskType, id = "parent")
    )

    private fun viewModel() = CommentListViewModel(
        getCommentListInteractor = getCommentList,
        commentListArgs = CommentListNavKey(taskType, parent)
    )

    @Test
    fun `toolbar uses color of entity type and has back button`() {
        val toolbar = viewModel().toolbarViewState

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
