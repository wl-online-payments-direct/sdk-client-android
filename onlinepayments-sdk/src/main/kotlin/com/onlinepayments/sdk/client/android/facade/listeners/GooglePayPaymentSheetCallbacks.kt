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

package com.onlinepayments.sdk.client.android.facade.listeners

/**
 * The callbacks that the Google Pay payment sheet invokes while it is open.
 *
 * @param onPaymentAuthorized processes the payment while the payment sheet is open
 * @param onPaymentDataChanged returns a new total, display items and shipping options when the customer changes the
 * payment data. Requires [onPaymentAuthorized] when shipping is requested
 */
data class GooglePayPaymentSheetCallbacks @JvmOverloads constructor(
    var onPaymentAuthorized: GooglePayPaymentAuthorizedCallback? = null,
    var onPaymentDataChanged: GooglePayPaymentDataChangedCallback? = null,
)
