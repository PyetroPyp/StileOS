# StileOS TV — PS4 Edition · @pyetrokkjk

This development build adds an Android Home app and Android boot media to
[odiecay’s Android TV for PS4](https://github.com/odiecay/android-tv-ps4).
The external Android image is required. The APK is not a PS4 PKG.
No kernel, loader, driver or controller key layout changes are required.

## Build and test

Use JDK 17, Android SDK platform 35 and build tools 35.0.0 under ANDROID_HOME,
Python 3.11 with Pillow, and DejaVu Sans. From the repository root run

```sh
cd tv
./build.sh
python3 boot.py
python3 test_boot.py
```

Outputs are in tv/out. The development signing key stays local. Separate CI
runs generate different keys. For upgrades use the same local key or uninstall
the previous test APK after selecting the original Home app, losing launcher preferences.

## Android integration

On an authorized Android test device with ADB available, record the existing
Home component and test the app before choosing it as Home.

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb install -r out/StileOS-TV.apk
adb shell am start -n tv.stile.home/.Home
adb shell cmd package set-home-activity tv.stile.home/.Home
```

Keep the original Home installed. Restore it with the same set-home-activity
command and the recorded component. For an Android image build, include the
signed app as a regular system app and place bootanimation.zip in the product
media directory (installed as /product/media/bootanimation.zip). Preserve the
original media for rollback. Rebuild the external Android image separately.
Audio requires Android BootAnimation sound support and enabled boot sounds.
The animation runs during Android startup, not during the PS4 startup sequence.

## Console checks still required

Target CUH-2115A Slim on 13.52. [Hardware notes](HARDWARE.md) report a
different reference unit. Check HDMI output, animation and sound, DS4 over USB
and Bluetooth, directional focus, Cross (Android A) to launch, Circle (B) at
Home to return to the Início tab, L1 for theme and R1 for accent. Check
preferences after reboot, return from Settings, and original Home restoration.
The launcher also accepts standard D-pad center. The Android driver determines key mapping.

## Attribution and distribution

Retain [the original credits](CREDITS.md) and all upstream notices.
The loader's [two-clause BSD notice](../releases/release-1.0/loader-source/linux/ps4-kexec-common/LICENSE)
requires retention in source and reproduction with binaries. See also the
[Roboto package notices](../releases/release-1.0/source/Roboto-LICENSE.txt).
The animation renders DejaVu Sans at build time and bundles no font file.
The chime is synthesized locally. The APK bundles no third-party apps.
There is no blanket redistribution license for the port. Check permissions
for each external image, app, firmware and binary and meet Linux GPL source
obligations before distributing a combined system.

## Home 0.2

The top bar links to the featured row, app shelf, local launch history, style
controls, app search and Android settings. The featured row ranks the last ten
apps opened here, then TV apps and other installed apps. It displays Android TV
banners when available. No streaming catalog or Google account is required.
The launcher reads no global usage history. Clearing its data clears recents
and preferences. The original port's controller-home.sh maps Cross to D-pad
center and Circle to Back. Both mappings remain available alongside A/B.

On a phone, test in landscape with the original phone launcher still selected.
Swipe each shelf independently. Check search, open a result, return and check
Recentes. Test both style controls and reopen to check persistence.
