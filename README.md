<div align="center">

<img src="app/src/main/res/drawable/ic_vertiguide_mark.jpg" alt="VertiGuide App Icon" width="96" height="96" />

# VertiGuide

**Sensor-Guided BPPV Inner-Ear Repositioning & 3D Semicircular Canal Trainer**

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-4FD1C5?style=flat-square&logo=android&logoColor=0B1016)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](app/build.gradle.kts)
[![Gradle](https://img.shields.io/badge/Gradle-9.3.1%20Wrapper-02303A?style=flat-square&logo=gradle&logoColor=4FD1C5)](gradle/wrapper/gradle-wrapper.properties)
[![Storage](https://img.shields.io/badge/Privacy-100%25%20On--Device%20Room-F6AD55?style=flat-square)](#privacy--local-persistence)

<br />

<img src="app/src/main/res/drawable/img_ear_labyrinth_hero.jpg" alt="VertiGuide Inner Ear Semicircular Canals" width="680" />

</div>

---

## Overview

**VertiGuide** is a calm, low-glare Android companion designed to guide users through clinician-recommended **Benign Paroxysmal Positional Vertigo (BPPV)** canalith repositioning maneuvers while the phone is strapped securely to the **forehead** or **side of the face**.

Using real-time quaternion sensor fusion, VertiGuide eliminates guesswork around head extension angles, 45°/90° yaw turns, and hold durations—while animating gravity-driven otoconia crystal movement inside a **live 3D simulation of the affected inner ear**.

> **Clinical Notice:** VertiGuide is an educational and positional-guidance aid intended to support maneuvers recommended by a healthcare professional. Stop immediately if you experience neck pain, numbness, vision changes, or severe discomfort.

---

## Key Capabilities

| Capability | Details |
| :--- | :--- |
| **3D Head Motion Tracking** | Gimbal-lock-free quaternion fusion via `TYPE_GAME_ROTATION_VECTOR` (with automatic fallback to `TYPE_ROTATION_VECTOR` or Accelerometer + Gyroscope complementary filtering). |
| **Multi-Mount Calibration** | Supports **Forehead**, **Left Side of Face**, and **Right Side of Face** strap positions with an upright gravity-leveled **Zero Calibration** step (instant or 3s hands-free countdown). |
| **Live 3D Inner-Ear Simulation** | Real-time 3D perspective Compose Canvas rendering the **Posterior**, **Horizontal**, and **Anterior** semicircular canals, **Utricle**, gravity vector, and fluid-damped **otoconia crystals** for either Left or Right ear. |
| **Four Clinical Maneuvers** | Guided workflows and interactive 3D step previews for **Epley**, **Semont**, **Brandt-Daroff**, and **BBQ Roll (Lempert)** maneuvers. |
| **Dual-Channel Audio Coaching** | Spoken `TextToSpeech` step instructions, alignment confirmations, and countdown prompts paired with gentle alignment-lock and completion chimes. |
| **Calm Nocturnal UI** | Low-glare obsidian dark theme (`#0B1016`) with high-contrast teal alignment indicators (`#4FD1C5`), warm amber cues (`#F6AD55`), and `FLAG_KEEP_SCREEN_ON` during active sessions. |
| **Private Progress Tracking** | On-device **Room SQLite** history with pre/post-session dizziness severity logging, alignment accuracy metrics, and a native pre-vs-post recovery trend chart. |

---

## Supported Repositioning Maneuvers

| Maneuver | Target Canal | Steps | Typical Duration | Primary Use Case |
| :--- | :--- | :---: | :---: | :--- |
| **Epley Maneuver** | Posterior Canal | 5 | 3–4 min | Gold-standard repositioning for classic posterior canal BPPV using 45° head turns and 25° head extension. |
| **Semont Liberatory** | Posterior Canal | 4 | 3 min | Brisk side-to-side liberatory arc when neck extension is uncomfortable or crystals adhere near the cupula. |
| **Brandt-Daroff** | Posterior Canal | 4 | 3 min | Alternating side-lying habituation and residual crystal dispersal cycle. |
| **Lempert (BBQ Roll)** | Horizontal (Lateral) Canal | 5 | 3–4 min | Sequential 90° body-and-head rotations away from the affected ear for lateral canal BPPV. |

---

## Sensor Calibration & Coordinate System

VertiGuide maps device orientation into a unified right-handed **Anatomical Head Frame** (`+X` Left, `+Y` Crown/Up, `+Z` Nose/Forward) so every target angle and crystal gravity vector remains identical regardless of where the phone is strapped:

```
              +Y (Crown / Up)
               ▲
               │   +Z (Nose / Forward)
               │  ╱
               │ ╱
  +X (Left) ◄──┼──► (Right)
```

| Strap Mount Position | Mount Transform Applied | Calibration Posture |
| :--- | :--- | :--- |
| **Forehead** | Identity (`0°` around Head `+Y`) | Phone flat on forehead, screen facing outward, top edge pointing up. |
| **Left Side of Face** | `+90°` rotation around Head `+Y` | Phone flat on left temple/cheek, screen facing left, top edge pointing up. |
| **Right Side of Face** | `-90°` rotation around Head `+Y` | Phone flat on right temple/cheek, screen facing right, top edge pointing up. |

---

## Architecture

```mermaid
flowchart TB
    subgraph UI["UI Layer (Jetpack Compose • Material 3)"]
        Home["Guide Home\n(Ear, Mount, Protocol, Pre-Score)"]
        Active["Active Guided Session\n(Calibration • 3D Ear Canvas • Target Ring)"]
        Library["Maneuvers Library\n(4 Protocols • Interactive 3D Step Preview)"]
        History["Recovery Progress\n(Trend Chart • Local Session Log)"]
    end

    subgraph VM["State & Physics Layer (ViewModels)"]
        SVM["SessionViewModel\n(30fps Tracking Loop • Tolerance & Hold Timer)"]
        HVM["HistoryViewModel\n(KPI & Symptom Delta Aggregation)"]
        Physics["CrystalPhysicsEngine\n(Gravity-Tangent Canal Spline Physics)"]
    end

    subgraph Platform["Sensors, Audio & Local Storage"]
        Tracker["HeadOrientationTracker\n(GameRotationVector / Accel+Gyro)"]
        Audio["AudioGuidanceManager\n(TextToSpeech + ToneGenerator Chimes)"]
        Room["Room Database & DataStore\n(ManeuverSessionEntity • User Prefs)"]
    end

    Home --> SVM
    Active --> SVM
    Library --> SVM
    History --> HVM
    SVM --> Tracker
    SVM --> Audio
    SVM --> Physics
    SVM --> Room
    HVM --> Room
```

---

## Building APKs with Gradle Wrapper

The repository includes a pre-configured **Gradle 9.3.1 Wrapper** (`./gradlew` on macOS/Linux and `gradlew.bat` on Windows) so no global Gradle installation is required.

### Debug APK

```bash
# macOS / Linux
./gradlew assembleDebug

# Windows
gradlew.bat assembleDebug
```

Output path:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Release APK

Release signing reads credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) with key alias `upload`:

```bash
# macOS / Linux
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew assembleRelease
```

Output path:
```text
app/build/outputs/apk/release/app-release.apk
```

### Running Unit & Robolectric Tests

```bash
./gradlew :app:testDebugUnitTest
```

Tests verify:
- Gimbal-lock-free quaternion head posture extraction at 115° supine extension
- Left/Right ear clinical parameterization across all 4 maneuvers
- Gravity-driven otoconia crystal movement along semicircular canal splines
- Room database session persistence and deletion via Robolectric

---

## Privacy & Local Persistence

- **Zero Sign-In Required:** No accounts, cloud uploads, or analytics SDKs.
- **On-Device Room Database:** Session records (maneuver, ear, mount, steps completed, duration, alignment accuracy, pre/post dizziness scores, notes) are stored privately in `vertiguide_sessions.db`.
- **On-Device Preferences:** Default ear, strap position, selected maneuver, and voice/chime toggles are saved via Jetpack DataStore.
- **Minimal Permissions:** Uses motion orientation sensors (`SensorManager`) and local audio output (`TextToSpeech` / `ToneGenerator`) without camera, microphone, location, or storage permissions.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3, Navigation Compose
- **Sensors & Simulation:** Android `SensorManager` (`TYPE_GAME_ROTATION_VECTOR` / `TYPE_ROTATION_VECTOR` / `TYPE_ACCELEROMETER` + `TYPE_GYROSCOPE`), custom 3D perspective Compose `Canvas`
- **Persistence:** Room (`ksp`), Jetpack DataStore Preferences
- **Audio:** Android `TextToSpeech`, `ToneGenerator`
- **Typography:** Plus Jakarta Sans & JetBrains Mono (bundled in `res/font/`)
- **Testing:** JUnit 4, Robolectric, Kotlin Coroutines Test
