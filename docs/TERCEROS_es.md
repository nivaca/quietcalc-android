Software libre que usa quietcalc
================================

*(English: [THIRD-PARTY.md](THIRD-PARTY.md))*

quietcalc es software libre, bajo la Licencia Pública General de GNU,
versión 3 o posterior (GPL-3.0-or-later). Esta página dice lo que el APK
lleva de otros, los proyectos libres de los que tomó ideas o métodos y las
herramientas que lo compilan, lo prueban y lo publican. Las licencias van
como identificadores SPDX, tal como las declara cada proyecto.


Lo que lleva el APK
-------------------

| Software | Versión | Licencia | Derechos | Para qué |
|---|---|---|---|---|
| [Biblioteca estándar de Kotlin](https://kotlinlang.org) | 2.2.10 | Apache-2.0 | © JetBrains s.r.o. y colaboradores de Kotlin | El lenguaje de la app |

Cinco iconos pequeños de la calculadora (el historial, el menú, las dos
flechas de las teclas científicas y la tecla de borrar) son dibujos de
[Material Icons](https://github.com/google/material-design-icons), de
Google, bajo la Licencia Apache 2.0: sus contornos se copiaron en
`app/src/main/res/drawable/`.

La Licencia Apache 2.0 permite usar ambos en un programa bajo la GPL 3. Su texto
completo, y el de la GPL, están en [`LICENSES/`](../LICENSES). Todo lo demás
que la app usa (la política del dispositivo que oculta las apps, la
derivación de la clave del PIN, la ventana) es parte de Android.


Lo que aprendió de otros proyectos
----------------------------------

No se copió en quietcalc código de estos proyectos.

El aspecto de la calculadora sigue el de la Calculadora de Google, la de
muchos teléfonos Android, que no es software libre. Solo se estudió por sus
pantallas, en un emulador: la disposición, las formas y los colores de la
paleta del teléfono que usa. Nada de ella (código, imágenes, diseños, su
letra) está en quietcalc, cuyas pantallas dibuja su propio código con los
colores y la letra del sistema.

| Proyecto | Autor | Licencia | Lo que se tomó |
|---|---|---|---|
| [Calculator-Hide-Files](https://github.com/Binondi/Calculator-Hide-Files) | Binondi Borthakur | GPL-3.0 | La idea de una bóveda detrás de una calculadora que funciona, que se abre escribiendo un PIN y pulsando `=`. Su código (versión 2.1.6) se leyó y se estudió, por la idea y por lo que convenía hacer de otro modo; no se copió nada. Oculta archivos, no apps. |
| [Hail](https://github.com/aistra0528/Hail) | aistra0528 | GPL-3.0 | El método: una app nombrada propietaria del dispositivo con adb puede congelar otras apps en su sitio con `setApplicationHidden`, sin root. Solo se tomó el método, que Hail documenta; su código no se leyó ni se copió. |

Estos programas del mismo autor dieron la forma del proyecto, y su código se
copió y se adaptó, bajo la misma licencia:

| Programa | Lo que se tomó |
|---|---|
| [py-metronome para Android](https://github.com/nivaca/py-metronome-android) y [Slowdown](https://github.com/nivaca/slowdown-android) | La compilación (Gradle sin AndroidX, R8, la copia del APK firmado a `dist/` con su firma OpenPGP), el corredor de pruebas (`tools/test.sh`), las herramientas de publicación (`tools/release.py`, `tools/zenodo.py`, `tools/store_notes.py`, `tools/check_reproducible.py`, y las pruebas de `tools/zenodo.py`) y la receta de F-Droid. |


Herramientas que lo compilan y lo prueban
-----------------------------------------

| Software | Licencia | Para qué |
|---|---|---|
| [Gradle](https://gradle.org) y su envoltorio (`gradle/wrapper/`, en el código) | Apache-2.0 | Compila la app |
| [Complemento de Android para Gradle](https://developer.android.com/build) y el SDK de Android (build-tools, plataforma 36, el emulador) | Apache-2.0 (el SDK, bajo la Android Software Development Kit License) | Compila, reduce (R8), firma y comprueba el APK; lo corre en un emulador |
| [Compilador de Kotlin](https://kotlinlang.org) | Apache-2.0 | Compila la app |
| [JUnit](https://junit.org/junit4/) 4.13.2 | EPL-1.0 | Las pruebas del código de Kotlin |
| [Python](https://www.python.org) | PSF-2.0 | Las herramientas de publicación y sus pruebas |
| [GnuPG](https://gnupg.org) | GPL-3.0-or-later | Firma el APK, `SHA256SUMS` y la etiqueta |
| [gh](https://cli.github.com) | MIT | Hace las versiones en GitHub |
| [fdroidserver](https://gitlab.com/fdroid/fdroidserver) | AGPL-3.0-or-later | Hace el repositorio propio de F-Droid |
| [Inkscape](https://inkscape.org) | GPL-2.0-or-later | Dibuja el icono de las tiendas desde su SVG |
