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

package com.krossovochkin.fiberyunofficial.picked

import android.os.Parcel
import android.os.Parcelable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.fieldSchema
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntitySortData
import com.krossovochkin.fiberyunofficial.domain.FieldData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.EntityPickedData
import com.krossovochkin.fiberyunofficial.entitydetails.presentation.SingleSelectPickedData
import com.krossovochkin.fiberyunofficial.entitylist.presentation.FilterPickedData
import com.krossovochkin.fiberyunofficial.entitylist.presentation.SortPickedData
import org.junit.Test
import org.junit.runner.RunWith

/** The picked-data results travel between screens as parcels, so they must survive a round trip. */
@RunWith(AndroidJUnit4::class)
class PickedDataParcelTest {

    private val field = fieldSchema("App/Name", "fibery/text")
    private val entity = entityData(typeSchema("App/Task"), title = "Task")

    private inline fun <reified T : Parcelable> roundTrip(value: T): T {
        val parcel = Parcel.obtain()
        try {
            parcel.writeParcelable(value, 0)
            parcel.setDataPosition(0)
            return parcel.readParcelable(T::class.java.classLoader, T::class.java)!!
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun `filter result`() {
        val data = FilterPickedData(
            FiberyEntityFilterData(
                FiberyEntityFilterData.MergeType.ANY,
                listOf(
                    FiberyEntityFilterData.Item.TextItem(
                        field,
                        FiberyEntityFilterData.Item.Condition.CONTAINS,
                        "a"
                    )
                )
            )
        )

        assertThat(roundTrip(data)).isEqualTo(data)
    }

    @Test
    fun `sort result`() {
        val data = SortPickedData(
            FiberyEntitySortData(
                listOf(FiberyEntitySortData.Item(field, FiberyEntitySortData.Item.Condition.DESCENDING))
            )
        )

        assertThat(roundTrip(data)).isEqualTo(data)
    }

    @Test
    fun `single select result`() {
        val data = SingleSelectPickedData(field, FieldData.EnumItemData(id = "1", title = "Open"))

        assertThat(roundTrip(data)).isEqualTo(data)
        assertThat(roundTrip(SingleSelectPickedData(field, null)).selectedItem).isNull()
    }

    @Test
    fun `entity result`() {
        val data = EntityPickedData(ParentEntityData(field, entity), entity)

        assertThat(roundTrip(data)).isEqualTo(data)
        assertThat(roundTrip(EntityPickedData(ParentEntityData(field, entity), null)).entityData).isNull()
    }
}
