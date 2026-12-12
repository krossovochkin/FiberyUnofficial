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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.commentlist.presentation.CommentListContent
import com.krossovochkin.commentlist.presentation.CommentListItem
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyCommentData
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import io.noties.markwon.Markwon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.threeten.bp.LocalDateTime

@RunWith(AndroidJUnit4::class)
class CommentListContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val comments = listOf("Ann" to "Looks good", "Bob" to "Needs work").mapIndexed { index, (author, text) ->
        CommentListItem(
            authorName = author,
            createDate = "2026-01-1$index 10:30",
            text = text,
            commentData = FiberyCommentData(
                id = "comment-$index",
                authorName = author,
                text = text,
                createDate = LocalDateTime.parse("2026-01-1${index}T10:30"),
                schema = typeSchema("Projects/Comment")
            )
        )
    }
    private val toolbar = ToolbarViewState(
        title = NativeText.Simple("Comments"),
        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
        hasBackButton = true
    )

    private var backClicks = 0

    private fun setContent(withMarkdown: Boolean) {
        composeRule.setContent {
            FiberyTheme {
                CommentListContent(
                    toolbarViewState = toolbar,
                    itemCount = { comments.size },
                    itemAt = { comments[it] },
                    markwon = if (withMarkdown) Markwon.create(LocalContext.current) else null,
                    snackbarHostState = SnackbarHostState(),
                    onBack = { backClicks++ }
                )
            }
        }
    }

    @Test
    fun `shows authors, dates and plain text without markdown`() {
        setContent(withMarkdown = false)

        composeRule.onNodeWithText("Comments").assertIsDisplayed()
        composeRule.onNodeWithText("Ann").assertIsDisplayed()
        composeRule.onNodeWithText("2026-01-10 10:30").assertIsDisplayed()
        composeRule.onNodeWithText("Looks good").assertIsDisplayed()
        composeRule.onNodeWithText("Bob").assertIsDisplayed()
    }

    @Test
    fun `renders comments with markdown`() {
        setContent(withMarkdown = true)

        composeRule.onNodeWithText("Ann").assertIsDisplayed()
        composeRule.onNodeWithText("Bob").assertIsDisplayed()
    }

    @Test
    fun `back is reported`() {
        setContent(withMarkdown = false)

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertThat(backClicks).isEqualTo(1)
    }
}
