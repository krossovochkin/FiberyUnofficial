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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.entitytypelist.presentation.EntityTypeListContent
import com.krossovochkin.fiberyunofficial.entitytypelist.presentation.EntityTypeListItem
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntityTypeListContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val types = listOf("Task", "Project", "Sprint").map { name ->
        EntityTypeListItem(
            entityTypeData = typeSchema("Projects/$name"),
            title = name,
            badgeBgColor = 0xFF4CAF50.toInt()
        )
    }
    private var selected: FiberyEntityTypeSchema? = null
    private var backClicks = 0

    private fun setContent() {
        composeRule.setContent {
            FiberyTheme {
                EntityTypeListContent(
                    title = "Projects",
                    entityTypes = types,
                    isLoading = false,
                    snackbarHostState = SnackbarHostState(),
                    onBack = { backClicks++ },
                    onEntityTypeSelected = { selected = it }
                )
            }
        }
    }

    @Test
    fun `shows all entity types`() {
        setContent()

        types.forEach { composeRule.onNodeWithText(it.title).assertIsDisplayed() }
    }

    @Test
    fun `click on type selects it`() {
        setContent()

        composeRule.onNodeWithText("Sprint").performClick()

        assertThat(selected).isEqualTo(types[2].entityTypeData)
    }

    @Test
    fun `back button calls back`() {
        setContent()

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertThat(backClicks).isEqualTo(1)
    }
}
