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
import java.math.BigDecimal

class AnySerializerTest {

    private val json = FiberyJson.json

    @Test
    fun `encodes primitive values`() {
        assertThat(encode("text")).isEqualTo("\"text\"")
        assertThat(encode(true)).isEqualTo("true")
        assertThat(encode(42)).isEqualTo("42")
        assertThat(encode(42L)).isEqualTo("42")
        assertThat(encode(1.5f)).isEqualTo("1.5")
        assertThat(encode(BigDecimal("10.25"))).isEqualTo("10.25")
    }

    @Test
    fun `encodes nested collections and keeps nulls`() {
        val value = mapOf(
            "list" to listOf(1, "two", null),
            "array" to arrayOf("a", "b"),
            "map" to mapOf("fibery/id" to null)
        )

        assertThat(encode(value))
            .isEqualTo("""{"list":[1,"two",null],"array":["a","b"],"map":{"fibery/id":null}}""")
    }

    @Test
    fun `encodes serializable objects inside collections`() {
        val value = listOf(Sample(name = "name", count = 2))

        assertThat(encode(value)).isEqualTo("""[{"name":"name","count":2}]""")
    }

    @Test
    fun `decodes primitive values`() {
        assertThat(decode("\"text\"")).isEqualTo("text")
        assertThat(decode("true")).isEqualTo(true)
        assertThat(decode("42")).isEqualTo(42L)
        assertThat(decode("1.5")).isEqualTo(1.5)
    }

    @Test
    fun `decodes strings that look like other types as strings`() {
        assertThat(decode("\"42\"")).isEqualTo("42")
        assertThat(decode("\"true\"")).isEqualTo("true")
    }

    @Test
    fun `decodes nested objects and arrays with nulls`() {
        val decoded = decode("""{"list":[1,null,{"a":"b"}],"empty":null}""")

        assertThat(decoded)
            .isEqualTo(mapOf("list" to listOf(1L, null, mapOf("a" to "b")), "empty" to null))
    }

    private fun encode(value: Any): String {
        return json.encodeToString(AnySerializer, value)
    }

    private fun decode(value: String): Any {
        return json.decodeFromString(AnySerializer, value)
    }
}
