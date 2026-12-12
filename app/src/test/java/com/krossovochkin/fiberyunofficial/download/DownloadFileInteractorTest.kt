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

package com.krossovochkin.fiberyunofficial.download

import android.app.DownloadManager
import android.content.Context
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.auth.AuthStorage
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyFileData
import com.krossovochkin.filelist.domain.DownloadFileInteractor
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class DownloadFileInteractorTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val authStorage: AuthStorage = mock()

    @Test
    fun `enqueues a download of the file`() = runBlocking {
        whenever(authStorage.getAccount()).thenReturn("acme")
        whenever(authStorage.getToken()).thenReturn("secret-token")
        val manager = context.getSystemService<DownloadManager>()!!

        DownloadFileInteractor(context, authStorage).execute(
            FiberyFileData(
                id = "file-id",
                title = "report.pdf",
                secret = "file-secret",
                schema = typeSchema("App/File")
            )
        )

        val shadow = shadowOf(manager)
        assertThat(shadow.requestCount).isEqualTo(1)
        assertThat(shadowOf(shadow.getRequestedDownload(0)).uri.toString())
            .isEqualTo("https://acme.fibery.io/api/files/file-secret")
    }
}
