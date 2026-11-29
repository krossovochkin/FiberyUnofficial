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
package com.krossovochkin.fiberyfunofficial.test.domain

import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeMetaData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyFieldMetaData
import com.krossovochkin.fiberyunofficial.domain.FiberyFieldSchema

fun typeSchema(
    name: String,
    fields: List<FiberyFieldSchema> = emptyList(),
    isDomain: Boolean = false,
    isPrimitive: Boolean = false,
    isEnum: Boolean = false
): FiberyEntityTypeSchema {
    return FiberyEntityTypeSchema(
        name = name,
        fields = fields,
        meta = FiberyEntityTypeMetaData(
            uiColorHex = "#000000",
            isDomain = isDomain,
            isPrimitive = isPrimitive,
            isEnum = isEnum
        )
    )
}

fun fieldSchema(
    name: String,
    type: String,
    isUiTitle: Boolean = false,
    relationId: String? = null,
    isCollection: Boolean = false,
    uiOrder: Int = 0,
    numberUnit: String? = null,
    numberPrecision: Int = 0
): FiberyFieldSchema {
    return FiberyFieldSchema(
        name = name,
        type = type,
        meta = FiberyFieldMetaData(
            isUiTitle = isUiTitle,
            relationId = relationId,
            isCollection = isCollection,
            uiOrder = uiOrder,
            numberUnit = numberUnit,
            numberPrecision = numberPrecision
        )
    )
}

fun entityData(
    schema: FiberyEntityTypeSchema,
    id: String = "entity-id",
    publicId: String = "1",
    title: String = "Title"
): FiberyEntityData {
    return FiberyEntityData(
        id = id,
        publicId = publicId,
        title = title,
        schema = schema
    )
}
