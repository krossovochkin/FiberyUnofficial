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
package com.krossovochkin.fiberyunofficial.ui.paging

import androidx.lifecycle.ViewModel
import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import com.krossovochkin.test.core.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class PaginatedListViewModelDelegateTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private data class TestItem(val value: Int) : ListItem

    private val requests = mutableListOf<Pair<Int, Int>>()

    private fun delegate(
        total: Int,
        pageSize: Int = PAGE_SIZE,
        failWith: Exception? = null
    ) = PaginatedListViewModelDelegate<Int>(
        viewModel = object : ViewModel() {},
        pageSize = pageSize,
        loadPage = { offset, size ->
            requests += offset to size
            failWith?.let { throw it }
            (offset until minOf(offset + size, total)).toList()
        },
        mapper = { TestItem(it) }
    )

    @Test
    fun `loads first page from offset zero and maps items`() = runTest {
        val items = delegate(total = TOTAL).items.asSnapshot()

        assertThat(requests.first().first).isEqualTo(0)
        assertThat(items.take(PAGE_SIZE)).containsExactly(
            TestItem(0),
            TestItem(1),
            TestItem(2),
            TestItem(3),
            TestItem(4)
        ).inOrder()
    }

    @Test
    fun `short first page is the whole list`() = runTest {
        val items = delegate(total = 3).items.asSnapshot()

        assertThat(items).containsExactly(TestItem(0), TestItem(1), TestItem(2)).inOrder()
        assertThat(requests).hasSize(1)
    }

    @Test
    fun `empty list has no items`() = runTest {
        val items = delegate(total = 0).items.asSnapshot()

        assertThat(items).isEmpty()
    }

    @Test
    fun `scrolling to the end loads all pages with growing offset`() = runTest {
        val items = delegate(total = TOTAL).items.asSnapshot {
            appendScrollWhile { (it as TestItem).value < TOTAL - 1 }
        }

        assertThat(items.map { (it as TestItem).value }).isEqualTo((0 until TOTAL).toList())
        val offsets = requests.map { it.first }
        assertThat(offsets).isInOrder()
        assertThat(offsets.distinct()).isEqualTo(offsets)
    }

    @Test
    fun `load failure is surfaced as an error`() = runTest {
        val result = runCatching {
            delegate(total = TOTAL, failWith = IllegalStateException("boom")).items.asSnapshot()
        }

        assertThat(result.isFailure).isTrue()
        val messages = generateSequence(result.exceptionOrNull()) { it.cause }.map { it.message }
        assertThat(messages.toList()).contains("boom")
    }

    private companion object {
        const val PAGE_SIZE = 5
        const val TOTAL = 40
    }
}
