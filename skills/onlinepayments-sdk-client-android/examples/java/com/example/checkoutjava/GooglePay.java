package com.example.checkoutjava;

import android.view.ViewGroup;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;

import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount;
import com.onlinepayments.sdk.client.android.domain.exceptions.SdkException;
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult;
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig;
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItem;
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemType;
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult;
import com.onlinepayments.sdk.client.android.domain.paymentProduct.PaymentProduct;
import com.onlinepayments.sdk.client.android.domain.paymentRequest.EncryptedRequest;
import com.onlinepayments.sdk.client.android.domain.paymentRequest.PaymentRequest;
import com.onlinepayments.sdk.client.android.facade.OnlinePaymentsSdk;
import com.onlinepayments.sdk.client.android.facade.googlePay.GooglePayComponent;
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayEventListener;
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks;
import com.onlinepayments.sdk.client.android.facade.listeners.PaymentProductResponseListener;
import com.onlinepayments.sdk.client.android.facade.listeners.PaymentRequestPreparedListener;

import java.util.Collections;

public final class GooglePay {
    private GooglePay() {
    }

    public interface GooglePayTokenListener {
        void onToken(String token); // never log or store the token
    }

    // [START google-pay-component-java]
    // Create the component once for the Activity or Fragment.
    public static GooglePayComponent showGooglePay(
            ComponentActivity activity,
            OnlinePaymentsSdk sdk,
            ViewGroup container,
            PaymentContextWithAmount paymentContext,
            GooglePayTokenListener tokenListener) {
        GooglePayConfig config = new GooglePayConfig("YourPSPID", "Your Shop"); // your merchant id (PSPID)

        GooglePayComponent googlePay = sdk.googlePay(activity, config, new GooglePayEventListener() {
            @Override
            public void onPaymentSuccess(@NonNull GooglePayPaymentResult result) {
                // With onPaymentAuthorized the token arrives there, not here.
                String token = result.getEncryptedPaymentData();

                if (token != null) {
                    tokenListener.onToken(token);
                }
            }

            @Override
            public void onPaymentCancel() {
                // The customer closed the sheet: not an error.
            }

            @Override
            public void onPaymentError(@NonNull SdkException exception) {
                // Log only the message and code.
            }
        });

        googlePay.mount(container, paymentContext);
        return googlePay;
    }
    // [END google-pay-component-java]

    // [START google-pay-sheet-callbacks-java]
    // onPaymentAuthorized needs displayItems and totalLabel. Respond within 30 seconds.
    public static GooglePayComponent createGooglePayWithAuthorization(
            ComponentActivity activity,
            OnlinePaymentsSdk sdk,
            long subtotal,
            GooglePayEventListener listener,
            GooglePayTokenListener tokenListener) {
        GooglePayConfig config = new GooglePayConfig("YourPSPID", "Your Shop");
        config.setDisplayItems(Collections.singletonList(
                new GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, subtotal)));
        config.setTotalLabel("Total");

        GooglePayPaymentSheetCallbacks callbacks = new GooglePayPaymentSheetCallbacks();
        callbacks.setOnPaymentAuthorized((payment, completion) -> {
            // The token arrives here; onPaymentSuccess then gets a null encryptedPaymentData.
            String token = payment.getEncryptedPaymentData();

            if (token != null) {
                tokenListener.onToken(token);
            }

            completion.complete(GooglePayAuthorizationResult.success());
        });

        return sdk.googlePay(activity, config, listener, callbacks);
    }
    // [END google-pay-sheet-callbacks-java]

    // [START google-pay-payment-request-java]
    public interface GooglePayEncryptionListener {
        void onEncrypted(EncryptedRequest encryptedRequest);

        void onError(SdkException exception);
    }

    // Set the token as it is received: do not quote it.
    public static void encryptGooglePayToken(
            OnlinePaymentsSdk sdk,
            PaymentContextWithAmount paymentContext,
            String token,
            GooglePayEncryptionListener listener) {
        sdk.getPaymentProduct(PaymentProducts.GOOGLE_PAY_PAYMENT_PRODUCT_ID, paymentContext,
                new PaymentProductResponseListener() {
                    @Override
                    public void onSuccess(PaymentProduct googlePayProduct) {
                        PaymentRequest paymentRequest = new PaymentRequest(googlePayProduct, null, false);
                        paymentRequest.setValue("encryptedPaymentData", token);

                        sdk.encryptPaymentRequest(paymentRequest, new PaymentRequestPreparedListener() {
                            @Override
                            public void onSuccess(EncryptedRequest encryptedRequest) {
                                listener.onEncrypted(encryptedRequest);
                            }

                            @Override
                            public void onFailure(@NonNull SdkException exception) {
                                listener.onError(exception);
                            }
                        });
                    }

                    @Override
                    public void onFailure(@NonNull SdkException exception) {
                        listener.onError(exception);
                    }
                });
    }
    // [END google-pay-payment-request-java]
}
