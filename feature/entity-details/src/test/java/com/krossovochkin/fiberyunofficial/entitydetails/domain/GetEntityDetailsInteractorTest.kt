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
package com.krossovochkin.fiberyunofficial.entitydetails.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityDetailsData
import com.krossovochkin.fiberyunofficial.domain.FiberyFieldSchema
import com.krossovochkin.fiberyunofficial.domain.FieldData
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import java.math.BigDecimal

private val PRIMITIVE_TYPES = listOf(
    "fibery/uuid",
    "fibery/text",
    "fibery/url",
    "fibery/email",
    "fibery/int",
    "fibery/decimal",
    "fibery/bool",
    "fibery/date",
    "fibery/date-time",
    "fibery/date-range",
    "fibery/date-time-range",
    "fibery/location"
)

class GetEntityDetailsInteractorTest {

    private val idField = fieldSchema("fibery/id", "fibery/uuid")
    private val publicIdField = fieldSchema("fibery/public-id", "fibery/text")
    private val titleField = fieldSchema("App/Name", "fibery/text", isUiTitle = true)

    private val userType = typeSchema(
        name = "App/User",
        fields = listOf(fieldSchema("App/User Name", "fibery/text", isUiTitle = true)),
        isDomain = true
    )
    private val taskType = typeSchema(name = "App/Task", isDomain = true)

    private val openState = FieldData.EnumItemData(id = "open-id", title = "Open")
    private val doneState = FieldData.EnumItemData(id = "done-id", title = "Done")
    private val firstTag = FieldData.EnumItemData(id = "first-id", title = "First")
    private val secondTag = FieldData.EnumItemData(id = "second-id", title = "Second")
    private val thirdTag = FieldData.EnumItemData(id = "third-id", title = "Third")

    private val otherTypes = PRIMITIVE_TYPES.map { typeSchema(name = it, isPrimitive = true) } +
        listOf(
            userType,
            taskType,
            typeSchema(name = "App/State", isEnum = true),
            typeSchema(name = "App/Tag", isEnum = true),
            typeSchema(name = "Collaboration~Documents/Document"),
            typeSchema(name = "documents/document", isDomain = true),
            typeSchema(name = "whiteboards/whiteboard", isDomain = true)
        )

    private val api = FakeFiberyServiceApi()
    private val repository = FakeFiberyApiRepository(
        typeSchemas = otherTypes,
        enumValues = mapOf(
            "App/State" to listOf(openState, doneState),
            "App/Tag" to listOf(firstTag, secondTag, thirdTag)
        )
    )
    private val interactor = GetEntityDetailsInteractor(
        fiberyServiceApi = api,
        fiberyApiRepository = repository
    )

    @Test
    fun `queries every kind of field in its own shape`() = runTest {
        val fields = listOf(
            fieldSchema("App/State", "App/State", relationId = "state"),
            fieldSchema("App/Owner", "App/User", relationId = "owner"),
            fieldSchema("App/Tasks", "App/Task", relationId = "tasks", isCollection = true),
            fieldSchema("App/Notes", "Collaboration~Documents/Document"),
            fieldSchema("App/Tags", "App/Tag", relationId = "tags", isCollection = true),
            fieldSchema("documents/documents", "documents/document", isCollection = true),
            fieldSchema("whiteboards/whiteboards", "whiteboards/whiteboard", isCollection = true)
        )

        loadDetails(fields)

        val expectedSelect = listOf(
            "fibery/id",
            "fibery/public-id",
            "App/Name",
            mapOf("App/State" to listOf("fibery/id", "enum/name")),
            mapOf("App/Owner" to listOf("fibery/id", "fibery/public-id", "App/User Name")),
            mapOf("App/Tasks_collectionCount" to listOf("q/count", listOf("App/Tasks", "fibery/id"))),
            mapOf("App/Notes" to listOf("Collaboration~Documents/secret")),
            mapOf("App/Tags" to FiberyCommandArgsQueryDto(select = listOf("fibery/id"), limit = 100))
        )
        val expectedRequest = FiberyCommandBody(
            command = "fibery.entity/query",
            args = FiberyCommandArgsDto(
                query = FiberyCommandArgsQueryDto(
                    from = "App/Parent",
                    select = expectedSelect,
                    where = listOf("=", listOf("fibery/id"), "\$id"),
                    limit = 1
                ),
                params = mapOf("\$id" to "entity-id")
            )
        )
        assertThat(api.entityRequests).isEqualTo(listOf(listOf(expectedRequest)))
    }

    @Test
    fun `returns id, title and public id of the entity`() = runTest {
        val details = loadDetails(emptyList())

        assertThat(details.id).isEqualTo("entity-id")
        assertThat(details.publicId).isEqualTo("1")
        assertThat(details.title).isEqualTo("Loaded title")
        assertThat(details.fields).isEmpty()
    }

    @Test
    fun `fails if title is missing`() = runTest {
        api.entities = listOf(mapOf("fibery/id" to "entity-id", "fibery/public-id" to "1"))
        val schema = typeSchema("App/Parent", listOf(idField, publicIdField, titleField))

        val result = runCatching { interactor.execute(entityData(schema)) }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `maps text, url and email fields`() = runTest {
        val text = fieldSchema("App/Text", "fibery/text")
        val url = fieldSchema("App/Url", "fibery/url")
        val email = fieldSchema("App/Email", "fibery/email")

        val details = loadDetails(
            listOf(text, url, email),
            "App/Text" to "Some text",
            "App/Url" to "https://fibery.io",
            "App/Email" to "user@example.com"
        )

        assertThat(details.fields).containsExactly(
            FieldData.TextFieldData("Text", "Some text", text),
            FieldData.UrlFieldData("Url", "https://fibery.io", url),
            FieldData.EmailFieldData("Email", "user@example.com", email)
        ).inOrder()
    }

    @Test
    fun `maps decimal field with its unit and precision`() = runTest {
        val field = fieldSchema("App/Price", "fibery/decimal", numberUnit = "USD", numberPrecision = 2)

        val details = loadDetails(listOf(field), "App/Price" to 1.5)

        assertThat(details.fields).containsExactly(
            FieldData.NumberFieldData("Price", BigDecimal("1.5"), "USD", 2, field)
        )
    }

    @Test
    fun `ignores precision of integer field`() = runTest {
        val field = fieldSchema("App/Count", "fibery/int", numberPrecision = 1)

        val details = loadDetails(listOf(field), "App/Count" to 12L)

        assertThat(details.fields).containsExactly(
            FieldData.NumberFieldData("Count", BigDecimal("12"), null, 0, field)
        )
    }

    @Test
    fun `maps checkbox field`() = runTest {
        val field = fieldSchema("App/Done", "fibery/bool")

        val details = loadDetails(listOf(field), "App/Done" to true)

        assertThat(details.fields).containsExactly(FieldData.CheckboxFieldData("Done", true, field))
    }

    @Test
    fun `maps date and date-time fields`() = runTest {
        val date = fieldSchema("App/Date", "fibery/date")
        val dateTime = fieldSchema("App/Time", "fibery/date-time")

        val details = loadDetails(
            listOf(date, dateTime),
            "App/Date" to "2026-01-02",
            "App/Time" to "2026-01-02T03:04:05.000Z"
        )

        assertThat(details.fields).containsExactly(
            FieldData.DateFieldData("Date", LocalDate.of(2026, 1, 2), date),
            FieldData.DateTimeFieldData("Time", LocalDateTime.of(2026, 1, 2, 3, 4, 5), dateTime)
        ).inOrder()
    }

    @Test
    fun `maps date range and date-time range fields`() = runTest {
        val dates = fieldSchema("App/Dates", "fibery/date-range")
        val times = fieldSchema("App/Times", "fibery/date-time-range")

        val details = loadDetails(
            listOf(dates, times),
            "App/Dates" to mapOf("start" to "2026-01-02", "end" to "2026-02-03"),
            "App/Times" to mapOf(
                "start" to "2026-01-02T03:04:05.000Z",
                "end" to "2026-02-03T04:05:06.000Z"
            )
        )

        assertThat(details.fields).containsExactly(
            FieldData.DateRangeFieldData(
                "Dates",
                LocalDate.of(2026, 1, 2),
                LocalDate.of(2026, 2, 3),
                dates
            ),
            FieldData.DateTimeRangeFieldData(
                "Times",
                LocalDateTime.of(2026, 1, 2, 3, 4, 5),
                LocalDateTime.of(2026, 2, 3, 4, 5, 6),
                times
            )
        ).inOrder()
    }

    @Test
    fun `maps empty primitive fields to null values`() = runTest {
        val text = fieldSchema("App/Text", "fibery/text")
        val number = fieldSchema("App/Number", "fibery/int")
        val checkbox = fieldSchema("App/Done", "fibery/bool")
        val date = fieldSchema("App/Date", "fibery/date")
        val dateTime = fieldSchema("App/Time", "fibery/date-time")
        val dates = fieldSchema("App/Dates", "fibery/date-range")
        val times = fieldSchema("App/Times", "fibery/date-time-range")
        val fields = listOf(text, number, checkbox, date, dateTime, dates, times)

        val details = loadDetails(fields, *fields.map { it.name to null }.toTypedArray())

        assertThat(details.fields).containsExactly(
            FieldData.TextFieldData("Text", null, text),
            FieldData.NumberFieldData("Number", null, null, 0, number),
            FieldData.CheckboxFieldData("Done", null, checkbox),
            FieldData.DateFieldData("Date", null, date),
            FieldData.DateTimeFieldData("Time", null, dateTime),
            FieldData.DateRangeFieldData("Dates", null, null, dates),
            FieldData.DateTimeRangeFieldData("Times", null, null, times)
        ).inOrder()
    }

    @Test
    fun `loads content of rich text field`() = runTest {
        val field = fieldSchema("App/Notes", "Collaboration~Documents/Document")
        api.documents = mapOf("secret" to "# Notes")

        val details = loadDetails(
            listOf(field),
            "App/Notes" to mapOf("Collaboration~Documents/secret" to "secret")
        )

        assertThat(details.fields).containsExactly(FieldData.RichTextFieldData("Notes", "# Notes", field))
        assertThat(api.documentRequests).containsExactly("secret")
    }

    @Test
    fun `leaves rich text empty if its document cannot be loaded`() = runTest {
        val field = fieldSchema("App/Notes", "Collaboration~Documents/Document")

        val details = loadDetails(
            listOf(field),
            "App/Notes" to mapOf("Collaboration~Documents/secret" to "unknown")
        )

        assertThat(details.fields).containsExactly(FieldData.RichTextFieldData("Notes", "", field))
    }

    @Test
    fun `fails if rich text has no document secret`() = runTest {
        val field = fieldSchema("App/Notes", "Collaboration~Documents/Document")

        val result = runCatching {
            loadDetails(listOf(field), "App/Notes" to emptyMap<String, Any>())
        }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `maps selected option of single select field`() = runTest {
        val field = fieldSchema("App/State", "App/State", relationId = "state")

        val details = loadDetails(
            listOf(field),
            "App/State" to mapOf("fibery/id" to "done-id", "enum/name" to "Done")
        )

        assertThat(details.fields).containsExactly(
            FieldData.SingleSelectFieldData("State", doneState, listOf(openState, doneState), field)
        )
    }

    @Test
    fun `maps empty single select field`() = runTest {
        val field = fieldSchema("App/State", "App/State", relationId = "state")

        val details = loadDetails(listOf(field), "App/State" to null)

        assertThat(details.fields).containsExactly(
            FieldData.SingleSelectFieldData("State", null, listOf(openState, doneState), field)
        )
    }

    @Test
    fun `lists selected options of multi select field in the order of options`() = runTest {
        val field = fieldSchema("App/Tags", "App/Tag", relationId = "tags", isCollection = true)

        val details = loadDetails(
            listOf(field),
            "App/Tags" to listOf(mapOf("fibery/id" to "third-id"), mapOf("fibery/id" to "first-id"))
        )

        assertThat(details.fields).containsExactly(
            FieldData.MultiSelectFieldData(
                "Tags",
                listOf(firstTag, thirdTag),
                listOf(firstTag, secondTag, thirdTag),
                field
            )
        )
    }

    @Test
    fun `maps empty multi select field`() = runTest {
        val field = fieldSchema("App/Tags", "App/Tag", relationId = "tags", isCollection = true)

        val details = loadDetails(listOf(field), "App/Tags" to null)

        assertThat(details.fields).containsExactly(
            FieldData.MultiSelectFieldData(
                "Tags",
                emptyList(),
                listOf(firstTag, secondTag, thirdTag),
                field
            )
        )
    }

    @Test
    fun `maps related entity of to-one relation field`() = runTest {
        val field = fieldSchema("App/Owner", "App/User", relationId = "owner")

        val details = loadDetails(
            listOf(field),
            "App/Owner" to mapOf(
                "fibery/id" to "user-id",
                "fibery/public-id" to "7",
                "App/User Name" to "Alice"
            )
        )

        assertThat(details.fields).containsExactly(
            FieldData.RelationFieldData(
                "Owner",
                entityData(userType, id = "user-id", publicId = "7", title = "Alice"),
                field
            )
        )
    }

    @Test
    fun `maps empty to-one relation field`() = runTest {
        val field = fieldSchema("App/Owner", "App/User", relationId = "owner")

        val details = loadDetails(listOf(field), "App/Owner" to null)

        assertThat(details.fields).containsExactly(FieldData.RelationFieldData("Owner", null, field))
    }

    @Test
    fun `maps count of to-many relation field`() = runTest {
        val field = fieldSchema("App/Tasks", "App/Task", relationId = "tasks", isCollection = true)

        val details = loadDetails(listOf(field), "App/Tasks_collectionCount" to 3L)

        assertThat(details.fields).containsExactly(
            FieldData.CollectionFieldData("Tasks", 3, taskType, field)
        )
    }

    @Test
    fun `treats missing count of to-many relation field as zero`() = runTest {
        val field = fieldSchema("App/Tasks", "App/Task", relationId = "tasks", isCollection = true)

        val details = loadDetails(listOf(field), "App/Tasks_collectionCount" to null)

        assertThat(details.fields).containsExactly(
            FieldData.CollectionFieldData("Tasks", 0, taskType, field)
        )
    }

    @Test
    fun `orders fields as defined by the schema`() = runTest {
        val last = fieldSchema("App/Last", "fibery/text", uiOrder = 2)
        val first = fieldSchema("App/First", "fibery/text", uiOrder = 1)

        val details = loadDetails(listOf(last, first), "App/Last" to "b", "App/First" to "a")

        assertThat(details.fields.map { it.schema }).containsExactly(first, last).inOrder()
    }

    @Test
    fun `skips fields of unsupported type`() = runTest {
        val field = fieldSchema("App/Location", "fibery/location")

        val details = loadDetails(listOf(field), "App/Location" to "somewhere")

        assertThat(details.fields).isEmpty()
    }

    /** Loads details of an entity which, besides id and title, has the given fields and values. */
    private suspend fun loadDetails(
        fields: List<FiberyFieldSchema>,
        vararg values: Pair<String, Any?>
    ): FiberyEntityDetailsData {
        val allValues = mapOf(
            "fibery/id" to "entity-id",
            "fibery/public-id" to "1",
            "App/Name" to "Loaded title"
        ) + values

        // the server sends null for empty fields, which the declared map type doesn't express
        @Suppress("UNCHECKED_CAST")
        val result = allValues as Map<String, Any>
        api.entities = listOf(result)

        val schema = typeSchema("App/Parent", listOf(idField, publicIdField, titleField) + fields)
        return interactor.execute(entityData(schema))
    }
}
