# In-App Purchases Configuration for MANMe

## Overview
This guide configures premium features in MANMe to generate sustainable revenue while keeping core security features free.

## Architecture

### Free Tier (Core Security)
```
✓ Basic surveillance blocker
✓ Data exfiltration guard
✓ Local device logging
✓ Basic multi-device connection
✓ Up to 30 days of logs
```

### Premium Tier ($4.99/month or $44.99/year)
```
✓ Everything in Free +
✓ Cloud log storage (unlimited)
✓ Multi-device dashboard
✓ Advanced threat analytics
✓ Priority support
✓ 12-month log retention
✓ Custom security policies
✓ Export logs (PDF/CSV)
```

### Enterprise Tier ($14.99/month or $149.99/year)
```
✓ Everything in Premium +
✓ Dedicated backend server
✓ API access
✓ Custom integrations
✓ Team management (up to 10 devices)
✓ Advanced audit logs
✓ SLA support
✓ Encryption key management
```

---

## Google Play In-App Purchases Setup

### Step 1: Create Merchant Account
```bash
1. Go to Google Play Console
   → https://play.google.com/console

2. Create Developer Account ($25)
   → Agree to developer agreement
   → Setup payout method

3. Receive $100 Google Play credit
   → Apply to app promotion or dev costs
```

### Step 2: Configure Product IDs
Create these subscription products in Play Console:

```
Premium Monthly:
  Product ID: manme_premium_monthly
  Title: MANMe Premium (Monthly)
  Description: Unlimited cloud logs, advanced analytics
  Price: $4.99/month
  Billing Cycle: Monthly
  
Premium Annual:
  Product ID: manme_premium_annual
  Title: MANMe Premium (Annual)
  Description: Same as monthly - billed once per year
  Price: $44.99/year
  Billing Cycle: Annual
  
Enterprise Monthly:
  Product ID: manme_enterprise_monthly
  Title: MANMe Enterprise (Monthly)
  Description: Team management, custom integrations
  Price: $14.99/month
  Billing Cycle: Monthly
```

### Step 3: Implement Billing Client

```kotlin
// app/build.gradle - Add dependency
dependencies {
    implementation 'com.android.billingclient:billing:6.0.0'
}
```

```kotlin
// SubscriptionManager.kt
package com.manme.billing

import android.content.Context
import com.android.billingclient.api.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SubscriptionManager(context: Context) {
    
    private val billingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases()
        .build()
    
    private val _subscriptionState = MutableStateFlow<SubscriptionState>(SubscriptionState.FREE)
    val subscriptionState = _subscriptionState.asStateFlow()
    
    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        }
    }
    
    fun startConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() {
                // Retry connection
            }
            
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    querySubscriptions()
                }
            }
        })
    }
    
    private fun querySubscriptions() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductIds(listOf(
                "manme_premium_monthly",
                "manme_premium_annual",
                "manme_enterprise_monthly"
            ))
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        
        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                // Update UI with available products
            }
        }
    }
    
    fun launchPremiumPurchase(activity: android.app.Activity) {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductIds(listOf("manme_premium_monthly"))
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        
        billingClient.queryProductDetailsAsync(params) { _, productDetailsList ->
            if (productDetailsList.isNotEmpty()) {
                val productDetails = productDetailsList[0]
                val offerToken = productDetails.subscriptionOfferDetails?.get(0)?.offerToken ?: return@queryProductDetailsAsync
                
                val productDetailsParamsList = listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .setOfferToken(offerToken)
                        .build()
                )
                
                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(productDetailsParamsList)
                    .build()
                
                billingClient.launchBillingFlow(activity, billingFlowParams)
            }
        }
    }
    
    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            acknowledgePurchase(purchase)
            updateSubscriptionState(purchase.products[0])
        }
    }
    
    private fun acknowledgePurchase(purchase: Purchase) {
        if (!purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(params)
        }
    }
    
    private fun updateSubscriptionState(productId: String) {
        val state = when (productId) {
            "manme_premium_monthly", "manme_premium_annual" -> SubscriptionState.PREMIUM
            "manme_enterprise_monthly" -> SubscriptionState.ENTERPRISE
            else -> SubscriptionState.FREE
        }
        _subscriptionState.value = state
    }
}

enum class SubscriptionState {
    FREE,
    PREMIUM,
    ENTERPRISE
}
```

### Step 4: UI Integration

```kotlin
// SettingsActivity.kt
package com.manme.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.manme.billing.SubscriptionManager
import com.manme.billing.SubscriptionState
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {
    
    private lateinit var subscriptionManager: SubscriptionManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        
        subscriptionManager = SubscriptionManager(this)
        subscriptionManager.startConnection()
        
        lifecycleScope.launch {
            subscriptionManager.subscriptionState.collect { state ->
                updateUI(state)
            }
        }
        
        findViewById<android.widget.Button>(R.id.btn_upgrade).setOnClickListener {
            subscriptionManager.launchPremiumPurchase(this)
        }
    }
    
    private fun updateUI(state: SubscriptionState) {
        val statusText = when (state) {
            SubscriptionState.FREE -> "Free Plan - Upgrade to Premium"
            SubscriptionState.PREMIUM -> "Premium Subscriber ✓"
            SubscriptionState.ENTERPRISE -> "Enterprise Subscriber ✓"
        }
        
        findViewById<android.widget.TextView>(R.id.subscription_status).text = statusText
    }
}
```

---

## Revenue Backend

### Server-Side Validation

```kotlin
// Verify purchase on backend (Node.js example)
import { google } from 'googleapis'

const androidPublisher = google.androidpublisher('v3')

async function verifySubscription(packageName: string, subscriptionId: string, token: string) {
    const auth = await google.auth.getClient({
        keyFile: 'service-account.json',
        scopes: ['https://www.googleapis.com/auth/androidpublisher']
    })
    
    const result = await androidPublisher.purchases.subscriptions.get({
        auth,
        packageName,
        subscriptionId,
        token
    })
    
    return result.data.paymentState === 1 // 1 = Received, 0 = Pending
}
```

---

## Revenue Projections

### Conservative Model
```
DAU: 1,000
Monthly Active Users: 10,000
Conversion Rate: 2% (industry standard for apps)

Premium Conversions: 200 users/month
  - Annual plan (40%): 80 × $44.99 = $3,599
  - Monthly plan (60%): 120 × $4.99 = $599
  - Monthly Revenue: $4,198

Enterprise Conversions: 5 users/month
  - All annual: 5 × $149.99 = $750
  - Monthly Revenue: $750

Total Monthly Revenue: $4,948 (conservative)
Google Commission (30%): -$1,485
Net Revenue: $3,463/month
```

### Aggressive Model (6 months)
```
DAU: 50,000
Monthly Active Users: 100,000
Conversion Rate: 3% (with good marketing)

Premium: 2,500 users × $5.24 avg = $13,100
Enterprise: 50 users × $149.99 = $7,500

Total Gross: $20,600/month
Net (70%): $14,420/month
```

---

## Analytics & Monitoring

```kotlin
// Track premium feature usage
import android.util.Log

class PremiumFeatureTracker {
    fun trackFeatureUsage(featureName: String, state: SubscriptionState) {
        if (state == SubscriptionState.FREE) {
            Log.w("PREMIUM_FEATURE", "User attempted: $featureName (Free plan)")
            // Show upgrade prompt
        } else {
            Log.d("PREMIUM_FEATURE", "Premium user using: $featureName")
        }
    }
}
```

---

## Compliance & Support

- **Refund Policy**: Compliant with Google Play (30-day refunds)
- **Privacy**: User purchase data handled per Google's requirements
- **Support**: In-app support link to help@manme.app
- **Terms**: Include subscription terms in app

---

## Next Steps

1. Register Google Play Developer Account ($25)
2. Create products in Play Console
3. Implement BillingClient in app
4. Add premium UI flow
5. Test with sandbox accounts
6. Submit app for review
7. Monitor revenue and conversion rates

---

Expected Timeline: 2-3 weeks from setup to launch
Expected First Month Revenue: $200-500
Expected Month 3 Revenue: $2,000-5,000+
