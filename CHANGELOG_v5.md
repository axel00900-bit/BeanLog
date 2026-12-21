# BeanLog v5 — Changelog
**Date:** 21 December 2026

This changelog records the BeanLog changes implemented on this date.

## Added

### Standalone Timemore Black Mirror Dot scale screen
- Improved Bluetooth discovery by scanning without a service-UUID filter, allowing discovery when the scale does not advertise its service UUID in scan packets.
- Added a bounded scan duration, duplicate-scan protection, and clearer messages for Android Bluetooth scan failures.
- Added a smoothed live flow-rate readout in grams per second, calculated from successive scale weight samples and reset when taring or resetting the timer.
- Added a dedicated scale screen with Bluetooth Low Energy scanning, connection, and service discovery.
- Added live weight display in grams and a tare control.
- Added a brew timer with start, pause, and reset controls.
- Added battery percentage display when the scale reports it.
- Added controls to capture dose and yield locally on the scale screen.
- Saved the last-used scale name and Bluetooth address, and added an automatic reconnection attempt when the scale screen opens (subject to Bluetooth availability, permissions, and device availability).
- Added the Android Bluetooth permissions needed for supported Android versions.

**Scope:** The scale remains a standalone feature. Captured dose and yield are not integrated into the existing Brew workflow.

## Changed

### Initial Add Bag prompt
- Made the initial Add Bag prompt a one-time prompt per bean.
- Stored the prompt state locally using Android SharedPreferences, keyed by bean ID.
- The prompt is shown only when the bean has no bags and the prompt has not already been shown for that bean.

### Bottom navigation
- First adjusted navigation button sizing and spacing so the actions could fit on phone screens.
- Then replaced the oversized rectangular actions with a bottom navigation bar:
  - **Roasters** on the left.
  - **Add bean** in a prominent round button in the centre.
  - **Scale** on the right.
- Added rounded top corners and a subtle shadow to the bar.

### Roaster directory usability
- Made awards and recognition expandable and reduced the text size when expanded.
- Added direct Instagram links to each roaster card in the directory.
- Added country-name aliases for Denmark/Danmark, Spain/España, Netherlands/Holland and Sweden/Sverige in country filters, search and flag display.

### Finished bags
- Changed the finished-bag section to a horizontally swipeable row of overlapping bag cards. Open bags remain in the regular vertical list.

### Add Bag prompt behavior
- Confirmed in the navigation and detail-screen code that the initial prompt is passed only after a bean is newly created.
- The prompt is guarded by a per-bean persistent preference, so editing or reopening an existing bean does not trigger it again. Runtime behavior still needs user-device confirmation.

## Maintenance
- Renamed the scale yield state variable to `yieldWeight` to avoid a Kotlin naming conflict and updated its references.
- Triggered an additional Android CI build without changing application source code.

## Implementation commits
- `0c782c9` — Show the initial Add Bag prompt only once per bean.
- `5123c4e` — Add standalone Bluetooth scale screen.
- `56c6dac` — Fix scale yield capture identifier.
- `320337d` — Trigger Android build (no source changes).
- `2940627` — Make bottom navigation buttons fit phone screens.
- `9d9719f` — Redesign bottom navigation with centred Add bean button.

## Verification notes
- Android CI builds #219–#223 completed successfully.
- Build #224 was still in progress when this changelog was prepared.
- The Bluetooth scale has not been verified against a physical Timemore scale.
- No physical-device testing is claimed by this changelog.


## Follow-up fixes — 21 December 2026

- Restored a shuffled roaster order each time the roaster directory is opened, while keeping the saved search and filters.
- Replaced the incorrect three-slot Roasters / Add / Scale bar on the roaster directory with a single **My Beans** return bar.
- Home-screen bean cards for beans without active bags still need a clarified overlap layout before changing their presentation.


## Bean card layout clarification — 21 December 2026

- Home-screen beans with active bags remain in the regular vertical list.
- Beans with no active bags are grouped into a gently vertically overlapping card stack, with the first card drawn above the cards beneath it.
- Restored finished bags inside bean details to the original expandable vertical list.


### Follow-up: bean list layout
- Removed the inactive-bean vertical overlap/stack on the home screen.
- Beans without active bags now appear as regular individual list cards again.
- Finished bags remain in their original expandable vertical list.


### Inactive bean browser: rotary flip-book style
- Replaced the plain inactive-bean list with a compact rotary address-book-inspired card index.
- The selected bean sits at the front, with the next few bean cards fanned behind it.
- Previous/next controls flip through beans; opening the front card still opens its bean details.
- Beans with active bags and the finished-bag list are unchanged.
