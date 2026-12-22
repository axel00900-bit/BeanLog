# BeanLog test checklist

## Automated checks

The GitHub Actions workflow runs:

- Kotlin unit tests for scale calculations and Timemore protocol encoding/decoding.
- A debug build.
- Instrumented Android tests on an API 36 emulator:
  - opening the Scale screen from the main navigation;
  - upgrading the original version 2 Room database to the current schema without losing its bean and bag records;
  - importing a backup additively and verifying existing beans, bags and brews remain present.

Run locally from the project root:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest
```

## Physical scale checks

These checks require a real Android phone and a supported Bluetooth scale. An emulator cannot verify Bluetooth radio behaviour or the phone's vibration motor.

- [ ] Grant Nearby devices permission and pair/connect to the scale.
- [ ] Confirm live weight updates and battery status.
- [ ] Disconnect and reconnect; verify the remembered scale reconnects.
- [ ] Leave the Scale screen and return; verify the app reconnects and resumes readings.
- [ ] Set a 50 g dosing cup and enable compensation. Before placing the cup, the display should show -50 g; with the cup it should show 0 g; with 18 g of coffee it should show 18 g.
- [ ] Disable cup compensation and verify the display returns to gross weight.
- [ ] Enable automatic timer start, add coffee/weight, then manually stop the timer while weight remains on the scale. It must stay stopped until the net weight returns to zero and a new pour begins.
- [ ] Reset the timer and verify the flow graph starts a fresh session.
- [ ] Enable flow alerts. Verify no warning or sound while idle, and verify warnings only when active flow is outside the configured range.
- [ ] Switch between grams and ounces and verify both the flow readout and graph units/values change together.
- [ ] Enable progressive vibration and approach the target slowly. Confirm vibration becomes stronger as the target approaches, then stops at target.
- [ ] Export a backup containing photos, then import it into a library that already contains records. Verify no existing beans, bags, brews or photos are removed and duplicate records are not added.

## Database history note

The first repository commit already declared Room schema version 2. The repository history contains no version 1 schema or 1-to-2 migration to reproduce. The migration test therefore verifies the earliest schema actually present in the repository (version 2) through the current schema.
