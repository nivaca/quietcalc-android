# Changelog

All notable changes to quietcalc, a calculator that keeps a vault of hidden
apps. The source is on [GitHub](https://github.com/nivaca/quietcalc-android).

## 1.11 — 2027-01-01

- The documentation was revised, in English and in Spanish: plainer wording,
  no contractions, and curly quotes in the Spanish.

## 1.10 — 2026-12-30

- **The apps opened from the vault stay open until you want.** With a time
  chosen in "Lock after…", the screen going off no longer hides them: only
  the time does, counted from the last app opened, also while the phone
  sleeps. "Only when I close it" is new, and so is 60 minutes; "When the
  screen goes off" is still the choice at first. **If you had chosen some
  minutes, the apps now stay open with the screen off until they pass.**
- Opening an app from the vault no longer closes the one opened before; all
  of them close together.
- If Android stops quietcalc and starts it again, or if it is updated, the
  open apps stay open until their time; they were hidden at once.

## 1.9 — 2026-12-28

- **On the phone the app is called Calculator** (Calculadora in Spanish), in
  the launcher, in Settings > Apps, in its notification and over the
  fingerprint prompt. The name quietcalc was the first thing that called
  attention to it. The project and the package keep their names, so it
  installs over 1.8 and keeps device owner, the PIN and the vault.
- **New icons, with fixed colours**: + − × = on one plate, with the corner of
  the = in another colour; blue-grey and green with the phone's key colours,
  teal with Material, dark grey and cyan with Holo. They took the colours of
  the phone's palette, and changed in dark mode, while the icons of the
  other apps do not: in a launcher without themed icons it was the odd one
  out.
- `tools/check_reproducible.py` builds without the signing key wherever the
  key is; it stopped if the key was in its usual folder.

## 1.8 — 2026-12-28

- The F-Droid repository is now at `https://nicolasvaughan.org/fdroid/repo`,
  on GitHub Pages; the old address on Codeberg is no longer updated. Its key
  is the same, but it has to be added again in F-Droid.
- **The decoy's vault is wholly apart from the real one.** "Show all for
  updating" showed the real vault's apps from there too; now every item of
  its menu works on an empty list of its own, and that one is greyed out.
- **The screen that changes the PIN closes when it is left**, as the vault
  does. Left with the Home button, it could be found again among the
  recent apps, and a new PIN chosen without the old one.
- **The wait after five wrong PINs no longer looks at the clock**, which
  anyone can change in Settings: put forward and back, it could make the
  wait last for years. It is measured from the start of the phone; a
  restart begins the five minutes again.
- The decoy PIN no longer clears the count of wrong PINs.
- The dialogs of the vault, the recovery code's among them, are kept out of
  screenshots, as the vault itself already was.
- A new recovery code replaces the old one only when you say that you have
  written it down. The screen stays on while it is shown, and turning the
  phone no longer closes it.
- If the phone has no space left, a PIN that cannot be saved leaves the old
  one, and an app that cannot be noted in the vault is not hidden. quietcalc
  stays device owner if some app could not be shown again.
- Pasting in the calculator takes only text, and opens no file of another
  app.
- Gradle checks what it downloads (`distributionSha256Sum`,
  `gradle/verification-metadata.xml`); the release script checks the APK's
  certificate; the passwords of the signing key may be in the keyring.

## 1.7 — 2026-12-27

- **The app is called quietcalc on the phone** again, as the project is
  (in the launcher, in Settings > Apps, in its notification and over the
  fingerprint prompt), instead of nv-calculator, the name of 1.6. It
  installs over 1.6 and keeps device owner, the PIN and the vault.
- **The app's icon takes the key colours**: its + − × tiles are in the
  colour of the operation keys and its = tile in that of the = key, on
  the background of the calculator, in light and dark. With the phone's
  palette, the icon follows Material You too. Each scheme has its own
  launcher entry (an `activity-alias`). After the key colours are
  chosen, their entry is turned on and the others off when the app is
  left (home, the screen off, or an app opened from the vault): done at
  once, it made Android close the app (`LauncherIcon.kt`). A short note
  says so. The launcher may take a few seconds to show the new icon, and
  a home-screen shortcut of the old one may have to be added again. The
  first entry keeps the name `.CalculatorActivity`, so a shortcut made
  before is still good; the calculator itself is now `MainActivity`.
  Tests check that the icons have the colours of the keys and that each
  scheme has its entry.
- The separator of thousands follows the language at once when it is
  changed in Android's Settings with the app in the background; before,
  a calculator already in Spanish could still group with commas.
- `GPG-KEY-quietcalc.asc`, the public key attached to each release, has
  both identities of the signing key again; the copy published with 1.6
  had only one of them. The key and its signatures are the same.

## 1.6 — 2026-12-27

- **The app is called nv-calculator on the phone** (in the launcher, in
  Settings > Apps, in its notification and over the fingerprint prompt),
  in English and in Spanish, instead of "Calculator" and "Calculadora".
  The package (`io.github.nivaca.quietcalc`) is the same, so it installs
  over 1.5 and keeps device owner, the PIN and the vault.
- **Key colours**, a new item in the calculator's menu: the phone's own
  Material You palette (as before, and the default), or fixed colours in
  the style of the calculators of older Android versions, Material
  (Android 5 to 11: grey keys, teal operations) or Holo (Android 4: black
  and cyan), each in light and dark (`Schemes.kt`). The PIN screen takes
  them too. A test checks that every text on them has a contrast of at
  least 4.5:1 (`SchemesTest`).
- The Zenodo deposit holds the source of the tag as a `.zip`
  (`quietcalc-VERSION-source.zip`, made by `git archive`), with its
  signature, a signed `SHA256SUMS` and the public key; before, it was a
  `.tar.gz`. `tools/zenodo.py` still takes a deposit with a `.tar.gz`, as
  older drafts have.
- `tools/zenodo.py` collects the deposit in `build/zenodo/`, no longer in
  `dist/`, which keeps only the packages; `upload --resume` finishes a
  draft whose upload was cut (Zenodo answers 500, 502 or 504 at times),
  keeping the files that arrived whole and sending only the rest.
- The release script (`tools/release.py`) makes the tag with the address
  of the signing key as the tagger's, so that GitHub shows the tag as
  verified; the commits keep their own address.

## 1.5 — 2026-12-07

- The READMEs explain the setup step by step (backups, removing every
  profile and account, accounts that come back or cannot be removed, the
  errors of adb and what they mean, putting everything back, a first test)
  and have a new section on the risks: what the device owner may do, a
  forgotten PIN and code, hidden apps that do not run or update, the notice
  of a managed phone, what an expert can still see, and how to remove
  quietcalc. The store texts point to them.
- Help in the vault's menu (also in the decoy's): how the vault works and
  its risks, in a window over the vault, with a link to the full guide.
  Before the first PIN, a short screen reminds of the three risks that
  matter most: the recovery code, hidden apps that do not run, and what an
  expert can still see.
- A Language item in the calculator's menu: the phone's language, English or
  Spanish. From Android 13 on it is the app's language that Android keeps,
  the same one chosen in Settings > Apps.

## 1.4 — 2026-12-07

- The rules of the PIN and the decoy PIN (PinCore) apart from Android, as
  those of the vault, with four tests: each opens only its own, a new one of
  either leaves the other alone, and removing the decoy leaves the PIN. The
  stored keys are the same.
- The decoy's vault has the same menu as the real one, and every item
  pretends: adding an app says it could not be hidden, a new PIN, decoy PIN
  or recovery code is shown but not kept, the timer and the fingerprint keep
  nothing, and giving up the device owner says it failed. Nothing done there
  changes the real vault, its PINs or its settings.

## 1.3 — 2026-12-07

- Show all for updating, in the vault's menu: to other apps a hidden app
  looks uninstalled, so an app store may not update it. This shows every app
  of the vault until the screen goes off (the lock timer does not count
  meanwhile), so that the store can update them.
- Percent as on the phone's own calculator: after + or −, a percentage is of
  the number before it, so 50+10% is 55 and 50−10% is 45 (it was 50.1 and
  49.9). With × or ÷ it is still a plain number: 50×10% is 5.
- Large numbers as on the phone's own calculator: grouped by thousands on
  the screen (1,234,567; with a narrow space in languages that write a
  decimal comma, since the decimal key is a point), and with fifteen
  significant digits instead of ten. Copying gives the number without
  separators. A number typed alone and followed by = stays as it was typed,
  without rounding.
- A thin space on each side of + − × ÷ on the screen, as on the phone's own
  calculator; a minus that begins a number keeps close to it.
- A decoy PIN (⋮ > Decoy PIN…), for when someone makes you open the vault:
  typed in the calculator like the real one, and followed by the fingerprint
  if it is asked, it opens the vault empty, with only Lock in its menu, and
  the hidden apps stay hidden. It is kept as a PBKDF2 hash like the PIN, and
  neither PIN may be equal to the other.

## 1.2 — 2026-12-07

- A recovery code: sixteen digits, shown once when the PIN is chosen (or
  made anew from the vault's menu), that open the vault when typed in the
  calculator and followed by =, like the PIN. The vault then asks for a new
  PIN. A vault without a code (as one made with 1.0 or 1.1) offers to make
  one.
- A lock timer, in the vault's menu (Lock after…): an app opened from the
  vault is hidden again after 1, 5, 10 or 30 minutes, even with the screen
  on. It is off by default; the vault still locks when the screen goes off.
- The notification shown while an app is out of the vault is quieter:
  silent, without the time, never on the lock screen, and it says "Tap to
  close" instead of "Tap to lock".
- A silent limit on wrong PINs: after five in a row, nothing typed is
  checked for five minutes from the last one; even the right PIN is
  calculated as a number, with no message. Then one more try is allowed, and
  another wrong PIN waits again.
- Copy and paste: holding the calculation offers Copy and Paste (a pasted
  text is taken only if it is a calculation), and holding the live result
  copies it.
- A landscape layout: on its side, the calculator shows the scientific keys
  always, to the left of the keypad, under a lower display.
- The calculator's letter is now Google Sans Flex, the same family as that
  of the phone's own calculator, which Google made free (SIL Open Font
  License 1.1): a cut-down copy, rounded and named quietcalc Sans, made by
  tools/make_font.py. It is the same on every phone, instead of the phone's
  own font.
- Tests of the vault's rules (adding, taking out, opening one app, locking,
  giving up the device owner), run on the computer with a phone in memory.

## 1.1 — 2026-12-06

- The calculator looks like the phone's own calculator app: round keys in
  the colours of the phone (Material You), light or dark, which turn into
  rounded squares while pressed; a large expression with its cursor and the
  live result under it; a history of the calculations; a choice of theme.
- Scientific keys, under the arrows above the keypad: √, π, ^, !, sin, cos,
  tan, ln, log and e, with Inv for their inverses and Rad/Deg for the unit
  of angles. A bracket left open at the end counts as closed, and 2π or
  3(4+1) multiply without ×.
- The fingerprint after the PIN, if asked for (in the vault's menu, or when
  the PIN is chosen): a correct PIN then opens the vault only after the
  fingerprint, or the phone's screen lock if the fingerprint cannot be used.
- The PIN is chosen with a keypad of its own, like the calculator's. The
  phone's keyboard offered no point for a PIN, so a PIN with points could
  not be typed.
- A new icon: the four signs of a calculator (+ − × =) on four rounded
  tiles, on white, with a one-colour version for the phone's themed icons.

## 1.0 — 2026-12-06

- The first version. A calculator (`+ − × ÷ %`, brackets, the result shown
  while typing) that opens a vault of apps when its PIN is typed and `=` is
  pressed. The PIN has 4 to 16 characters, digits and points, and is kept
  only as a salted PBKDF2 hash.
- Made device owner once with adb, it hides the apps of the vault in their
  place: they keep their data, their permissions and the SIM. An app is
  opened from the vault for a while, and hidden again when the screen goes
  off, when the phone starts and when quietcalc is updated.
- Apps are added to the vault, taken out of it or uninstalled from it; the
  menu also locks everything at once, changes the PIN, and gives up the
  device owner so that the app can be uninstalled.
- In English and Spanish.
