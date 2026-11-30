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
package com.krossovochkin.auth

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

private const val DATASTORE_NAME = "AUTH"

private val Context.dataStore by preferencesDataStore(name = DATASTORE_NAME)

@Singleton
class AuthStorage @Inject constructor(
    @ApplicationContext context: Context,
    private val encryptionService: EncryptionService,
) {
    private val dataStore = context.dataStore

    private val accountKey = stringPreferencesKey("encrypted_account")
    private val tokenKey = stringPreferencesKey("encrypted_token")

    private var account: String = ""
    private var token: String = ""

    private val writeMutex = Mutex()

    private val _loginExpirations = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the saved login is removed because the server rejected it */
    val loginExpirations: SharedFlow<Unit> = _loginExpirations.asSharedFlow()

    init {
        // Load from DataStore immediately on creation
        runBlocking {
            loadLogin()
        }
    }

    suspend fun saveLogin(account: String, token: String): Boolean {
        if (!account.isValidAccount()) return false
        if (!token.isValidToken()) return false

        writeMutex.withLock {
            dataStore.edit { prefs ->
                prefs[accountKey] = encryptionService.encrypt(account)
                prefs[tokenKey] = encryptionService.encrypt(token)
            }
            this.account = account
            this.token = token
        }

        return true
    }

    /**
     * Removes the saved login if [rejectedToken] is still the current token. Late responses to
     * requests made with an already replaced or removed token are ignored.
     */
    suspend fun expireLogin(rejectedToken: String) {
        writeMutex.withLock {
            if (rejectedToken != token) return

            dataStore.edit { prefs ->
                prefs.remove(accountKey)
                prefs.remove(tokenKey)
            }
            account = ""
            token = ""
            _loginExpirations.tryEmit(Unit)
        }
    }

    suspend fun loadLogin(): Boolean {
        val prefs = dataStore.data
            .first()

        this.account = encryptionService.decrypt(prefs[accountKey].orEmpty())
        this.token = encryptionService.decrypt(prefs[tokenKey].orEmpty())

        return this.account.isValidAccount() && this.token.isValidToken()
    }

    fun getAccount(): String? {
        return this.account.takeIf { it.isValidAccount() }
    }

    fun getToken(): String? {
        return this.token.takeIf { it.isValidToken() }
    }

    private fun String.isValidAccount(): Boolean {
        return this.isNotEmpty()
    }

    private fun String.isValidToken(): Boolean {
        return this.isNotEmpty()
    }
}
