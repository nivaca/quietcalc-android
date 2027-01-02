How quietcalc was made
======================

quietcalc is an Android app that looks and works like a calculator and
keeps, behind it, a vault of installed apps that are hidden until its PIN is
typed. Nicolas Vaughan made it in December 2026, for his own phone (a moto
g55 5G on Android 16), where some apps had to stay out of sight and still
work as before; the current one is 1.11. The idea of a vault behind a
working calculator came from Calculator-Hide-Files, by Binondi Borthakur,
which hides files; the way of hiding apps came from Hail, by aistra0528.
Here I explain how it was made, in twenty stages.

quietcalc is free software, under the GNU General Public License, version 3
or later. It carries only the Kotlin standard library (Apache License 2.0);
the letter of its calculator is a cut-down copy of Google Sans Flex (SIL
Open Font License 1.1); everything else it uses is part of Android.
`docs/THIRD-PARTY.md` lists them, with the tools that build the app and the
projects it learnt from.

Nicolas Vaughan is Associate Professor of Literature at the School of Arts
and Humanities of the Universidad de los Andes, Bogotá, Colombia.


1. Where to hide an app
-----------------------

The first question was not how to write the app but where an app can be
hidden on Android at all. I read the code of Calculator-Hide-Files
(version 2.1.6) to start with. It hides files, copying them to a folder of
its own behind a calculator that opens with a PIN and `=`. The disguise was
what I wanted; the rest did not apply to apps, which cannot be copied
anywhere without losing what makes them useful.

Android 15 brought Private Space, a second profile locked apart, which is
the natural place. On the phone it was not there: Motorola turns it off,
and the system said so (`Can add private profile: false`). Motorola has
instead its own "Secure folder", another profile. I moved a banking app
into it, and the bank's check of the phone number by SMS stopped working:
in that profile the SMS and phone permissions are ignored by the system,
and the app, installed there anew, had lost its registration too. A work
profile would have the same faults. Shizuku, which gives apps the powers
of adb, was the other road, but its last version was of May 2025, with
open faults on Android 16, and I did not want the vault to depend on it.

So the app had to stay where it was, with its data and its SIM, and only
vanish.


2. The device owner
-------------------

Android gives that power to the device owner, an app named once from a
computer with `adb shell dpm set-device-owner`. It may call
`setApplicationHidden` on any app: the app is not removed, but for the
user it is as if it were not installed. It leaves the launcher, the list of
apps in Settings and `pm list packages`; it cannot run, and Android stops
it if it is running. Its data, its permissions and its registration remain,
and showing it again is immediate. Hail uses this method, and I took it
from there; its code I did not need.

The cost is the setup. Android accepts a device owner only on a phone with
no accounts and no other users, so the accounts have to be removed for a
moment and added again, and the Secure folder deleted. The app has an
`AdminReceiver` with no policies, and an `Owner` object that hides and
shows apps and gives up the role.

The vault itself (`Vault.kt`) is a list of package names, with their
labels, in the app's preferences. An app is written to the list before it
is hidden, so that a failure never leaves a hidden app the vault does not
know of; if hiding fails, it is forgotten again.


3. The calculator and the PIN
-----------------------------

The calculator had to be a real one, since it is what anyone sees. Its
evaluator is a small recursive-descent parser for `+ − × ÷ %` and brackets
(`Evaluator.kt`); the result is shown while typing, with ten significant
digits. The keys are a grid of buttons made in code, as is every screen of
the app: there is no AndroidX and no layout file.

The PIN is typed in the calculator and then `=`. The app does not keep the
PIN, only a PBKDF2 hash of it (HMAC-SHA256, 120,000 iterations, a random
salt of 16 bytes), and compares the hashes in constant time. The check
takes a fraction of a second on a phone, so it runs off the main thread.
When the PIN is wrong, the text is calculated like any other, so that
nothing shows a vault exists. The first start asks for the PIN, twice.

The vault's screen is not exported, so no other app can open it, and it
opens only right after a correct PIN. It and the screen of the PIN are kept
out of screenshots and of the recent apps (`FLAG_SECURE`), and the app's
data is left out of backups.


4. Keeping them hidden
----------------------

Tapping an app in the vault hides all the others, shows that one and opens
it. It must not stay visible when the phone is put away. A foreground
service starts with it, with a small notification ("Tap to lock"), and
listens for the screen going off; then it hides every app of the vault
again and stops. Touching the notification does the same. A receiver hides
them all also when the phone starts and when quietcalc is updated, in case
the service was killed while one app was out. On the emulator, Chrome
opened from the vault was hidden again, and its process gone, a moment
after the screen went off.

Android 16 draws every app edge to edge, and the first screens had their
text under the status bar. The title bar was taken away, each screen pads
itself by the system bars, and the menu became a "⋮" button that opens a
small list.


5. Taking out and uninstalling
------------------------------

After the first trial, two things were missing: taking an app out of the
vault, and removing it from the phone. Holding an app now offers both. To
take it out, the vault shows it and forgets it. To uninstall it, the vault
shows it first (a hidden app cannot be uninstalled) and asks
`PackageInstaller` to remove it; for a device owner Android does it without
asking. A receiver gets the result: on success the app is forgotten, and
on failure it is hidden again, with Android's message.

The menu also gives up the device owner: it shows every app of the vault
and clears the role, after which quietcalc can be uninstalled like any
other app.


6. A longer PIN
---------------

A PIN of four to twelve digits looked thin for something that may be tried
on the calculator by anyone who picks up the phone. The PIN may now have 4
to 16 characters, digits and points, with at least one digit:
`3.1.4159` is a PIN, and to someone looking over the shoulder it is a
number like any other. The other keys of the calculator stay out, since
they are operations. The fields of the PIN keep the number keyboard with
its point, but take any number of points, which Android's own number field
does not. A PIN of digits made before still works.


7. A name, and the release
--------------------------

The app was called "calchide" while it was a trial, and became quietcalc
for its release; on the phone it is just "Calculator". The package is
`io.github.nivaca.quietcalc`.

The build and the release tools came from my other Android apps (py-metronome
for Android and Slowdown). The release APK is shrunk with R8 and signed
with a key of its own, and copied to `dist/` with an OpenPGP signature,
with the same key as my other programs. `tools/release.py` runs the tests,
writes the version, signs the tag, builds the APK from the tag, writes and
signs `SHA256SUMS`, checks every signature with only the public key, and
publishes on GitHub, in my F-Droid repository and on Zenodo.


8. The release build on a clean phone
-------------------------------------

Before the first release, the signed and shrunk APK was tried on a second
emulator, with nothing else on it, made device owner from scratch. It was
the first time R8 had touched the app, and the receivers and the device
policy are the kind of thing a shrinker may break. Nothing was broken.


9. The phone's own calculator, and a fingerprint
------------------------------------------------

On the phone, the first thing I wanted was for the disguise to be complete:
quietcalc had to look exactly like the calculator the phone already has,
Google's Calculator. That app is not free, so nothing could be taken from
it. I installed it in the emulator, looked at its screens in light and dark,
with its scientific keys, its history and its menu, and measured its
colours. They are not its own: they are the phone's Material You palette
(`system_accent1`, `accent2`, `accent3`, `neutral1` and, from Android 14,
the surface colour), which any app may use. So quietcalc's keys take the
same roles from the same palette, and the colours came out equal to the
pixel; on another phone, with another wallpaper, both change together.

The keys are a small view of my own: a round key that becomes a rounded
square while it is pressed, as there. The keypad is as tall as five rows of
round keys, and the scientific rows, when opened, make all the keys
flatter in the same space. The expression is large, with a blinking cursor
and no keyboard, and shrinks to fit; the live result is under it, and
after `=` the result takes its place. The five small icons are from
Google's open Material Icons. The letters are the phone's own font, since
Google's is not free; that is the one difference that remains.
The icon changed too, so as not to stand out among the phone's own: four
rounded tiles with + − × = on white, drawn anew (Google's is a trademark
and was not copied), with a one-colour version for themed icons.

A real calculator needed what that one has: √, π, ^, !, the trigonometric
functions in degrees or radians, ln and log, with Inv for the inverses, a
bracket that closes itself at the end, and products without ×, as in 2π.
The evaluator grew for them. The history keeps only calculations with an
operation, so that a PIN, a bare number, never enters it.

Two things came from the first days on the phone. The PIN could not have
its points: the phone's keyboard shows, for a PIN field, a keypad without
the point. The screen of the PIN now has a keypad of its own, like the
calculator's, and does not depend on the keyboard at all. And the vault may
now ask for the fingerprint after the PIN, with the phone's screen lock in
its place if the fingerprint cannot be used (too many tries, a wet finger);
it is switched on in the vault's menu, and offered when the PIN is chosen.
Without any fingerprint or screen lock left on the phone, the PIN alone
opens it, since otherwise the vault would stay closed for ever.


10. What a forgotten PIN would cost, and other gaps
---------------------------------------------------

With the app on the phone and the vault in daily use, I went through what
could still go wrong, and the worst was simple: a forgotten PIN. A device
owner cannot be removed from a computer, so the hidden apps would stay
hidden until a reset to factory settings. Each new PIN now brings a
recovery code of sixteen random digits, shown once and kept, like the PIN,
only as a PBKDF2 hash. Typed in the calculator and followed by `=`, it opens
the vault, which asks at once for a new PIN; a vault made before had no
code, and offers to make one.

Three smaller things followed. An app opened from the vault was hidden
again only when the screen went off, so a phone handed over with the app in
front kept it in view; a timer in the vault's menu now hides it after 1, 5,
10 or 30 minutes. It is off at first, since it closes the app even in the
middle of its use. The notification shown meanwhile said "Tap to lock",
which no calculator says. I wanted it gone, but Android keeps the icon of
any foreground service in the status bar, and quietcalc needs one to hear
the screen go off; the notification is now silent, without the time, never
on the lock screen, and says "Tap to close". And nothing stopped anyone
from trying PINs one after another. After five wrong ones in a row the
calculator stops checking for five minutes, even the right PIN, and says
nothing: whoever guesses only sees numbers being calculated.

The calculator gained what still gave it away beside the real one: holding
the calculation offers Copy and Paste, holding the result copies it, and on
its side it shows the scientific keys beside the keypad. The letter was the
last visible difference, and here I had been wrong. Google made Google Sans
Flex free in November 2025, under the SIL Open Font License, and Google's
calculator carries that very family inside it. `tools/make_font.py`
downloads it from a fixed commit of Google's font repository, checks it,
keeps only the characters of the app, rounds it (the calculator uses its
round form), leaves weight and optical size free and names it quietcalc
Sans, since "Google Sans Flex" is a trademark that a modified copy may not
carry. It weighs 218 KB in the APK. Side by side with Google's, the digits
are now the same.

The vault's logic, which the tests could not reach because it called
Android directly, was moved into a class of its own that talks to a small
interface; the app gives it Android, and the tests a phone in memory.

I had also thought of moving `SHA256SUMS` and the signatures out of
`dist/`, but my F-Droid repository reads them there for every app, so that
waits for a change in all of them.


11. Updating what is hidden
---------------------------

A hidden app looks uninstalled to every other app, the stores included,
and I could not be sure that the Play Store would update one it cannot
see. So the vault's menu has now "Show all for updating": every app of the
vault is shown at once, without leaving the vault, until the screen goes
off or the notification is touched. The lock timer does not count
meanwhile, since hiding an app in the middle of its update could break it.


12. Closer to the phone's calculator, and a decoy
-------------------------------------------------

Three small differences from Google's calculator remained, and anyone who
used both would notice them. The percent key divided by a hundred and
nothing else, so `50+10%` gave 50.1; on the phone's calculator, and on any
shop's receipt, it is 55. Now, after `+` or `−`, a percentage is taken of
what comes before it, and with `×` or `÷` it is still a plain number. The
parser only needed to remember whether a term was a percentage alone.
Then the numbers: results were rounded to ten significant digits, and a
long number typed alone came back rounded too. A double holds fifteen with
certainty, so results now have fifteen, and a number without any
operation stays as it was typed. On the screen the digits are grouped by
thousands, with the separator of the phone's language; since the decimal
key is always a point, a language that writes a decimal comma gets a
narrow space instead of a point between thousands. The operators got a
thin space on each side, but not a minus sign that begins a number. All
of this is only in what is shown: the calculation, the history and what is
copied keep the plain text.

The decoy PIN answers another case: someone who makes you open the vault.
A second PIN, chosen from the vault's menu, opens the same screen, but
empty and with only Lock in its menu; the hidden apps stay hidden. It is
kept like the real one, as a PBKDF2 hash with its own salt, and it is
checked only after the real PIN and the recovery code fail. If the
fingerprint is asked after the PIN, it is asked after the decoy too, so
that the two look the same. Neither PIN may be chosen equal to the other.


13. A decoy that pretends
-------------------------

The decoy's menu, with Lock alone, was the one thing that set it apart
from the real vault, for anyone who had seen quietcalc before. Now it has
the same items, and each of them pretends. Adding an app goes as far as
the confirmation, and then says that the app could not be hidden, which
also happens in the real vault. Changing the PIN, or the decoy PIN, takes
both PINs and says they were saved; the first even shows a recovery code,
made at random and kept nowhere. The timer and the fingerprint answer as
usual and keep nothing, and giving up the device owner says it failed,
since doing it would show every hidden app. None of it compares a PIN with
the other one, because the refusal ("That is the vault's PIN") would give
the real vault away.

At the same time the rules of the PIN went into `PinCore`, apart from
Android behind a small store of keys, as those of the vault had before, so
that the PIN and the decoy could be tested with a store in memory. The
keys on the phone are the same.


14. Telling the risks
---------------------

quietcalc asks a lot of whoever sets it up: every account and every
profile removed for a while, a role that Android does not let go of
easily, and a vault that, without the PIN or the code, only a factory
reset opens. The README said little of this. Its setup became ten steps,
in the order that matters, with what got in my own way on the phone: an
app that adds its account again, the accounts a maker puts there and
Settings cannot remove, and the meaning of each error of adb. A new
section on the risks comes before it: what the device owner may do, the
apps that do not run or update while hidden, the notice of a managed
phone, what an expert still sees, and how to remove the app.

The app itself now says the same, in short. A Help item in the vault's
menu opens a scrolling window over the vault, so that reading it does not
close the vault, and a smaller one comes before the first PIN with the
three risks that matter most there. Help is also in the decoy's menu,
since the real one has it.


15. A language of its own
-------------------------

quietcalc followed the phone's language, and nothing else. Now the
calculator's menu has a Language item too: the phone's, English or
Spanish, each named in its own language. From Android 13 on, Android keeps
a language for each app, also chosen in Settings, and quietcalc uses that,
so the two places always agree and the open screens are drawn again by
Android itself. On Android 12 the app keeps the choice, and each screen,
the service and the receiver that tells of an uninstall put it on as they
start. Since the separator of thousands follows the language, Spanish
groups with a narrow space, as any language that writes a decimal comma.


16. The colours of older calculators
------------------------------------

The keys had always taken the phone's own palette. A new item of the
calculator's menu, Key colours, offers two fixed ones besides it, in the
style of the calculators of older Android versions: Material, with grey
keys and teal operations, and Holo, black and cyan. Each has a light and a
dark version. They are only colours, written in `Schemes.kt`; the shape of
the keys stays as it was. Colours chosen by eye may look well and be hard
to read, so a test computes the contrast of every text on its key and asks
for at least 4.5 to 1.

In this version, 1.6, the app was called nv-calculator on the phone. I did
not keep that name: from the next stage on it is quietcalc there too.


17. An icon that follows the keys
---------------------------------

With other colours inside, the icon in the launcher still had the old
ones. Android gives an app no way to draw its icon again, but it lets it
have several entries in the launcher, each with its own icon, and turn
them on and off. So there is one entry for each choice of colours, and
only one of them is on.

At first the entries were switched as soon as the colours were chosen, and
on my phone the app closed each time. It was not a crash: Android closes
the window of an app when the entry it was opened from is turned off, even
if it is told not to stop the app. The emulator had not shown it, because
the app was opened again there after each choice. Now the icon changes when
the app is left, and a short note says so. The first entry keeps its old
name, so that the shortcuts made before are still good.

While I compared the calculator again with Google's in Spanish, another
fault came out: if the language was changed in Settings with quietcalc in
the background, the texts came back in Spanish and the numbers with the
commas of English. The separator was taken from the language of the
process, which lags behind; now it is that of the screen.


18. Looking for ways in
-----------------------

After seven versions I went through the whole app as someone who wants to
open the vault, or to know that there is one, and tried in the emulator
what I found. Two faults were serious. From the decoy's vault, "Show all
for updating", which came a version before the decoy, still showed the real
apps. And the screen that changes the PIN stayed open when it was left with
the Home button, so that it could be reached from the recent apps without
any PIN. Now the decoy has an empty vault of its own, and the real one is
not within its reach; and that screen closes when it is no longer seen, as
the vault always did.

The limit on wrong PINs had two faults as well. It trusted the clock, which
anyone can change in Settings: with the date years ahead for a moment, five
wrong PINs closed the vault to me until that date. It counts now from the
start of the phone. And the decoy PIN cleared the count, so that whoever
had it could go on guessing.

The rest was smaller. The dialogs came out in screenshots, since each is a
window of its own; a new recovery code replaced the old one before anyone
had read it; and a phone without space could hide an app and forget it. I
left one thing as it was: the PIN's hash could be tied to a key kept in the
phone's hardware, but if Android ever lost that key, neither the PIN nor
the recovery code would open the vault again, and whoever can read the hash
can already unhide the apps.



19. A name and an icon that nobody notices
------------------------------------------

On my own phone the icon was the one that stood out. It was drawn with the
phone's palette and turned dark with it, but the launcher shows the other
apps in their own colours, always the same. Among them there was a black
icon with a lilac key, and under it a name, quietcalc, that no calculator
has. Now the four signs are on one plate, with the = in another colour, and
the colours are fixed: blue-grey and green as a rule, teal for Material,
dark grey and cyan for Holo. The icon still goes with the colours chosen for
the keys, but no longer with the phone's palette, nor with dark mode. They
are again drawings of mine, since the icon of Google's calculator is a
trademark. On the phone the app is called Calculator, or Calculadora;
quietcalc is the name of the project.

For a moment I left one icon for every choice of colours, but then choosing
others seemed to have done only half of its work, and the three came back.


20. Apps that stay open
-----------------------

After some days of use the rules of the vault were too strict for me. The
apps closed when the screen went off, even with a time chosen, and my screen
goes off after thirty seconds; a password manager opened to enter in the
bank closed the bank. Now the choice in "Lock after…" is the only one that
counts: the screen, some minutes, or only by hand; and the apps opened one
after the other stay open and close together. The first choice is still the
screen, which is the safest.

The clock had to change with this. It stopped while the phone slept, and
nobody noticed, since by then the screen had closed everything. Now it is
measured from the start of the phone, with an alarm that wakes it. The time
is also written down, so that if Android stops the service and starts it
again, the apps stay as they were; before, everything was hidden, to be
safe.


Testing
-------

There are 57 tests of the Kotlin code, run on the JVM: ten of the
calculator (precedence, brackets, percentages, also of what comes before,
division by zero, the
format of the results, the refusal of malformed numbers, brackets left
open, products without ×, the scientific keys in radians and degrees and
their errors, and which texts count as a calculation); two of the PIN
(which texts are valid, and that the derivation depends on the PIN and the
salt and on nothing else); three of the recovery code (its form, that
codes do not repeat, how it is shown); five of the limit on wrong PINs
(also after a restart, and with the decoy); and twelve of the vault (an app noted before it is hidden, one that cannot
be hidden forgotten, the order of the list, taking out, opening one app
and then another, showing all of them without forgetting them,
locking with failures counted, giving up the device owner, a phone
without space, the decoy's empty vault); three of
what is shown (digits grouped by thousands, the separator of each
language, the space around the operators); six of how the PIN, the
decoy and the recovery code are kept (each opens only its own, a new one of either leaves the
other alone, removing the decoy leaves the PIN, the stored rounds count,
and what cannot be written changes nothing),
with the rules of the PIN apart from Android, as those of the vault; and
eight of the key colours, the icon and the name (each scheme has its light
and dark versions, every text on it can be read, the icons' colours are
fixed, each choice has its entry in the launcher, called Calculator); four of when the open apps close (with the
screen, after a time, by hand, or while they are updated); and four of the screens behind the PIN (closed when
left, with their dialogs out of screenshots). Another 33 tests, in Python,
check the Zenodo tool of the release, the certificate of the APK and the
tool that builds a release again to compare it. `tools/test.sh` runs them all at once.

The app was also tried in Android's emulator (Android 16, a phone of
1080 × 2400): the first PIN and its check, sums typed in the calculator,
an app hidden (it was gone from the list of packages and could not be
started), opened from the vault and hidden again when the screen went off,
the vault's screen refused when started from outside, the apps hidden
again after a restart, an app taken out, an app uninstalled from the
vault, the device owner given up and the app uninstalled. A PIN with
points was set, with stray letters and signs refused by its field, and
opened the vault. Then the same steps were done with the signed release
APK on a clean emulator. Then quietcalc was set up on the real phone, as
the README says, and made device owner there.

For the new look, quietcalc and Google's Calculator were shown side by side
in the emulator with the same calculation, and their colours compared pixel
by pixel; the scientific keys, Inv, the dark theme and the history were
looked at the same way. A PIN with points was set on the new keypad. A
virtual fingerprint was enrolled in the emulator: the fingerprint was
switched on from the vault's menu; after the PIN, a wrong finger did not
open the vault, a cancelled prompt left the calculator, and the right
finger opened it.

For the tenth stage, again in the emulator, now made device owner: a code
was offered to the vault made before, opened the vault after the
fingerprint, and stopped working once a new PIN brought a new one; with
the timer at one minute, Calendar opened from the vault was hidden and its
process gone a minute later, with the screen on; five wrong PINs left the
right one calculated as a number, and the right one opened the vault once
the wait had passed; a sum was copied and pasted; the calculator was
turned on its side and back; the letter was compared with Google's on the
same sum; and the vault, rewritten, still read the list saved by 1.1, and
opened, locked, took out and added apps.

For the eleventh, Calendar and Google's calculator in the vault were shown
together, stayed visible past a lock timer of one minute, and were hidden
again when the screen went off. The Play Store itself could not be tried,
since the emulator has no Google account.

For the twelfth: `50+10%` gave 55, a product of fifteen digits and a
number of sixteen typed alone were shown whole and grouped, and the
operators were spaced. A decoy PIN was set from the vault; the real PIN
was refused as a decoy, and the decoy as a new real PIN. Typed in the
calculator, the decoy asked for the fingerprint and opened the vault
empty, with only Lock in its menu, while Calendar and Google's calculator
stayed hidden; the real PIN still opened the vault with both.

For the thirteenth, every item of the decoy's menu was used: Chrome was
not hidden, the timer stayed at one minute, the vault kept its two apps,
and quietcalc stayed device owner. Afterwards the real PIN and the decoy
opened what they opened before, while the PINs typed in the decoy's menu,
and the recovery code it showed, opened nothing. The PINs saved by 1.3
were read by the new code.

For the fourteenth, Help was opened from the vault and closed, back to the
vault. To see the screen before the first PIN, the PIN's file was set
aside for a moment; the app, started again by Android, wrote the empty
one over it when it came back, so the emulator's PIN, code and decoy had
to be chosen again, which went through the new screen in its real order.

For the fifteenth, the calculator was switched to Spanish from its menu:
Android recorded the choice as the app's language, what was typed stayed,
and the vault, its menu and Help were in Spanish; switching back to the
phone's language cleared it. Android 12 itself was not tried.

For the next two, each choice of colours was made in the emulator, in
light and dark, and its icon looked at in the list of apps. Then two were
chosen one after the other without leaving the calculator, which stayed
open; the icon changed on going home, and also when the screen went off.
The language was changed from outside with the app open and in the
background, and the separator changed with the texts.

For the eighteenth, each way in was tried before and after its repair: the
decoy's menu, the recent apps, the clock ten years ahead and back, the
decoy between wrong PINs, and a screenshot of the recovery code. The
recovery code was also left without confirming it, and the old one was still the
one kept. The release was built with an empty Gradle cache, to see that the
list of checksums is complete.

For the nineteenth, the icon was drawn beside the one of the calculator on
my home screen, and looked at in the emulator's list of apps and among the
recent ones, in dark mode. Material and Holo were chosen there one after the
other, and each time the icon changed on leaving the app.

For the twentieth, two apps were opened with a time of one minute, the
screen was turned off and quietcalc's process killed: both stayed, and
closed when the minute had passed, also with the phone in deep sleep. With
"only by hand" they stayed asleep and through an update of quietcalc, until
Lock was chosen; with the screen, they closed when it went off.

Without the texts of `LICENSES/`, the documentation, Gradle's wrapper and
its list of checksums, quietcalc has 91 files of its own (code, resources,
texts, build files, the store texts, tests and tools) with about 7,600
lines: 3,150 of Kotlin in the app, 850 in its tests and 2,500 in the tools
and theirs. The font is not counted.
