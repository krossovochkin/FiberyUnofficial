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
package com.krossovochkin.commentlist.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyServiceApi
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.threeten.bp.LocalDateTime

class GetCommentListInteractorTest {

    private val commentType = typeSchema("comments/comment")
    private val parentEntityData = ParentEntityData(
        fieldSchema = fieldSchema("comments/comments", "comments/comment", isCollection = true),
        parentEntity = entityData(typeSchema("App/Parent"), id = "parent-id")
    )

    private val api = FakeFiberyServiceApi()
    private val interactor = GetCommentListInteractor(fiberyServiceApi = api)

    @Test
    fun `requests a page of comments of the parent`() = runTest {
        api.entities = listOf(mapOf("comments/comments" to emptyList<Any>()))

        loadComments()

        val expectedRequest = FiberyCommandBody(
            command = "fibery.entity/query",
            args = FiberyCommandArgsDto(
                query = FiberyCommandArgsQueryDto(
                    from = "App/Parent",
                    select = mapOf(
                        "comments/comments" to FiberyCommandArgsQueryDto(
                            from = "comments/comments",
                            select = mapOf(
                                "fibery/id" to listOf("fibery/id"),
                                "fibery/public-id" to listOf("fibery/public-id"),
                                "fibery/creation-date" to listOf("fibery/creation-date"),
                                "comment/document-secret" to listOf("comment/document-secret"),
                                "comment/author" to listOf("comment/author", "user/name")
                            ),
                            offset = 20,
                            limit = 10
                        )
                    ),
                    where = listOf("=", listOf("fibery/id"), "\$id"),
                    limit = 1
                ),
                params = mapOf("\$id" to "parent-id")
            )
        )
        assertThat(api.entityRequests).isEqualTo(listOf(listOf(expectedRequest)))
    }

    @Test
    fun `returns comments with id, author, date and text`() = runTest {
        api.documents = mapOf("secret" to "Comment text")
        api.entities = listOf(
            mapOf(
                "comments/comments" to listOf(
                    mapOf(
                        "fibery/id" to "comment-id",
                        "fibery/public-id" to "3",
                        "fibery/creation-date" to "2026-01-02T03:04:05.000Z",
                        "comment/document-secret" to "secret",
                        "comment/author" to "Alice"
                    )
                )
            )
        )

        val comment = loadComments().single()

        assertThat(comment.id).isEqualTo("comment-id")
        assertThat(comment.authorName).isEqualTo("Alice")
        assertThat(comment.text).isEqualTo("Comment text")
        assertThat(comment.createDate).isEqualTo(LocalDateTime.of(2026, 1, 2, 3, 4, 5))
        assertThat(comment.schema).isEqualTo(commentType)
    }

    private suspend fun loadComments() = interactor.execute(
        entityType = commentType,
        parentEntityData = parentEntityData,
        offset = 20,
        pageSize = 10
    )
}
