package com.krossovochkin.fiberyunofficial

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.krossovochkin.fiberyunofficial.pageobjects.EntityDetailsScreen
import com.krossovochkin.fiberyunofficial.pageobjects.SingleSelectDialog
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Test

@HiltAndroidTest
class SingleSelectFieldTest : FiberyTest() {

    @Test
    fun changesSingleSelect() {
        changesValue("Single Select")
    }

    @Test
    fun changesState() {
        changesValue("State")
    }

    private fun changesValue(field: String) {
        openFullParent()
        val original = fieldValue(field)

        runRestoring(
            // an empty value can't be restored: the app has no way to clear a single select
            restore = {
                if (original.isNotEmpty() && fieldValue(field) != original) {
                    openOptions(field)
                    select(field, original)
                }
            }
        ) {
            val target = requireNotNull(openOptions(field).firstOrNull { option -> option != original }) {
                "'$field' has no value other than '$original'"
            }
            select(field, target)

            reopenFullParent()
            assertEquals(target, fieldValue(field))
        }
    }

    private fun openOptions(field: String): List<String> {
        scrollTo(EntityDetailsScreen.field(field)).performClick()
        await(SingleSelectDialog.option)
        return composeRule.onAllNodes(SingleSelectDialog.option)
            .fetchSemanticsNodes()
            .map { node -> node.config[SemanticsProperties.Text].first().text }
    }

    private fun select(field: String, value: String) {
        val option = composeRule.onNode(SingleSelectDialog.option and hasText(value))
        option.performScrollTo().performClick()
        option.assertIsSelected()
        await(SingleSelectDialog.confirmButton).performClick()
        awaitFieldValue(field, value)
    }
}
