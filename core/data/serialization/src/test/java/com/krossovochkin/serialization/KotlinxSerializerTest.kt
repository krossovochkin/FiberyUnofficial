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
package com.krossovochkin.serialization

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class KotlinxSerializerTest {

    private val serializer = KotlinxSerializer()
    private val sample = Sample(name = "name", count = 2, note = "note")

    @Test
    fun `restores an object`() {
        val json = serializer.objToJson(sample, Sample::class.java)

        assertThat(serializer.jsonToObj(json, Sample::class.java)).isEqualTo(sample)
    }

    @Test
    fun `writes default values and omits nulls`() {
        val json = serializer.objToJson(Sample(name = "name"), Sample::class.java)

        assertThat(json).isEqualTo("""{"name":"name","count":0}""")
    }

    @Test
    fun `ignores unknown keys`() {
        val json = """{"name":"name","unknown":1}"""

        assertThat(serializer.jsonToObj(json, Sample::class.java)).isEqualTo(Sample(name = "name"))
    }

    @Test
    fun `returns null for empty json`() {
        assertThat(serializer.jsonToObj("", Sample::class.java)).isEqualTo(null)
    }

    @Test
    fun `returns null for invalid json`() {
        assertThat(serializer.jsonToObj("{", Sample::class.java)).isEqualTo(null)
    }

    @Test
    fun `restores a list`() {
        val json = serializer.listToJson(listOf(sample, sample), Sample::class.java)

        assertThat(serializer.jsonToList(json, Sample::class.java))
            .containsExactly(sample, sample)
    }

    @Test
    fun `fails to restore a list from invalid json`() {
        val result = runCatching { serializer.jsonToList("{", Sample::class.java) }

        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `restores a map`() {
        val map = mapOf("first" to "1", "second" to "2")

        val json = serializer.mapToJson(map, String::class.java, String::class.java)

        assertThat(serializer.jsonToMap(json, String::class.java, String::class.java)).isEqualTo(map)
    }

    @Test
    fun `restores a map with values of any type`() {
        val map = mapOf<String, Any>("text" to "value", "number" to 5L, "flag" to false)

        val json = serializer.mapToJson(map, String::class.java, Any::class.java)

        assertThat(serializer.jsonToMap(json, String::class.java, Any::class.java)).isEqualTo(map)
    }
}
