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

import android.content.Context
import com.krossovochkin.auth.AuthStorage
import com.krossovochkin.fiberyunofficial.api.FiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.FiberyApiRepositoryImpl
import com.krossovochkin.fiberyunofficial.api.FiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.mapper.FiberyEntityTypeMapper
import com.krossovochkin.serialization.FiberyJson
import com.krossovochkin.serialization.KotlinxSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.net.HttpURLConnection
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
object ApiModule {

    @Singleton
    @JvmStatic
    @Provides
    fun fiberyServiceApi(
        retrofit: Retrofit
    ): FiberyServiceApi {
        return retrofit.create()
    }

    @Singleton
    @JvmStatic
    @Provides
    fun fiberyApiRepository(
        @ApplicationContext context: Context,
        serializer: com.krossovochkin.serialization.Serializer,
        fiberyServiceApi: FiberyServiceApi
    ): FiberyApiRepository {
        return FiberyApiRepositoryImpl(
            fiberyServiceApi = fiberyServiceApi,
            fiberyEntityTypeMapper = FiberyEntityTypeMapper(),
            context = context,
            serializer = serializer
        )
    }

    @Singleton
    @JvmStatic
    @Provides
    fun serializer(): com.krossovochkin.serialization.Serializer {
        return KotlinxSerializer(FiberyJson.json)
    }

    @Singleton
    @JvmStatic
    @Provides
    fun retrofit(
        okHttpClient: OkHttpClient,
    ): Retrofit {
        // Use a base URL that will be intercepted and replaced dynamically
        // The actual URL is set by the auth interceptor at request time
        return Retrofit.Builder()
            .baseUrl("https://fibery.io/")
            .client(okHttpClient)
            .addConverterFactory(FiberyJson.json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Singleton
    @JvmStatic
    @Provides
    fun okHttpClient(
        authorizationInterceptor: Interceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authorizationInterceptor)
            .build()
    }

    @Singleton
    @JvmStatic
    @Provides
    fun authorizationInterceptor(
        authStorage: AuthStorage
    ): Interceptor {
        return Interceptor { chain ->
            val request = chain.request()

            // Dynamically build the correct URL with account subdomain
            val account = authStorage.getAccount()
            val originalUrl = request.url
            val newUrl = if (account != null) {
                originalUrl.newBuilder()
                    .host("$account.fibery.io")
                    .build()
            } else {
                originalUrl
            }

            val token = authStorage.getToken()
            val newRequest = request.newBuilder()
                .url(newUrl)
                .addHeader("Authorization", "Token $token")
                .addHeader("Content-Type", "application/json")
                .build()
            val response = chain.proceed(newRequest)

            if (response.code == HttpURLConnection.HTTP_UNAUTHORIZED && token != null) {
                // This is a network thread, so it can be blocked until the login is removed
                runBlocking { authStorage.expireLogin(token) }
            }
            response
        }
    }
}
