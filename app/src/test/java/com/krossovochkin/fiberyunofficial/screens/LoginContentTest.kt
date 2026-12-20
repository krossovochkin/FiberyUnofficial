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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyunofficial.login.presentation.LoginContent
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoginContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var loginClicks = 0
    private var typedAccount: String? = null
    private var typedToken: String? = null

    private fun setContent(account: String = "", token: String = "") {
        composeRule.setContent {
            FiberyTheme {
                LoginContent(
                    account = account,
                    token = token,
                    onAccountChange = { typedAccount = it },
                    onTokenChange = { typedToken = it },
                    onLogin = { loginClicks++ }
                )
            }
        }
    }

    private fun setStatefulContent() {
        composeRule.setContent {
            FiberyTheme {
                var account by remember { mutableStateOf("") }
                var token by remember { mutableStateOf("") }
                LoginContent(
                    account = account,
                    token = token,
                    onAccountChange = {
                        account = it
                        typedAccount = it
                    },
                    onTokenChange = {
                        token = it
                        typedToken = it
                    },
                    onLogin = { loginClicks++ }
                )
            }
        }
    }

    @Test
    fun `sign in is disabled when nothing is entered`() {
        setContent()

        composeRule.onNodeWithText(SIGN_IN).assertIsNotEnabled()
    }

    @Test
    fun `sign in is disabled without token`() {
        setContent(account = "acme")

        composeRule.onNodeWithText(SIGN_IN).assertIsNotEnabled()
    }

    @Test
    fun `sign in is disabled without account`() {
        setContent(token = "secret")

        composeRule.onNodeWithText(SIGN_IN).assertIsNotEnabled()
    }

    @Test
    fun `sign in is enabled when account and token are entered`() {
        setContent(account = "acme", token = "secret")

        composeRule.onNodeWithText(SIGN_IN).assertIsEnabled()
    }

    @Test
    fun `sign in click calls login`() {
        setContent(account = "acme", token = "secret")

        composeRule.onNodeWithText(SIGN_IN).performClick()

        assertThat(loginClicks).isEqualTo(1)
    }

    @Test
    fun `typing reports account and token and enables sign in`() {
        setStatefulContent()
        composeRule.onNodeWithText(SIGN_IN).assertIsNotEnabled()

        composeRule.onNodeWithText(ACCOUNT).performTextReplacement("acme")
        composeRule.onNodeWithText(TOKEN).performTextReplacement("secret")

        assertThat(typedAccount).isEqualTo("acme")
        assertThat(typedToken).isEqualTo("secret")
        composeRule.onNodeWithText(SIGN_IN).assertIsEnabled()
    }

    private companion object {
        const val SIGN_IN = "Sign in"
        const val ACCOUNT = "Account name"
        const val TOKEN = "Token"
    }
}
