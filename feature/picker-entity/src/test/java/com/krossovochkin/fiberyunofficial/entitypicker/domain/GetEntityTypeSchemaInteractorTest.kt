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
package com.krossovochkin.fiberyunofficial.entitypicker.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetEntityTypeSchemaInteractorTest {

    private val userType = typeSchema("App/User")
    private val interactor = GetEntityTypeSchemaInteractor(
        fiberyApiRepository = FakeFiberyApiRepository(
            typeSchemas = listOf(typeSchema("App/Task"), userType)
        )
    )

    @Test
    fun `returns schema of the field type`() = runTest {
        assertThat(interactor.execute(fieldSchema("App/Owner", "App/User"))).isEqualTo(userType)
    }
}
