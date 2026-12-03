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
package com.krossovochkin.fiberyunofficial.login.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.auth.AuthStorage
import com.krossovochkin.fiberyunofficial.api.FiberyApiRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class LoginInteractorTest {

    private val authStorage: AuthStorage = mock()
    private val fiberyApiRepository: FiberyApiRepository = mock()
    private val interactor = LoginInteractor(
        authStorage = authStorage,
        fiberyApiRepository = fiberyApiRepository
    )

    @Test
    fun `login saves account and token`() = runTest {
        whenever(authStorage.saveLogin(account = "account", token = "token")).thenReturn(true)

        assertThat(interactor.login(account = "account", token = "token")).isTrue()
        verify(authStorage).saveLogin(account = "account", token = "token")
    }

    @Test
    fun `login fails if credentials are not saved`() = runTest {
        whenever(authStorage.saveLogin(account = "account", token = "")).thenReturn(false)

        assertThat(interactor.login(account = "account", token = "")).isFalse()
    }

    @Test
    fun `login clears cached data`() = runTest {
        whenever(authStorage.saveLogin(account = "account", token = "token")).thenReturn(true)

        interactor.login(account = "account", token = "token")

        verify(fiberyApiRepository).clearCache()
    }

    @Test
    fun `failed login keeps cached data`() = runTest {
        whenever(authStorage.saveLogin(account = "account", token = "")).thenReturn(false)

        interactor.login(account = "account", token = "")

        verify(fiberyApiRepository, never()).clearCache()
    }

    @Test
    fun `provides login expirations of the storage`() {
        val expirations = MutableSharedFlow<Unit>()
        whenever(authStorage.loginExpirations).thenReturn(expirations)

        assertThat(interactor.observeLoginExpiration()).isEqualTo(expirations)
    }

    @Test
    fun `is logged in if stored credentials are loaded`() = runTest {
        whenever(authStorage.loadLogin()).thenReturn(true)

        assertThat(interactor.isLoggedIn()).isTrue()
    }

    @Test
    fun `is not logged in without stored credentials`() = runTest {
        whenever(authStorage.loadLogin()).thenReturn(false)

        assertThat(interactor.isLoggedIn()).isFalse()
    }
}
