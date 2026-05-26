# SimApp — Developer Guide

## What It Does
Reads SMS from selected bank numbers and forwards them to your personal accounting server via REST API. Runs in the background for continuous monitoring.

## Build & Run
```bash
make build      # assembleDebug
make install    # install on connected device
make run        # build + install + launch
make logcat     # tail app logs
make uninstall  # remove from device
make clean      # clean build artifacts
```

APK at: `app/build/outputs/apk/debug/app-debug.apk` (~27MB)

## First Use
1. Open app → grant SMS permission
2. Go to **Settings** → enter Server URL + API Token → Save → Test Connection
3. Go to **Numbers** → tap "Select Bank Senders" to auto-check bank numbers → tap **Sync**
4. New SMS from those numbers will be forwarded automatically in the background

## API Endpoints
- `POST /api/sms` — send SMS batch (JSON body, Bearer token auth)
- `GET /api/ping` — health check

## Project Structure
```
com.simapp/
├── MainActivity.kt       # Permissions + entry
├── SimApp.kt             # Navigation (3 tabs)
├── model/                # SmsMessage, SyncLogEntry
├── sms/                  # SmsReader (query), SmsReceiver (broadcast)
├── api/                  # Retrofit service + client
├── data/                 # DataStore repositories
├── service/              # Foreground SyncService
└── ui/                   # Compose screens (numbers, settings, log)
```
