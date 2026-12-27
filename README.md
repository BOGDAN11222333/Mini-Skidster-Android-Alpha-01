# Mini-Skidster Android — Alpha 01

## Purpose

This is an independent test and learning project to develop a native Android application with Android Studio and Kotlin, using the existing Mini-Skidster MIT App Inventor application as the functional reference.

The project has three learning and development objectives:

1. **Study Android Studio and Kotlin** by understanding the tools, language, application structure, networking, debugging and testing.
2. **Overcome MIT App Inventor bottlenecks** encountered in the existing application, where native Android development may provide more flexibility and control.
3. **Prepare a more professional application** with a maintainable structure and room for future improvements.

## Main objective: same or better functionality

**The primary goal is to achieve the same or better functionality than the existing MIT App Inventor application.**

The native Android app must preserve all working functionality in the supplied MIT reference. A feature is not complete merely because it has been translated into Kotlin: it must be tested and compared with the MIT behavior.

A more professional appearance and better maintainability are important, but must not come at the cost of functionality, reliability or safety.

This is an Alpha test project, but it is also a potential foundation for migrating the complete Mini-Skidster application from MIT App Inventor to Android Studio. A decision to make that full migration will be made by the project owner after evaluating the results.

## Frozen reference baseline

### MIT App Inventor

- Expected reference file: `Mini_Skidsteer6_Android_studio.aia`
- This is a specially prepared AIA for this exercise. It is **not** identical to the earlier `Miniskidster6.0` reference: two unnecessary screens were removed.
- The screen historically named **"joistic test"** has that name only for historical reasons. No joystick logic is currently implemented there. Screen names must not be treated as proof that a feature exists.
- The supplied AIA will be placed in `Reference/MIT-App-Inventor/` by the project owner.
- Treat the supplied AIA as a read-only baseline.

### ESP32 firmware

- Target: ESP32 Dev Module (not ESP32-C3).
- Version: `1.0.0-dev.19`.
- Original repository: [BOGDAN11222333/Mini-Skidster](https://github.com/BOGDAN11222333/Mini-Skidster).
- Original source commit: [`6be407407a8a962b9898e399d15dcf3d5aea08ff`](https://github.com/BOGDAN11222333/Mini-Skidster/commit/6be407407a8a962b9898e399d15dcf3d5aea08ff).
- A source snapshot is stored in `Reference/ESP32-Firmware/ESP32-DevKit-dev.19/`.

The firmware snapshot is a reference only. **The Android application must adapt to the existing firmware protocol and behavior; firmware logic must not be changed as part of normal Android development.**

### Exceptional firmware-change rule

A firmware change is allowed only in a very limited exceptional situation. Before proposing one, the assistant must stop and issue a prominent **SPECIAL ALERT — FIRMWARE CHANGE** explaining:

- why a firmware change appears necessary;
- what exact behavior and files would be affected;
- what risks or regressions may result; and
- whether an Android-side solution exists.

No firmware change may be made without the project owner's explicit approval. The frozen reference snapshot must remain unchanged even if a separately approved experimental firmware copy is ever created.

## Project boundaries

- This repository is independent from the original Mini-Skidster repository.
- It is separate from the Mini-Skidster v2.0 firmware project.
- Do not modify the original repository's firmware or MIT app.
- Do not modify the frozen firmware or AIA reference copies in this repository.
- All native Android application development belongs under `AndroidApp/`.
- The project owner decides whether this Alpha project should eventually become a full replacement for the MIT application.

## Development method

Work in small, understandable steps:

1. Inspect the relevant MIT screens, components, blocks, variables and procedures.
2. Explain what the existing MIT implementation actually does.
3. Explain the corresponding Android Studio/Kotlin concepts.
4. Agree on the design and implementation before changing code.
5. Implement one feature at a time.
6. Compile and test on the Android device.
7. Compare the result against the MIT reference and record the outcome.

Do not infer functionality from screen names. Do not introduce unrequested features or unrelated changes. Explain code and decisions as part of the learning process.

## Repository layout

- `Reference/MIT-App-Inventor/` — owner-supplied, read-only AIA reference.
- `Reference/ESP32-Firmware/ESP32-DevKit-dev.19/` — frozen firmware source snapshot.
- `AndroidApp/` — native Android Studio project (to be initialized after reference inspection).
- `Documentation/` — feature mapping, learning notes, tests and progress records.

## Initial status

- Repository created for Alpha 01.
- Firmware snapshot is being established from the recorded dev.19 source commit.
- MIT AIA upload is pending from the project owner.
- Initial native Android implementation is committed under `AndroidApp/`.
- Implemented in the first alpha pass: BLE discovery/connection, BLE Wi-Fi provisioning, HTTP PING/STATUS, press-and-hold drive/arm/bucket controls, periodic command refresh, and basic diagnostics/log upload.

## Owner test milestone — BLE and Wi-Fi communication

**Status: passed on the owner's Samsung Galaxy Tab A7 Lite (Android 14) with the ESP32 Dev Module running the frozen dev.19 firmware.**

The owner has confirmed the following tests on the physical device:

| Test | Result |
|---|---|
| BLE scan discovers nearby devices | Passed |
| BLE connection to Mini-Skidster | Passed |
| Wi-Fi scan command and network list reception | Passed |
| Android app displays discovered Wi-Fi networks | Passed |
| Wi-Fi network selection and credential provisioning | Passed |
| ESP32 connects to Wi-Fi and reports its IP address | Passed |
| HTTP PING returns PONG | Passed |
| HTTP STATUS is requested and app displays Wi-Fi Connected, Vehicle Connected, Communication Active | Passed |

This milestone verifies BLE provisioning and the transition to HTTP communication over Wi-Fi. **Vehicle movement and servo controls have not yet been validated in this test milestone.** They remain the next hardware test stage.

No firmware changes were made for these tests.
