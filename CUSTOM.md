# Immich with extra Android features

This is a fork of [Immich](https://github.com/immich-app/immich). Only the Android app changes. It works
with an unmodified Immich server, so keep running the official Docker images.

The `immich-custom` branch is an official Immich release (see the newest `v*` tag in its history) with
the commits below on top.

## Changes

| Change | What it does |
| --- | --- |
| Widget opens the right photo | Tapping a home-screen widget always opens the photo it shows, even after the app sat in the background for a long time, and opening the app no longer makes widgets skip to a new photo. The tap now launches the app directly instead of from a background broadcast, which Android blocks once the app has been idle, and it always starts the app fresh, so a photo you left open earlier can never stay on screen instead of the one you tapped. |
| View in timeline button | Every open photo that did not come from the main timeline (memories, widgets, search, albums, similar photos...) gets a "View in timeline" icon in the top bar. |
| Zoom inside memories | Pinch, or double-tap the middle of the photo, to zoom memory photos in place; double-tap again to zoom out. While zoomed, one finger pans the photo and the full-quality original replaces the preview once it has downloaded. Tap the left or right third to go back or forward. |
| Memory actions | Under each memory photo: **Share**, **View similar photos**, **Details** (date, location, camera, ISO, people and more) and **View in timeline**, without leaving the memory first. Long-press Share to pick the file quality. |
| Readable camera names | **Settings → Preferences → Camera names**: **Use camera name** shows `Sony A6700` instead of `SONY ILCE-6700` in photo details; **Use camera name and model** shows `Sony A6700 (SONY ILCE-6700)`. Covers about 20,000 phone models (Sony Xperia, Samsung, Xiaomi, OnePlus, Huawei and more, from Google's Android device list) plus Sony Alpha, Cyber-shot and Handycam, Panasonic Lumix, Olympus OM-D/PEN/Tough, OM System, Nikon Z and Coolpix, Canon Mark II-style names, and DJI drones. Off by default. |
| Side navigation on wide screens | When the screen is at least 600dp wide (an unfolded Galaxy Z Fold, tablets), the menu moves from the bottom to a rail on the left. |
| Widget shapes and collage | Long-press a widget, open its settings, and under **Appearance** choose a layout: one photo shaped as a rounded rectangle, circle, oval, star or heart, or a collage of 2 to 9 photos (default 4). Collage photos are the same size by default; turn off **Same size photos** for a mix of big and small tiles. Tapping a collage tile opens only that photo. **Change photo** sets how often a new photo loads: every minute, 5, 15, 20 (default), 30 minutes, hourly, every 6 hours, daily, or a random gap between 5 minutes and 3 hours. Android may delay the shortest intervals while the phone is idle. Works for both the random and the memories widget. |
| Widget refresh and back buttons | Optional buttons in the widget's bottom corners: refresh (right) loads a new photo now, back (left) returns to the previous photo. The widget keeps its last 5 photos. |
| Face filter for the random widget | In the widget settings, pick people (shown with their face photos) and choose **Any of them (OR)** or **All of them (AND)**. Turn on **Only these people** to skip photos that also show anyone else. Faces that were never assigned to a person don't count. |

## Install

1. Open the newest release on this repository's **Releases** page and download `immich-custom.apk`.
2. Uninstall the Play Store or F-Droid Immich app first: Android won't update an app signed by someone
   else. Your photos stay on your server; you only log in again.
3. Install the APK.

To get updates automatically, add this repository to [Obtainium](https://github.com/ImranR98/Obtainium).

## How updates work

The **Custom Android build** GitHub Action runs every day and whenever `immich-custom` changes:

1. It finds the newest official Immich release.
2. It replays the commits on `immich-custom` on top of that release.
3. It builds and signs the APK and publishes it as a new release.

If an official change clashes with one of these commits, the run fails and GitHub emails you. No broken
build is published. Fix it by rebasing `immich-custom` onto the new release tag.

Update your server as usual (`docker compose pull`, `down`, `up`), then install the newest APK, so the
app and server versions match.

## Use these changes in your own fork

1. Fork Immich, then fetch this branch:
   `git fetch https://github.com/bokahrij/immich immich-custom && git checkout -b immich-custom FETCH_HEAD`
2. Push it, and make `immich-custom` your fork's default branch so the scheduled build runs.
3. In **Settings → Secrets and variables → Actions**, add `KEY_JKS` (base64 of an Android keystore),
   `ALIAS`, `ANDROID_KEY_PASSWORD` and `ANDROID_STORE_PASSWORD`. Keep a copy of the keystore: losing
   it means uninstalling and reinstalling the app.
4. Enable GitHub Actions on the fork. You can disable the upstream Immich workflows; only
   `custom-android.yml` is needed.
