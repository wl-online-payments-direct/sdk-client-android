/*
 * Do not remove or alter the notices in this preamble.
 *
 * This software is owned by Worldline and may not be be altered, copied, reproduced, republished, uploaded, posted, transmitted or distributed in any way, without the prior written consent of Worldline.
 *
 * Copyright © 2026 Worldline and/or its affiliates.
 *
 * All rights reserved. License grant and user rights and obligations according to the applicable license agreement.
 *
 * Please contact Worldline for questions regarding license and user rights.
 */

package com.onlinepayments.sdk.client.android.infrastructure.googlePay

import android.content.Context
import android.view.ViewGroup
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.wallet.button.ButtonConstants
import com.google.android.gms.wallet.button.ButtonOptions
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonOptions
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonSize
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonTheme
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonType
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.spyk
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class GooglePayButtonFactoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val allowedPaymentMethods = GooglePayRequestBuilder.buildIsReadyToPayRequest(listOf("MASTERCARD", "VISA"))
        .getJSONArray("allowedPaymentMethods")
        .toString()

    @AfterTest
    fun tearDown() {
        unmockkStatic(ButtonOptions::class)
    }

    @Test
    fun `createButton maps the button options to the Google button options`() {
        val builder = spyk(ButtonOptions.newBuilder())
        mockkStatic(ButtonOptions::class)
        every { ButtonOptions.newBuilder() } returns builder

        GooglePayButtonFactory.createButton(
            context,
            allowedPaymentMethods,
            GooglePayButtonOptions(
                type = GooglePayButtonType.PLAIN,
                theme = GooglePayButtonTheme.LIGHT,
                cornerRadius = 24
            )
        ) {}

        verify { builder.setAllowedPaymentMethods(allowedPaymentMethods) }
        verify { builder.setButtonType(ButtonConstants.ButtonType.PLAIN) }
        verify { builder.setButtonTheme(ButtonConstants.ButtonTheme.LIGHT) }
        verify { builder.setCornerRadius(24) }
    }

    @Test
    fun `createButton sets the button width from the size`() {
        val matchParent = GooglePayButtonFactory.createButton(
            context,
            allowedPaymentMethods,
            GooglePayButtonOptions(size = GooglePayButtonSize.MATCH_PARENT)
        ) {}
        val withoutOptions = GooglePayButtonFactory.createButton(context, allowedPaymentMethods, null) {}

        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, matchParent.layoutParams.width)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, withoutOptions.layoutParams.width)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, withoutOptions.layoutParams.height)
    }

    /**
     * The Google Pay button forwards its click listener to its inner view.
     */
    @Test
    fun `createButton invokes onClick when the button is clicked`() {
        var isClicked = false
        val button = GooglePayButtonFactory.createButton(context, allowedPaymentMethods, null) { isClicked = true }

        (button as ViewGroup).getChildAt(0).performClick()

        assertTrue(isClicked)
    }
}
