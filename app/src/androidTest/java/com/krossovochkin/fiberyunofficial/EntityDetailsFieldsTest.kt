package com.krossovochkin.fiberyunofficial

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.format.FormatStyle
import java.math.BigDecimal
import java.text.DecimalFormat

private const val DATE_TIME = """.*\d{4}.*\d{1,2}:\d{2}.*"""
private const val ANY = ".*"

@HiltAndroidTest
class EntityDetailsFieldsTest : FiberyTest() {

    // formats are checked instead of exact values for the fields which are edited by the app or its tests,
    // and for the ones whose values are not known
    private val expectedFormats = mapOf(
        "Modification Date" to DATE_TIME,
        "State" to ANY,
        "URL" to ANY,
        "Email" to ANY,
        "Single Select" to ANY,
        "Multi Select" to ANY,
        "Child" to ANY,
        "Child Lookup Name" to ANY,
    )

    @Test
    fun displaysAllFields() {
        openFullParent()

        val wrongValues = expectedValues().mapNotNull { (field, expected) ->
            val value = fieldValue(field)
            "$field: '$value' instead of '$expected'".takeUnless { value == expected }
        }
        val wrongFormats = expectedFormats.mapNotNull { (field, format) ->
            val value = fieldValue(field)
            "$field: '$value'".takeUnless { Regex(format).matches(value) }
        }
        assertEquals("Unexpected field values", emptyList<String>(), wrongValues + wrongFormats)

        scrollTo(hasText("Checkbox")).assertIsOn()
        // the content is rendered by a TextView, so only the title is checked
        scrollTo(hasText("Rich Text")).assertIsDisplayed()
    }

    private fun expectedValues(): Map<String, String> = mapOf(
        "Creation Date" to dateTime("2020-03-22T07:11:47"),
        "References" to "0",
        "Text" to "Some text",
        "Number Int With Unit" to "4 %",
        "Number Decimal Without Unit" to DecimalFormat(".000").format(BigDecimal("4.5")),
        "Date no start End no time" to date("2020-03-20"),
        "Date with start end and time" to
            "${dateTime("2020-03-09T22:30:00")} — ${dateTime("2020-03-20T00:00:01")}",
        "Children" to "2",
        "Children many To Many" to "4",
        "Formula" to "18",
        "Files" to "2",
        "Assignees" to "1",
        "Avatars" to "0",
        "Comments" to "3",
        "Date with start End" to "${date("2020-03-20")} — ${date("2020-03-25")}",
    )

    private fun date(isoDate: String): String =
        LocalDate.parse(isoDate)
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

    private fun dateTime(isoDateTime: String): String =
        LocalDateTime.parse(isoDateTime)
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM))
}
