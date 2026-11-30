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
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.ClassRule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/**
 * The DataStore behind [AuthStorage] is a process-wide singleton, so stored values survive between
 * tests. Every test sets up the state it relies on and must not expect the storage to be empty.
 */
class AuthStorageTest {

    private val encryption: EncryptionService = mock()

    @Test
    fun `is not logged in if nothing can be decrypted`() = runTest {
        whenever(encryption.decrypt(any())).thenReturn("")
        val storage = storage()

        assertThat(storage.loadLogin()).isFalse()
        assertThat(storage.getAccount()).isEqualTo(null)
        assertThat(storage.getToken()).isEqualTo(null)
    }

    @Test
    fun `rejects empty account`() = runTest {
        whenever(encryption.decrypt(any())).thenReturn("")
        val storage = storage()

        assertThat(storage.saveLogin(account = "", token = "token")).isFalse()
        assertThat(storage.getToken()).isEqualTo(null)
    }

    @Test
    fun `rejects empty token`() = runTest {
        whenever(encryption.decrypt(any())).thenReturn("")
        val storage = storage()

        assertThat(storage.saveLogin(account = "account", token = "")).isFalse()
        assertThat(storage.getAccount()).isEqualTo(null)
    }

    @Test
    fun `provides saved credentials`() = runTest {
        useReversingEncryption()
        val storage = storage()

        assertThat(storage.saveLogin(account = "account", token = "token")).isTrue()

        assertThat(storage.getAccount()).isEqualTo("account")
        assertThat(storage.getToken()).isEqualTo("token")
    }

    @Test
    fun `loads saved credentials in a new instance`() = runTest {
        useReversingEncryption()
        storage().saveLogin(account = "saved-account", token = "saved-token")

        val storage = storage()

        assertThat(storage.getAccount()).isEqualTo("saved-account")
        assertThat(storage.getToken()).isEqualTo("saved-token")
        assertThat(storage.loadLogin()).isTrue()
    }

    @Test
    fun `stores credentials encrypted`() = runTest {
        whenever(encryption.encrypt(any())).thenAnswer { it.getArgument<String>(0).reversed() }
        // Returns whatever is stored, without decrypting it
        whenever(encryption.decrypt(any())).thenAnswer { it.getArgument<String>(0) }
        storage().saveLogin(account = "account", token = "token")

        val storage = storage()

        assertThat(storage.getAccount()).isEqualTo("tnuocca")
        assertThat(storage.getToken()).isEqualTo("nekot")
    }

    @Test
    fun `removes an expired login`() = runTest {
        useReversingEncryption()
        val storage = storage()
        storage.saveLogin(account = "account", token = "token")

        storage.expireLogin("token")

        assertThat(storage.getAccount()).isEqualTo(null)
        assertThat(storage.getToken()).isEqualTo(null)
        assertThat(storage().loadLogin()).isFalse()
    }

    @Test
    fun `notifies about an expired login`() = runTest {
        useReversingEncryption()
        val storage = storage()
        storage.saveLogin(account = "account", token = "token")
        val expiration = async(start = CoroutineStart.UNDISPATCHED) {
            storage.loginExpirations.first()
        }

        storage.expireLogin("token")

        assertThat(expiration.await()).isEqualTo(Unit)
    }

    @Test
    fun `keeps login if another token is rejected`() = runTest {
        useReversingEncryption()
        val storage = storage()
        storage.saveLogin(account = "account", token = "new-token")

        storage.expireLogin("old-token")

        assertThat(storage.getToken()).isEqualTo("new-token")
        assertThat(storage().loadLogin()).isTrue()
    }

    private fun useReversingEncryption() {
        whenever(encryption.encrypt(any())).thenAnswer { it.getArgument<String>(0).reversed() }
        whenever(encryption.decrypt(any())).thenAnswer { it.getArgument<String>(0).reversed() }
    }

    private fun storage(): AuthStorage {
        val context: Context = mock()
        whenever(context.applicationContext).thenReturn(context)
        whenever(context.filesDir).thenReturn(filesDir.root)
        return AuthStorage(context, encryption)
    }

    companion object {
        @ClassRule
        @JvmField
        val filesDir = TemporaryFolder()
    }
}
