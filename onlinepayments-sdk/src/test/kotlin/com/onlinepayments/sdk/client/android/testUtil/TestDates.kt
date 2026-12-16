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

package com.onlinepayments.sdk.client.android.testUtil

import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Card expiry dates that are always valid, so that tests do not fail when a fixed date has passed.
 */
object TestDates {
    private const val YEARS_AHEAD = 5L

    /**
     * Returns the current month five years from now in the given pattern, for example "MMyy", "MMyyyy" or "MM/yyyy".
     */
    @JvmStatic
    fun futureExpiryDate(pattern: String): String =
        YearMonth.now().plusYears(YEARS_AHEAD).format(DateTimeFormatter.ofPattern(pattern))
}
