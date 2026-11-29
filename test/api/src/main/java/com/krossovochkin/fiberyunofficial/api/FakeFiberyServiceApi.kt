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

import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandResponseDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyDocumentResponse
import com.krossovochkin.fiberyunofficial.api.dto.FiberyEntityResponseDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberySchemaResponseDto

/** Records requests and answers them with the configured data. */
class FakeFiberyServiceApi : FiberyServiceApi {

    val entityRequests = mutableListOf<List<FiberyCommandBody>>()
    val commandRequests = mutableListOf<List<FiberyCommandBody>>()
    val documentRequests = mutableListOf<String>()

    var entities: List<Map<String, Any>> = emptyList()
    var documents: Map<String, String> = emptyMap()
    var isCommandSuccess = true

    override suspend fun getSchema(body: List<FiberyCommandBody>): List<FiberySchemaResponseDto> {
        throw UnsupportedOperationException()
    }

    override suspend fun getEntities(body: List<FiberyCommandBody>): List<FiberyEntityResponseDto> {
        entityRequests.add(body)
        return listOf(FiberyEntityResponseDto(isSuccess = true, result = entities))
    }

    override suspend fun sendCommand(body: List<FiberyCommandBody>): List<FiberyCommandResponseDto> {
        commandRequests.add(body)
        return body.map { FiberyCommandResponseDto(isSuccess = isCommandSuccess) }
    }

    override suspend fun getDocument(secret: String, format: String): FiberyDocumentResponse {
        documentRequests.add(secret)
        val content = requireNotNull(documents[secret]) { "no document for $secret" }
        return FiberyDocumentResponse(content = content)
    }
}
