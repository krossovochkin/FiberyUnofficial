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

import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** In-memory repository with the schema and select options provided by a test. */
class FakeFiberyApiRepository(
    private val typeSchemas: List<FiberyEntityTypeSchema> = emptyList(),
    private val enumValues: Map<String, List<FieldData.EnumItemData>> = emptyMap()
) : FiberyApiRepository {

    val updatedEntityIds = mutableListOf<String>()

    private val _entityUpdates = MutableSharedFlow<String>(extraBufferCapacity = 64)
    override val entityUpdates: SharedFlow<String> = _entityUpdates.asSharedFlow()

    override suspend fun notifyEntityUpdated(entityId: String) {
        updatedEntityIds.add(entityId)
        _entityUpdates.emit(entityId)
    }

    override suspend fun getTypeSchemas(): List<FiberyEntityTypeSchema> {
        return typeSchemas
    }

    override suspend fun getTypeSchema(typeName: String): FiberyEntityTypeSchema {
        return requireNotNull(typeSchemas.find { it.name == typeName }) { "unknown type $typeName" }
    }

    override suspend fun getEnumValues(typeName: String): List<FieldData.EnumItemData> {
        return requireNotNull(enumValues[typeName]) { "no options for $typeName" }
    }

    override suspend fun clearCache() {
        throw UnsupportedOperationException()
    }
}
