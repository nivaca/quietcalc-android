# Changelog

All notable changes to quietcalc, a calculator that keeps a vault of hidden
apps. The source is on [GitHub](https://github.com/nivaca/quietcalc-android).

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
