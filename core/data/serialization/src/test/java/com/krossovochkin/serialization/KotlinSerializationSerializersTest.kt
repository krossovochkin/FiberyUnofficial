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
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import java.math.BigDecimal

class KotlinSerializationSerializersTest {

    private val json = FiberyJson.json

    @Test
    fun `restores big decimal without losing precision`() {
        val value = BigDecimal("12345678901234567890.1234567890")

        val encoded = json.encodeToString(BigDecimalSerializer, value)

        assertThat(encoded).isEqualTo("\"12345678901234567890.1234567890\"")
        assertThat(json.decodeFromString(BigDecimalSerializer, encoded)).isEqualTo(value)
    }

    @Test
    fun `restores date`() {
        val value = LocalDate.of(2026, 1, 2)

        val encoded = json.encodeToString(LocalDateSerializer, value)

        assertThat(encoded).isEqualTo("\"2026-01-02\"")
        assertThat(json.decodeFromString(LocalDateSerializer, encoded)).isEqualTo(value)
    }

    @Test
    fun `restores date and time`() {
        val value = LocalDateTime.of(2026, 1, 2, 3, 4, 5)

        val encoded = json.encodeToString(LocalDateTimeSerializer, value)

        assertThat(encoded).isEqualTo("\"2026-01-02T03:04:05\"")
        assertThat(json.decodeFromString(LocalDateTimeSerializer, encoded)).isEqualTo(value)
    }
}
