quietcalc
=========

*Leer en español: [README_es.md](README_es.md).*

quietcalc is an Android app that looks and works like a plain calculator.
Behind it there is a vault of apps: type a PIN and press `=`, and it opens a
list of installed apps that are kept hidden. A hidden app is gone from the
launcher and from the list of apps in Settings, and it cannot run. It is
not moved or copied anywhere: it stays installed in its place, with its
data, its permissions and its access to the SIM, so a bank that checks the
phone number by SMS still recognises it. From the vault you open one of
them for a while; when the screen goes off, it is hidden again.

It needs Android 12 or newer, and it must be made the *device owner* of the
phone once, from a computer (see below). It does not use the internet.

quietcalc is free software, under the GNU General Public License, version 3
or later. By Nicolas Vaughan (nicolasvaughan@proton.me).


Why the device owner
--------------------

Android has two ways of keeping apps apart, and neither did what I needed.
A second profile (the Private Space of Android 15 and later, the "Secure
folder" some makers add, a work profile) installs a fresh copy of each app
there, without its data, and on some phones that profile may not send or
read SMS, so banking apps cannot check the phone number. Many phones,
besides, have Private Space turned off.

The device owner, on the other hand, may hide any app of the phone in its
place (`setApplicationHidden`). That is what quietcalc does. The cost is
that the device owner can only be set from a computer, with adb, on a phone
that has no accounts at that moment.


Installing
----------

1. Download `quietcalc-VERSION.apk` from the
   [releases](https://github.com/nivaca/quietcalc-android/releases) and open
   it on the phone. It is also in my F-Droid repository,
   `https://nivaca.codeberg.page/fdroid/repo`, and Obtainium can follow this
   repository. <a href="https://github.com/ImranR98/Obtainium"><img
   src="docs/img/badge_obtainium.png" alt="Get it on Obtainium"
   height="40"></a>
2. On the phone, remove for a while every account (in Settings, under
   Passwords and accounts: Google, e-mail, messaging apps, and so on) and
   every other user or profile (a work profile, a Secure folder, Private
   Space, guest users). Android refuses a device owner while any of them is
   there. Removing an account only signs it out: the apps keep their data.
   Removing a profile, on the other hand, deletes the apps inside it, with
   their data; move out of it first what you need.
3. Turn on USB debugging (Settings > System > Developer options), connect
   the phone to a computer with
   [adb](https://developer.android.com/tools/releases/platform-tools), and
   run:

       adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver

   It answers `Success: Device owner set to package …`.
4. Add the accounts again. You can turn off USB debugging now.
5. Open Calculator (that is its name on the phone) and choose a PIN: 4 to
   16 characters, digits and, if you like, points (`3.1.4159`).

Write the PIN down somewhere safe: there is no way to recover it.


Using it
--------

It is a calculator, made to look like the phone's own: `+ − × ÷ %` and
brackets, with the result shown while you type, a history, and scientific
keys under the arrows above the keypad (√, π, ^, !, sin, cos, tan, ln, log,
e; Inv and Rad/Deg), which are always there when the phone is on its side.
Numbers are grouped by thousands, as the phone's language writes them
(`1,234,567`), with fifteen significant digits. After `+` or `−`, a percentage is of the number before it, so `50+10%` is
55, as on a shop's receipt. Holding the calculation offers Copy and Paste; holding the live result
copies it. To open the vault, type the PIN and press `=`. A wrong PIN is
calculated as any other number, so nothing shows that there is a vault.
After five wrong PINs in a row, nothing typed is checked for five minutes,
not even the right PIN, and nothing says so.

With the PIN comes a **recovery code** of sixteen digits, shown only once.
Write it down and keep it away from the phone: if you forget the PIN, type
the code in the calculator and press `=`, and the vault opens and asks for
a new PIN. Without the PIN or the code, the vault's apps stay hidden until
the phone is reset to factory settings.

The vault can also ask for your fingerprint after the PIN: switch on
**⋮ > Ask for the fingerprint after the PIN** in the vault (it is also
offered when the PIN is chosen). If the fingerprint cannot be used, the
phone's screen lock does instead. A correct PIN followed by a cancelled
fingerprint leaves you in the calculator.

In the vault:

- **⋮ > Add an app** hides an app of the phone and puts it in the vault.
- **Tap** an app to open it. The others stay hidden, and a notification
  ("Tap to close", silent and never on the lock screen) stays while it is
  open; Android does not let it go without its small icon in the status
  bar. When the screen goes off, when the notification is touched, or when
  the time chosen in **⋮ > Lock after…** has passed, it is hidden again.
- **Hold** an app to take it out of the vault (it is visible again, as
  before) or to uninstall it, with its data.
- **⋮ > Lock** hides everything at once; **⋮ > Change the PIN**; **⋮ > Ask
  for the fingerprint after the PIN** switches the fingerprint on or off;
  **⋮ > Lock after…** sets the timer (off at first); **⋮ > New recovery
  code** makes a new code, and the old one stops working.
- **⋮ > Show all for updating** shows every app of the vault until the
  screen goes off. To other apps a hidden app looks uninstalled, so an app
  store may not update it: use this now and then, open the store, update
  them, and turn off the screen.
- **⋮ > Decoy PIN…** chooses a second PIN, for when someone makes you open
  the vault. Typed in the calculator like the real one (and followed by the
  fingerprint, if you asked for it), it opens the vault empty; the hidden
  apps stay hidden. Its menu is the same as the real one, but every item
  only pretends: adding an app says it could not be hidden, a new PIN or
  recovery code is shown but not kept, and giving up the device owner
  says it failed. The two PINs can never be the same. The same item
  changes or removes it.
- **⋮ > Stop being device owner** makes every app visible again and gives
  up the device owner, so that quietcalc can be uninstalled like any other
  app. Without that step, Android does not let it be uninstalled.

The apps are hidden again also when the phone starts and when quietcalc is
updated.

What to keep in mind:

- While it is hidden, an app does not run at all: it gets no
  notifications, its alarms do not ring and it does not sync. A code sent
  by SMS while it is hidden still arrives in the messages app.
- It hides the apps from someone who uses the phone, not from someone who
  connects it to a computer with USB debugging on: `adb shell pm list
  packages -u` still lists them. Turn off USB debugging after the setup.
- The vault is kept out of screenshots and of the list of recent apps.
- A reset to factory settings removes the device owner, and everything else.


Building
--------

It needs a JDK (17 or newer) and the Android SDK with platform 36; there is
no native code and no library apart from Kotlin's standard one. Write the
path of the SDK in `local.properties` (`sdk.dir=/home/me/Android/Sdk`), or
set `ANDROID_HOME`. With the phone (or an emulator) connected:

    ./gradlew installDebug
    adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver

`tools/test.sh` runs all the tests at once: those of the Kotlin code on the
JVM (the calculator and the PIN) and those of the release tools, in Python.


Releases and signing
--------------------

`./gradlew assembleRelease` makes the release APK, shrunk with R8, and
copies it to `dist/quietcalc-VERSION.apk`, replacing the older ones there.
It is signed only if there is a file `keystore.properties`, with the keys
`storeFile`, `storePassword`, `keyAlias` and `keyPassword`; it is looked
for in the root of the project, then in the folder named by
`$QUIETCALC_KEYS`, then in `~/Dropbox/Varios/quietcalc-keys/`, and
`storeFile` is relative to the folder where it is. The key and that file
are not in git. Without them, the release APK comes out unsigned, as on
F-Droid's build server.

The copy in `dist/` is also signed with OpenPGP, as
`dist/quietcalc-VERSION.apk.asc`, when gpg has the secret key of the
project (the same as my other programs; its public half is
[GPG-KEY-quietcalc.asc](GPG-KEY-quietcalc.asc)). The variable
`QUIETCALC_GPG_KEY` names another key; without the key, the build says so
and leaves only the Android signature. To check a release:

    gpg --import GPG-KEY-quietcalc.asc
    gpg --verify quietcalc-VERSION.apk.asc quietcalc-VERSION.apk
    gpg --verify SHA256SUMS.asc SHA256SUMS && sha256sum -c SHA256SUMS
    apksigner verify --print-certs quietcalc-VERSION.apk

The Android certificate's SHA-256 is
`776deb7c39fd1592a8c857c03e5a286dc8a3295f9022164f5a6d0669321936f7`.

A new version is published with one command, after writing what is new
under `## Unreleased` in `CHANGELOG.md` and `## Sin publicar` in
`CHANGELOG_es.md`:

    python3 tools/release.py [--version X.Y] [--dry-run] [--yes]

It runs all the tests first, and stops if one fails. It raises
`versionCode` and `versionName` (1.0 to 1.1, unless `--version` says
otherwise; the first time, it releases the version written in
`app/build.gradle.kts`), gives those two sections the version and today's
date, puts the version in `docs/`, and writes the notes for the stores. It
commits (`vX.Y`), signs the tag, and builds the signed APK from the tag, as
F-Droid needs; if the build fails, it undoes the commit and the tag. It
writes `dist/SHA256SUMS` and its signature `SHA256SUMS.asc`, and checks
every signature, and the tag's, as a user would, with only the public key;
if one fails, nothing is published. Then it pushes `main` and the tag to
`origin` (GitHub), makes the release there with the APK, `SHA256SUMS`,
their `.asc` and the public key, with notes taken from the changelog, puts
the APK in my F-Droid repository, and publishes the source of the tag on
Zenodo. It asks before changing anything, and `--dry-run` only says what it
would do. It needs `gh`, `gpg` with the key of the project, a clean `main`
and `keystore.properties`. If it stops after tagging, running it again
publishes what is missing.


F-Droid
-------

The description, the icon and the notes of each version for F-Droid are in
`fastlane/metadata/android/` (in English and Spanish). The build recipe for
F-Droid's own repository is `fdroid/io.github.nivaca.quietcalc.yml`: it
builds the tag `vVERSION` from the folder `app`, and finds new versions by
their tags. `tools/check_reproducible.py [VERSION]` checks, as F-Droid
would, that the tag builds again into the APK of the release, apart from
the signature.


Documentation
-------------

- [CHANGELOG.md](CHANGELOG.md): what changed in each version.
- [docs/DESCRIPTION.md](docs/DESCRIPTION.md): how it was made.
- [docs/DESCRIPCIÓN_es.md](docs/DESCRIPCIÓN_es.md): a description in
  Spanish (analysis, design, implementation, validation).
- [docs/THIRD-PARTY.md](docs/THIRD-PARTY.md): the software it uses and the
  projects it learnt from.


License
-------

Copyright © 2026 Nicolas Vaughan.

This program is free software: you can redistribute it and/or modify it
under the terms of the GNU General Public License as published by the Free
Software Foundation, either version 3 of the License, or (at your option)
any later version. It is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; see the [LICENSE](LICENSE) file for details.
