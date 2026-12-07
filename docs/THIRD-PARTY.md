Open-source software used by quietcalc
======================================

*(Español: [TERCEROS_es.md](TERCEROS_es.md))*

quietcalc is free software, under the GNU General Public License, version 3
or later (GPL-3.0-or-later). This page lists what the APK carries from
others, the free projects whose ideas or methods it learnt from, and the
tools that build, test and publish it. Licences are given as SPDX
identifiers, as each project declares them.


What the APK carries
--------------------

| Software | Version | Licence | Copyright | What it is for |
|---|---|---|---|---|
| [Kotlin standard library](https://kotlinlang.org) | 2.2.10 | Apache-2.0 | © JetBrains s.r.o. and Kotlin contributors | The language of the app |
| [Google Sans Flex](https://github.com/googlefonts/googlesans-flex), as quietcalc Sans | 5.000 | OFL-1.1 | © 2015 The Google Sans Flex Authors (Google LLC) | The letter of the calculator |

The calculator's letter, `app/src/main/assets/fonts/quietcalc-sans.ttf`, is
a cut-down copy of Google Sans Flex, taken from the
[google/fonts](https://github.com/google/fonts/tree/fa826bb2a3e26df8c1bee99351fc0d039aeed7d2/ofl/googlesansflex)
repository: `tools/make_font.py` keeps only the characters of the app,
fixes its roundness (100), slant and width, leaves its weight (300 to 500)
and optical size (18 to 72) free, and gives it the name quietcalc Sans.
The SIL Open Font License 1.1 allows this, and the program that carries
it may have any licence. "Google Sans Flex" is a trademark of Google, which
its notice asks not to use for modified versions: hence the new name. The
copyright and the licence stay inside the font, and the licence's text is
in [`LICENSES/OFL-1.1.txt`](../LICENSES/OFL-1.1.txt).

Five small icons of the calculator (the history, the menu, the two arrows
of the scientific keys and the delete key) are drawings of
[Material Icons](https://github.com/google/material-design-icons), by
Google, under the Apache License 2.0: their outlines were copied into
`app/src/main/res/drawable/`.

The Apache License 2.0 allows the use of both in a program under the GPL 3. Its full
text, and those of the GPL and the OFL, are in [`LICENSES/`](../LICENSES). Everything
else the app uses (the device policy that hides the apps, the key
derivation of the PIN, the window) is part of Android.


What it learnt from other projects
----------------------------------

No code of these projects was copied into quietcalc.

The look of the calculator follows that of Google's Calculator, the
calculator of many Android phones, which is not free software. It was
studied only from its screens, in an emulator: the layout, the shapes and
the colours of the phone's palette that it uses. Nothing of it (code,
images, layouts) is in quietcalc, whose screens are drawn by its own code
with the system's colours. Its letter is Google Sans Flex, which Google
made free in November 2025; quietcalc carries its own cut-down copy of the
free release, above, not the one inside Google's app.

| Project | Author | Licence | What was taken |
|---|---|---|---|
| [Calculator-Hide-Files](https://github.com/Binondi/Calculator-Hide-Files) | Binondi Borthakur | GPL-3.0 | The idea of a vault behind a working calculator, opened by typing a PIN and pressing `=`. Its code (version 2.1.6) was read and studied, for the idea and for what to do otherwise; nothing was copied. It hides files, not apps. |
| [Hail](https://github.com/aistra0528/Hail) | aistra0528 | GPL-3.0 | The method: an app made device owner with adb can freeze other apps in their place with `setApplicationHidden`, without root. Only the method, which Hail documents, was taken; its code was not read nor copied. |

These programs of my own gave the shape of the project, and their code was
copied and adapted, under the same licence:

| Program | What was taken |
|---|---|
| [py-metronome for Android](https://github.com/nivaca/py-metronome-android) and [Slowdown](https://github.com/nivaca/slowdown-android) | The build (Gradle without AndroidX, R8, the copy of the signed APK to `dist/` with its OpenPGP signature), the test runner (`tools/test.sh`), the release tools (`tools/release.py`, `tools/zenodo.py`, `tools/store_notes.py`, `tools/check_reproducible.py`, and the tests of `tools/zenodo.py`) and the F-Droid recipe. |


Tools that build and test it
----------------------------

| Software | Licence | What for |
|---|---|---|
| [Gradle](https://gradle.org) and its wrapper (`gradle/wrapper/`, in the source) | Apache-2.0 | Builds the app |
| [Android Gradle Plugin](https://developer.android.com/build) and the Android SDK (build-tools, platform 36, the emulator) | Apache-2.0 (the SDK under the Android Software Development Kit License) | Builds, shrinks (R8), signs and checks the APK; runs it in an emulator |
| [Kotlin compiler](https://kotlinlang.org) | Apache-2.0 | Compiles the app |
| [JUnit](https://junit.org/junit4/) 4.13.2 | EPL-1.0 | The tests of the Kotlin code |
| [Python](https://www.python.org) | PSF-2.0 | The tools of the release and their tests |
| [GnuPG](https://gnupg.org) | GPL-3.0-or-later | Signs the APK, `SHA256SUMS` and the tag |
| [gh](https://cli.github.com) | MIT | Makes the releases on GitHub |
| [fdroidserver](https://gitlab.com/fdroid/fdroidserver) | AGPL-3.0-or-later | Makes the own F-Droid repository |
| [Inkscape](https://inkscape.org) | GPL-2.0-or-later | Draws the icon of the stores from its SVG |
| [fontTools](https://github.com/fonttools/fonttools) | MIT | Cuts down the calculator's letter (`tools/make_font.py`) |
