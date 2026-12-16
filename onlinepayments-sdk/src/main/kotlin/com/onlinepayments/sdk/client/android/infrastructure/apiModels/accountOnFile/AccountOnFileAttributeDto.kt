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

package com.onlinepayments.sdk.client.android.infrastructure.apiModels.accountOnFile

import com.google.gson.annotations.SerializedName

internal data class AccountOnFileAttributeDto(
    @SerializedName("key")
    val key: String,

    @SerializedName("value")
    val value: String?,

    @SerializedName("status")
    val status: Status?
) {
    enum class Status {
        @SerializedName("READ_ONLY")
        READ_ONLY,

        @SerializedName("CAN_WRITE")
        CAN_WRITE,

        @SerializedName("MUST_WRITE")
        MUST_WRITE
    }
}
