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
package com.krossovochkin.fiberyunofficial.api

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandArgsQueryDto
import com.krossovochkin.fiberyunofficial.api.dto.FiberyCommandBody
import com.krossovochkin.fiberyunofficial.api.mapper.FiberyEntityTypeMapper
import com.krossovochkin.serialization.FiberyJson
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

/** Calls the API through Retrofit and checks what goes over the wire. Nothing is sent to network. */
class FiberyServiceApiTest {

    private val requests = mutableListOf<Request>()
    private var responseJson = ""

    private val respond = Interceptor { chain ->
        requests.add(chain.request())
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(responseJson.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private val api: FiberyServiceApi = Retrofit.Builder()
        .baseUrl("https://account.fibery.io/")
        .client(OkHttpClient.Builder().addInterceptor(respond).build())
        .addConverterFactory(FiberyJson.json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()

    @Test
    fun `requests and parses schema`() = runTest {
        responseJson = """
            [{"success":true,"result":{"fibery/version":1,"fibery/types":[{
                "fibery/name":"App/Task",
                "fibery/id":"type-id",
                "fibery/meta":{"fibery/domain?":true,"ui/color":"#123456","unknown":1},
                "fibery/fields":[{
                    "fibery/name":"App/Name",
                    "fibery/type":"fibery/text",
                    "fibery/meta":{"ui/title?":true,"ui/object-editor-order":2}
                }]
            }]}}]
        """.trimIndent()

        val response = api.getSchema(listOf(FiberyCommandBody(command = "fibery.schema/query")))

        val type = FiberyEntityTypeMapper().map(response.single().result.fiberyTypes.single())
        assertThat(type.name).isEqualTo("App/Task")
        assertThat(type.meta.isDomain).isTrue()
        assertThat(type.meta.uiColorHex).isEqualTo("#123456")
        assertThat(type.fields.single().meta.isUiTitle).isTrue()
        assertThat(type.fields.single().meta.uiOrder).isEqualTo(2)
        assertRequest("POST", "/api/commands")
        assertBody("""[{"command":"fibery.schema/query"}]""")
    }

    @Test
    fun `sends query with Fibery keys`() = runTest {
        responseJson = """[{"success":true,"result":[]}]"""

        api.getEntities(
            listOf(
                FiberyCommandBody(
                    command = "fibery.entity/query",
                    args = FiberyCommandArgsDto(
                        query = FiberyCommandArgsQueryDto(
                            from = "App/Task",
                            select = listOf(
                                "fibery/id",
                                mapOf(
                                    "App/Items" to FiberyCommandArgsQueryDto(
                                        select = listOf("fibery/id"),
                                        limit = 100
                                    )
                                )
                            ),
                            where = listOf("=", listOf("fibery/id"), "\$id"),
                            orderBy = listOf(listOf(listOf("fibery/id"), "q/asc")),
                            offset = 20,
                            limit = 10
                        ),
                        params = mapOf("\$id" to "entity-id")
                    )
                )
            )
        )

        assertBody(
            """
            [{"command":"fibery.entity/query","args":{
                "query":{
                    "q/from":"App/Task",
                    "q/select":["fibery/id",{"App/Items":{"q/select":["fibery/id"],"q/limit":100}}],
                    "q/where":["=",["fibery/id"],"${'$'}id"],
                    "q/order-by":[[["fibery/id"],"q/asc"]],
                    "q/offset":20,
                    "q/limit":10
                },
                "params":{"${'$'}id":"entity-id"}
            }}]
            """
        )
    }

    @Test
    fun `parses nested entities`() = runTest {
        responseJson = """
            [{"success":true,"result":[
                {"fibery/id":"id","count":3,"price":1.5,"empty":null,"items":[{"done":true}]}
            ]}]
        """.trimIndent()

        val entity: Map<String, Any?> = api
            .getEntities(listOf(FiberyCommandBody(command = "fibery.entity/query")))
            .single()
            .result
            .single()

        assertThat(entity).isEqualTo(
            mapOf(
                "fibery/id" to "id",
                "count" to 3L,
                "price" to 1.5,
                "empty" to null,
                "items" to listOf(mapOf("done" to true))
            )
        )
    }

    @Test
    fun `sends explicit null to clear a relation`() = runTest {
        responseJson = """[{"success":true,"result":{}}]"""

        val response = api.sendCommand(
            listOf(
                FiberyCommandBody(
                    command = "fibery.entity/update",
                    args = FiberyCommandArgsDto(
                        type = "App/Task",
                        entity = mapOf(
                            "fibery/id" to "entity-id",
                            "App/Owner" to mapOf("fibery/id" to null)
                        )
                    )
                )
            )
        )

        assertThat(response.single().isSuccess).isTrue()
        assertBody(
            """
            [{"command":"fibery.entity/update","args":{
                "type":"App/Task",
                "entity":{"fibery/id":"entity-id","App/Owner":{"fibery/id":null}}
            }}]
            """
        )
    }

    @Test
    fun `requests document as markdown`() = runTest {
        responseJson = """{"content":"text"}"""

        val document = api.getDocument("secret")

        assertThat(document.content).isEqualTo("text")
        assertRequest("GET", "/api/documents/secret?format=md")
    }

    private fun assertRequest(method: String, pathAndQuery: String) {
        val request = requests.single()
        assertThat(request.method).isEqualTo(method)
        assertThat(request.url.toString()).isEqualTo("https://account.fibery.io$pathAndQuery")
    }

    private fun assertBody(expectedJson: String) {
        val buffer = Buffer()
        requireNotNull(requests.single().body).writeTo(buffer)
        assertThat(FiberyJson.json.parseToJsonElement(buffer.readUtf8()))
            .isEqualTo(FiberyJson.json.parseToJsonElement(expectedJson))
    }
}
