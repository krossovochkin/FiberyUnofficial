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
import com.krossovochkin.fiberyunofficial.api.dto.FiberySchemaResultDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyTypeDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyTypeMetaDto
import kotlinx.coroutines.CompletableDeferred

/**
 * Local to this module: depending on `:test:api` from here would make the module depend on itself.
 */
class FakeSchemaServiceApi : FiberyServiceApi {

    val schemaRequests = mutableListOf<List<FiberyCommandBody>>()
    val entityRequests = mutableListOf<List<FiberyCommandBody>>()

    var typeNames: List<String> = emptyList()
    var entities: List<Map<String, Any>> = emptyList()
    var schemaError: Exception? = null
    var schemaGate: CompletableDeferred<Unit>? = null

    override suspend fun getSchema(body: List<FiberyCommandBody>): List<FiberySchemaResponseDto> {
        schemaRequests.add(body)
        schemaGate?.await()
        schemaError?.let { throw it }
        val types = typeNames.map { name ->
            FiberyTypeDto(name = name, meta = FiberyTypeMetaDto(), fields = emptyList())
        }
        return listOf(
            FiberySchemaResponseDto(isSuccess = true, result = FiberySchemaResultDto(types))
        )
    }

    override suspend fun getEntities(body: List<FiberyCommandBody>): List<FiberyEntityResponseDto> {
        entityRequests.add(body)
        return listOf(FiberyEntityResponseDto(isSuccess = true, result = entities))
    }

    override suspend fun sendCommand(body: List<FiberyCommandBody>): List<FiberyCommandResponseDto> {
        throw UnsupportedOperationException()
    }

    override suspend fun getDocument(secret: String, format: String): FiberyDocumentResponse {
        throw UnsupportedOperationException()
    }
}
