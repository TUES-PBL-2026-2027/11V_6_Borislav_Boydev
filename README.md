# 11V_6_Borislav_Boydev

# Sipy

**Sipy** is a smart watering system (*Интелигентна система за поливане*). A Sipy device
opens a valve on a schedule, and an Android app lets the user add devices and plan watering.

## Repository layout

| Folder | What it holds | Status |
|---|---|---|
| [`android/`](android/README.md) | The Android app (Java) | In progress |
| `cloud/` | Backend (planned: AWS — Cognito for sign-in, a REST API for devices and schedules) | Not started |
| `hardware/` | The Sipy device itself | Not started |
| `docs/` | Project documentation | Not started |

## How the pieces fit together

```
 Android app  ──HTTPS──▶  Cloud (AWS)  ◀────▶  Sipy device
 (sign in, devices,       (accounts,           (valve, sensors)
  schedules)               devices, schedules)
```

Each device has a sticker with a code such as `SIPY-4F2A-7K3M`. The user types it in the app
to register the device to their account.

## Getting started

See [`android/README.md`](android/README.md) to build and run the app.
