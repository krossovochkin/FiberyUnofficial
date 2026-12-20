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

package com.krossovochkin.fiberyunofficial.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyFileData
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import com.krossovochkin.filelist.presentation.FileListContent
import com.krossovochkin.filelist.presentation.FileListItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileListContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val files = listOf("report.pdf", "photo.png").map { title ->
        FileListItem(
            title = title,
            fileData = FiberyFileData(
                id = title,
                title = title,
                secret = "secret",
                schema = typeSchema("Projects/File")
            )
        )
    }
    private val toolbar = ToolbarViewState(
        title = NativeText.Simple("Files"),
        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
        hasBackButton = true
    )
    private val progress = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private var backClicks = 0
    private var downloaded: FileListItem? = null

    private fun setContent(isRefreshing: Boolean = false, isAppending: Boolean = false) {
        composeRule.setContent {
            FiberyTheme {
                FileListContent(
                    toolbarViewState = toolbar,
                    itemCount = { files.size },
                    itemAt = { files[it] },
                    isRefreshing = { isRefreshing },
                    isAppending = { isAppending },
                    snackbarHostState = SnackbarHostState(),
                    onBack = { backClicks++ },
                    onDownload = { downloaded = it }
                )
            }
        }
    }

    @Test
    fun `shows files and reports download of the clicked one`() {
        setContent()

        composeRule.onNodeWithText("Files").assertIsDisplayed()
        files.forEach { composeRule.onNodeWithText(it.title).assertIsDisplayed() }
        composeRule.onAllNodesWithContentDescription("Download file").assertCountEquals(2)
        composeRule.onAllNodesWithContentDescription("Download file")[1].performClick()

        assertThat(downloaded).isEqualTo(files[1])
    }

    @Test
    fun `back is reported`() {
        setContent()

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertThat(backClicks).isEqualTo(1)
    }

    @Test
    fun `shows progress while refreshing`() {
        setContent(isRefreshing = true)

        composeRule.onNode(progress).assertIsDisplayed()
    }

    @Test
    fun `shows progress while appending`() {
        setContent(isAppending = true)

        composeRule.onNode(progress).assertExists()
    }
}
