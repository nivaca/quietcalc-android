quietcalc
=========

*Leer en español: [README_es.md](README_es.md).*

quietcalc is an Android app that looks and works like a plain calculator.
Behind it there is a vault of apps: type a PIN and press `=`, and it opens a
list of installed apps that are kept hidden. A hidden app is gone from the
launcher and from the list of apps in Settings, and it cannot run. It is
not moved or copied anywhere: it stays installed in its place, with its
data, its permissions and its access to the SIM, so a bank that checks the
phone number by SMS still recognises it. From the vault you open them
for a while; when the screen goes off, or after the time you choose, they
are hidden again.

It needs Android 12 or newer, and it must be made the *device owner* of the
phone once, from a computer, while the phone has no accounts and no other
profiles. It does not use the internet. Read "Risks" before setting it up:
the setup asks you to remove every account for a while, and some of its
effects cannot be undone.

quietcalc is free software, under the GNU General Public License, version 3
or later. By Nicolas Vaughan (nicolasvaughan@proton.me).


Screenshots
-----------

<p>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="The calculator"></a>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="More keys, in the dark theme"></a>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="The warnings before choosing the PIN"></a>
</p>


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


Risks
-----

Read this before setting it up. quietcalc does one thing well, hiding apps
in their place, but the way it does it has costs, and some of them cannot
be undone.

- **The device owner can do anything to the phone.** It is the strongest
  role Android gives to an app: it may hide or block any app, change
  settings, even erase the phone. quietcalc uses it only to hide and show
  apps, it has no permission to use the internet, and its code is public;
  but install it only from the releases or the F-Droid repository named
  below, and check the signatures (see "Releases and signing"). Never make
  device owner an app you do not trust.
- **A forgotten PIN and a lost recovery code mean a factory reset.** The
  hidden apps stay hidden, and no one, me included, can open the vault. A
  reset to factory settings erases the whole phone, the hidden apps with
  their data. Write the recovery code down when it is shown, away from the
  phone.
- **A hidden app does not run at all.** It gets no notifications, its
  alarms do not ring, it does not sync and it makes no backup of its own.
  Do not hide an app you need to get into the phone or into your accounts:
  the messages app, the phone app, an authenticator, a password manager.
  A code sent by SMS still arrives in the messages app.
- **Hidden apps may fall behind on updates.** To other apps, a hidden app
  looks uninstalled, so an app store may not update it. Use **Show all for
  updating** in the vault now and then.
- **Setting it up means removing every account and every other profile
  from the phone for a while.** Removing an account only signs it out; but
  removing a profile (Private Space, a Secure folder, a work profile, a
  second user) deletes the apps inside it with their data. To add your
  accounts back you need their passwords and second factors. Back up first
  (see the steps below).
- **The phone shows that it is managed.** Android lists the app (as
  Calculator) among the device admin apps in Settings, and on many phones a line such as "This
  device belongs to your organization" appears on the lock screen, at the
  foot of the quick settings, or in Settings. Someone who knows what that
  means will know that some app is the device owner, though not which apps
  it hides.
- **It hides apps from someone who uses the phone, not from an expert.**
  Nothing is encrypted or moved: with USB debugging on, `adb shell pm list
  packages -u` lists the hidden apps, and anyone who knows quietcalc knows
  that a calculator may be a vault, and that a vault may have a decoy PIN.
  In a dangerous situation, your safety matters more than what the phone
  keeps.
- **Some things change while quietcalc is device owner.** Android may not
  let you add a work profile or a Private Space, and some apps, mostly
  those of companies, may act differently on a managed phone. Check, right
  after the setup, that the apps you need (your bank's, above all) work.
- **Removing it takes a step first.** Android does not let a device owner
  be uninstalled: first use **Stop being device owner** in the vault's menu.
  From a computer, adb cannot take the role away from it either; if
  quietcalc could no longer give it up, only a factory reset would.
- **There is no warranty.** quietcalc is free software, given as it is
  (see "License"). I use it on my own phone, but your phone and your apps
  may behave differently.


Setting it up, step by step
---------------------------

It takes about half an hour, a computer and a USB cable. The order
matters: Android accepts a device owner only on a phone with no accounts
and no other users or profiles, and only once.

**What you need.** A computer with
[adb](https://developer.android.com/tools/releases/platform-tools) (the
Android SDK Platform Tools, for Linux, macOS or Windows); the phone's USB
cable; the passwords, and the second factors, of every account on the
phone, since you will add them again.

**1. Back up.** Make the backups you would want if something went wrong:
your chats (WhatsApp's chat backup, for instance), photos, the recovery
codes of your two-step logins. Move out of any profile (Private Space, a
Secure folder, a work profile) the files and apps you want to keep, since
the profile will be deleted.

**2. Install quietcalc.** Download `quietcalc-VERSION.apk` from the
[releases](https://github.com/nivaca/quietcalc-android/releases) and open it
on the phone. It is also in my F-Droid repository,
`https://nicolasvaughan.org/fdroid/repo`, and Obtainium can follow this
repository. <a href="https://github.com/ImranR98/Obtainium"><img
src="docs/img/badge_obtainium.png" alt="Get it on Obtainium"
height="40"></a> Do not choose the PIN yet; that comes at the end.

**3. Remove the other profiles and users.** In Settings, delete Private
Space, a maker's Secure folder (Samsung's, Motorola's...), a work profile,
other users and the guest user. Each phone puts them in a different place:
look under Security, Privacy, or System > Users.

**4. Remove every account.** In Settings, under Passwords and accounts (or
Accounts), remove each one: every Google account, e-mail, WhatsApp,
Telegram, Microsoft, the maker's account, and any other. The apps keep
their data; they are only signed out. Two things often get in the way:

- *An app adds its account again by itself* (WhatsApp does). Remove that
  account last, just before step 6; disabling the app does not help.
- *An account that Settings cannot remove*, put there by the maker. On some
  Motorola phones, for instance, the contacts app makes two accounts out of
  the SIM's service numbers. Take the SIM out, then, with the computer
  connected (step 5), find the app that owns them and remove it for a
  while, only for this user:

      adb shell dumpsys account
      adb shell pm uninstall --user 0 PACKAGE.NAME

  After step 6, `adb shell cmd package install-existing PACKAGE.NAME`
  brings it back, and the SIM can go back in.

`adb shell dumpsys account` must show no accounts before you go on.

**5. Connect the phone to the computer.** Turn on Developer options (tap
Build number seven times, in Settings > About phone), then USB debugging
inside them. Connect the cable, accept the computer on the phone, and check
that `adb devices` lists it.

**6. Make quietcalc the device owner:**

    adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver

It answers `Success: Device owner set to package …`. If it does not, the
message says why:

- `…already some accounts on the device` or `Non test-only owner can't be
  installed with existing accounts`: an account is left (step 4).
- `…already several users on the device`: a profile or user is left (step 3).
- `…device owner is already set`: another app is the device owner, as on
  phones given by a company. quietcalc cannot be set up there.
- `Unknown admin`: quietcalc is not installed (step 2).

**7. Put everything back.** Put the SIM back, add your accounts again,
restore any app removed in step 4, and open WhatsApp and the like to check
that they are still signed in.

**8. Turn off USB debugging**, and Developer options too if you like. While
it is on, anyone with a computer can list the hidden apps.

**9. Choose the PIN.** Open quietcalc, which on the phone is called
**Calculator**, and choose a PIN: 4 to 16 characters, digits and, if you
like, points (`3.1.4159`). Then write down the recovery code it shows, away from the
phone. You can add the fingerprint now, and later, from the vault's menu,
a decoy PIN and a timer.

**10. Try it before trusting it.** Hide an app that does not matter, open
it from the vault, and turn the screen off: it should be gone again. Then
check that the apps you need, your bank's above all, still work.


Using it
--------

It is a calculator, made to look like the phone's own: `+ − × ÷ %` and
brackets, with the result shown while you type, a history, and scientific
keys under the arrows above the keypad (√, π, ^, !, sin, cos, tan, ln, log,
e; Inv and Rad/Deg), which are always there when the phone is on its side.
Numbers are grouped by thousands, as the phone's language writes them
(`1,234,567`), with fifteen significant digits. After `+` or `−`, a percentage is of the number before it, so `50+10%` is
55, as on a shop's receipt. The calculator's **⋮** menu clears the history, chooses the theme,
chooses the **key colours** (the phone's own Material You palette, as by
default, or fixed colours in the style of Material, of Android 5 to 11, or
of Holo, of Android 4, each in light and dark; the app's icon goes
with them), and chooses the **language**: the phone's, English or Spanish (on Android 13
and later, the same as Settings > Apps > Calculator > Language).
Holding the calculation offers Copy and Paste; holding the live result
copies it. To open the vault, type the PIN and press `=`. A wrong PIN is
calculated as any other number, so nothing shows that there is a vault.
After five wrong PINs in a row, nothing typed is checked for five minutes,
not even the right PIN, and nothing says so. If the phone is restarted, the
five minutes begin again.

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
- **Tap** an app to open it. Others already open stay open, and a notification
  ("Tap to close", silent and never on the lock screen) stays while any
  is open; Android does not let it go without its small icon in the status
  bar. They are all hidden again at once: when the notification is touched,
  when the phone starts, and when **⋮ > Lock after…** says.
- **Hold** an app to take it out of the vault (it is visible again, as
  before) or to uninstall it, with its data.
- **⋮ > Lock** hides everything at once; **⋮ > Change the PIN**; **⋮ > Ask
  for the fingerprint after the PIN** switches the fingerprint on or off;
  **⋮ > Lock after…** chooses when the open apps are hidden: when the
  screen goes off (as at first), from 1 to 60 minutes after the last one was
  opened, or only by hand. With the last two the screen going off closes
  nothing, so whoever picks up the phone unlocked finds them open; **⋮ > New recovery
  code** makes a new code; the old one stops working once you say that the
  new one is written down.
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
  says it failed. That has a limit: whoever then tries a PIN chosen there
  finds that it does not work. The two PINs can never be the same. The same item
  changes or removes it.
- **⋮ > Help** sums up, inside the app, how the vault works and the risks
  below. Before the first PIN, a short screen also reminds of the three
  that matter most.
- **⋮ > Stop being device owner** makes every app visible again and gives
  up the device owner, so that quietcalc can be uninstalled like any other
  app. Without that step, Android does not let it be uninstalled.

The apps are hidden again also when the phone starts and when quietcalc is
updated.

Before relying on it, read "Risks" above: above all, that a hidden app
does not run, and that without the PIN or the recovery code only a factory
reset opens the vault. The vault itself is kept out of screenshots and of
the list of recent apps.


Removing quietcalc
------------------

In the vault, **⋮ > Stop being device owner** makes every app of the vault
visible again and gives up the role; after that, quietcalc is uninstalled
like any other app, and the phone is as it was before step 6. A factory
reset also removes it, with everything else.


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

Gradle checks its own download (`distributionSha256Sum`) and that of every
library and plugin (`gradle/verification-metadata.xml`). After changing the
version of any of them, write the list again and look at what changed:

    ./gradlew --write-verification-metadata sha256 assembleRelease assembleDebug testDebugUnitTest -x distApk


Releases and signing
--------------------

`./gradlew assembleRelease` makes the release APK, shrunk with R8, and
copies it to `dist/quietcalc-VERSION.apk`, replacing the older ones there.
It is signed only if there is a file `keystore.properties`, with the keys
`storeFile`, `storePassword`, `keyAlias` and `keyPassword`; it is looked
for in the root of the project, then in the folder named by
`$QUIETCALC_KEYS`, then in `~/Dropbox/Varios/quietcalc-keys/`, and
`storeFile` is relative to the folder where it is. The key and that file
are not in git. The two passwords may be left out of the file and kept in
the desktop keyring instead, apart from the key; each command asks for one:

    secret-tool store --label="quietcalc: store" service quietcalc-signing key storePassword
    secret-tool store --label="quietcalc: key" service quietcalc-signing key keyPassword

Without the key and that file, the release APK comes out unsigned, as on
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

The description, the icon, the screenshots and the notes of each version
for F-Droid are in `fastlane/metadata/android/` (in English and Spanish;
the screenshots in English). The build recipe for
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
