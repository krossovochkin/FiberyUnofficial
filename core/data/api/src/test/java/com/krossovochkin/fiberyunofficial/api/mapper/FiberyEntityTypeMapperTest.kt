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
package com.krossovochkin.fiberyunofficial.api.mapper

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyunofficial.api.dto.FiberyFieldDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyFieldMetaDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyTypeDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyTypeMetaDto
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeMetaData
import org.junit.Test

class FiberyEntityTypeMapperTest {

    private val mapper = FiberyEntityTypeMapper()

    @Test
    fun `maps type with all metadata`() {
        val dto = FiberyTypeDto(
            name = "App/Task",
            meta = FiberyTypeMetaDto(
                isDomain = true,
                uiColorHex = "#123456",
                isPrimitive = true,
                isEnum = true
            ),
            fields = emptyList()
        )

        assertThat(mapper.map(dto).meta).isEqualTo(
            FiberyEntityTypeMetaData(
                uiColorHex = "#123456",
                isDomain = true,
                isPrimitive = true,
                isEnum = true
            )
        )
    }

    @Test
    fun `uses defaults for missing type metadata`() {
        val dto = FiberyTypeDto(name = "App/Task", meta = FiberyTypeMetaDto(), fields = emptyList())

        assertThat(mapper.map(dto).meta).isEqualTo(
            FiberyEntityTypeMetaData(
                uiColorHex = "#00FFFFFF",
                isDomain = false,
                isPrimitive = false,
                isEnum = false
            )
        )
    }

    @Test
    fun `maps fields in order with all metadata`() {
        val dto = typeDto(
            FiberyFieldDto(
                name = "App/Name",
                type = "fibery/text",
                meta = FiberyFieldMetaDto(isUiTitle = true)
            ),
            FiberyFieldDto(
                name = "App/Items",
                type = "App/Item",
                meta = FiberyFieldMetaDto(
                    isCollection = true,
                    relationId = "relation",
                    uiOrder = 3,
                    numberUnit = "kg",
                    numberPrecision = 2
                )
            )
        )

        assertThat(mapper.map(dto).fields).containsExactly(
            fieldSchema("App/Name", "fibery/text", isUiTitle = true),
            fieldSchema(
                name = "App/Items",
                type = "App/Item",
                relationId = "relation",
                isCollection = true,
                uiOrder = 3,
                numberUnit = "kg",
                numberPrecision = 2
            )
        ).inOrder()
    }

    @Test
    fun `uses defaults for missing field metadata`() {
        val dto = typeDto(
            FiberyFieldDto(name = "App/Count", type = "fibery/int", meta = FiberyFieldMetaDto())
        )

        assertThat(mapper.map(dto).fields).containsExactly(fieldSchema("App/Count", "fibery/int"))
    }

    @Test
    fun `keeps type name`() {
        assertThat(mapper.map(typeDto()).name).isEqualTo("App/Task")
    }

    private fun typeDto(vararg fields: FiberyFieldDto) = FiberyTypeDto(
        name = "App/Task",
        meta = FiberyTypeMetaDto(),
        fields = fields.toList()
    )
}
