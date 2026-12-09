# VoiceRide AI

Android voice assistant for a ride-hailing driver in Pakistan who cannot read or write.
The project owner supervises and approves. Explain things to them in simple Roman Urdu.

## Current decisions
- The app only **speaks** ride information in Urdu. The driver presses all buttons himself.
- The driver may pick an Urdu or a Hindi voice (he had trouble with the accent). Only offline voices.
- The app never taps, accepts or rejects anything.
- No voice commands or microphone in the first version.
- Supports **Yango and inDrive**, read-only for both. The owner added inDrive on 2026-12-08 after asking at an
  inDrive office (verbal answer, nothing written). The written terms still prohibit it, so the account risk
  remains and the driver must be told (see docs/feasibility.md).
- Target device: Samsung Galaxy A17. Native Android, Kotlin. Test on the physical phone, no emulator.

## Rules
- Never start major implementation without the owner's approval.
- Investigate feasibility first. Prefer simple, reliable solutions.
- No unnecessary paid APIs or large model downloads.
- Announce only information that was read reliably. Never guess a fare or address.
- Ride data stays on the phone. Do not store passenger names or numbers.
- Never commit screenshots, screen dumps, logs from the phone, or signing keys.
- Keep Git history clean and docs up to date.
