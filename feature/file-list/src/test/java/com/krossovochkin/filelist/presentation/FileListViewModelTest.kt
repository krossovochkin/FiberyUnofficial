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
package com.krossovochkin.filelist.presentation

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyFileData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.navigation.FileListNavKey
import com.krossovochkin.filelist.domain.DownloadFileInteractor
import com.krossovochkin.filelist.domain.GetFileListInteractor
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class FileListViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val getFileList: GetFileListInteractor = mock()
    private val downloadFile: DownloadFileInteractor = mock()

    private val taskType = typeSchema("App/Task", isDomain = true)
    private val fileType = typeSchema("fibery/file")
    private val files = listOf("a.txt", "b.png").mapIndexed { index, name ->
        FiberyFileData(id = "file-$index", title = name, secret = "secret-$index", schema = fileType)
    }
    private val parent = ParentEntityData(
        fieldSchema("App/Files", "fibery/file", isCollection = true),
        entityData(taskType, id = "parent")
    )

    private fun viewModel() = FileListViewModel(
        getFileListInteractor = getFileList,
        downloadFileInteractor = downloadFile,
        fileListArgs = FileListNavKey(taskType, parent)
    )

    @Test
    fun `lists files of the entity`() = runTest {
        whenever(getFileList.execute(any(), any(), any(), any())).thenReturn(files)

        val items = viewModel().entityItems.asSnapshot().filterIsInstance<FileListItem>()

        assertThat(items.map { it.title }).containsExactly("a.txt", "b.png").inOrder()
        assertThat(items.map { it.fileData }).containsExactlyElementsIn(files).inOrder()
    }

    @Test
    fun `toolbar shows files field`() {
        val toolbar = viewModel().toolbarViewState

        assertThat(toolbar.title).isEqualTo(NativeText.Simple(parent.fieldSchema.displayName))
        assertThat(toolbar.bgColor).isEqualTo(NativeColor.Hex("#000000"))
        assertThat(toolbar.hasBackButton).isTrue()
    }

    @Test
    fun `downloads file`() = runTest {
        viewModel().downloadFile(files[0])

        verify(downloadFile).execute(files[0])
    }

    @Test
    fun `back press is sent to navigation`() = runTest {
        val viewModel = viewModel()

        viewModel.onBackPressed()

        assertThat(viewModel.navigation.first()).isEqualTo(FileListNavEvent.BackEvent)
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
