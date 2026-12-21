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

package com.krossovochkin.fiberyunofficial.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTransitionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** Switches content once so that the given transition is actually built and run. */
    private fun runTransition(spec: AnimatedContentTransitionScope<Int>.() -> ContentTransform) {
        composeRule.setContent {
            var screen by remember { mutableIntStateOf(0) }
            Column {
                Button(onClick = { screen = 1 }) { Text("go") }
                AnimatedContent(targetState = screen, transitionSpec = spec, label = "test") {
                    Text("screen $it")
                }
            }
        }

        composeRule.onNodeWithText("go").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("screen 1").assertExists()
    }

    @Test
    fun `forward transition`() = runTransition { fiberyForwardTransition() }

    @Test
    fun `pop transition`() = runTransition { fiberyPopTransition() }

    @Test
    fun `predictive pop transition`() = runTransition { fiberyPredictivePopTransition() }

    @Test
    fun `modal forward transition`() = runTransition { fiberyModalForwardTransition() }

    @Test
    fun `modal pop transition`() = runTransition { fiberyModalPopTransition() }

    @Test
    fun `modal predictive pop transition`() = runTransition { fiberyModalPredictivePopTransition() }

    @Test
    fun `fade transition`() = runTransition { fiberyFadeTransition() }
}
