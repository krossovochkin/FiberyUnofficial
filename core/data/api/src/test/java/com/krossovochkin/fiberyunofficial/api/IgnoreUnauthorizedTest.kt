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
package com.krossovochkin.fiberyunofficial.api

import com.google.common.truth.Truth.assertThat
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class IgnoreUnauthorizedTest {

    @Test
    fun `runs the block`() {
        var isRun = false

        ignoreUnauthorized { isRun = true }

        assertThat(isRun).isTrue()
    }

    @Test
    fun `drops a failure of a rejected token`() {
        val result = runCatching { ignoreUnauthorized { throw httpException(401) } }

        assertThat(result.isSuccess).isTrue()
    }

    @Test
    fun `passes other http failures`() {
        val failure = httpException(500)

        val result = runCatching { ignoreUnauthorized { throw failure } }

        assertThat(result.exceptionOrNull()).isEqualTo(failure)
    }

    private fun httpException(code: Int) =
        HttpException(Response.error<Any>(code, "".toResponseBody()))
}
