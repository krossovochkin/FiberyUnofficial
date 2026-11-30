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

import android.content.Context
import android.os.SystemClock
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommand
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.api.mapper.FiberyEntityTypeMapper
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FiberyApiRepository {

    val entityUpdates: SharedFlow<String>

    suspend fun notifyEntityUpdated(entityId: String)

    suspend fun getTypeSchemas(): List<FiberyEntityTypeSchema>

    suspend fun getTypeSchema(typeName: String): FiberyEntityTypeSchema

    suspend fun getEnumValues(typeName: String): List<FieldData.EnumItemData>

    /** Forgets everything loaded from the server */
    suspend fun clearCache()
}

private const val FILE_NAME_TYPE_SCHEMAS = "type_schemas.json"

/** How long loaded type schemas are used before they are requested again */
private const val TYPE_SCHEMAS_TTL_MILLIS = 60 * 60 * 1000L

/** How long old type schemas are used after a failed request, before the next attempt */
private const val TYPE_SCHEMAS_RETRY_MILLIS = 60 * 1000L

class FiberyApiRepositoryImpl(
    private val context: Context,
    private val serializer: com.krossovochkin.serialization.Serializer,
    private val fiberyServiceApi: FiberyServiceApi,
    private val fiberyEntityTypeMapper: FiberyEntityTypeMapper,
    private val elapsedRealtime: () -> Long = { SystemClock.elapsedRealtime() }
) : FiberyApiRepository {

    private var typeSchemas: List<FiberyEntityTypeSchema> = emptyList()
    private var typeSchemasExpireAt = 0L
    private val typeSchemasMutex = Mutex()
    private val typeSchemasFile: File
        get() = File(context.cacheDir, FILE_NAME_TYPE_SCHEMAS)

    private val singleSelectValues = mutableMapOf<String, List<FieldData.EnumItemData>>()

    private val _entityUpdates = MutableSharedFlow<String>(extraBufferCapacity = 64)
    override val entityUpdates: SharedFlow<String> = _entityUpdates.asSharedFlow()

    override suspend fun notifyEntityUpdated(entityId: String) {
        _entityUpdates.emit(entityId)
    }

    override suspend fun getTypeSchemas(): List<FiberyEntityTypeSchema> {
        return typeSchemasMutex.withLock { getActualTypeSchemas() }
    }

    override suspend fun getTypeSchema(typeName: String): FiberyEntityTypeSchema {
        return typeSchemasMutex.withLock {
            findTypeSchema(getActualTypeSchemas(), typeName)
                ?: findTypeSchema(refreshTypeSchemas(), typeName)!!
        }
    }

    override suspend fun getEnumValues(typeName: String): List<FieldData.EnumItemData> {
        return if (typeName in singleSelectValues) {
            singleSelectValues[typeName]!!
        } else {
            val values = loadSingleSelectValues(typeName)
            singleSelectValues[typeName] = values
            values
        }
    }

    override suspend fun clearCache() {
        typeSchemasMutex.withLock {
            typeSchemas = emptyList()
            typeSchemasFile.delete()
            singleSelectValues.clear()
        }
    }

    private suspend fun loadSingleSelectValues(typeName: String): List<FieldData.EnumItemData> {
        return fiberyServiceApi
            .getEntities(
                listOf(
                    FiberyCommandBody(
                        command = FiberyCommand.QUERY_ENTITY.value,
                        args = FiberyCommandArgsDto(
                            query = FiberyCommandArgsQueryDto(
                                from = typeName,
                                select = listOf(
                                    FiberyApiConstants.Field.ENUM_NAME.value,
                                    FiberyApiConstants.Field.ID.value
                                ),
                                limit = FiberyApiConstants.Limit.NO_LIMIT.value
                            )
                        )
                    )
                )
            )
            .first()
            .result
            .map {
                @Suppress("UNCHECKED_CAST")
                it as Map<String, String>
            }
            .map {
                FieldData.EnumItemData(
                    id = it[FiberyApiConstants.Field.ID.value] as String,
                    title = it[FiberyApiConstants.Field.ENUM_NAME.value] as String
                )
            }
    }

    /**
     * Type schemas are requested from the server on the first access (so on every cold start) and
     * once they expire. If the request fails, previously loaded or saved schemas are used.
     */
    private suspend fun getActualTypeSchemas(): List<FiberyEntityTypeSchema> {
        if (typeSchemas.isNotEmpty() && elapsedRealtime() < typeSchemasExpireAt) {
            return typeSchemas
        }

        return try {
            refreshTypeSchemas()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val oldTypeSchemas = typeSchemas.ifEmpty { readTypeSchemas() }
            if (oldTypeSchemas.isEmpty()) {
                throw e
            }
            keepTypeSchemas(oldTypeSchemas, TYPE_SCHEMAS_RETRY_MILLIS)
        }
    }

    private suspend fun refreshTypeSchemas(): List<FiberyEntityTypeSchema> {
        val loadedTypeSchemas = loadTypeSchemas()
        // Saved copy is only a fallback, so failing to write it shouldn't fail the request
        runCatching { writeTypeSchemas(loadedTypeSchemas) }
        return keepTypeSchemas(loadedTypeSchemas, TYPE_SCHEMAS_TTL_MILLIS)
    }

    private fun keepTypeSchemas(
        schemas: List<FiberyEntityTypeSchema>,
        durationMillis: Long
    ): List<FiberyEntityTypeSchema> {
        typeSchemas = schemas
        typeSchemasExpireAt = elapsedRealtime() + durationMillis
        return schemas
    }

    private fun readTypeSchemas(): List<FiberyEntityTypeSchema> {
        val json = if (typeSchemasFile.exists()) typeSchemasFile.readText() else null
        return if (!json.isNullOrEmpty()) {
            // A corrupt or outdated file is ignored, so that schemas are loaded from the server
            runCatching { serializer.jsonToList(json, FiberyEntityTypeSchema::class.java) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }
    }

    private fun writeTypeSchemas(typeSchemas: List<FiberyEntityTypeSchema>) {
        val json = serializer.listToJson(typeSchemas, FiberyEntityTypeSchema::class.java)
        if (json.isNotEmpty()) {
            typeSchemasFile.writeText(json)
        }
    }

    private suspend fun loadTypeSchemas(): List<FiberyEntityTypeSchema> {
        return fiberyServiceApi
            .getSchema(listOf(FiberyCommandBody(command = FiberyCommand.QUERY_SCHEMA.value)))
            .first().result.fiberyTypes
            .map(fiberyEntityTypeMapper::map)
    }

    private fun findTypeSchema(
        schemas: List<FiberyEntityTypeSchema>,
        typeName: String
    ): FiberyEntityTypeSchema? {
        return schemas.find { it.name == typeName }
    }
}
