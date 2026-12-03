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

import java.net.HttpURLConnection
import retrofit2.HttpException

/**
 * Runs [block] dropping the failure caused by a rejected token. It needs no handling by the caller,
 * as the login screen is opened in that case. Other failures are not caught.
 */
inline fun ignoreUnauthorized(block: () -> Unit) {
    try {
        block()
    } catch (e: HttpException) {
        if (e.code() != HttpURLConnection.HTTP_UNAUTHORIZED) throw e
    }
}
