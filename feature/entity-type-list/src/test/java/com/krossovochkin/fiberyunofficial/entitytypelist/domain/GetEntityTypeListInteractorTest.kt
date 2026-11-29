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
package com.krossovochkin.fiberyunofficial.entitytypelist.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.domain.FiberyAppData
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetEntityTypeListInteractorTest {

    private val task = typeSchema("Work/Task", isDomain = true)
    private val project = typeSchema("Work/Project", isDomain = true)

    private val interactor = GetEntityTypeListInteractor(
        fiberyApiRepository = FakeFiberyApiRepository(
            typeSchemas = listOf(
                task,
                typeSchema("Work/State", isEnum = true),
                typeSchema("Home/Chore", isDomain = true),
                typeSchema("fibery/user", isDomain = true),
                project
            )
        )
    )

    @Test
    fun `returns domain types of the app`() = runTest {
        assertThat(interactor.execute(FiberyAppData("Work")))
            .containsExactly(task, project)
            .inOrder()
    }

    @Test
    fun `does not return types of an app with a longer name`() = runTest {
        val repository = FakeFiberyApiRepository(
            typeSchemas = listOf(task, typeSchema("Workshop/Tool", isDomain = true))
        )

        val types = GetEntityTypeListInteractor(repository).execute(FiberyAppData("Work"))

        assertThat(types).containsExactly(task)
    }

    @Test
    fun `does not return user type`() = runTest {
        assertThat(interactor.execute(FiberyAppData("fibery"))).isEmpty()
    }
}
