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

package com.onlinepayments.sdk.client.android.services

import com.onlinepayments.sdk.client.android.domain.Constants
import com.onlinepayments.sdk.client.android.domain.PaymentContext
import com.onlinepayments.sdk.client.android.domain.configuration.SessionData
import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.exceptions.ResponseException
import com.onlinepayments.sdk.client.android.domain.paymentProduct.BasicPaymentProduct
import com.onlinepayments.sdk.client.android.domain.paymentProduct.BasicPaymentProducts
import com.onlinepayments.sdk.client.android.domain.paymentProduct.PaymentProduct
import com.onlinepayments.sdk.client.android.domain.paymentProduct.PaymentProductNetworksResponse
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.IApiClient
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.ICacheManager
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.IPaymentProductFactory
import com.onlinepayments.sdk.client.android.infrastructure.utils.SupportedProductsUtil
import com.onlinepayments.sdk.client.android.services.interfaces.IGooglePayService
import com.onlinepayments.sdk.client.android.services.interfaces.IPaymentProductService

internal class PaymentProductService(
    private val apiClient: IApiClient,
    private val sessionData: SessionData,
    private val cacheManager: ICacheManager,
    private val paymentProductFactory: IPaymentProductFactory,
    private val googlePayService: IGooglePayService
) : IPaymentProductService {

    override suspend fun getBasicPaymentProducts(
        paymentContext: PaymentContext
    ): BasicPaymentProducts {
        val cacheKey = cacheManager.createCacheKeyFromContext(
            prefix = "getPaymentProducts",
            context = paymentContext
        )

        return cacheManager.getOrFetch(cacheKey) {
            val response = apiClient.getBasicPaymentProducts(
                sessionData.customerId,
                paymentContext.toMap()
            )

            val basicPaymentProducts = paymentProductFactory.createBasicPaymentProducts(response)

            filterUnsupportedProducts(basicPaymentProducts.paymentProducts)

            if (basicPaymentProducts.paymentProducts.isEmpty()) {
                throw ResponseException(
                    httpStatusCode = 404,
                    message = "No payment products available.",
                    apiError = SupportedProductsUtil.get404Error()
                )
            }

            basicPaymentProducts
        }
    }

    override suspend fun getPaymentProduct(
        productId: Int,
        paymentContext: PaymentContext,
        checkAvailability: Boolean
    ): PaymentProduct {
        if (!SupportedProductsUtil.isSupportedInSdk(productId)) {
            throw404(productId)
        }

        val cacheKey = cacheManager.createCacheKeyFromContext(
            prefix = "getPaymentProduct-$productId",
            context = paymentContext
        )

        val paymentProduct = cacheManager.getOrFetch(cacheKey) {
            val response = apiClient.getPaymentProduct(
                sessionData.customerId,
                productId.toString(),
                paymentContext.toMap()
            )

            paymentProductFactory.createPaymentProduct(response)
        }

        if (checkAvailability && !this.isProductSupported(paymentProduct)) {
            throw404(productId)
        }

        return paymentProduct
    }

    override suspend fun getPaymentProductNetworks(
        productId: Int,
        paymentContext: PaymentContext
    ): PaymentProductNetworksResponse {
        val cacheKey = cacheManager.createCacheKeyFromContext(
            prefix = "getPaymentProductNetworks-$productId",
            context = paymentContext
        )

        return cacheManager.getOrFetch(cacheKey) {
            val result = apiClient.getPaymentProductNetworks(
                sessionData.customerId,
                productId.toString(),
                paymentContext.toMap()
            )

            PaymentProductNetworksResponse(result.networks)
        }
    }

    private fun throw404(productId: Int) {
        throw ResponseException(
            httpStatusCode = 404,
            message = "Product with id $productId not found or not available.",
            apiError = SupportedProductsUtil.get404Error()
        )
    }

    private suspend fun filterUnsupportedProducts(products: MutableList<BasicPaymentProduct>) {
        val unsupportedProducts = products.filter { product -> !isProductSupported(product) }

        products.removeAll(unsupportedProducts)
    }

    private suspend fun isProductSupported(product: BasicPaymentProduct): Boolean {
        return SupportedProductsUtil.isSupportedInSdk(product.id!!) &&
            (product.id != Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY || isGooglePayReady(product))
    }

    /**
     * A timeout or an error of Google Pay hides Google Pay, it does not fail the whole list of products.
     */
    private suspend fun isGooglePayReady(product: BasicPaymentProduct): Boolean {
        return try {
            googlePayService.isReadyToPay(product.paymentProduct320SpecificData)
        } catch (_: GooglePayException) {
            false
        }
    }
}
