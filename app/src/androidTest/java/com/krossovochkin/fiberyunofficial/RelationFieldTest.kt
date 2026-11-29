package com.krossovochkin.fiberyunofficial

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.krossovochkin.fiberyunofficial.pageobjects.EntityDetailsScreen
import com.krossovochkin.fiberyunofficial.pageobjects.EntityPickerScreen
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val FIELD = "Child"

@HiltAndroidTest
class RelationFieldTest : FiberyTest() {

    @Test
    fun changesRelation() {
        restoringChild { original ->
            clearChild()
            val target = setOtherChild(excluded = original)

            reopenFullParent()
            assertEquals(target, fieldValue(FIELD))
        }
    }

    @Test
    fun clearsRelation() {
        restoringChild { original ->
            if (original.isEmpty()) {
                setOtherChild(excluded = original)
            }
            clearChild()

            reopenFullParent()
            assertEquals("", fieldValue(FIELD))
        }
    }

    private fun restoringChild(block: (original: String) -> Unit) {
        openFullParent()
        val original = fieldValue(FIELD)

        runRestoring(
            restore = {
                if (fieldValue(FIELD) != original) {
                    clearChild()
                    if (original.isNotEmpty()) {
                        setChild(original)
                    }
                }
            }
        ) {
            block(original)
        }
    }

    private fun clearChild() {
        if (fieldValue(FIELD).isEmpty()) return

        composeRule.onNode(EntityDetailsScreen.clearButton(FIELD)).performClick()
        awaitFieldValue(FIELD, "")
    }

    /** Picks the first entity which is not [excluded] and returns its title. */
    private fun setOtherChild(excluded: String): String {
        openPicker()
        await(EntityPickerScreen.item)
        val titles = composeRule.onAllNodes(EntityPickerScreen.item)
            .fetchSemanticsNodes()
            .map { node -> node.config[SemanticsProperties.Text].first().text }
        val target = requireNotNull(titles.firstOrNull { title -> title != excluded }) {
            "no entity to pick other than '$excluded'"
        }

        composeRule.onAllNodes(EntityPickerScreen.item and hasText(target)).onFirst().performClick()
        awaitFieldValue(FIELD, target)
        return target
    }

    private fun setChild(title: String) {
        openPicker()
        await(EntityPickerScreen.searchField).performTextInput(title)
        await(EntityPickerScreen.item and hasText(title)).performClick()
        awaitFieldValue(FIELD, title)
    }

    /** Must be called only when the field is empty, otherwise the click opens the related entity. */
    private fun openPicker() {
        scrollTo(EntityDetailsScreen.field(FIELD)).performClick()
        await(EntityPickerScreen.searchField)
        composeRule.waitForIdle()
    }
}
