package com.example.checkout

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.SdkException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItem
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemType
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataUpdate
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayShippingConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayShippingOption
import com.onlinepayments.sdk.client.android.domain.paymentRequest.EncryptedRequest
import com.onlinepayments.sdk.client.android.domain.paymentRequest.PaymentRequest
import com.onlinepayments.sdk.client.android.facade.OnlinePaymentsSdk
import com.onlinepayments.sdk.client.android.facade.googlePay.GooglePayComponent
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayEventListener
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks

// [START google-pay-component]
// Create the component once for the Activity or Fragment.
fun showGooglePay(
    activity: ComponentActivity,
    sdk: OnlinePaymentsSdk,
    container: ViewGroup,
    paymentContext: PaymentContextWithAmount,
    onToken: (String) -> Unit,
): GooglePayComponent {
    val config = GooglePayConfig(
        pspid = "YourPSPID", // your PSPID on the Worldline platform
        merchantName = "Your Shop",
    )

    val googlePay = sdk.googlePay(
        activity,
        config,
        object : GooglePayEventListener {
            override fun onPaymentSuccess(result: GooglePayPaymentResult) {
                // Never log or store the token. With onPaymentAuthorized the token arrives there, not here.
                result.encryptedPaymentData?.let(onToken)
            }

            override fun onPaymentCancel() {
                // The customer closed the sheet: not an error.
            }

            override fun onPaymentError(exception: SdkException) {
                // Log only the message and code.
            }
        },
    )

    googlePay.mount(container, paymentContext)
    return googlePay
}
// [END google-pay-component]

// [START google-pay-sheet-callbacks]
// onPaymentAuthorized needs displayItems and totalLabel. Respond within 30 seconds.
fun createGooglePayWithShipping(
    activity: ComponentActivity,
    sdk: OnlinePaymentsSdk,
    subtotal: Long,
    listener: GooglePayEventListener,
    onToken: (String) -> Unit,
): GooglePayComponent {
    val shippingCosts = mapOf("standard" to 500L, "express" to 1000L)
    val config = GooglePayConfig(pspid = "YourPSPID", merchantName = "Your Shop")
    config.shipping = GooglePayShippingConfig(
        options = listOf(
            GooglePayShippingOption("standard", "Standard", "Delivery in 3-5 business days"),
            GooglePayShippingOption("express", "Express", "Delivery in 1-2 business days"),
        ),
        defaultSelectedOptionId = "standard",
    )
    config.displayItems = listOf(GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, subtotal))
    config.totalLabel = "Total"

    val callbacks = GooglePayPaymentSheetCallbacks(
        onPaymentAuthorized = { payment, completion ->
            // The token arrives here; onPaymentSuccess then gets encryptedPaymentData = null.
            payment.encryptedPaymentData?.let(onToken)
            completion.complete(GooglePayAuthorizationResult.success())
        },
        onPaymentDataChanged = { change, completion ->
            val shippingCost = shippingCosts.getValue(change.shippingOptionId ?: "standard")
            completion.complete(
                GooglePayPaymentDataUpdate(
                    total = subtotal + shippingCost,
                    displayItems = listOf(
                        GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, subtotal),
                        GooglePayDisplayItem("Shipping", GooglePayDisplayItemType.SHIPPING_OPTION, shippingCost),
                    ),
                ),
            )
        },
    )

    return sdk.googlePay(activity, config, listener, callbacks)
}
// [END google-pay-sheet-callbacks]

// [START google-pay-payment-request]
// Set the token as it is received: do not quote it.
suspend fun encryptGooglePayToken(
    sdk: OnlinePaymentsSdk,
    paymentContext: PaymentContextWithAmount,
    token: String,
): EncryptedRequest {
    val googlePayProduct = sdk.getPaymentProduct(GOOGLE_PAY_PAYMENT_PRODUCT_ID, paymentContext)
    val paymentRequest = PaymentRequest(googlePayProduct)

    paymentRequest.setValue("encryptedPaymentData", token)
    return sdk.encryptPaymentRequest(paymentRequest)
}
// [END google-pay-payment-request]
