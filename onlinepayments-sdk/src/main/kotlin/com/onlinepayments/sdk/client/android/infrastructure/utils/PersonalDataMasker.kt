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

package com.onlinepayments.sdk.client.android.infrastructure.utils

/**
 * Masks sensitive values in the text of public models, the same way as the server SDKs mask them in their logs.
 */
internal object PersonalDataMasker {
    private const val MASKED_ENCRYPTED_DATA = "********"
    private const val MASK_CHARACTER = "*"

    /**
     * Replaces encrypted data, such as a payment token, with eight asterisks, independent of its length.
     */
    fun maskEncryptedData(value: String?): String? {
        return value?.let { MASKED_ENCRYPTED_DATA }
    }

    /**
     * Replaces every character of personal data, such as a name or an email address, with an asterisk.
     */
    fun maskPersonalData(value: String?): String? {
        return value?.let { MASK_CHARACTER.repeat(it.length) }
    }
}
