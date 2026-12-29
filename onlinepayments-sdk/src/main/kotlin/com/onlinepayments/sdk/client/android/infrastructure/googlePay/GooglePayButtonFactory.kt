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
import android.view.View
import android.view.ViewGroup
import com.google.android.gms.wallet.button.ButtonConstants
import com.google.android.gms.wallet.button.ButtonOptions
import com.google.android.gms.wallet.button.PayButton
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonOptions
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonSize
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonTheme
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayButtonType

/**
 * Creates the Google Pay button of Google with the appearance from the Google Pay configuration.
 */
internal object GooglePayButtonFactory {

    fun createButton(
        context: Context,
        allowedPaymentMethods: String,
        buttonOptions: GooglePayButtonOptions?,
        onClick: () -> Unit,
    ): View {
        val options = ButtonOptions.newBuilder().setAllowedPaymentMethods(allowedPaymentMethods)

        buttonOptions?.type?.let { options.setButtonType(mapButtonType(it)) }
        buttonOptions?.theme?.let { options.setButtonTheme(mapButtonTheme(it)) }
        buttonOptions?.cornerRadius?.let { options.setCornerRadius(it) }

        return PayButton(context).apply {
            initialize(options.build())
            layoutParams = ViewGroup.LayoutParams(
                mapButtonWidth(buttonOptions?.size),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { onClick() }
        }
    }

    private fun mapButtonWidth(size: GooglePayButtonSize?): Int {
        return when (size) {
            GooglePayButtonSize.MATCH_PARENT -> ViewGroup.LayoutParams.MATCH_PARENT
            GooglePayButtonSize.WRAP_CONTENT, null -> ViewGroup.LayoutParams.WRAP_CONTENT
        }
    }

    private fun mapButtonType(type: GooglePayButtonType): Int {
        return when (type) {
            GooglePayButtonType.BOOK -> ButtonConstants.ButtonType.BOOK
            GooglePayButtonType.BUY -> ButtonConstants.ButtonType.BUY
            GooglePayButtonType.CHECKOUT -> ButtonConstants.ButtonType.CHECKOUT
            GooglePayButtonType.DONATE -> ButtonConstants.ButtonType.DONATE
            GooglePayButtonType.ORDER -> ButtonConstants.ButtonType.ORDER
            GooglePayButtonType.PAY -> ButtonConstants.ButtonType.PAY
            GooglePayButtonType.PLAIN -> ButtonConstants.ButtonType.PLAIN
            GooglePayButtonType.SUBSCRIBE -> ButtonConstants.ButtonType.SUBSCRIBE
        }
    }

    private fun mapButtonTheme(theme: GooglePayButtonTheme): Int {
        return when (theme) {
            GooglePayButtonTheme.DARK -> ButtonConstants.ButtonTheme.DARK
            GooglePayButtonTheme.LIGHT -> ButtonConstants.ButtonTheme.LIGHT
        }
    }
}
