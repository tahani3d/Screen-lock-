# Changelog

## 1.4.0
- Prevented launching a second countdown while one is active; reopening the launcher during an active timer exits without changing the running timer.
- Removed Device Admin lockNow so the app no longer invokes an immediate device-policy lock or asks for device-admin activation.
- Added an AccessibilityService screen-off action, which uses Android's normal lock-screen action and does not set or change a device password.
- Added an accessibility permission check and setup prompt before starting.


## 1.3.0
- Removed percentage-based countdown triggers.
- Displayed the full-screen final countdown only during the last 10 seconds.
- Ensured the countdown overlay and animation are removed before locking and when the service stops.
- Kept permission checks for overlay display and device-admin lock access before starting the timer.


## 1.2.0
- Enlarged and boldened the final full-screen pulsing countdown.
- Increased the compact top countdown text size by 10%.
- Added an audible beep for each of the final ten seconds.
- Removed the countdown overlay and stopped its animation and sound before locking the device.


## 1.1.0
- Added the 80% compact warning overlay.
- Added the 95% full-screen pulsing countdown.
- Added a custom lock-and-timer launcher icon.
- Fixed Android SDK package installation in the GitHub Actions build workflow.

## 1.0.0
- Initial Screen Locker release.
