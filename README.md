# VoiceRide AI

An Android voice assistant for ride-hailing drivers who cannot read or write. It reads ride requests
aloud in Urdu (or Hindi) for **Yango Pro** and **inDrive**, so the driver can hear what is on the
screen instead of reading it.

**The app only speaks.** It never taps, accepts, rejects or changes anything in the ride apps. The
driver presses every button himself. There is no microphone, no voice command and no internet
permission.

> **Status: beta.** See [Tested devices](#tested-devices) for what has and has not been verified.

## What it does

- Reads the rides that are in front of the driver: every ride on the home list, one after another,
  the ride he selected, and new requests as they pop up.
- Stays quiet about everything behind the current screen, and while a trip is in progress.
- Shows a floating speaker button over Yango and inDrive: green = speaking on, red = off,
  grey = quiet because of a trip. Tap to switch, hold to read the whole screen, drag to move it.
- Says "new notification, check the phone" when a ride app sends one while it is not on screen.
- Offers offline Urdu and Hindi voices (the home screen button "Awaz badlein" cycles through them).
- Optional test recording, so the real screens of the ride apps can be studied. Phone numbers and
  e-mails are masked, and the file stays on the phone until it is exported by hand.

Not done yet: saying "pickup" and "destination" by name, and the quiet-during-trip detection is
based on guessed English wording. Both need recordings of the real screens (see
[docs/yango-test.md](docs/yango-test.md)).

## Tested devices

| Device | Role | Status |
|---|---|---|
| Samsung Galaxy S23 Ultra | Developer's phone | Early builds: Urdu voice, notification capture, screen capture, export and phone-number masking worked. Builds from v0.3 on (ride reading, speaker button, Hindi voice) are **not yet verified** |
| Samsung Galaxy A17 | Target phone (low end) | **Not yet tested** |
| Other low-end phones | | Not yet tested |

The app is plain Android Views with no heavy libraries and no model downloads, so it is meant to run
on low-end phones. That is a design goal, not a test result. Please update this table after each
real test.

Requirements: Android 10 or newer (`minSdk 29`), Google Speech Services (or another engine with an
Urdu or Hindi voice).

## Install and set up

### 1. Install the APK
1. Copy the APK to the phone and open it.
2. Allow installing from that source if asked.
3. **Play Protect** may warn that the app "can request sensitive data". Tap **More details >
   Install anyway**. The app is not on the Play Store, and it does ask for the screen-reading
   permission described below.
4. On Samsung phones, **Auto Blocker** can stop sideloaded apps. Turn it off while installing.

### 2. Allow the permissions
Open VoiceRide. The "Setup" card on the home screen lists each step; tap a line to open the right
settings page. A line shows a tick when it is done.

| Step | Where | Why |
|---|---|---|
| **Notification access** | Settings > Notifications > Advanced settings > Device & app notifications (or the link in the app). Switch **VoiceRide** on and confirm | To notice notifications from Yango and inDrive |
| **Screen reading (Accessibility)** | Settings > Accessibility > Installed apps > **VoiceRide** > switch on and confirm | To read the text of the ride screens. This is how the app "sees" the ride, it does not record the screen |
| **Allow restricted settings** (if the switch is greyed out) | Settings > Apps > VoiceRide > ⋮ (top right) > **Allow restricted settings**, then repeat the accessibility step | Android blocks accessibility for sideloaded apps until this is allowed |
| **Post notifications** | Allow when Android asks (Android 13+) | The "VoiceRide is running" notification that keeps the assistant alive |
| **Urdu voice** | Settings > General management > Text-to-speech > Google > Install voice data > Urdu (and Hindi if wanted). The app needs the download to be complete | The voice that speaks. Offline voices only, so addresses never leave the phone |
| **Battery: Unrestricted** | Settings > Apps > VoiceRide > Battery > **Unrestricted** | Otherwise Android may stop the assistant in the background |

Notes:
- **No screen sharing or screen recording permission is needed.** The app uses the accessibility
  service to read text, not the camera, microphone or screen capture.
- **No "display over other apps" permission is needed.** The floating button is drawn through the
  accessibility service.
- If a speaker button "VoiceRide shortcut" was switched on in Accessibility settings by an older
  version, switch it off.
- Open VoiceRide once after every phone restart, so the assistant starts again.

When all steps are done the orb on the home screen turns **green** and says it is ready.

### 3. Check it works
1. Press the orb, or "Namoona awaz": an Urdu sentence should be spoken.
2. Open Yango or inDrive with the red / green buttons. The round speaker button should appear.
3. Press it: it turns red and says "awaz band". Press again: green, "awaz chalu".

## Privacy and safety

- No `INTERNET` permission: the app cannot send anything off the phone.
- Ride data stays on the phone. Nothing is stored unless the test recording switch is on.
- Phone numbers, e-mails and fields with personal-looking ids are masked and never spoken or
  recorded. A passenger name in plain text cannot be detected reliably, so it may still be
  spoken or appear in a recording; recordings should not be shared.
- The service is read-only: its configuration does not ask for gestures or clicks.
- **Account risk:** inDrive's written terms forbid tools that collect or extract data from the app,
  and an inDrive office only gave a verbal "no problem". Yango's terms have no clear ban, but no
  permission either. The driver account could be blocked, and the driver must be told. Details in
  [docs/feasibility.md](docs/feasibility.md).

## Build from source

Requirements: JDK 17+ (Android Studio's bundled `jbr` works), Android SDK 37.

```powershell
$env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

Create `local.properties` with `sdk.dir=C\:/Users/<you>/AppData/Local/Android/Sdk` if Gradle cannot
find the SDK. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Stack: Kotlin, plain Android Views, AGP 9.5, Gradle 9.9, JUnit 4. Main parts: `ScreenReaderService`
(reads screens), `RideScreen` / `RideQueue` / `TripWatch` (decide what to say), `UrduVoice` /
`Announcer` (speech), `SpeakerButton` (floating switch), `RideNotificationListener` (alerts).

## Documents

The project notes are written in Roman Urdu for the project owner.

- [Requirements](docs/requirements.md): what the app does and does not do
- [Feasibility](docs/feasibility.md): terms of the ride apps, Android rules and risks
- [Roadmap](docs/roadmap.md): next steps
- [Ride test](docs/yango-test.md): how to test on the driver's phone
