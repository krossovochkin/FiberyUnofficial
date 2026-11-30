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
package com.krossovochkin.fiberyunofficial.di.api

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.auth.AuthStorage
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class AuthorizationInterceptorTest {

    private val authStorage: AuthStorage = mock()

    @Test
    fun `sends request to the host of the account`() {
        whenever(authStorage.getAccount()).thenReturn("company")

        val request = intercept("https://fibery.io/api/documents/secret?format=md")

        assertThat(request.url.toString())
            .isEqualTo("https://company.fibery.io/api/documents/secret?format=md")
    }

    @Test
    fun `keeps url without account`() {
        val request = intercept("https://fibery.io/api/commands")

        assertThat(request.url.toString()).isEqualTo("https://fibery.io/api/commands")
    }

    @Test
    fun `adds token and content type headers`() {
        whenever(authStorage.getToken()).thenReturn("secret-token")

        val request = intercept("https://fibery.io/api/commands")

        assertThat(request.header("Authorization")).isEqualTo("Token secret-token")
        assertThat(request.header("Content-Type")).isEqualTo("application/json")
    }

    @Test
    fun `reads current credentials for every request`() {
        val interceptor = ApiModule.authorizationInterceptor(authStorage)
        whenever(authStorage.getToken()).thenReturn("first")
        intercept("https://fibery.io/api/commands", interceptor)
        whenever(authStorage.getToken()).thenReturn("second")

        val request = intercept("https://fibery.io/api/commands", interceptor)

        assertThat(request.header("Authorization")).isEqualTo("Token second")
    }

    @Test
    fun `expires login if the token is rejected`() {
        whenever(authStorage.getToken()).thenReturn("secret-token")

        intercept("https://fibery.io/api/commands", code = 401)

        runBlocking { verify(authStorage).expireLogin("secret-token") }
    }

    @Test
    fun `keeps login on other failures`() {
        whenever(authStorage.getToken()).thenReturn("secret-token")

        intercept("https://fibery.io/api/commands", code = 403)

        runBlocking { verify(authStorage, never()).expireLogin(any()) }
    }

    @Test
    fun `has no login to expire without a token`() {
        intercept("https://fibery.io/api/commands", code = 401)

        runBlocking { verify(authStorage, never()).expireLogin(any()) }
    }

    private fun intercept(
        url: String,
        interceptor: Interceptor = ApiModule.authorizationInterceptor(authStorage),
        code: Int = 200
    ): Request {
        var sent: Request? = null
        val chain: Interceptor.Chain = mock()
        whenever(chain.request()).thenReturn(Request.Builder().url(url).build())
        whenever(chain.proceed(any())).thenAnswer {
            val request = it.getArgument<Request>(0)
            sent = request
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("OK")
                .build()
        }

        interceptor.intercept(chain)

        return requireNotNull(sent)
    }
}
