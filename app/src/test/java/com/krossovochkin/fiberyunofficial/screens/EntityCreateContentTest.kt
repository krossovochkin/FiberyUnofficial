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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.fiberyunofficial.entitycreate.presentation.EntityCreateContent
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntityCreateContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val toolbar = ToolbarViewState(
        title = NativeText.Simple("Create Task"),
        bgColor = NativeColor.Simple(0xFF4CAF50.toInt()),
        hasBackButton = true
    )

    private var backClicks = 0
    private var createClicks = 0
    private var latestName = ""

    private fun setContent(initialName: String = "") {
        composeRule.setContent {
            FiberyTheme {
                // stateful host: a stateless text field would revert the typed text
                var name by remember { mutableStateOf(initialName) }
                EntityCreateContent(
                    toolbarViewState = toolbar,
                    entityName = name,
                    snackbarHostState = SnackbarHostState(),
                    onBack = { backClicks++ },
                    onEntityNameChange = {
                        name = it
                        latestName = it
                    },
                    onCreate = { createClicks++ }
                )
            }
        }
    }

    @Test
    fun `create is disabled until a name is typed`() {
        setContent()
        composeRule.onNodeWithText("Create").assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextReplacement("Write docs")

        composeRule.onNodeWithText("Create").assertIsEnabled()
        assertThat(latestName).isEqualTo("Write docs")
    }

    @Test
    fun `blank name keeps create disabled`() {
        setContent(initialName = "   ")

        composeRule.onNodeWithText("Create").assertIsNotEnabled()
    }

    @Test
    fun `create and back are reported`() {
        setContent(initialName = "Write docs")

        composeRule.onNodeWithText("Create").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertThat(createClicks).isEqualTo(1)
        assertThat(backClicks).isEqualTo(1)
    }
}
