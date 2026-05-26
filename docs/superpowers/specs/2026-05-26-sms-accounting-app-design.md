# SMS Accounting App — Design Spec

## Purpose
An Android app that reads SMS messages from bank numbers, sends them to a personal accounting server via REST API, and runs in the background for continuous monitoring. Used for automating pricing control.

## Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Architecture:** Single-Activity MVVM
- **Networking:** Retrofit + OkHttp
- **Persistence:** Jetpack DataStore (preferences)
- **Background:** Foreground Service + `SmsBroadcastReceiver`
- **Min SDK:** 29 (Android 10)
- **Target SDK:** 34 (Android 14)

## Screens

### 1. Numbers Screen (Home)
- Lists all unique SMS senders with phone numbers
- Each row: checkbox + sender name/phone + "Bank" badge (auto-tagged via keywords)
- Search/filter bar
- FAB or bottom button: "Send Selected from Bank senders"
- Pull-to-refresh re-scans SMS inbox

### 2. Settings Screen
- Server URL text field
- API Token text field (masked)
- "Test Connection" button → hits server with a test ping
- "Selected numbers" — shows count, tap to manage

### 3. Log Screen
- List of recent syncs: timestamp, sender count, message count, success/error
- Empty state when no syncs yet

## Data Flow

### Bulk Send
1. User opens app → SMS ContentResolver queried for unique senders
2. User checks desired bank senders
3. Taps "Send Selected" → Foreground Service starts
4. Service queries all SMS from checked senders (batched)
5. POSTs to `POST /api/sms` with batch of messages
6. Result stored in local log (DataStore)

### Background Monitoring
1. `BroadcastReceiver` catches `SMS_RECEIVED` intent
2. Checks sender against user's selected list
3. If matched, starts Foreground Service
4. Service reads the new SMS and POSTs immediately

### Idempotency
- Track `lastSyncTimestamp` per sender
- Bulk sync only sends messages after last sync time
- Background monitoring sends each SMS once (no re-send on duplicates)

## API Contract

```
POST /api/sms
Headers:
  Authorization: Bearer <token>
  Content-Type: application/json

Body:
{
  "messages": [
    {
      "sender": "BankName",
      "phone": "+1234567890",
      "body": "Your a/c X123 credited $500.00 on 15 Jan",
      "timestamp": "2026-05-26T10:30:00Z",
      "type": "inbox"
    }
  ]
}

Response 200:
  { "status": "ok", "count": 1 }

Response 401:
  { "error": "unauthorized" }
```

Batch size: 50 messages per request.

## Permissions
- `android.permission.READ_SMS` — runtime request, required
- `android.permission.RECEIVE_SMS` — manifest + runtime for background monitoring
- `android.permission.POST_NOTIFICATIONS` — Android 13+ for foreground service
- `android.permission.FOREGROUND_SERVICE` — manifest
- `android.permission.INTERNET` — manifest

## Key Dependencies
```kotlin
// build.gradle.kts (app)
dependencies {
    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.10.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Networking
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
```

## Project Structure
```
app/src/main/java/com/simapp/
├── MainActivity.kt
├── SimApp.kt                     (NavHost)
├── sms/
│   ├── SmsReader.kt              (ContentResolver queries)
│   └── SmsReceiver.kt            (BroadcastReceiver)
├── api/
│   ├── ApiService.kt             (Retrofit interface)
│   └── ApiClient.kt              (OkHttp + Retrofit setup)
├── data/
│   ├── SettingsRepository.kt     (DataStore wrapper)
│   └── LogRepository.kt
├── model/
│   ├── SmsMessage.kt
│   └── SyncLogEntry.kt
├── service/
│   └── SyncService.kt            (Foreground Service)
├── ui/
│   ├── numbers/
│   │   ├── NumbersScreen.kt
│   │   └── NumbersViewModel.kt
│   ├── settings/
│   │   ├── SettingsScreen.kt
│   │   └── SettingsViewModel.kt
│   └── log/
│       ├── LogScreen.kt
│       └── LogViewModel.kt
```

## Non-Goals
- No encryption/decryption of SMS data
- No multi-user support
- No scheduled/periodic sync (only on-demand + real-time)
- No SMS backup/restore — only sending to server
