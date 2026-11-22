package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BillingCycle
import com.example.data.model.FeeRecord
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("EduNexOne", appName)
    }

    @Test
    fun `fee net payable applies discount and late fee safely`() {
        val fee = FeeRecord(amountInr = 12000L, discountInr = 1500L, lateFeeInr = 500L)
        assertEquals(11000L, fee.netPayableInr)
    }

    @Test
    fun `subscription plan config and role fallback parse safely`() {
        val plan = SubscriptionPlanConfig(
            code = "STANDARD",
            monthlyPriceInr = 1999L,
            annualPriceInr = 19990L
        )
        assertEquals(1999L, plan.priceForCycle(BillingCycle.MONTHLY))
        assertEquals(19990L, plan.priceForCycle(BillingCycle.ANNUAL))
        assertEquals(UserRole.SCHOOL_OWNER, UserRole.fromRaw("UNKNOWN_ROLE"))
    }
}
