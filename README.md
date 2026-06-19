# Adept Hetzner

A small, focused Android app to perform **power actions** on existing
[Hetzner Cloud](https://docs.hetzner.cloud/) servers from your phone.

It does exactly four things and nothing more:

- **View** your existing Hetzner Cloud servers
- **Start** a server
- **Shutdown** a server (graceful ACPI shutdown)
- **Restart / reboot** a server

It cannot create, delete, rebuild, resize or otherwise modify servers, and it
does not manage SSH keys, firewalls, volumes, images, networks or snapshots.

## Features

- Written in **Kotlin** with a **Jetpack Compose** UI.
- Uses the **official Hetzner Cloud API** (`https://api.hetzner.cloud/v1`).
- The API token is entered in-app and stored with
  **`EncryptedSharedPreferences`** (encrypted at rest, key held in the Android
  Keystore). The token is never hardcoded and is excluded from backups.
- Server list shows, per server:
  - Name
  - Status (colour-coded)
  - Public IPv4 address
  - Server type (when available)
- Each server card has **Start**, **Shutdown** and **Restart** buttons.
- Every action asks for **confirmation** first.
- **Loading states** are shown while an action runs.
- **Success and error messages** are shown via snackbars.
- The server list **refreshes automatically** after an action completes.

## Getting a token

Create a token in the Hetzner Cloud Console under **Security → API Tokens**
with **Read & Write** permission (write is required for power actions). Paste it
into the app's first screen; it is saved encrypted on the device.

## Project structure

```
app/src/main/java/sr/adept/adepthetzner/
├── MainActivity.kt              # App entry, token gate + navigation
├── data/
│   ├── Models.kt                # Serializable API models (subset)
│   ├── TokenStore.kt            # EncryptedSharedPreferences token storage
│   └── HetznerRepository.kt     # OkHttp client: list + power actions only
└── ui/
    ├── ServerViewModel.kt       # State management
    ├── TokenScreen.kt           # Secure token entry
    └── ServerListScreen.kt      # Server cards, actions, confirmation dialogs
```

## Building

Standard Gradle Android build:

```
./gradlew :app:assembleDebug
```

> Note: building requires access to Google's Maven repository
> (`dl.google.com` / `maven.google.com`) for the Android Gradle Plugin and
> AndroidX libraries.

## Security notes

- The token is stored only on-device in `EncryptedSharedPreferences` and sent
  exclusively to `api.hetzner.cloud` over HTTPS as a Bearer token.
- The encrypted preferences file is excluded from cloud backup and device
  transfer, because its Keystore-backed master key cannot be restored
  elsewhere.
