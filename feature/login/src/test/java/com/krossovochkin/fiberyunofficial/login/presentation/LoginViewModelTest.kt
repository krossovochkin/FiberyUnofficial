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
package com.krossovochkin.fiberyunofficial.login.presentation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyunofficial.login.domain.LoginInteractor
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class LoginViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val interactor: LoginInteractor = mock()

    // A mocked suspend function returns null instead of false, which would break the init block
    private suspend fun viewModel(): LoginViewModel {
        whenever(interactor.isLoggedIn()).thenReturn(false)
        return LoginViewModel(loginInteractor = interactor)
    }

    @Test
    fun `reports success if login is saved`() = runTest {
        whenever(interactor.login(account = "account", token = "token")).thenReturn(true)
        var successCount = 0

        viewModel().login("account", "token") { successCount++ }

        assertThat(successCount).isEqualTo(1)
    }

    @Test
    fun `reports nothing if login is not saved`() = runTest {
        whenever(interactor.login(account = "account", token = "")).thenReturn(false)
        var successCount = 0

        viewModel().login("account", "") { successCount++ }

        assertThat(successCount).isEqualTo(0)
    }
}
