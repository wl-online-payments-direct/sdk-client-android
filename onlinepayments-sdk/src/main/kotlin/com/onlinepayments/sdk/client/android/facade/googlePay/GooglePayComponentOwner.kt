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

package com.onlinepayments.sdk.client.android.facade.googlePay

import androidx.activity.result.ActivityResultRegistry
import androidx.lifecycle.LifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner

/**
 * The Activity or Fragment that owns the Google Pay component. For a Fragment, the activity result registry is the
 * one of its Activity.
 */
internal class GooglePayComponentOwner(
    val activityResultRegistry: ActivityResultRegistry,
    val lifecycleOwner: LifecycleOwner,
    val savedStateRegistryOwner: SavedStateRegistryOwner,
)
