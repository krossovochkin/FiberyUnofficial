package com.krossovochkin.fiberyunofficial.applist.domain

import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.FiberyAppDataBuilder
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.api.FakeFiberyApiRepository
import com.krossovochkin.fiberyunofficial.api.TestFiberyApiRepository
import com.krossovochkin.fiberyunofficial.domain.FiberyAppData
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetAppListInteractorTest {

    private val api = TestFiberyApiRepository()

    private val interactor: GetAppListInteractor = GetAppListInteractor(
        fiberyApiRepository = api
    )

    @Test
    fun `returns list of apps`() = runTest {
        assertThat(interactor.execute())
            .isEqualTo(
                listOf(
                    FiberyAppDataBuilder().apply {
                        name = "Test App"
                    }.build(),
                    FiberyAppDataBuilder().apply {
                        name = "FiberyUnofficial"
                    }.build(),
                    FiberyAppDataBuilder().apply {
                        name = "KWeather"
                    }.build(),
                    FiberyAppDataBuilder().apply {
                        name = "Personal Website"
                    }.build(),
                    FiberyAppDataBuilder().apply {
                        name = "Self-Development"
                    }.build()
                )
            )
    }

    @Test
    fun `lists each app of domain types once without the user type`() = runTest {
        val repository = FakeFiberyApiRepository(
            typeSchemas = listOf(
                typeSchema("App/Task", isDomain = true),
                typeSchema("App/Bug", isDomain = true),
                typeSchema("Other/Item", isDomain = true),
                typeSchema("fibery/user", isDomain = true),
                typeSchema("Hidden/State", isEnum = true),
                typeSchema("fibery/text", isPrimitive = true)
            )
        )

        val apps = GetAppListInteractor(fiberyApiRepository = repository).execute()

        assertThat(apps)
            .containsExactly(FiberyAppData(name = "App"), FiberyAppData(name = "Other"))
            .inOrder()
    }
}
