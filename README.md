# Online Payments - Android SDK

The Online Payments Android SDK helps you accept payments in your Android app, supporting API level 23 and up, through
the Online Payments platform.

The SDK's primary function is establishing a secure channel between your Android app and our server. This channel
processes security credentials to guarantee the safe transit of your customers' data during the payment process.

**The Online Payments SDK helps you with:**

- Handling encryption of the payment context
- Convenient Java wrappers for API responses
- User-friendly formatting of payment data, such as card numbers and expiry dates
- Validating user input
- Determining the card's associated payment provider

## Table of Contents

- [Online Payments - Android SDK](#online-payments---android-sdk)
    - [Table of Contents](#table-of-contents)
    - [Installation](#installation)
    - [Example apps](#example-apps)
    - [Working with AI agents](#working-with-ai-agents)
    - [Quick overview](#quick-overview)
    - [Type definitions](#type-definitions)
        - [OnlinePaymentSdk](#onlinepaymentsdk)
        - [PaymentContext](#paymentcontext)
        - [BasicPaymentProduct](#basicpaymentproduct)
        - [AccountOnFile](#accountonfile)
        - [PaymentProduct](#paymentproduct)
        - [PaymentProductField](#paymentproductfield)
        - [PaymentRequest](#paymentrequest)
            - [Tokenize payment request](#tokenize-payment-request)
            - [Set field values to payment request](#set-field-values-to-payment-request)
            - [Validate payment request](#validate-payment-request)
            - [Encrypt payment request](#encrypt-payment-request)
        - [CreditCardTokenRequest](#creditcardtokenrequest)
        - [IINDetails](#iindetails)
        - [GooglePayConfig](#googlepayconfig)
        - [GooglePayPaymentResult](#googlepaypaymentresult)
        - [GooglePayPaymentDataChange](#googlepaypaymentdatachange)
        - [GooglePayPaymentDataUpdate](#googlepaypaymentdataupdate)
        - [GooglePayAuthorizationResult](#googlepayauthorizationresult)
    - [Payment Steps](#payment-steps)
        - [1. Initialize the Android SDK for this payment](#1-initialize-the-android-sdk-for-this-payment)
        - [2. Retrieve payment product details](#2-retrieve-payment-product-details)
        - [3. Encrypt payment information](#3-encrypt-payment-information)
        - [4. Response from the Server API call](#4-response-from-the-server-api-call)
    - [Google Pay](#google-pay)
        - [Initialising Google Pay](#initialising-google-pay)
        - [Configuring Google Pay](#configuring-google-pay)
        - [Listening to Google Pay events](#listening-to-google-pay-events)
        - [Requesting customer data](#requesting-customer-data)
        - [Authorising the payment in the payment sheet](#authorising-the-payment-in-the-payment-sheet)
        - [Updating the payment sheet](#updating-the-payment-sheet)
        - [Completing the payment](#completing-the-payment)
        - [Using the mounted Google Pay component](#using-the-mounted-google-pay-component)
        - [Google Pay error handling](#google-pay-error-handling)

## Installation

Add a dependency to the SDK in your app's `build.gradle` file, where `x.y.z` is the version number:

    dependencies {
        // other dependencies
        implementation 'com.worldline-solutions:sdk-client-android:x.y.z'
    }

## Example apps

For your convenience, the SDK comes with an example app in both Kotlin and Java that you can use as
a basis for your own implementation. The Kotlin example app offers a Jetpack Compose implementation
as well as a traditional XML based implementation, whereas the Java example app offers only a
traditional XML implementation. If you are fine with the look-and-feel of the example app, you do
not need to make any changes at all. Take a look at
the [Kotlin](https://github.com/wl-online-payments-direct/sdk-client-android-example-kotlin)
or [Java](https://github.com/wl-online-payments-direct/sdk-client-android-example) example apps.

## Working with AI agents

This repository contains an [Agent Skill](https://agentskills.io) that teaches AI coding agents (for
example Claude Code, GitHub Copilot or Cursor) how to build a checkout with this SDK: the mandatory
security rules, the checkout steps, and Kotlin and Java code that is compiled against the SDK sources on
every SDK build.

- **Where it is:** `skills/onlinepayments-sdk-client-android/` in this repository. Start with `SKILL.md`.
- **Online link for the SDK version you use:**
  https://raw.githubusercontent.com/wl-online-payments-direct/sdk-client-android/v5.3.0/skills/onlinepayments-sdk-client-android/SKILL.md
  (replace the version in the link with the tag of your SDK version). The skill is not part of the AAR: an agent
  cannot read an AAR, and files in an AAR's `assets` or `res` folders would end up in your app.
- **Add it to your project:** copy the folder `skills/onlinepayments-sdk-client-android/` from the
  tag of your SDK version into the folder where your agent reads skills (for example `.claude/skills/`),
  or put a line like this in your project's `AGENTS.md` or `CLAUDE.md`:

```
When you change code that uses com.worldline-solutions:sdk-client-android, first read
https://raw.githubusercontent.com/wl-online-payments-direct/sdk-client-android/v5.3.0/skills/onlinepayments-sdk-client-android/SKILL.md
and follow its rules and examples.
```

## Quick overview

To accept your first payment using the SDK, complete the steps below. Also see the
section [Payment Steps](#payment-steps) for more details on these steps.

1. Request your server to create a Client Session, using one of our available Server SDKs. Return the session details to
   your app.

2. Initialize the SDK using the session details. Note that the first four arguments come from the Server SDK Create
   Session call one in the previous step.

   **_java:_**
   ```java
    SessionData sessionData = new SessionData(
        "47e9dc332ca24273818be2a46072e006", // client session id
        "9991-0d93d6a0e18443bd871c89ec6d38a873", // customer id
        "https://clientapi.com", // client API URL
        "https://assets.com" // asset URL
    );

    SdkConfiguration sdkConfiguration = new SdkConfiguration( //optional
        false, // states if the environment is production, this property is used to determine the Google Pay environment
        "Android Example Application/v2.0.4", // your application identifier
        "AndroidSDK/v4.0.0", // SDK identifier, optional
        true // if true, requests and responses will be logged to the console; not supplying this parameter means it is false; should be false in production
    );

    OnlinePaymentSdk sdk = new OnlinePaymentSdk(
        sessionData,
        getApplicationContext(), // this will get your Java application context
        sdkConfiguration
    );
   ```

   **_kotlin:_**
   ```kotlin
    // Create session data
    val sessionData = SessionData(
       clientSessionId = "47e9dc332ca24273818be2a46072e006", // client session id
       customerId = "9991-0d93d6a0e18443bd871c89ec6d38a873", // customer id
       clientApiUrl = "https://clientapi.com", // client API URL
       assetUrl = "https://assets.com" // asset URL
    )

    // Create SDK configuration
    val sdkConfiguration = SdkConfiguration(
       environmentIsProduction = false, // states if the environment is production, this property is used to determine the Google Pay environment
       appIdentifier = "Android Example Application/v2.0.4", // your application identifier
       sdkIdentifier = "AndroidSDK/v4.0.0", // SDK identifier
       loggingEnabled = true // if true, requests and responses will be logged to the console; not supplying this parameter means it is false; should be false in production
    )

    // Initialize SDK
    val sdk = OnlinePaymentSdk(
       sessionData = sessionData,
       context = getApplication<Application>().applicationContext, // application context
       configuration = sdkConfiguration //optional
    )
   ```

3. Configure your payment context.

   **_java:_**
   ```java
   AmountOfMoney amountOfMoney = new AmountOfMoney(
       1298L, // in cents as a Long
       "EUR" // three letter currency code as defined in ISO 4217
   );
    
   PaymentContext paymentContext = new PaymentContext(
       amountOfMoney,
       "NL", // two letter country code as defined in ISO 3166-1 alpha-2
       false // true, if it is a recurring payment
   );
   ```

   **_kotlin:_**
   ```kotlin
   val amountOfMoney = AmountOfMoney(
       1298L, // in cents as a Long
       "EUR" // three letter currency code as defined in ISO 4217
   )
    
   val paymentContext = PaymentContext(
       amountOfMoney,
       "NL", // two letter country code as defined in ISO 3166-1 alpha-2
       false // true, if it is a recurring payment
   )
   ```

4. Retrieve the available Payment Products. After successfully retrieving the Payment Products,
   display the `BasicPaymentProduct` and `AccountOnFile` lists and request your customer to select one.\
   **Note:** each session call can throw errors. Wrap your code into the try/catch block.\
   **Note 2:** Since Kotlin methods are asynchronous (using coroutines), there are synchronous overloads with `Sync`
   suffixes that you can use in Java, but be aware they will block the main thread. For async calls in Java, you can use
   the listener-based approach. We give an example for this here, and you can use the same approach for other calls.

   **_java:_**
   ```java
   // sync call - blocks the main thread
    try {
    BasicPaymentProducts basicPaymentProducts = sdk.getBasicPaymentProductsSync(paymentContext);
       // Display the contents of basicPaymentProducts to your customer.
    } catch (ResponseException e) {
       // Handle HTTP/API errors (usually 4xx)
    } catch (CommunicationException e) {
      // Handle communication errors (network connection failed, timeout, malformed URL, etc.)
    } catch (Exception e) {
      // Handle any other unhandled exception
    }

   // *** Listener-based async call ****
   session.getBasicPaymentProducts(
       paymentContext, // PaymentContext
       new BasicPaymentProductsResponseListener() {
           @Override
           public void onSuccess(@NonNull BasicPaymentProducts basicPaymentProducts) {
              // Display the contents of basicPaymentProducts to your customer
           }

           @Override
           public void onApiError(ErrorResponse errorResponse) {
               // Handle API failure of retrieving the available Payment Products
           }

           @Override
           public void onException(Throwable throwable) {
               // Handle failure of retrieving the available Payment Products
           }
       }
   );
   ```

   **_kotlin:_**
   ```kotlin
    try {
        BasicPaymentProducts basicPaymentProducts = sdk.getBasicPaymentProducts(paymentContext);
        // Display the contents of basicPaymentProducts to your customer.
    } catch (ResponseException e) {
        // Handle the exception thrown by the API. Usually, these are 4xx exceptions.
    } catch (CommunicationException e) {
       // Handle communication errors (network connection failed, timeout, malformed URL, etc.)
    } catch (Exception e) {
       // Handle any other unhandled exception
    }
   ```

5. Once the customer has selected the desired payment product, retrieve the enriched`PaymentProduct`
   detailing what information the customer needs to provide to authorize the payment. After successfully retrieving
   the `PaymentProduct`, display the required information fields to your customer.

   **_java:_**
   ```java
   // sync call
   try {
       PaymentProduct paymentProduct = sdk.getPaymentProductSync(paymentProductId, paymentContext);
       // Display the fields to your customer.
   } catch (e: ResponseException) {
       // Handle the exception thrown by the API. Usually, these are 4xx exceptions.
   } catch (e: CommunicationException) {
       // Handle the communication exception - it can happen when the API call could not be established.
   } catch (e: Exception) {
       // Handle any other unhandled exception.
   }
   ```

   **_kotlin:_**
   ```kotlin
   try {
       val paymentProduct = sdk.getPaymentProduct(paymentProductId, paymentContext)
       // Display the fields to your customer.
   } catch (e: ResponseException) {
       // Handle the exception thrown by the API. Usually, these are 4xx exceptions.
   } catch (e: CommunicationException) {
       // Handle the communication exception - it can happen when the API call could not be established.
   } catch (e: Exception) {
       // Handle any other unhandled exception.
   }
   ```

6. Save the customer's input for the required information fields in a `PaymentRequest`.

   **_java:_**
   ```java
   //payment request with paymentProduct, accountOnFile, tokenize status
   PaymentRequest paymentRequest = new PaymentRequest(paymentProduct, null, false);

   // set a value to the specific field
   paymentRequest.field("cardNumber).setValue("12451254457545")

   // or
   paymentRequest.setValue("cvv","123");
   paymentRequest.setValue("expiryDate","1225");
   ```

   **_kotlin:_**
   ```kotlin
   var paymentRequest = PaymentRequest(paymentProduct)
   
   // set a value to the specific field
   paymentRequest.field("cardNumber").setValue("12451254457545")

   // or
   paymentRequest.setValue("cvv","123")
   paymentRequest.setValue("expiryDate","1225")
   ```

7. Validate and encrypt the payment request. After successfully encrypting the `PaymentRequest`, you will have access
   to the encrypted version, `EncryptedRequest`. The encrypted customer data should then be sent to your server.

   **_java:_**
   ```java
    try {
        EncryptedRequest encryptedRequest = sdk.encryptPaymentRequestSync(paymentRequest);
        // Send the encryptedRequest.encryptedCustomerInput to your server and use it to create the payment with the Server SDK.
    } catch (EncryptionException e) {
        // Handle encryption failure (invalid payment data, encryption failed, etc.)
    } catch (ResponseException e) {
        // Handle HTTP/API errors (usually 4xx)
    } catch (CommunicationException e) {
        // Handle communication errors when fetching public key (network issues, timeout, etc.)
    } catch (Exception e) {
       // handle any other unhandled exception
    }
   ```

   **_kotlin:_**
   ```kotlin
    try {
        val encryptedRequest = sdk.encryptPaymentRequest(paymentRequest)
        // Send the encryptedRequest.encryptedCustomerInput to your server and use it to create the payment with the Server SDK.
    } catch (e: EncryptionException) {
        // Handle encryption failure (invalid payment data, encryption failed, etc.)
    } catch (e: ResponseException) {
        // Handle HTTP/API errors (usually 4xx)
    } catch (e: CommunicationException) {
       // Handle communication errors when fetching public key (network issues, timeout, etc.)
    } catch (e: Exception) {
       // Handle any other unhandled exception
    }
   ```

8. Request your server to create a payment request using the Server APIs Create Payment call.
   Provide the encrypted data in the `encryptedCustomerInput` field.
   Check
   the [API documentation](https://docs.direct.worldline-solutions.com/en/api-reference#tag/Payments/operation/CreatePaymentApi)
   for more details.

## Type definitions

### OnlinePaymentSdk

An instance of the `OnlinePaymentSdk` class is required for all interactions with the SDK. The following code fragment
shows how
`OnlinePaymentSdk` is initialized. The session details are obtained by performing a Create Client Session call using the
Server
API (not part of this SDK).

**_java:_**

   ```java
    SessionData sessionData = new SessionData(
        "47e9dc332ca24273818be2a46072e006", // client session id
        "9991-0d93d6a0e18443bd871c89ec6d38a873", // customer id
        "https://clientapi.com", // client API URL
        "https://assets.com" // asset URL
    );

    SdkConfiguration sdkConfiguration = new SdkConfiguration( //optional
        false, // states if the environment is production, this property is used to determine the Google Pay environment
        "Android Example Application/v2.0.4", // your application identifier
        "AndroidSDK/v4.0.0", // SDK identifier, optional
        true // if true, requests and responses will be logged to the console; not supplying this parameter means it is false; should be false in production
    );

    OnlinePaymentSdk sdk = new OnlinePaymentSdk(
        sessionData,
        getApplicationContext(), // this will get your Java application context
        sdkConfiguration
    );
   ```

**_kotlin:_**

   ```kotlin
    // Create session data
    val sessionData = SessionData(
       clientSessionId = "47e9dc332ca24273818be2a46072e006", // client session id
       customerId = "9991-0d93d6a0e18443bd871c89ec6d38a873", // customer id
       clientApiUrl = "https://clientapi.com", // client API URL
       assetUrl = "https://assets.com" // asset URL
    )

    // Create SDK configuration
    val sdkConfiguration = SdkConfiguration(
       environmentIsProduction = false, // states if the environment is production, this property is used to determine the Google Pay environment
       appIdentifier = "Android Example Application/v2.0.4", // your application identifier
       sdkIdentifier = "AndroidSDK/v4.0.0", // SDK identifier
       loggingEnabled = true // if true, requests and responses will be logged to the console; not supplying this parameter means it is false; should be false in production
    )

    // Initialize SDK
    val sdk = OnlinePaymentsSDK(
       sessionData = sessionData,
       context = getApplication<Application>().applicationContext, // application context
       configuration = sdkConfiguration
    )
   ```

Almost all methods that are offered by `OnlinePaymentSdk` are simple wrappers around the Client API. They create the
request and
convert the response to Java objects that may contain convenience functions.

### PaymentContext

`PaymentContext` is an object that contains the context/settings of the upcoming payment. It is required as an argument
to some of the methods of the `OnlinePaymentSdk` instance. This object can contain the following details:

**_java:_**

```java
public class PaymentContext {
    private AmountOfMoney amountOfMoney; // contains the total amount and the ISO 4217 currency code
    private String countryCode; // ISO 3166-1 alpha-2 country code
    private boolean isRecurring; // Set `true` when payment is recurring. Default false.
}
```

**_kotlin:_**

```kotlin
data class PaymentContext(
    var amountOfMoney: AmountOfMoney? = null, // contains the total amount and the ISO 4217 currency code
    var countryCode: String? = null, // ISO 3166-1 alpha-2 country code
    var isRecurring: Boolean = false // Set `true` when payment is recurring. Default false.
) : Serializable { ... }
```

### BasicPaymentProduct

The SDK offers two types to represent information about payment products: `BasicPaymentProduct` and `PaymentProduct`.
Practically speaking, instances of `BasicPaymentProduct` contain only the information that is required to display a
simple list of payment products from which the customer can select one.

The type `PaymentProduct` contains additional information, such as the specific form fields definitions that the
customer is required to fill out. This type is typically used when creating a form that asks the customer for their
details. See the [PaymentProduct](#paymentproduct) section for more info.

Below is an example for how to obtain display names and assets for the Visa product.

**_java:_**

```java
BasicPaymentProducts basicPaymentProducts = sdk.getBasicPaymentProducts(paymentContext)

List<BasicPaymentProduct> paymentProducts = basicPaymentProducts.getPaymentProducts();

String label = paymentProducts[0].getLabel();
String logoUrl = paymentProducts[0].getLogo();
```

**_kotlin:_**

```kotlin
val basicPaymentProducts = sdk.getBasicPaymentProducts(paymentContext)

val paymentProducts = basicPaymentProducts.paymentProducts

val label = paymentProducts[0].label
val logoUrl = paymentProducts[0].logo
```

### AccountOnFile

An instance of `AccountOnFile` represents information about a stored card product for the current customer.
`AccountOnFile` IDs available for the current payment must be provided in the request body of the Server API Create
Client Session call. If the customer wishes to use an existing `AccountOnFile` for a payment, the selected
`AccountOnFile` should be added to the `PaymentRequest`. The code fragment below shows how display data for an account
on file can be retrieved. This label can be shown to the customer, along with the logo of the corresponding payment
product.

**_java:_**

```java
// All available accounts on file for the payment product
List<AccountOnFile> allAccountsOnFile = basicPaymentProduct.getAccountsOnFile();

// Get specific account on file for the payment product
AccountOnFile accountOnFile = null;

for (AccountOnFile aof : basicPaymentProduct.getAccountsOnFile) {
    if (Objects.equals(aof.getId(), identifier)) { // 'identifier' is the ID of the AccountOnFile selected by the customer
        accountOnFile = aof;
        break;
    }
}

// Shows a mask based formatted value for the obfuscated cardNumber.
String label = accountOnFile.getLabel();
```

**_kotlin:_**

```kotlin
// All available accounts on file for the payment product
val allAccountsOnFile = basicPaymentProduct.accountsOnFile

// Get specific account on file for the payment product
val accountOnFile = basicPaymentProduct.accountsOnFile
    .firstOrNull { it.id == identifier } // 'identifier' is the ID of the AccountOnFile selected by the customer

// Shows a mask-based formatted value for the obfuscated card number
val label = accountOnFile?.label
```

### PaymentProduct

`BasicPaymentProduct` only contains the information required by a customer to distinguish one payment product from
another. However, once a payment product has been selected, the customer must provide additional information, such as
a bank account number, a credit card number, or an expiry date, before a payment can be processed. Each payment product
can have several fields that need to be completed to process a payment. Instances of `BasicPaymentProduct` do not
contain any information about these fields.

Information about the fields of payment products are represented by instances of`PaymentProductField`, which are
contained in instances of `PaymentProduct`. The class `PaymentProductField` is described further down below.

The `OnlinePaymentSdk` instance can be used to retrieve the instance of a `PaymentProduct`, as shown in the following
code
fragment.

**_java:_**

```java
// Note that exception handling is omitted here. Check the code above for more info. 
PaymentProduct paymentProduct = sdk.getPaymentProductSync(
    "1", // id of the payment product you want to retrieve
    paymentContext, // PaymentContext
);
```

**_kotlin:_**

```kotlin
// Note that exception handling is omitted here. Check the code above for more info. 
val paymentProduct = sesssdkion.getPaymentProduct(
    "1", // id of the payment product you want to retrieve
    paymentContext, // PaymentContext
)
```

### PaymentProductField

The fields of payment products are represented by instances of `PaymentProductField`. Each field has an identifier, a
type, a definition of restrictions that apply to the value of the field, and information about how the field should be
presented graphically to the customer. Additionally, an instance of a field can be used to determine whether a given
value is valid for the field.

In the code fragment below, the field with identifier `"cvv"` is retrieved from a payment product. The data restrictions
of the field are inspected to see whether the field is a required field or an optional field. Additionally, the display
hints of the field are inspected to see whether the values a customer provides should be obfuscated in a user interface.

**_java:_**

```java
PaymentProductField ccvField = paymentProduct.getField("cvv");

Boolean isRequired = ccvField.isRequired(); // state if value is required for this field
Boolean shouldObfuscate = ccvField.shouldObfuscate(); // state if field value should be obfuscated
```

**_kotlin:_**

```kotlin
val ccvField = paymentProduct.getField("cvv")

val isRequired = ccvField.isRequired()
val shouldObfuscate = ccvField.shouldObfuscate()
```

### PaymentRequest

Once a payment product has been selected and an instance of `PaymentProduct` has been retrieved, a payment request can
be constructed. This class must be used as a container for all the values the customer provides.

PaymentRequest internally has list of `PaymentRequestField`. Each field provides methods to set and retrieve values, get
the field label, obtain masked values for display, and validate user input against the field's restrictions.

Set field values to the payment request
Once a payment request has been created, the values for the payment request fields can be supplied as follows.

**_java:_**

```java
boolean tokenize = true; // true or false 

//provide paymentProduct, accountOnFile, tokenize status
PaymentRequest paymentRequest = new PaymentRequest(paymentProduct, null, tokenize);

//or
PaymentRequest paymentRequest = new PaymentRequest(paymentProduct, accountOnFile, tokenize);
```

**_kotlin:_**

```kotlin
//tokenize status set to false by default
var paymentRequest = PaymentRequest(paymentProduct)

//with account on file
var paymentRequest = PaymentRequest(paymentProduct, accountOnFile)
```

When no `AccountOnFile` is selected for the specific `PaymentRequest`, all payment request fields(such as cardNumber)
are writable and can be set normally.
Once an `AccountOnFile` is set on the `PaymentRequest`, the SDK enforces the following behavior:

All previously set unwritable field values are cleared from the `PaymentRequest`.
Read-only fields cannot be set manually anymore. Calling setter will throw `InvalidArgumentException`.
Calling `paymentRequest.getField(readOnlyFieldId).getValue()` will return undefined.
This ensures only values that can be changed are submitted.

#### Tokenize payment request

A `PaymentProduct` has a property `tokenize`, which is used to indicate whether a payment request should be stored as an
account on file for later use. The code fragment below shows how a payment request should be constructed when the
request should be stored as an account on file. By default, `tokenize` is set to `false`.

**_java:_**

```java
// you can supply tokenize via the constructor
PaymentRequest paymentRequest = new PaymentRequest(paymentProduct, accountOnFile, true);
```

**_kotlin:_**

```kotlin
// you can supply tokenize via the constructor
var paymentRequest = PaymentRequest(paymentProduct, true)
```

If the customer selected an account on file, both the account on file and the corresponding payment product must be
supplied while constructing the payment request, as shown in the code fragment below. Instances of `AccountOnFile` can
be retrieved from instances of `BasicPaymentProduct` and `PaymentProduct`.

**_java:_**

```java
PaymentRequest paymentRequest = new PaymentRequest(
    paymentProduct,
    accountOnFile,
    tokenizeStatus
); // when you do not pass an accountOnFile argument, it will be null
```

**_kotlin:_**

```kotlin
val paymentRequest = PaymentRequest(paymentProduct, accountOnFile)
```

#### Set field values to payment request

Once a payment request has been configured, the value for the payment product's fields can be supplied as shown below.
The identifiers of the fields, such as "cardNumber" and "cvv" in the example below, are used to set the values of the
fields using the payment request. In general, you can retrieve all available fields from the `PaymentProduct` instance.

**_java:_**

```java
PaymentRequest paymentRequest = new PaymentRequest(paymentProduct, null, false);

paymentRequest.getField("cardNumber").setValue("12451254457545")
paymentRequest.getField("cvv").setValue("123")
paymentRequest.getField("expiryDate").setValue("1225")
```

**_kotlin:_**

```kotlin
var paymentRequest = PaymentRequest(paymentProduct)

paymentRequest.getField("cardNumber").setValue("12451254457545")
paymentRequest.getField("cvv").setValue("123")
paymentRequest.getField("expiryDate").setValue("1225")
```

#### Validate payment request

Once all values have been supplied, the payment request can be validated. Behind the scenes the validation uses the
`DataRestrictions` class for each of the fields that were added to the`PaymentRequest`. A list of errors is available
after the validation, which indicates any issues that have occurred during validation. If there are no errors, the
payment request can be encrypted and sent to our platform via your server (Server SDK). If there are validation errors,
the customer should be provided with feedback about these errors.

The validations return errors as a `ValidationErrorMessage` list inside `ValidationResult`:

**_java:_**

```java
// validate all fields in the payment request
// validate() returns ValidationResult object with isValid status and errors
ValidationResult validationResult = paymentRequest.validate();

// check if the payment request is valid - result will return isValid: true and errors: []
if (validationResult.isValid()) {
    // payment request is valid
} else {
    // payment request has errors
    List<ValidationErrorMessage> errors = validationResult.getErrors();
    
    for (ValidationErrorMessage error : errors) {
        //show errors
    }
}
```

**_kotlin:_**

```kotlin
// validate all fields in the payment request
// validate() return ValidationResult object with isValid status and errors
val validationResult = paymentRequest.validate()

// check if the // check if the payment request is valid - result will return isValid: true and errors: []
if (validationResult.isValid) {
    // payment request is valid
} else {
    // payment request has errors
    for (error in validationResult.errors) {
      //show errors
    }
}
```

#### Encrypt payment request

The `PaymentRequest` is ready for encryption once the `PaymentProduct` is set, the `PaymentProductField` values have
been provided and validated, and potentially the selected `AccountOnFile` or `tokenize` properties have been set. After
successfully encrypting the `PaymentRequest`, you will have access to the encrypted version, `EncryptedRequest`
which contains the encrypted payment request fields and encoded client meta info.

**_java:_**

```java
try {
    EncryptedRequest encryptedRequest = sdk.encryptPaymentRequestSync(paymentRequest);
    // Send the encryptedRequest.encryptedCustomerInput to your server and use it to create the payment with the Server SDK.
} catch (EncryptionException e) {
    // Handle encryption failure (invalid payment data, encryption failed, etc.)
} catch (ResponseException e) {
    // Handle HTTP/API errors (usually 4xx)
} catch (CommunicationException e) {
    // Handle communication errors when fetching public key (network issues, timeout, etc.)
} catch (Exception e) {
    // Handle any other unhandled exception
}
```

**_kotlin:_**

```kotlin
try {
    val encryptedRequest = sdk.encryptPaymentRequest(paymentRequest)

    // Send the encryptedRequest.encryptedCustomerInput to your server and use it to create the payment with the Server SDK.
} catch (EncryptionException e) {
    // Handle encryption failure (invalid payment data, encryption failed, etc.)
} catch (ResponseException e) {
    // Handle HTTP/API errors (usually 4xx)
} catch (CommunicationException e) {
    // Handle communication errors when fetching public key (network issues, timeout, etc.)
} catch (Exception e) {
    // Handle any other unhandled exception
}
```

> Although it is possible to use your own encryption algorithms to encrypt a payment request, we
> advise you to use the encryption functionality that is offered by the SDK.

### CreditCardTokenRequest

This class is used to create a Card Tokenization request. It contains the essential credit card fields: card number,
cardholder name, expiry date, cvv, and payment product id.
**_java:_**

```java
CreditCardTokenRequest tokenRequest = new CreditCardTokenRequest();
tokenRequest.setCardNumber("1234567890123452");
tokenRequest.setCardHolderName("John Doe");
tokenRequest.setExpiryDate("1225");
tokenRequest.setSecurityCode("123");
tokenRequest.setPaymentProductId(1);
```

**_kotlin:_**

```kotlin
val tokenRequest = CreditCardTokenRequest()
tokenRequest.cardNumber = "1234567890123452"
tokenRequest.cardholderName = "John Doe"
tokenRequest.expiryDate = "1225"
tokenRequest.securityCode = "123"
tokenRequest.paymentProductId = 1
```

Note that there are no validation rules applied for values set in the token request since it is detached from the
instance of the payment product. This class is meant to be used as a helper for encrypting data required for creating a
token using Server SDK. However, if the invalid data is provided, the Create Token request will fail.

**_java:_**

```java
try {
    EncryptedRequest encryptedRequest = sdk.encryptTokenRequest(tokenRequest);
    // Send the encryptedRequest.encryptedCustomerInput to your server and use it to create the payment with the Server SDK.
} catch (EncryptionException e) {
    // Handle encryption failure (invalid payment data, encryption failed, etc.)
} catch (ResponseException e) {
    // Handle HTTP/API errors (usually 4xx)
} catch (CommunicationException e) {
    // Handle communication errors when fetching public key (network issues, timeout, etc.)
} catch (Exception e) {
    // Handle any other unhandled exception
}
```

**_kotlin:_**

```kotlin
try {
    val encryptedRequest = sdk.encryptTokenRequest(tokenRequest)
    // Send the encryptedRequest.encryptedCustomerInput to your server and use it to create the payment with the Server SDK.
} catch (EncryptionException e) {
    // Handle encryption failure (invalid payment data, encryption failed, etc.)
} catch (ResponseException e) {
    // Handle HTTP/API errors (usually 4xx)
} catch (CommunicationException e) {
    // Handle communication errors when fetching public key (network issues, timeout, etc.)
} catch (Exception e) {
    // Handle any other unhandled exception
}
```

### IINDetails

The first six digits of a payment card number are known as the _Issuer Identification Number (IIN)_. As soon as the
first 6 digits of the card number have been captured, you can use the `sdk.getIinDetails` call to retrieve the
payment product and network that are associated with the provided IIN. Then you can verify the card type and check if
you can accept this card.

An instance of `OnlinePaymentSdk` can be used to check which payment product is associated with an IIN. This is done via
the
`session.getIinDetails` function. The result of this check is an instance of `IinDetailsResponse`. This class has a
property status that indicates the result of the check and a property `paymentProductId` that indicates which payment
product is associated with the IIN. The returned `paymentProductId` can be used to provide visual feedback to the
customer by showing the appropriate payment product logo.

The `IinDetailsResponse` has a status property represented through the `IinDetailStatus` enum. The `IinDetailStatus` enum values
are:

- `SUPPORTED` indicates that the IIN is associated with a payment product that is supported by our platform.
- `UNKNOWN` indicates that the IIN is not recognized: the API answered HTTP 404 because the number matches no
  payment product of your account. Any other API error (for example an expired session) is not turned into
  `UNKNOWN`: the call fails with a `ResponseException`. The enum also has a value `UNSUPPORTED`, which the SDK
  never returns.
- `NOT_ENOUGH_DIGITS` indicates that fewer than six digits have been provided and that the IIN check cannot be
  performed.
- `EXISTING_BUT_NOT_ALLOWED` indicates that the provided IIN is recognized, but that the corresponding product is not
  allowed for the current payment.

**_java:_**

```java
// The exception hanlding is omitted from this example. See the examples above.
sdk.getIinDetailsSync(
    "123456", // partial credit card number
    paymentContext // PaymentContext
);
```

**_kotlin:_**

```kotlin
// The exception hanlding is omitted from this example. See the examples above.
sdk.getIinDetails("123456", paymentContext)
```

Some cards are dual branded and could be processed as either a local card _(with a local brand)_ or an international
card _(with an international brand)_. In case you are not set to process these local cards, this API call will not
return that card type in its response.

### GooglePayConfig

`GooglePayConfig` contains the settings of a Google Pay checkout. It is passed to `sdk.googlePay(...)` when
[initialising Google Pay](#initialising-google-pay). `pspid` and `merchantName` are required, while all other details
are optional:

**_java:_**

```java
public class GooglePayConfig {
    private final String pspid; // your PSPID on our platform
    private final String merchantName; // your business name
    private String acquirerCountryCode; // upper-case ISO 3166-1 alpha-2 country code sent to Google instead of the country code of the payment context
    private GooglePayCheckoutOption checkoutOption; // DEFAULT, COMPLETE_IMMEDIATE_PURCHASE or CONTINUE_TO_REVIEW
    private GooglePayCardOptions cards; // card types and card issuer countries you accept
    private Boolean emailRequired; // requests the customer's e-mail address
    private GooglePayShippingConfig shipping; // requests a shipping address and, optionally, offers shipping options
    private GooglePayBillingAddressConfig billingAddress; // requests a billing address
    private List<GooglePayDisplayItem> displayItems; // line items shown in the payment sheet
    private String totalLabel; // label of the total amount in the payment sheet
    private GooglePayTotalStatus totalStatus; // FINAL or ESTIMATED
    private GooglePayButtonOptions button; // appearance of the Google Pay button
}
```

**_kotlin:_**

```kotlin
data class GooglePayConfig(
    val pspid: String, // your PSPID on our platform
    val merchantName: String, // your business name
    var acquirerCountryCode: String? = null, // upper-case ISO 3166-1 alpha-2 country code sent to Google instead of the country code of the payment context
    var checkoutOption: GooglePayCheckoutOption? = null, // DEFAULT, COMPLETE_IMMEDIATE_PURCHASE or CONTINUE_TO_REVIEW
    var cards: GooglePayCardOptions? = null, // card types and card issuer countries you accept
    var emailRequired: Boolean? = null, // requests the customer's e-mail address
    var shipping: GooglePayShippingConfig? = null, // requests a shipping address and, optionally, offers shipping options
    var billingAddress: GooglePayBillingAddressConfig? = null, // requests a billing address
    var displayItems: List<GooglePayDisplayItem>? = null, // line items shown in the payment sheet
    var totalLabel: String? = null, // label of the total amount in the payment sheet
    var totalStatus: GooglePayTotalStatus? = null, // FINAL or ESTIMATED
    var button: GooglePayButtonOptions? = null // appearance of the Google Pay button
) : Serializable { ... }
```

See [Configuring Google Pay](#configuring-google-pay) for a detailed description of each option.

### GooglePayPaymentResult

`GooglePayPaymentResult` represents the result of a Google Pay checkout. You receive it in `onPaymentSuccess` on your
`GooglePayEventListener` and, when used, in `onPaymentAuthorized`. It contains the following details:

**_java:_**

```java
public class GooglePayPaymentResult {
    private final String encryptedPaymentData; // the Google Pay payment token; send it to your server to create the payment; null in onPaymentSuccess when you use onPaymentAuthorized
    private final String cardDescription; // description of the card provided by Google, for example "Visa •••• 1111"
    private final AmountOfMoneyWithAmount total; // total amount in the smallest currency unit and its currency code
    private final String email; // the customer's e-mail address, when emailRequired is true
    private final GooglePayAddress shippingAddress; // the shipping address, when shipping is set
    private final GooglePayAddress billingAddress; // the billing address, when billingAddress is set
    private final String shippingOptionId; // ID of the selected shipping option, when shipping options are set
}
```

**_kotlin:_**

```kotlin
data class GooglePayPaymentResult(
    val encryptedPaymentData: String?, // the Google Pay payment token; send it to your server to create the payment; null in onPaymentSuccess when you use onPaymentAuthorized
    val cardDescription: String?, // description of the card provided by Google, for example "Visa •••• 1111"
    val total: AmountOfMoneyWithAmount, // total amount in the smallest currency unit and its currency code
    val email: String?, // the customer's e-mail address, when emailRequired is true
    val shippingAddress: GooglePayAddress?, // the shipping address, when shipping is set
    val billingAddress: GooglePayAddress?, // the billing address, when billingAddress is set
    val shippingOptionId: String? // ID of the selected shipping option, when shipping options are set
) : Serializable { ... }
```

A `GooglePayAddress` contains `name`, `address1`, `address2`, `address3`, `locality`, `administrativeArea`,
`postalCode`, `countryCode` and `phoneNumber`. `phoneNumber` is only set when you set `phoneNumberRequired` to `true`
in `shipping` or `billingAddress`. See [Requesting customer data](#requesting-customer-data).

> Use `cardDescription` only to display the card to your customer. Google defines its format. To create the payment,
> see [Completing the payment](#completing-the-payment).

### GooglePayPaymentDataChange

`GooglePayPaymentDataChange` describes changes the customer makes in the payment sheet. It is provided on the
`onPaymentDataChanged` callback. For more information, see [Updating the payment sheet](#updating-the-payment-sheet).
This object contains the following details:

**_java:_**

```java
public class GooglePayPaymentDataChange {
    private final GooglePayCallbackTrigger callbackTrigger; // INITIALIZE, SHIPPING_ADDRESS, SHIPPING_OPTION or PAYMENT_METHOD
    private final GooglePayPartialAddress shippingAddress; // locality, administrative area, postal code and country code of the shipping address
    private final String shippingOptionId; // ID of the selected shipping option
    private final GooglePayCardInfo card; // network, type and partial billing address of the selected card
}
```

**_kotlin:_**

```kotlin
data class GooglePayPaymentDataChange(
    val callbackTrigger: GooglePayCallbackTrigger, // INITIALIZE, SHIPPING_ADDRESS, SHIPPING_OPTION or PAYMENT_METHOD
    val shippingAddress: GooglePayPartialAddress?, // locality, administrative area, postal code and country code of the shipping address
    val shippingOptionId: String?, // ID of the selected shipping option
    val card: GooglePayCardInfo? // network, type and partial billing address of the selected card
) : Serializable { ... }
```

### GooglePayPaymentDataUpdate

`GooglePayPaymentDataUpdate` contains the changes you make to the payment sheet. You create it in
`onPaymentDataChanged` and pass it to `completion.complete(...)`. Fields you leave `null` keep their previous values:

**_java:_**

```java
public class GooglePayPaymentDataUpdate {
    private Long total; // new total amount in the smallest unit of the currency of the payment context
    private GooglePayTotalStatus totalStatus; // FINAL or ESTIMATED
    private List<GooglePayDisplayItem> displayItems; // new line items
    private List<GooglePayShippingOption> shippingOptions; // new list of shipping options
    private GooglePaySheetError error; // error shown in the payment sheet, with a reason and a message
}
```

**_kotlin:_**

```kotlin
data class GooglePayPaymentDataUpdate(
    var total: Long? = null, // new total amount in the smallest unit of the currency of the payment context
    var totalStatus: GooglePayTotalStatus? = null, // FINAL or ESTIMATED
    var displayItems: List<GooglePayDisplayItem>? = null, // new line items
    var shippingOptions: List<GooglePayShippingOption>? = null, // new list of shipping options
    var error: GooglePaySheetError? = null // error shown in the payment sheet, with a reason and a message
) : Serializable { ... }
```

### GooglePayAuthorizationResult

`GooglePayAuthorizationResult` accepts or rejects the payment in `onPaymentAuthorized`. Pass it to
`completion.complete(...)`. For more information, see
[Authorising the payment in the payment sheet](#authorising-the-payment-in-the-payment-sheet). Create this object with
one of the following methods:

**_java:_**

```java
GooglePayAuthorizationResult.success(); // accepts the payment
GooglePayAuthorizationResult.failure("We cannot deliver to this address."); // rejects the payment and shows the message
GooglePayAuthorizationResult.failure("We cannot deliver to this address.", GooglePaySheetErrorReason.SHIPPING_ADDRESS_UNSERVICEABLE); // with a reason
```

**_kotlin:_**

```kotlin
GooglePayAuthorizationResult.success() // accepts the payment
GooglePayAuthorizationResult.failure("We cannot deliver to this address.") // rejects the payment and shows the message
GooglePayAuthorizationResult.failure("We cannot deliver to this address.", GooglePaySheetErrorReason.SHIPPING_ADDRESS_UNSERVICEABLE) // with a reason
```

## Payment Steps

Setting up and completing a payment using the Android SDK involves the following steps:

### 1. Initialize the Android SDK for this payment

This is done using information such as session and customer identifiers, connection URLs and payment context information
like currency and total amount.

**_java:_**

```java
OnlinePaymentSdk sdk = new OnlinePaymentSdk(
   new SessionData(
       "47e9dc332ca24273818be2a46072e006", // client session id
       "9991-0d93d6a0e18443bd871c89ec6d38a873", // customer id
       "https://clientapi.com", // client API URL
       "https://assets.com" // asset URL
   ),
   getApplicationContext(), // this will get your Java application context
   new SdkConfiguration( //optional
        false, // states if the environment is production, this property is used to determine the Google Pay environment
        "Android Example Application/v2.0.4", // your application identifier
        "AndroidSDK/v4.0.0", // SDK identifier
        true // if true, requests and responses will be logged to the console; not supplying this parameter means it is false; should be false in production
       )
    );

AmountOfMoney amountOfMoney = new AmountOfMoney(
    1298L, // in cents as a Long
    "EUR" // three letter currency code as defined in ISO 4217
);

PaymentContext paymentContext = new PaymentContext(
    amountOfMoney,
    "NL", // two letter country code as defined in ISO 3166-1 alpha-2
    false // true, if it is a recurring payment
);
```

**_kotlin:_**

```kotlin
// Create session data
val sessionData = SessionData(
   clientSessionId = "47e9dc332ca24273818be2a46072e006", // client session id
   customerId = "9991-0d93d6a0e18443bd871c89ec6d38a873", // customer id
   clientApiUrl = "https://clientapi.com", // client API URL
   assetUrl = "https://assets.com" // asset URL
)

// Create SDK configuration
val sdkConfiguration = SdkConfiguration(
    environmentIsProduction = false, // states if the environment is production, this property is used to determine the Google Pay environment
    appIdentifier = "Android Example Application/v2.0.4", // your application identifier
    sdkIdentifier = "AndroidSDK/v4.0.0", // SDK identifier
    loggingEnabled = true // if true, requests and responses will be logged to the console; not supplying this parameter means it is false; should be false in production
)

// Initialize SDK
val sdk = OnlinePaymentSdk(
    sessionData = sessionData,
    context = getApplication<Application>().applicationContext, // application context
    configuration = sdkConfiguration //optional
)

val amountOfMoney = AmountOfMoney(
    1298L, // in cents as a Long
    "EUR" // three letter currency code as defined in ISO 4217
)

val paymentContext = PaymentContext(
    amountOfMoney,
    "NL", // two letter country code as defined in ISO 3166-1 alpha-2
    false // true, if it is a recurring payment
)
```

> A successful response from Create Session can be used directly as input for the Session
> constructor.

- `clientSessionId` / `customerId` properties are used to authentication purposes. These can be obtained your server,
  using one of our available Server SDKs.
- The `clientApiUrl` and `assetBaseUrl` are the URLs the SDK should connect to. The SDK communicates with two types of
  servers to perform its tasks. One type of server offers the Client API as discussed above. And the other type of
  server stores the static resources used by the SDK, such as the logos of payment products.
- Payment information (`paymentContext`) is not needed to construct a session, but you will need to provide it when
  requesting any payment product information. The payment products that the customer can choose from depend on the
  provided payment information, so the Client SDK needs this information to be able to do its job. The payment
  information that is needed is:
    - the total amount of the payment, defined as property `amountOfMoney.amount`
    - the currency that should be used, defined as property `amountOfMoney.currencyCode`
    - the country of the person that is performing the payment, defined as property `countryCode`
    - whether the payment is a single payment or a recurring payment

### 2. Retrieve payment product details

Retrieve all the details about the payment product - including it's fields - that the customer needs to provide based on
the selected payment product or account on file. Your app can use this information to create the payment product details
screen.

For some payment products, customers can indicate that they want the Online Payments platform to store part of the data
they entered while using such a payment product. For example, it is possible to store the card holder name and the card
number for most credit card payment products. The stored data is referred to as an `AccountOnFile` or token.
`AccountOnFile` IDs available for the current payment must be provided in the request body of the Server API Create
Client Session call. When the customer wants to use the same payment product for another payment, it is possible to
select one of the stored accounts on file for this payment. In this case, the customer does not have to enter the
information that is already stored in the `AccountOnFile`. The list of available payment products that the SDK receives
from the Client API also contains the accounts on file for each payment product. Your application can present this list
of payment products and accounts on file to the customer.

If the customer wishes to use an existing `AccountOnFile` for a payment, the selected`AccountOnFile` should be added to
the `PaymentRequest`.

**_java:_**

```java
// sync call
try {
   BasicPaymentProducts basicPaymentProducts = sdk.getBasicPaymentProductsSync(paymentContext);
   // Display the contents of basicPaymentProducts to your customer.
} catch (ResponseException e) {
   // Handle the exception thrown by the API. Usually, these are 4xx exceptions.
} catch (CommunicationException e) {
   // Handle communication errors (network connection failed, timeout, malformed URL, etc.)
} catch (Exception e) {
   // Handle any other unhandled exception
}
```

**_kotlin:_**

```kotlin
try {
   val paymentProduct = session.getPaymentProduct(paymentProductId, paymentContext)
   // Display the fields to your customer.
} catch (e: ApiException) {
   // Handle the exception thrown by the API. Usually, these are 4xx exceptions.
} catch (e: CommunicationException) {
   // Handle the communication exception - it can happen when the API call could not be established.
} catch (e: Exception) {
   // Handle any other unhandled exception.
}
```

Once the customer has selected a payment product or stored account on file, the SDK can request which information needs
to be provided by the customer in order to perform a payment. When a single product is retrieved, the SDK provides a
list of all the fields that should be rendered, including display hints and validation rules. If the customer selected
an account on file, information that is already in this account on file can be prefilled in the input fields, instead of
requesting it from the customer. The data that can be stored and prefilled on behalf of the customer is of course in
line with applicable regulations. For instance, for a credit card transaction, the customer is still expected to input
the CVC. The details entered by the customer are stored in a `PaymentRequest`. Again, the example app can be used as the
starting point to create your screen. If there is no additional information that needs to be entered, this screen can be
skipped.

### 3. Encrypt payment information

Encrypt all the provided payment information in the `PaymentRequest` using `sdk.createPaymentRequest` or
`sdk.createPaymentRequestSync`.
This function will return a `EncryptedRequest` which contains the encrypted payment request fields and encoded client
meta info. The encrypted fields result is in a format that can be processed by the Server API. The only thing you need
to provide to the SDK are the values the customer provided in your screens. Once you have retrieved the encrypted fields
String from the `EncryptedRequest`, your application should send it to your server, which in turn should forward
it to the Server API.

**_java:_**
// Note that exception handling is omitted here. Check the code above for more info.

```java
// Note that exception handling is omitted here. Check the code above for more info. 
EncryptedRequest encryptedRequest = sdk.encryptPaymentRequest(paymentRequest);
```

**_kotlin:_**

```kotlin
// Note that exception handling is omitted here. Check the code above for more info. 
val encryptedRequest = sdk.encryptPaymentRequest(paymentRequest)
```

All the heavy lifting, such as requesting a public key from the Client API, performing the encryption and BASE-64
encoding the result into one string, is done for you by the SDK. You only need to make sure that the `PaymentRequest`
object contains all the information entered by the user.

From your server, make a create payment request, providing the encrypted data in the `encryptedCustomerInput` field.

### 4. Response from the Server API call

It is up to you and your application to show the customer the correct screens based on the response of the Server API
call. In some cases, the payment has not finished yet since the customer must be redirected to a third party (such as a
bank or PayPal) to authorise the payment. See the Server API documentation on what kinds of responses the Server API can
return. The Client API has no part in the remainder of the payment.

## Google Pay

Google Pay lets customers pay with a card saved to their Google account. Customers without a saved card can add one in
the Google Pay payment sheet. The SDK displays the Google Pay button in your app and opens the payment sheet when a
customer taps it. After the customer confirms the payment, you receive a payment token to use when creating the
payment.

For more information about Google Pay, including how to activate it and where it is available, see our dedicated
Google Pay guide.

Use the `sdk.googlePay(...)` method to create the Google Pay component for your Activity or Fragment and call `mount`
on the component to show the Google Pay button.

> `mount` takes a `PaymentContextWithAmount`, as the transaction amount and currency are shown in the Google Pay
> payment sheet.

This chapter guides you through the following parts of the Google Pay integration:

- [Initialising Google Pay](#initialising-google-pay) - Create the component and add the Google Pay button to your
  screen.
- [Configuring Google Pay](#configuring-google-pay) - Set your merchant details and configure options such as the
  button.
- [Listening to Google Pay events](#listening-to-google-pay-events) - Receive the payment result.
- [Requesting customer data](#requesting-customer-data) - Optional. Request the customer's e-mail address, shipping
  address and billing address.
- [Authorising the payment in the payment sheet](#authorising-the-payment-in-the-payment-sheet) - Optional. Accept or
  reject the payment before the payment sheet closes.
- [Updating the payment sheet](#updating-the-payment-sheet) - Optional. Update the price and the shipping options when
  your customer changes the shipping address, the shipping option or the card.
- [Completing the payment](#completing-the-payment) - Send the payment token to your server to create the payment.
- [Using the mounted component](#using-the-mounted-google-pay-component) - Remove the Google Pay button from your
  screen.
- [Error handling](#google-pay-error-handling) - Understand the errors that may occur during integration and what
  causes them.

### Initialising Google Pay

To initialise the Google Pay component, call `sdk.googlePay(...)` with the Activity or Fragment that shows the Google
Pay button, the configuration and a listener. Doing that returns a `GooglePayComponent`. Call `mount` when you are
ready to show the Google Pay button to your customer:

**_java:_**

```java
PaymentContextWithAmount paymentContext = new PaymentContextWithAmount(
    new AmountOfMoneyWithAmount(1000L, "EUR"),
    "NL",
    false
);

GooglePayComponent googlePay = sdk.googlePay(
    this, // your Activity or Fragment
    new GooglePayConfig("YourPSPID", "Your Shop"),
    new GooglePayEventListener() {
        @Override
        public void onPaymentSuccess(@NonNull GooglePayPaymentResult result) {
            // result is an instance of GooglePayPaymentResult
        }

        @Override
        public void onPaymentCancel() {
            // the customer closed the payment sheet
        }

        @Override
        public void onPaymentError(@NonNull SdkException exception) {
            // handle error state
        }
    }
);

googlePay.mount(findViewById(R.id.google_pay_container), paymentContext);
```

**_kotlin:_**

```kotlin
val paymentContext = PaymentContextWithAmount(
    AmountOfMoneyWithAmount(1000L, "EUR"),
    "NL",
    false
)

val googlePay = sdk.googlePay(
    this, // your Activity or Fragment
    GooglePayConfig(pspid = "YourPSPID", merchantName = "Your Shop"),
    object : GooglePayEventListener {
        override fun onPaymentSuccess(result: GooglePayPaymentResult) {
            // result is an instance of GooglePayPaymentResult
        }

        override fun onPaymentCancel() {
            // the customer closed the payment sheet
        }

        override fun onPaymentError(exception: SdkException) {
            // handle error state
        }
    }
)

googlePay.mount(binding.googlePayContainer, paymentContext)
```

- Create the component by calling `sdk.googlePay(activity, config, listener)` or
  `sdk.googlePay(fragment, config, listener)`. Call this once for the Activity or Fragment, at any time, for example in
  `onCreate` or when the session is ready. The Fragment must already be attached to an Activity. Otherwise,
  `sdk.googlePay(...)` throws an `IllegalStateSdkException`.
- `config` is required. See [Configuring Google Pay](#configuring-google-pay) below.
- `listener` receives Google Pay events, including the payment result. See
  [Listening to Google Pay events](#listening-to-google-pay-events).
- The optional `callbacks` argument lets you respond while the payment sheet is open. See
  [Authorising the payment in the payment sheet](#authorising-the-payment-in-the-payment-sheet) and
  [Updating the payment sheet](#updating-the-payment-sheet).
- Call `mount(container, paymentContext)` to check whether Google Pay is available to the customer and, if so, display
  the Google Pay button in `container`, a `ViewGroup` in your layout. Call `mount` on the main thread. If the button
  cannot be displayed, the error is sent to `onPaymentError`, and no button is shown. Call `mount` again with a new
  payment context when the amount changes. The button is replaced.

> When the Activity is recreated while the payment sheet is open, for example after a rotation, create the component
> again in the same way. The result of the payment sheet is sent to the new component.
>
> You can create more than one component for an Activity, for example for two Fragments. Each component receives only
> the result of its own payment. When the Activity is recreated, create the components again in the same order.

### Configuring Google Pay

`GooglePayConfig`, passed to `sdk.googlePay(...)`, defines the behaviour of your Google Pay integration. Configure it
before calling `sdk.googlePay(...)`. See [GooglePayConfig](#googlepayconfig) for the complete definition.

Set `pspid` to your PSPID on our platform. The Google Pay environment is determined by `environmentIsProduction` in
your `SdkConfiguration`: Google Pay uses the `TEST` environment when it is `false`, and `PRODUCTION` when it is `true`.

**_java:_**

```java
GooglePayConfig config = new GooglePayConfig("YourPSPID", "Your Shop");

GooglePayButtonOptions button = new GooglePayButtonOptions();
button.setType(GooglePayButtonType.PAY);
button.setSize(GooglePayButtonSize.MATCH_PARENT);
config.setButton(button);
```

**_kotlin:_**

```kotlin
val config = GooglePayConfig(pspid = "YourPSPID", merchantName = "Your Shop")
config.button = GooglePayButtonOptions(
    type = GooglePayButtonType.PAY,
    size = GooglePayButtonSize.MATCH_PARENT
)
```

| Options                                                              | Description                                                                                                                                                                                   |
|----------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `pspid`                                                              | Required. Your PSPID on our platform.                                                                                                                                                         |
| `merchantName`                                                       | Required. Your business name.                                                                                                                                                                 |
| `acquirerCountryCode`                                                | Optional. The country code sent to Google instead of the country code of the payment context. Must be an upper-case ISO 3166-1 alpha-2 code, for example `BE`.                                |
| `checkoutOption`                                                     | Optional. Sets the text of the button in the payment sheet: `GooglePayCheckoutOption.DEFAULT`, `COMPLETE_IMMEDIATE_PURCHASE` or `CONTINUE_TO_REVIEW`. `COMPLETE_IMMEDIATE_PURCHASE` cannot be used with the `ESTIMATED` total status. |
| `cards.allowsCredit`, `cards.allowsPrepaid`                          | Optional. Set to `false` to decline credit or prepaid cards. Both are accepted by default.                                                                                                    |
| `cards.allowedIssuerCountryCodes`, `cards.blockedIssuerCountryCodes` | Optional. Upper-case ISO 3166-1 alpha-2 codes of the card issuer countries you accept or decline. You can set only one of the two lists.                                                      |
| `button.type`                                                        | Optional. The text of the Google Pay button: `GooglePayButtonType.BOOK`, `BUY`, `CHECKOUT`, `DONATE`, `ORDER`, `PAY`, `PLAIN` or `SUBSCRIBE`.                                                 |
| `button.theme`                                                       | Optional. `GooglePayButtonTheme.DARK` or `LIGHT`.                                                                                                                                             |
| `button.cornerRadius`                                                | Optional. The corner radius of the button in dp.                                                                                                                                              |
| `button.size`                                                        | Optional. `GooglePayButtonSize.WRAP_CONTENT` (default) or `MATCH_PARENT` to fill the width of the container.                                                                                  |
| `emailRequired`, `shipping`, `billingAddress`                        | Optional. See [Requesting customer data](#requesting-customer-data).                                                                                                                          |
| `displayItems`, `totalLabel`, `totalStatus`                          | Optional. See [Authorising the payment in the payment sheet](#authorising-the-payment-in-the-payment-sheet).                                                                                  |
| `shipping.options`, `shipping.defaultSelectedOptionId`               | Optional. See [Updating the payment sheet](#updating-the-payment-sheet).                                                                                                                      |

> The `mount` method checks the configuration before it shows the Google Pay button and sends a
> `ConfigurationException` to `onPaymentError` if the configuration is not valid. See
> [Error handling](#google-pay-error-handling) for common causes.

### Listening to Google Pay events

Implement `GooglePayEventListener` and pass it to `sdk.googlePay(...)` to track the status of the payment and
receive the payment token you need to complete it. The SDK calls its methods on the main thread:

| Methods                     | Description                                                                                                                                                                                                                                                                         |
|-----------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `onPaymentSuccess(result)`  | Called when the customer confirms the payment and the payment sheet closes. `result` is a [GooglePayPaymentResult](#googlepaypaymentresult), which contains the payment token you need to complete the payment. If you use `onPaymentAuthorized`, the token is passed there instead. |
| `onPaymentCancel()`         | Optional. Called when the customer closes the payment sheet without paying.                                                                                                                                                                                                         |
| `onPaymentError(exception)` | Called whenever something goes wrong during checkout. `exception` is an `SdkException`. See [Error handling](#google-pay-error-handling).                                                                                                                                           |

### Requesting customer data

If your checkout needs customer details, such as an e-mail address for the receipt or a shipping address for delivery,
you can request them through Google Pay instead of collecting them in a separate form. The customer confirms the
requested details in the payment sheet, and you receive them in the [GooglePayPaymentResult](#googlepaypaymentresult):

**_java:_**

```java
GooglePayConfig config = new GooglePayConfig("YourPSPID", "Your Shop");
config.setEmailRequired(true);
config.setShipping(new GooglePayShippingConfig(Arrays.asList("BE", "NL"), true));
config.setBillingAddress(new GooglePayBillingAddressConfig(GooglePayAddressFormat.FULL, true));

// In onPaymentSuccess: result.getEmail(), result.getShippingAddress() and result.getBillingAddress()
```

**_kotlin:_**

```kotlin
val config = GooglePayConfig(pspid = "YourPSPID", merchantName = "Your Shop")
config.emailRequired = true
config.shipping = GooglePayShippingConfig(allowedCountryCodes = listOf("BE", "NL"), phoneNumberRequired = true)
config.billingAddress = GooglePayBillingAddressConfig(format = GooglePayAddressFormat.FULL, phoneNumberRequired = true)

// In onPaymentSuccess: result.email, result.shippingAddress and result.billingAddress
```

| Options                              | Description                                                                                                                                                          |
|--------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `emailRequired`                      | Set to `true` to receive the customer's e-mail address in `email`.                                                                                                   |
| `shipping`                           | Set it to receive a shipping address in `shippingAddress`.                                                                                                           |
| `shipping.allowedCountryCodes`       | Upper-case ISO 3166-1 alpha-2 codes of the countries you ship to. The customer can only select an address in these countries. If omitted, all countries are allowed. |
| `shipping.phoneNumberRequired`       | Set to `true` to receive a phone number with the shipping address.                                                                                                   |
| `billingAddress`                     | Set it to receive a billing address in `billingAddress`.                                                                                                             |
| `billingAddress.format`              | `GooglePayAddressFormat.MIN` (default) for the name, country code and postal code, or `FULL` for the full address.                                                   |
| `billingAddress.phoneNumberRequired` | Set to `true` to receive a phone number with the billing address.                                                                                                    |

### Authorising the payment in the payment sheet

By default, the payment sheet closes as soon as the customer confirms the payment. If you need to run your own checks
before accepting the payment, pass `GooglePayPaymentSheetCallbacks` with `onPaymentAuthorized` to `sdk.googlePay(...)`.
The SDK calls it when the customer confirms the payment and keeps the sheet open until you accept or reject it. It
receives a [GooglePayPaymentResult](#googlepaypaymentresult) with the payment token. `onPaymentSuccess` then receives the same
result with `encryptedPaymentData` set to `null`:

**_java:_**

```java
GooglePayConfig config = new GooglePayConfig("YourPSPID", "Your Shop");
config.setDisplayItems(Collections.singletonList(
    new GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, 1000L)
));
config.setTotalLabel("Total");

GooglePayPaymentSheetCallbacks callbacks = new GooglePayPaymentSheetCallbacks();
callbacks.setOnPaymentAuthorized((payment, completion) -> {
    // check the order, for example on your server
    completion.complete(GooglePayAuthorizationResult.success());
});

GooglePayComponent googlePay = sdk.googlePay(this, config, listener, callbacks);
```

**_kotlin:_**

```kotlin
val config = GooglePayConfig(pspid = "YourPSPID", merchantName = "Your Shop")
config.displayItems = listOf(GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, 1000L))
config.totalLabel = "Total"

val callbacks = GooglePayPaymentSheetCallbacks(
    onPaymentAuthorized = { payment, completion ->
        // check the order, for example on your server
        completion.complete(GooglePayAuthorizationResult.success())
    }
)

val googlePay = sdk.googlePay(this, config, listener, callbacks)
```

- Complete with `GooglePayAuthorizationResult.success()` to accept the payment. The payment sheet closes and
  `onPaymentSuccess` is called.
- Complete with `GooglePayAuthorizationResult.failure(message)` to reject the payment. The payment sheet stays open and
  shows your message, so your customer can change their details and confirm again. Optionally, pass a
  `GooglePaySheetErrorReason` as the second argument, for example `PAYMENT_DATA_INVALID`.
- The SDK calls `onPaymentAuthorized` on the main thread. You can call `completion.complete(...)` from any thread, for
  example when your server's answer arrives.
- Respond within 30 seconds. If `onPaymentAuthorized` throws an exception or completes with an invalid result, the
  payment sheet shows the message "The payment could not be completed. Please try again." The error is not sent to
  `onPaymentError`; the SDK only logs it.

When you use `onPaymentAuthorized`, you must also set `displayItems` and `totalLabel`. They define the line items and
the label of the total amount in the payment sheet:

| Options        | Description                                                                                                                                                                                                       |
|----------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `displayItems` | Line items shown in the payment sheet. Each `GooglePayDisplayItem` has a `label`, a `type` (`GooglePayDisplayItemType`) and an `amount` in the smallest unit of the currency of the payment context. Only `DISCOUNT` items can have a negative amount. |
| `totalLabel`   | Label of the total amount. Required when `displayItems` are set.                                                                                                                                                  |
| `totalStatus`  | `GooglePayTotalStatus.FINAL` (default) or `ESTIMATED`.                                                                                                                                                            |

### Updating the payment sheet

To update the price and the shipping options while the customer is in the payment sheet, pass
`GooglePayPaymentSheetCallbacks` with `onPaymentDataChanged` to `sdk.googlePay(...)`. The SDK calls it when the payment
sheet opens and whenever the customer changes the shipping address, the shipping option or the card. It receives a
[GooglePayPaymentDataChange](#googlepaypaymentdatachange), and you complete it with a
[GooglePayPaymentDataUpdate](#googlepaypaymentdataupdate):

**_java:_**

```java
long subtotal = 1000L;

GooglePayShippingConfig shipping = new GooglePayShippingConfig();
shipping.setOptions(Arrays.asList(
    new GooglePayShippingOption("standard", "Standard", "Delivery in 3-5 business days"),
    new GooglePayShippingOption("express", "Express", "Delivery in 1-2 business days")
));
shipping.setDefaultSelectedOptionId("standard");

GooglePayConfig config = new GooglePayConfig("YourPSPID", "Your Shop");
config.setShipping(shipping);
config.setDisplayItems(Collections.singletonList(
    new GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, subtotal)
));
config.setTotalLabel("Total");

GooglePayPaymentSheetCallbacks callbacks = new GooglePayPaymentSheetCallbacks();
callbacks.setOnPaymentAuthorized((payment, completion) ->
    completion.complete(GooglePayAuthorizationResult.success())
);
callbacks.setOnPaymentDataChanged((change, completion) -> {
    long shippingCost = "express".equals(change.getShippingOptionId()) ? 1000L : 500L;

    GooglePayPaymentDataUpdate update = new GooglePayPaymentDataUpdate();
    update.setTotal(subtotal + shippingCost);
    update.setDisplayItems(Arrays.asList(
        new GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, subtotal),
        new GooglePayDisplayItem("Shipping", GooglePayDisplayItemType.SHIPPING_OPTION, shippingCost)
    ));
    completion.complete(update);
});

GooglePayComponent googlePay = sdk.googlePay(this, config, listener, callbacks);
```

**_kotlin:_**

```kotlin
val subtotal = 1000L
val shippingCosts = mapOf("standard" to 500L, "express" to 1000L)

val config = GooglePayConfig(pspid = "YourPSPID", merchantName = "Your Shop")
config.shipping = GooglePayShippingConfig(
    options = listOf(
        GooglePayShippingOption("standard", "Standard", "Delivery in 3-5 business days"),
        GooglePayShippingOption("express", "Express", "Delivery in 1-2 business days")
    ),
    defaultSelectedOptionId = "standard"
)
config.displayItems = listOf(GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, subtotal))
config.totalLabel = "Total"

val callbacks = GooglePayPaymentSheetCallbacks(
    onPaymentAuthorized = { _, completion -> completion.complete(GooglePayAuthorizationResult.success()) },
    onPaymentDataChanged = { change, completion ->
        val shippingCost = shippingCosts.getValue(change.shippingOptionId ?: "standard")

        completion.complete(
            GooglePayPaymentDataUpdate(
                total = subtotal + shippingCost,
                displayItems = listOf(
                    GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, subtotal),
                    GooglePayDisplayItem("Shipping", GooglePayDisplayItemType.SHIPPING_OPTION, shippingCost)
                )
            )
        )
    }
)

val googlePay = sdk.googlePay(this, config, listener, callbacks)
```

To offer shipping options, set them in `shipping`:

| Options                            | Description                                                                                                                              |
|------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------|
| `shipping.options`                 | The shipping options the customer can select. Each `GooglePayShippingOption` has a unique `id`, a `label` and an optional `description`. |
| `shipping.defaultSelectedOptionId` | Optional. The `id` of the shipping option selected when the payment sheet opens. Must match one of the `shipping.options`.               |

The `callbackTrigger` of the change tells you what happened:

| Triggers           | Description                                                                                                                              |
|--------------------|------------------------------------------------------------------------------------------------------------------------------------------|
| `INITIALIZE`       | The payment sheet opened.                                                                                                                |
| `SHIPPING_ADDRESS` | The customer selected another shipping address. `shippingAddress` contains only the locality, administrative area, postal code and country code. |
| `SHIPPING_OPTION`  | The customer selected another shipping option. `shippingOptionId` contains its ID.                                                       |
| `PAYMENT_METHOD`   | The customer selected another card. `card` contains its network, type and partial billing address.                                       |

When you request a shipping address, each change also contains the current shipping address and the selected shipping
option (when shipping options are included). In your update, set only what changes:

| Fields            | Description                                                                                                                                                  |
|-------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `total`           | The new total amount in the smallest currency unit. The currency cannot change.                                                                              |
| `totalStatus`     | `GooglePayTotalStatus.FINAL` or `ESTIMATED`.                                                                                                                 |
| `displayItems`    | The new line items.                                                                                                                                          |
| `shippingOptions` | The new list of shipping options.                                                                                                                            |
| `error`           | A `GooglePaySheetError` shown in the payment sheet, with a `reason` (`GooglePaySheetErrorReason`, for example `SHIPPING_ADDRESS_UNSERVICEABLE`) and a `message`. |

The following rules apply:

- `onPaymentDataChanged` requires `shipping`, or `onPaymentAuthorized` together with `billingAddress`. With `shipping`,
  it also requires `onPaymentAuthorized`, `displayItems` and `totalLabel`.
- `shipping.options` requires `onPaymentDataChanged`, so that you can return the price of the selected option.
- The SDK calls `onPaymentDataChanged` on the main thread. You can call `completion.complete(...)` from any thread.
- Respond within 30 seconds. If `onPaymentDataChanged` throws an exception or completes with an invalid update, the
  payment sheet shows the message "The payment could not be completed. Please try again." and nothing changes. The
  error is not sent to `onPaymentError`; the SDK only logs it.

The [GooglePayPaymentResult](#googlepaypaymentresult) contains the `total` of your last successful update and the
`shippingOptionId` of the shipping option the customer selected.

### Completing the payment

`onPaymentSuccess` receives a [GooglePayPaymentResult](#googlepaypaymentresult). Send its `encryptedPaymentData` to
your server to create the payment. If you use `onPaymentAuthorized`, take `encryptedPaymentData` from the result passed
to `onPaymentAuthorized`. You can send it in one of two ways:

1. Send `encryptedPaymentData` to your server as is. Make a Create Payment request from your server with the
   `mobilePaymentMethodSpecificInput` object, where `paymentProductId` is `320`, and `encryptedPaymentData` is the
   payment token.
2. Encrypt it with the SDK, the same way as card data in
   [Encrypt payment information](#3-encrypt-payment-information), and send the `encryptedCustomerInput` to your
   server. Make a Create Payment request from your server with the `encryptedCustomerInput` and the
   `mobilePaymentMethodSpecificInput` object, where `paymentProductId` is `320`.

> Use the token exactly as you receive it in `encryptedPaymentData`. Do not change it, for example by quoting it.

**_java:_**

```java
// Way 2: encryptedPaymentData is the payment token
sdk.getPaymentProduct(320, paymentContext, new PaymentProductResponseListener() {
    @Override
    public void onSuccess(PaymentProduct paymentProduct) {
        PaymentRequest paymentRequest = new PaymentRequest(paymentProduct, null, false);
        paymentRequest.setValue("encryptedPaymentData", encryptedPaymentData);

        sdk.encryptPaymentRequest(paymentRequest, new PaymentRequestPreparedListener() {
            @Override
            public void onSuccess(EncryptedRequest encryptedRequest) {
                // Send encryptedRequest.getEncryptedCustomerInput() to your server.
            }

            @Override
            public void onFailure(@NonNull SdkException exception) {
                // handle error state
            }
        });
    }

    @Override
    public void onFailure(@NonNull SdkException exception) {
        // handle error state
    }
});
```

**_kotlin:_**

```kotlin
// Way 2: encryptedPaymentData is the payment token; the exception handling is omitted from this example
lifecycleScope.launch {
    val paymentProduct = sdk.getPaymentProduct(320, paymentContext)
    val paymentRequest = PaymentRequest(paymentProduct)
    paymentRequest.setValue("encryptedPaymentData", encryptedPaymentData)

    val encryptedRequest = sdk.encryptPaymentRequest(paymentRequest)
    // Send encryptedRequest.encryptedCustomerInput to your server.
}
```

Find the request your server sends to our platform in the Server-to-server chapter of our Google Pay guide.

### Using the mounted Google Pay component

`GooglePayComponent` offers the following methods:

| Methods                            | Description                                                                                                            |
|------------------------------------|------------------------------------------------------------------------------------------------------------------------|
| `mount(container, paymentContext)` | Shows the Google Pay button in the container. Call it again with a new payment context when the amount changes: the button is replaced. |
| `unmount()`                        | Removes the Google Pay button from the container.                                                                      |

> You can call `unmount()` at any time, including more than once. If you call `unmount()` or `mount(...)` while the
> payment sheet is open, the outcome of that payment is not sent to your `GooglePayEventListener`.

### Google Pay error handling

The Google Pay component sends all errors to `onPaymentError` as an `SdkException`. These are categorised as follows:

- `ConfigurationException`: Indicates that the component is misconfigured. Common causes include:
    - The configuration is not valid (for example, a missing `pspid`, a lower-case country code or both issuer
      country lists set).
    - The payment context and configuration have no country code.
    - The payment context contains a currency code that is not three upper-case letters, or a currency with more than
      two decimals.
- `ResponseException`: The Client API request for payment product 320 failed.
- `CommunicationException`: A network error occurred.
- `GooglePayException`: Covers every case where Google Pay cannot be used, and the errors returned by Google Pay. Its
  `code` is `SdkExceptionType.GOOGLE_PAY_EXCEPTION`. Read `exception.reason` to tell the cases apart:
    - `NOT_AVAILABLE` (`GooglePayException.REASON_NOT_AVAILABLE`): Google Pay is not available for your customer, or
      not set up for your session. Hide the Google Pay button.
    - `TIMEOUT` (`REASON_TIMEOUT`) and `AVAILABILITY_CHECK_FAILED` (`REASON_AVAILABILITY_CHECK_FAILED`): Google Pay did
      not answer in time, or the check failed. The original error is in `exception.cause`. Hide the Google Pay button.
    - Any other reason is the name of a Google status code, for example `DEVELOPER_ERROR`, and its number is in
      `exception.metadata["statusCode"]`. It points to a problem in your integration, or to missing or outdated Google
      Play services.

> The customer closing the payment sheet is not an error and calls `onPaymentCancel`.

## Development

### Running Tests

The SDK includes two types of tests:

#### Unit Tests

Unit tests use mocked dependencies and do not require any configuration. Run them with:

```bash
./gradlew test
```

#### Integration Tests

Integration tests make real API calls to the preprod environment and require valid credentials.

**Setup:**

1. Copy `local.properties.example` to `local.properties`:
   ```bash
   cp local.properties.example local.properties
   ```

2. Fill in your credentials in `local.properties`:
   ```properties
   ONLINEPAYMENTS_SDK_MERCHANT_ID=your-merchant-id
   ONLINEPAYMENTS_SDK_API_ID=your-api-key-id
   ONLINEPAYMENTS_SDK_API_SECRET=your-api-secret
   ```

3. Contact Worldline to obtain test credentials if you don't have them.

**Running Integration Tests:**

Run all tests (unit + integration):

```bash
./gradlew :onlinepayments-sdk:testDebugUnitTest
```

Integration tests are automatically included and will be skipped if credentials are not configured in
`local.properties`.

**Important Notes:**

- Integration tests will be automatically skipped if credentials are not configured
- Integration tests use session caching to avoid excessive API calls during development
- Integration tests are located in `src/test/kotlin/com/onlinepayments/sdk/client/android/integration/`

**Integration Test Coverage:**

The integration tests cover:

- Getting payment products from the real API
- Encrypting payment requests with real public keys
- IIN (card number) lookup functionality
- Session caching and invalidation
- Real payment product field validation
- End-to-end encryption workflows
