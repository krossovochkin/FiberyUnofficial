package com.krossovochkin.fiberyunofficial

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.krossovochkin.fiberyunofficial.pageobjects.EntityDetailsScreen
import com.krossovochkin.fiberyunofficial.pageobjects.MultiSelectDialog
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val FIELD = "Multi Select"

@HiltAndroidTest
class MultiSelectFieldTest : FiberyTest() {

    @Test
    fun changesSelection() {
        openFullParent()
        val options = openOptions()
        val original = options.checked()
        // adds one option and removes another one, whenever the current selection allows both
        val added = options.keys.firstOrNull { title -> title !in original }
        val removed = original.firstOrNull()
        val target = original - setOfNotNull(removed) + setOfNotNull(added)

        runRestoring(restore = { select(openOptions(), original) }) {
            select(options, target)

            reopenFullParent()
            assertEquals(valueText(options, target), fieldValue(FIELD))
            assertEquals(target, openOptions().checked())
        }
    }

    @Test
    fun cancelKeepsSelection() {
        openFullParent()
        val options = openOptions()
        val original = options.checked()

        runRestoring(restore = { select(openOptions(), original) }) {
            toggle(options.keys.first())
            await(MultiSelectDialog.cancelButton).performClick()
            awaitFieldValue(FIELD, valueText(options, original))

            reopenFullParent()
            assertEquals(options, openOptions())
        }
    }

    /** Opens the picker and returns whether each of its options is checked. */
    private fun openOptions(): Map<String, Boolean> {
        scrollTo(EntityDetailsScreen.field(FIELD)).performClick()
        await(MultiSelectDialog.option)
        return readOptions()
    }

    private fun readOptions(): Map<String, Boolean> =
        composeRule.onAllNodes(MultiSelectDialog.option)
            .fetchSemanticsNodes()
            .associate { node ->
                val title = node.config[SemanticsProperties.Text].first().text
                title to (node.config[SemanticsProperties.ToggleableState] == ToggleableState.On)
            }

    private fun toggle(title: String) {
        composeRule.onNode(MultiSelectDialog.option and hasText(title))
            .performScrollTo()
            .performClick()
    }

    /** With the picker open, checks exactly the [target] options and saves. */
    private fun select(options: Map<String, Boolean>, target: Set<String>) {
        options.forEach { (title, isChecked) ->
            val shouldBeChecked = title in target
            if (isChecked != shouldBeChecked) {
                toggle(title)
            }
        }
        assertEquals(target, readOptions().checked())

        await(MultiSelectDialog.confirmButton).performClick()
        awaitFieldValue(FIELD, valueText(options, target))
    }

    private fun Map<String, Boolean>.checked(): Set<String> = filterValues { it }.keys

    /** The details list the selected values in the order of the picker. */
    private fun valueText(options: Map<String, Boolean>, selected: Set<String>): String =
        options.keys.filter { title -> title in selected }.joinToString(separator = ", ")
}
