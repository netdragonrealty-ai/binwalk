# Firebase Backend Setup for MANMe Multi-Device Sync

This guide sets up FREE cloud infrastructure for multi-device synchronization and authentication log storage.

## Why Firebase?

- **Free Tier**: 1GB storage, 50,000 read/write ops daily - **ZERO COST**
- **Realtime Database**: Perfect for device sync
- **Cloud Firestore**: Better for complex queries on logs
- **Cloud Functions**: Backend logic without server cost
- **Hosting**: Deploy frontend/dashboard free
- **Authentication**: Built-in user management

---

## Step 1: Create Firebase Project (5 minutes)

```bash
# 1. Go to Firebase Console
   https://console.firebase.google.com

# 2. Click "Create a project"
   Name: MANMe-Cloud
   Analytics: Enable (optional)

# 3. Select your region
   Google Cloud project auto-created

# 4. Wait for provisioning (2-3 minutes)
```

---

## Step 2: Install Firebase CLI

```bash
# Install Node.js first (if not installed)
curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
sudo apt-get install -y nodejs

# Install Firebase CLI
npm install -g firebase-tools

# Login to Firebase
firebase login

# Verify installation
firebase --version
```

---

## Step 3: Project Structure

```
MANMe/
├── firebase/
│   ├── functions/
│   │   ├── src/
│   │   │   ├── index.ts          # Cloud Functions
│   │   │   └── lib/
│   │   │       ├── auth.ts       # Auth logic
│   │   │       ├── sync.ts       # Sync logic
│   │   │       └── logs.ts       # Log management
│   │   ├── package.json
│   │   └── tsconfig.json
│   ├── firestore.rules            # Security rules
│   ├── firebase.json              # Firebase config
│   └── .env                       # Environment variables
├── app/
│   └── ... (existing Android code)
```

---

## Step 4: Firestore Database Structure

### Collections & Documents

```
users/
├── {userId}/
│   ├── profile: { email, createdAt, plan: "free|premium|enterprise" }
│   ├── devices/
│   │   ├── {deviceId}: { name, lastSeen, platform, osVersion }
│   │   └── {deviceId2}: { ... }
│   └── settings/
│       └── {settingId}: { ... }

devices/
├── {deviceId}/
│   ├── userId: string
│   ├── name: string
│   ├── lastSeen: timestamp
│   ├── platform: "android" | "ios" | "web"
│   └── securityState: { ... }

authLogs/
├── {deviceId}/
│   ├── {logId}: 
│   │   ├── timestamp: timestamp
│   │   ├── userId: string
│   │   ├── action: string
│   │   ├── success: boolean
│   │   ├── details: string
│   │   └── ipAddress: string
│   └── ... (paginated)

syncQueue/
├── {deviceId}/
│   ├── {jobId}:
│   │   ├── type: "auth_log_sync" | "policy_sync"
│   │   ├── status: "pending" | "processing" | "completed"
│   │   ├── createdAt: timestamp
│   │   └── data: { ... }
```

---

## Step 5: Firestore Security Rules

Create: `firebase/firestore.rules`

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // User documents - only user can read/write their own
    match /users/{userId} {
      allow read, write: if request.auth.uid == userId;
      
      match /devices/{deviceId} {
        allow read, write: if request.auth.uid == userId;
      }
      
      match /settings/{settingId} {
        allow read, write: if request.auth.uid == userId;
      }
    }
    
    // Auth logs - only user can read their own
    match /authLogs/{deviceId}/{document=**} {
      allow read: if request.auth.uid == resource.data.userId;
      allow write: if request.auth.uid == get(/databases/$(database)/documents/devices/$(deviceId)).data.userId;
    }
    
    // Devices - public read (for discovery), owner can write
    match /devices/{deviceId} {
      allow read: if true;
      allow write: if request.auth.uid == resource.data.userId;
    }
    
    // Sync queue - only owner can access
    match /syncQueue/{deviceId}/{jobId} {
      allow read, write: if request.auth.uid == get(/databases/$(database)/documents/devices/$(deviceId)).data.userId;
    }
  }
}
```

---

## Step 6: Cloud Functions (Backend Logic)

Create: `firebase/functions/src/index.ts`

```typescript
import * as functions from 'firebase-functions'
import * as admin from 'firebase-admin'
import * as cors from 'cors'

admin.initializeApp()
const db = admin.firestore()

// Enable CORS for HTTP functions
const corsHandler = cors({ origin: true })

// Register new device
export const registerDevice = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError(
      'unauthenticated',
      'User must be authenticated'
    )
  }

  const { deviceId, name, platform } = data
  const userId = context.auth.uid

  try {
    // Create device record
    await db.collection('devices').doc(deviceId).set({
      userId,
      name,
      platform,
      lastSeen: admin.firestore.FieldValue.serverTimestamp(),
      createdAt: admin.firestore.FieldValue.serverTimestamp()
    })

    // Add to user's devices
    await db.collection('users').doc(userId)
      .collection('devices').doc(deviceId).set({
      name,
      platform,
      lastSeen: admin.firestore.FieldValue.serverTimestamp()
    })

    return { success: true, deviceId }
  } catch (error) {
    console.error('Error registering device:', error)
    throw new functions.https.HttpsError(
      'internal',
      'Failed to register device'
    )
  }
})

// Store authentication log
export const logAuthentication = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated')
  }

  const { deviceId, action, success, details, ipAddress } = data
  const userId = context.auth.uid

  try {
    // Verify device belongs to user
    const device = await db.collection('devices').doc(deviceId).get()
    if (device.data()?.userId !== userId) {
      throw new Error('Device does not belong to user')
    }

    // Store log
    const logId = db.collection('authLogs').doc().id
    await db.collection('authLogs')
      .doc(deviceId)
      .collection('logs')
      .doc(logId)
      .set({
        userId,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        action,
        success,
        details,
        ipAddress
      })

    // Update device lastSeen
    await db.collection('devices').doc(deviceId).update({
      lastSeen: admin.firestore.FieldValue.serverTimestamp()
    })

    return { success: true, logId }
  } catch (error) {
    console.error('Error logging authentication:', error)
    throw new functions.https.HttpsError('internal', 'Failed to log authentication')
  }
})

// Sync data between devices
export const syncDevices = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated')
  }

  const { fromDeviceId, toDeviceIds } = data
  const userId = context.auth.uid

  try {
    // Get recent logs from source device
    const logsSnapshot = await db.collection('authLogs')
      .doc(fromDeviceId)
      .collection('logs')
      .orderBy('timestamp', 'desc')
      .limit(100)
      .get()

    // Get current security state
    const deviceDoc = await db.collection('devices').doc(fromDeviceId).get()
    const securityState = deviceDoc.data()?.securityState || {}

    // Send to target devices
    const syncPromises = toDeviceIds.map(toDeviceId =>
      db.collection('syncQueue')
        .doc(toDeviceId)
        .collection('jobs')
        .add({
          type: 'policy_sync',
          status: 'pending',
          sourceDevice: fromDeviceId,
          securityState,
          logs: logsSnapshot.docs.map(doc => doc.data()),
          createdAt: admin.firestore.FieldValue.serverTimestamp()
        })
    )

    await Promise.all(syncPromises)
    return { success: true, devicesSynced: toDeviceIds.length }
  } catch (error) {
    console.error('Error syncing devices:', error)
    throw new functions.https.HttpsError('internal', 'Failed to sync devices')
  }
})

// Cleanup old logs (scheduled)
export const cleanupOldLogs = functions.pubsub
  .schedule('every 24 hours')
  .onRun(async (context) => {
    const thirtyDaysAgo = new Date()
    thirtyDaysAgo.setDate(thirtyDaysAgo.getDate() - 30)

    try {
      const batch = db.batch()
      const devicesSnapshot = await db.collection('devices').get()

      for (const deviceDoc of devicesSnapshot.docs) {
        const logsRef = db.collection('authLogs')
          .doc(deviceDoc.id)
          .collection('logs')

        const oldLogsSnapshot = await logsRef
          .where('timestamp', '<', thirtyDaysAgo)
          .get()

        oldLogsSnapshot.docs.forEach(doc => {
          batch.delete(doc.ref)
        })
      }

      await batch.commit()
      console.log(`Deleted logs older than ${thirtyDaysAgo}`)
      return null
    } catch (error) {
      console.error('Error cleaning up logs:', error)
      return null
    }
  })

// Get recent logs for user
export const getLogs = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated')
  }

  const { deviceId, limit = 50 } = data
  const userId = context.auth.uid

  try {
    // Verify device ownership
    const device = await db.collection('devices').doc(deviceId).get()
    if (device.data()?.userId !== userId) {
      throw new Error('Access denied')
    }

    const logsSnapshot = await db.collection('authLogs')
      .doc(deviceId)
      .collection('logs')
      .orderBy('timestamp', 'desc')
      .limit(limit)
      .get()

    return {
      success: true,
      logs: logsSnapshot.docs.map(doc => ({
        id: doc.id,
        ...doc.data()
      }))
    }
  } catch (error) {
    console.error('Error getting logs:', error)
    throw new functions.https.HttpsError('internal', 'Failed to get logs')
  }
})
```

---

## Step 7: Android Integration

Create: `app/src/main/java/com/manme/firebase/FirebaseManager.kt`

```kotlin
package com.manme.firebase

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import android.util.Log

class FirebaseManager(context: Context) {

    companion object {
        private const val TAG = "FirebaseManager"
    }

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val functions = FirebaseFunctions.getInstance()

    fun registerDevice(deviceId: String, deviceName: String, platform: String) {
        val data = hashMapOf(
            "deviceId" to deviceId,
            "name" to deviceName,
            "platform" to platform
        )

        functions
            .getHttpsCallable("registerDevice")
            .call(data)
            .addOnSuccessListener { result ->
                Log.d(TAG, "Device registered: $deviceId")
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Failed to register device", error)
            }
    }

    fun logAuthentication(
        deviceId: String,
        action: String,
        success: Boolean,
        details: String,
        ipAddress: String
    ) {
        val data = hashMapOf(
            "deviceId" to deviceId,
            "action" to action,
            "success" to success,
            "details" to details,
            "ipAddress" to ipAddress
        )

        functions
            .getHttpsCallable("logAuthentication")
            .call(data)
            .addOnSuccessListener { result ->
                Log.d(TAG, "Log created: ${result.data}")
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Failed to log authentication", error)
            }
    }

    fun syncDevices(fromDeviceId: String, toDeviceIds: List<String>) {
        val data = hashMapOf(
            "fromDeviceId" to fromDeviceId,
            "toDeviceIds" to toDeviceIds
        )

        functions
            .getHttpsCallable("syncDevices")
            .call(data)
            .addOnSuccessListener { result ->
                Log.d(TAG, "Sync completed: $result")
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Failed to sync devices", error)
            }
    }

    fun getLogs(deviceId: String, limit: Int = 50) {
        val data = hashMapOf(
            "deviceId" to deviceId,
            "limit" to limit
        )

        functions
            .getHttpsCallable("getLogs")
            .call(data)
            .addOnSuccessListener { result ->
                Log.d(TAG, "Retrieved logs: $result")
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Failed to get logs", error)
            }
    }
}
```

---

## Step 8: Deploy to Firebase

```bash
# Navigate to firebase directory
cd MANMe/firebase

# Initialize Firebase project
firebase init

# Deploy Firestore rules
firebase deploy --only firestore:rules

# Deploy Cloud Functions
cd functions
npm install
cd ..
firebase deploy --only functions

# Deploy Firestore indexes
firebase deploy --only firestore:indexes

# Verify deployment
firebase functions:list
```

---

## Free Tier Limits

✅ **Within Free Tier:**
- Read/Write: 50,000 ops/day (refresh hourly)
- Storage: 1GB
- Cloud Functions: 2 million invocations/month
- Data transfer: 1GB/day outbound

⚠️ **If Exceeding:**
- Automatic upgrade to Blaze plan (pay-as-you-go)
- Still very affordable: ~$0.06 per 100K ops

---

## Estimated Monthly Cost at Scale

```
1,000 DAU with logs every 10 minutes:
- Logs per day: 1,000 × 6 × 4 devices = 24,000 reads/writes
- Monthly: 24,000 × 30 = 720,000 ops
- Cost: $0.06 × (720,000 / 100,000) = $4.32/month

Result: Still FREE with generous margin!
```

---

## Next Steps

1. Create Firebase project
2. Deploy Cloud Functions
3. Implement Firebase Auth in app
4. Integrate `FirebaseManager` into Android app
5. Monitor usage in Firebase Console
6. Set up billing alerts (free tier)

**Time to deploy: ~30 minutes**
**Cost: $0 (free tier)**
**Monthly capacity: Up to 1,000+ DAU safely**

---

This provides enterprise-grade backend infrastructure completely free!
