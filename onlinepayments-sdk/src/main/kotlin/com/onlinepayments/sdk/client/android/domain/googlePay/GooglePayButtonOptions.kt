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

package com.onlinepayments.sdk.client.android.domain.googlePay

import java.io.Serializable

/**
 * Appearance of the Google Pay button.
 *
 * @param type the text on the button
 * @param theme the color theme of the button
 * @param cornerRadius the corner radius of the button in dp
 * @param size the width of the button; [GooglePayButtonSize.WRAP_CONTENT] when not set
 */
data class GooglePayButtonOptions @JvmOverloads constructor(
    var type: GooglePayButtonType? = null,
    var theme: GooglePayButtonTheme? = null,
    var cornerRadius: Int? = null,
    var size: GooglePayButtonSize? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 3268815094726503198L
    }
}
