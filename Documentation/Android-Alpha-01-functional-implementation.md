# Android Alpha 01 — First functional implementation

Date: 2026-12-26

## Scope implemented

The native Android app under `AndroidApp/` now contains an initial implementation for the seven agreed feature areas:

1. BLE scan for the device named `MiniSkidster`, selection, GATT connection and service discovery.
2. BLE Wi-Fi provisioning using the dev.19 framed command protocol.
3. HTTP PING and STATUS requests.
4. Press-and-hold drive controls using the existing app's values: FW 70, BW -80, LH 80/0, RH 0/80. Releasing sends STOP.
5. Press-and-hold arm and bucket movement; release sends the corresponding STOP command.
6. Repeated active movement requests every 200 ms, serialized/coalesced HTTP control requests, and a stop request when the activity pauses.
7. A basic in-app diagnostic log and upload to the firmware's POST /debug-log endpoint.

## Firmware compatibility

The app targets the frozen classic ESP32 DevKit firmware reference `1.0.0-dev.19`. No firmware files, MIT AIA files, or original Mini-Skidster repository files were changed.

- BLE device name: `MiniSkidster`
- BLE service and characteristic UUIDs: as documented in the dev.19 firmware README and Config.h.
- BLE RX commands use angle-bracket frames, sent in 20-byte write chunks.
- BLE notifications are reassembled using the firmware's `@B...@E` framing.
- Wi-Fi scanning uses `<SCAN_WIFI>`; connection uses `<WIFI_CONNECT:ssid,password>`.
- HTTP endpoints: POST `/command`, GET `/status`, POST `/debug-log`.
- Drive and servo keepalive requests repeat every 200 ms, within the firmware's 600 ms safety timeout. Separate `<HEARTBEAT>` requests are not required while the relevant active command is being repeated.

## Important implementation notes and current limitations

- Android Bluetooth permissions are requested at runtime on Android 12 and newer. Android 11 and older use fine-location permission for BLE scanning.
- The app uses cleartext HTTP because the ESP32 local control server uses plain HTTP.
- The firmware provisioning payload uses a comma as the SSID/password separator. SSIDs containing commas cannot be represented unambiguously by this protocol.
- The UI is functional-first and remains an alpha layout, not a finished design.
- The current control repeater maintains one active held command at a time. Do not expect simultaneous drive and servo movement from this first implementation.
- A lost Wi-Fi connection, process termination, force-stop, or abrupt radio failure can prevent a final app STOP request from reaching the ESP32. The firmware's independent 600 ms movement timeout remains the safety fallback.
- The Android source has been reviewed against the firmware protocol, but no Android Gradle build, physical BLE connection, HTTP exchange, or vehicle test has been executed by the assistant. These must be verified on the owner's Android Studio installation and tablet.

## Owner test sequence

1. Fetch/pull the latest `main` branch and allow Android Studio to sync Gradle.
2. Build the project. If it fails, save the first compiler error and report it before attempting unrelated changes.
3. With the ESP32 powered and Serial Monitor open at 115200 baud, install and launch the app on the Samsung Galaxy Tab A7 Lite.
4. Grant the requested Nearby devices permissions. Turn Bluetooth on.
5. Press BLE SCAN. Confirm that `MiniSkidster` appears, then select it and press BLE CONNECT.
6. Confirm the BLE status becomes Connected. Check Serial Monitor for the ESP32 phone-connected message.
7. Press WI-FI SCAN. Select the intended 2.4 GHz network, enter its password and press WI-FI CONNECT. Confirm an IP address is received and the ESP32 reports Wi-Fi connected.
8. Press PING and STATUS. Confirm PING returns PONG and STATUS reports firmware `1.0.0-dev.19` and the ESP32 IP.
9. Before any motor test, place the vehicle securely with its wheels clear of the surface and keep people and loose objects clear. Test each drive button briefly; release must stop the motors. Verify the ESP32 Serial Monitor shows the expected commands.
10. Test arm and bucket one at a time, with the mechanism clear of obstructions. Hold briefly and release; confirm the corresponding stop command.
11. Upload the diagnostic log and confirm the ESP32 Serial Monitor prints the log between the debug-log markers.

Record build errors and observed behavior separately. Do not treat this implementation as validated until the owner completes the tests above.
