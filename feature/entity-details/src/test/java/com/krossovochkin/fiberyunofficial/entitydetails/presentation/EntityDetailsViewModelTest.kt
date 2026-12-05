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
package com.krossovochkin.fiberyunofficial.entitydetails.presentation

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.core.presentation.resources.NativeText
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityDetailsData
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.entitydetails.domain.DeleteEntityInteractor
import com.krossovochkin.fiberyunofficial.entitydetails.domain.GetEntityDetailsInteractor
import com.krossovochkin.fiberyunofficial.entitydetails.domain.ObserveEntityUpdatesInteractor
import com.krossovochkin.fiberyunofficial.navigation.EntityDetailsNavKey
import com.krossovochkin.test.core.MainDispatcherRule
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class EntityDetailsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val schema = typeSchema("App/Task")
    private val entity = entityData(schema, id = "task-id", publicId = "7", title = "Fix it")
    private val field = fieldSchema("App/Field", "fibery/text")

    private val getDetails: GetEntityDetailsInteractor = mock()
    private val delete: DeleteEntityInteractor = mock()
    private val observeUpdates: ObserveEntityUpdatesInteractor = mock()
    private val updates = MutableSharedFlow<String>()

    @Test
    fun `shows title and then fields`() = runTest {
        givenFields(FieldData.TextFieldData(title = "Notes", value = "Hello", schema = field))

        val items = viewModel().items.first()

        assertThat(items).containsExactly(
            FieldHeaderItem(title = "Fix it"),
            FieldTextItem(title = "Notes", text = "Hello")
        ).inOrder()
    }

    @Test
    fun `shows empty values as empty`() = runTest {
        givenFields(
            FieldData.TextFieldData("Text", null, field),
            FieldData.UrlFieldData("Url", null, field),
            FieldData.EmailFieldData("Email", null, field),
            FieldData.RichTextFieldData("Rich", null, field),
            FieldData.NumberFieldData("Number", null, null, 0, field),
            FieldData.CheckboxFieldData("Done", null, field),
            FieldData.RelationFieldData("Parent", null, field)
        )

        val items = viewModel().items.first().drop(1)

        assertThat(items).containsExactly(
            FieldTextItem("Text", ""),
            FieldUrlItem("Url", ""),
            FieldEmailItem("Email", ""),
            FieldRichTextItem("Rich", ""),
            FieldTextItem("Number", ""),
            FieldCheckboxItem("Done", false),
            FieldRelationItem("Parent", "", null, field)
        ).inOrder()
    }

    @Test
    fun `allows opening only filled links and relations`() = runTest {
        val related = entityData(schema, id = "other-id", title = "Other")
        givenFields(
            FieldData.UrlFieldData("Url", "https://example.com", field),
            FieldData.UrlFieldData("Empty url", null, field),
            FieldData.EmailFieldData("Email", "a@example.com", field),
            FieldData.RelationFieldData("Parent", related, field),
            FieldData.RelationFieldData("No parent", null, field)
        )

        val items = viewModel().items.first().drop(1)

        assertThat(items.filterIsInstance<FieldUrlItem>().map { it.isOpenAvailable })
            .containsExactly(true, false).inOrder()
        assertThat(items.filterIsInstance<FieldEmailItem>().map { it.isOpenAvailable })
            .containsExactly(true)
        val relations = items.filterIsInstance<FieldRelationItem>()
        assertThat(relations.map { it.entityName }).containsExactly("Other", "").inOrder()
        assertThat(relations.map { it.isOpenAvailable }).containsExactly(true, false).inOrder()
        assertThat(relations.map { it.isDeleteAvailable }).containsExactly(true, false).inOrder()
    }

    @Test
    fun `shows number with unit`() = runTest {
        givenFields(
            FieldData.NumberFieldData("Count", BigDecimal("42"), "pcs", 0, field),
            FieldData.NumberFieldData("Plain", BigDecimal("5"), null, 0, field)
        )

        val items = viewModel().items.first().drop(1)

        assertThat(items).containsExactly(
            FieldTextItem("Count", "42 pcs"),
            FieldTextItem("Plain", "5")
        ).inOrder()
    }

    @Test
    fun `shows selected options`() = runTest {
        val open = FieldData.EnumItemData("open", "Open")
        val done = FieldData.EnumItemData("done", "Done")
        val single = FieldData.SingleSelectFieldData("State", done, listOf(open, done), field)
        val noSingle = FieldData.SingleSelectFieldData("Empty state", null, listOf(open), field)
        val both = listOf(open, done)
        val multi = FieldData.MultiSelectFieldData("Tags", both, both, field)
        givenFields(single, noSingle, multi)

        val items = viewModel().items.first().drop(1)

        assertThat(items).containsExactly(
            FieldSingleSelectItem("State", "Done", listOf(open, done), field, single),
            FieldSingleSelectItem("Empty state", "", listOf(open), field, noSingle),
            FieldMultiSelectItem("Tags", "Open, Done", listOf(open, done), field, multi)
        ).inOrder()
    }

    @Test
    fun `shows checkbox and collection`() = runTest {
        givenFields(
            FieldData.CheckboxFieldData("Done", true, field),
            FieldData.CollectionFieldData("Children", 3, schema, field)
        )

        val items = viewModel().items.first().drop(1)

        assertThat(items).containsExactly(
            FieldCheckboxItem("Done", true),
            FieldCollectionItem("Children", "3", schema, field)
        ).inOrder()
    }

    @Test
    fun `provides failure of loading`() = runTest {
        val failure = IllegalStateException("failed")
        whenever(getDetails.execute(entity)).thenThrow(failure)

        val viewModel = viewModel()

        assertThat(viewModel.error.first()).isEqualTo(failure)
        assertThat(viewModel.progress.value).isFalse()
    }

    @Test
    fun `reloads if the entity is updated`() = runTest {
        givenFields()
        viewModel()

        updates.emit("task-id")

        verify(getDetails, times(2)).execute(entity)
    }

    @Test
    fun `ignores updates of other entities`() = runTest {
        givenFields()
        viewModel()

        updates.emit("other-id")

        verify(getDetails, times(1)).execute(entity)
    }

    @Test
    fun `goes back after the entity is deleted`() = runTest {
        givenFields()
        val viewModel = viewModel()

        viewModel.deleteEntity()

        verify(delete).execute(entity)
        assertThat(viewModel.navigation.first())
            .isEqualTo(EntityDetailsViewModel.EntityDetailsNavigation.Back)
    }

    @Test
    fun `stays on the screen if deleting fails`() = runTest {
        givenFields()
        val failure = IllegalStateException("failed")
        whenever(delete.execute(entity)).thenThrow(failure)
        val viewModel = viewModel()

        viewModel.deleteEntity()

        assertThat(viewModel.error.first()).isEqualTo(failure)
        assertThat(viewModel.progress.value).isFalse()
    }

    @Test
    fun `shows type and number of the entity in toolbar`() = runTest {
        givenFields()

        val toolbar = viewModel().toolbarViewState

        assertThat(toolbar.title).isEqualTo(NativeText.Simple("Task #7"))
        assertThat(toolbar.hasBackButton).isTrue()
    }

    private suspend fun givenFields(vararg fields: FieldData) {
        whenever(observeUpdates()).thenReturn(updates)
        whenever(getDetails.execute(entity)).thenReturn(
            FiberyEntityDetailsData(
                id = entity.id,
                publicId = entity.publicId,
                title = entity.title,
                fields = fields.toList(),
                schema = schema
            )
        )
    }

    private fun viewModel(): EntityDetailsViewModel {
        whenever(observeUpdates()).thenReturn(updates)
        return EntityDetailsViewModel(
            getEntityDetailsInteractor = getDetails,
            deleteEntityInteractor = delete,
            observeEntityUpdatesInteractor = observeUpdates,
            entityDetailsArgs = EntityDetailsNavKey(entity)
        )
    }
}
