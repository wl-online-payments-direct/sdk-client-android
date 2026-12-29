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

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GooglePayPublicTypesTest {

    private val sourceDirectory = File("src/main/kotlin/com/onlinepayments/sdk/client/android")

    private val publicGooglePayFiles: List<File> =
        File(sourceDirectory, "domain/googlePay").listFiles { file -> file.extension == "kt" }.orEmpty().toList() +
            File(sourceDirectory, "facade/listeners").listFiles { file ->
                file.extension == "kt" && file.name.startsWith("GooglePay")
            }.orEmpty().toList() +
            File(sourceDirectory, "domain/exceptions/GooglePayException.kt")

    @Test
    fun `finds the public Google Pay files`() {
        assertTrue(publicGooglePayFiles.size > 1)
        assertTrue(publicGooglePayFiles.all { it.exists() })
    }

    @Test
    fun `public Google Pay files do not import from the Google Pay infrastructure or the Google Pay library`() {
        publicGooglePayFiles.forEach { file ->
            val content = file.readText()

            assertFalse(
                content.contains("import com.onlinepayments.sdk.client.android.infrastructure.googlePay"),
                file.name
            )
            assertFalse(content.contains("import com.google.android.gms"), file.name)
        }
    }
}
