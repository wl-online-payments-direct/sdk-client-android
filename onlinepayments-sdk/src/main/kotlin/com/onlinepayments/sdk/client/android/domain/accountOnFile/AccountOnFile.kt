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


package com.onlinepayments.sdk.client.android.domain.accountOnFile

import java.io.Serializable

/**
 * Domain model that represents an AccountOnFile object.
 */
class AccountOnFile internal constructor(
    val id: String,
    val paymentProductId: Int,
    val label: String?,
    private val attributes: List<AccountOnFileAttribute>,
    private val attributeByKey: Map<String, AccountOnFileAttribute>
) : Serializable {

    fun getValue(fieldId: String): String? {
        return attributeByKey[fieldId]?.value
    }

    fun getAttribute(fieldId: String): AccountOnFileAttribute? {
        return attributeByKey[fieldId]
    }

    fun getRequiredAttributes(): List<AccountOnFileAttribute> {
        return attributes.filter { it.status == AccountOnFileAttribute.Status.MUST_WRITE }
    }

    fun getWritableAttributes(): List<AccountOnFileAttribute> {
        return attributes.filter { !isReadOnly(it) }
    }

    fun getReadOnlyAttributes(): List<AccountOnFileAttribute> {
        return attributes.filter { isReadOnly(it) }
    }

    fun isWritable(fieldId: String): Boolean {
        val attribute = attributeByKey[fieldId] ?: return true

        return !isReadOnly(attribute)
    }

    private fun isReadOnly(attribute: AccountOnFileAttribute): Boolean {
        return attribute.status == AccountOnFileAttribute.Status.READ_ONLY && attribute.value.isNotEmpty()
    }

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 4898075257024154390L
    }
}
