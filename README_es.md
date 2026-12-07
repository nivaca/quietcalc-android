quietcalc
=========

*Read in English: [README.md](README.md).*

quietcalc es una app de Android que parece una calculadora corriente, y lo
es. Detrás tiene una bóveda de apps: se escribe un PIN, se pulsa `=` y se
abre una lista de apps instaladas que se mantienen ocultas. Una app oculta
desaparece del lanzador y de la lista de apps de Ajustes, y no puede
ejecutarse. No se mueve ni se copia a ninguna parte: sigue instalada en su
sitio, con sus datos, sus permisos y su acceso a la SIM, de modo que un
banco que comprueba el número de teléfono por SMS la sigue reconociendo.
Desde la bóveda se abre una de ellas por un rato; cuando se apaga la
pantalla, vuelve a ocultarse.

Necesita Android 12 o posterior, y hay que hacerla una vez *propietaria del
dispositivo* (device owner) desde un computador (véase abajo). No usa
internet.

quietcalc es software libre, bajo la Licencia Pública General de GNU,
versión 3 o posterior. Su autor es Nicolas Vaughan
(nicolasvaughan@proton.me).


Por qué propietaria del dispositivo
-----------------------------------

Android tiene dos maneras de apartar apps, y ninguna servía. Un segundo
perfil (el Espacio privado de Android 15 y posteriores, la «carpeta segura»
que añaden algunos fabricantes, un perfil de trabajo) instala allí una
copia nueva de cada app, sin sus datos, y en algunos teléfonos ese perfil no
puede enviar ni leer SMS, así que las apps de los bancos no pueden comprobar
el número. Muchos teléfonos, además, traen el Espacio privado desactivado.

La propietaria del dispositivo, en cambio, puede ocultar cualquier app del
teléfono en su sitio (`setApplicationHidden`). Eso hace quietcalc. El precio
es que solo se puede nombrar desde un computador, con adb, en un teléfono
que en ese momento no tenga cuentas.


Instalación
-----------

1. Descargue `quietcalc-VERSIÓN.apk` de las
   [versiones publicadas](https://github.com/nivaca/quietcalc-android/releases)
   y ábralo en el teléfono. También está en mi repositorio de F-Droid,
   `https://nivaca.codeberg.page/fdroid/repo`, y Obtainium puede seguir
   este repositorio.
2. En el teléfono, quite por un rato todas las cuentas (en Ajustes, en
   Contraseñas y cuentas: Google, el correo, las apps de mensajería, etc.) y
   todo otro usuario o perfil (un perfil de trabajo, una carpeta segura, el
   Espacio privado, los invitados). Android no admite una propietaria del
   dispositivo mientras haya alguno. Quitar una cuenta solo cierra la
   sesión: las apps conservan sus datos. Quitar un perfil, en cambio, borra
   las apps que hay en él, con sus datos; saque antes lo que necesite.
3. Active la depuración por USB (Ajustes > Sistema > Opciones para
   desarrolladores), conecte el teléfono a un computador con
   [adb](https://developer.android.com/tools/releases/platform-tools) y
   ejecute:

       adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver

   Responde `Success: Device owner set to package …`.
4. Vuelva a añadir las cuentas. Ya puede desactivar la depuración por USB.
5. Abra Calculadora (ese es su nombre en el teléfono) y elija un PIN: de 4
   a 16 caracteres, cifras y, si quiere, puntos (`3.1.4159`).

Anote el PIN en un lugar seguro: no hay manera de recuperarlo.


Uso
---

Es una calculadora, con el aspecto de la del propio teléfono: `+ − × ÷ %` y
paréntesis, con el resultado a la vista mientras se escribe, un historial y
teclas científicas bajo las flechas que hay sobre el teclado (√, π, ^, !,
sin, cos, tan, ln, log, e; Inv y Rad/Deg), que están siempre a la vista con
el teléfono de lado. Las cifras se agrupan de tres en tres, como en el idioma del teléfono
(`1,234,567`), con quince cifras significativas. Tras `+` o `−`, un porcentaje es del número anterior:
`50+10%` da 55, como en la cuenta de una tienda. Mantener pulsada la cuenta ofrece Copiar y Pegar;
mantener pulsado el resultado en curso lo copia. Para abrir la bóveda,
escriba el PIN y pulse `=`. Un PIN equivocado se calcula como cualquier
otro número, así que nada delata que haya una bóveda. Tras cinco PIN
equivocados seguidos, nada de lo que se escriba se comprueba durante cinco
minutos, ni siquiera el PIN bueno, y nada lo dice.

Con el PIN viene un **código de recuperación** de dieciséis cifras, que se
muestra una sola vez. Anótelo y guárdelo lejos del teléfono: si olvida el
PIN, escriba el código en la calculadora y pulse `=`, y la bóveda se abre y
pide un PIN nuevo. Sin el PIN ni el código, las apps de la bóveda quedan
ocultas hasta que el teléfono se restablezca a los valores de fábrica.

La bóveda puede pedir además su huella después del PIN: active **⋮ > Pedir
la huella después del PIN** en la bóveda (también se ofrece al elegir el
PIN). Si la huella no se puede usar, sirve el bloqueo de pantalla del
teléfono. Un PIN correcto seguido de una huella cancelada lo deja en la
calculadora.

En la bóveda:

- **⋮ > Añadir una app** oculta una app del teléfono y la pone en la
  bóveda.
- **Toque** una app para abrirla. Las demás siguen ocultas, y mientras está
  abierta queda una notificación («Toque para cerrar», silenciosa y nunca en
  la pantalla de bloqueo); Android no deja quitarle su pequeño icono en la
  barra de estado. Cuando se apaga la pantalla, cuando se toca la
  notificación o cuando pasa el tiempo elegido en **⋮ > Cerrar tras…**,
  vuelve a ocultarse.
- **Mantenga pulsada** una app para sacarla de la bóveda (vuelve a verse,
  como antes) o para desinstalarla, con sus datos.
- **⋮ > Cerrar** lo oculta todo de una vez; **⋮ > Cambiar el PIN**; **⋮ >
  Pedir la huella después del PIN** enciende o apaga la huella; **⋮ >
  Cerrar tras…** pone el reloj (apagado al principio); **⋮ > Código de
  recuperación nuevo** hace un código nuevo, y el anterior deja de servir.
- **⋮ > Mostrar todas para actualizar** muestra todas las apps de la bóveda
  hasta que se apague la pantalla. Para las demás apps, una app oculta
  parece desinstalada, así que una tienda puede no actualizarla: use esto
  de vez en cuando, abra la tienda, actualícelas y apague la pantalla.
- **⋮ > PIN señuelo…** elige un segundo PIN, por si alguien le obliga a
  abrir la bóveda. Se escribe en la calculadora como el de verdad (y luego
  la huella, si la pidió), y abre la bóveda vacía; las apps ocultas siguen
  ocultas. Su menú es el mismo que el de verdad, pero cada opción solo
  finge: añadir una app dice que no se pudo ocultar, un PIN o un código de
  recuperación nuevos se muestran pero no se guardan, y dejar de ser
  propietaria dice que falló. Los dos PIN nunca pueden ser iguales. La
  misma opción lo cambia o lo quita.
- **⋮ > Dejar de ser propietaria del dispositivo** hace visibles de nuevo
  todas las apps y renuncia a ese papel, para que quietcalc pueda
  desinstalarse como cualquier otra app. Sin ese paso, Android no deja
  desinstalarla.

Las apps vuelven a ocultarse también cuando el teléfono arranca y cuando
quietcalc se actualiza.

Lo que conviene saber:

- Mientras está oculta, una app no funciona en absoluto: no recibe
  notificaciones, sus alarmas no suenan y no se sincroniza. Un código que
  llegue por SMS mientras está oculta llega igual a la app de mensajes.
- Oculta las apps de quien usa el teléfono, no de quien lo conecta a un
  computador con la depuración por USB activada: `adb shell pm list
  packages -u` todavía las muestra. Desactive la depuración por USB después
  de la instalación.
- La bóveda no sale en las capturas de pantalla ni en la lista de apps
  recientes.
- Restablecer el teléfono a los valores de fábrica quita la propietaria del
  dispositivo, y todo lo demás.


Compilación
-----------

Necesita un JDK (17 o posterior) y el SDK de Android con la plataforma 36;
no tiene código nativo ni otra biblioteca que la estándar de Kotlin. Escriba
la ruta del SDK en `local.properties` (`sdk.dir=/home/yo/Android/Sdk`), o
defina `ANDROID_HOME`. Con el teléfono (o un emulador) conectado:

    ./gradlew installDebug
    adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver

`tools/test.sh` corre todas las pruebas a la vez: las del código de Kotlin
en la JVM (la calculadora y el PIN) y las de las herramientas de
publicación, en Python.


Versiones y firmas
------------------

`./gradlew assembleRelease` hace el APK de la versión, reducido con R8, y
lo copia a `dist/quietcalc-VERSIÓN.apk`, en lugar de los anteriores. Solo
sale firmado si hay un archivo `keystore.properties`, con las claves
`storeFile`, `storePassword`, `keyAlias` y `keyPassword`; se busca en la
raíz del proyecto, luego en la carpeta que indique `$QUIETCALC_KEYS` y
luego en `~/Dropbox/Varios/quietcalc-keys/`, y `storeFile` es relativo a la
carpeta donde está. La clave y ese archivo no están en git.

La copia de `dist/` lleva también una firma OpenPGP,
`dist/quietcalc-VERSIÓN.apk.asc`, si gpg tiene la clave secreta del
proyecto (la misma de mis otros programas; su mitad pública es
[GPG-KEY-quietcalc.asc](GPG-KEY-quietcalc.asc)). Para comprobar una
versión:

    gpg --import GPG-KEY-quietcalc.asc
    gpg --verify quietcalc-VERSIÓN.apk.asc quietcalc-VERSIÓN.apk
    gpg --verify SHA256SUMS.asc SHA256SUMS && sha256sum -c SHA256SUMS
    apksigner verify --print-certs quietcalc-VERSIÓN.apk

El SHA-256 del certificado de Android es
`776deb7c39fd1592a8c857c03e5a286dc8a3295f9022164f5a6d0669321936f7`.

Una versión nueva se publica con una orden, después de escribir lo nuevo en
`## Unreleased` de `CHANGELOG.md` y `## Sin publicar` de `CHANGELOG_es.md`:

    python3 tools/release.py [--version X.Y] [--dry-run] [--yes]

Corre antes todas las pruebas; sube la versión, confirma, firma la
etiqueta, compila el APK firmado desde ella, comprueba cada firma con solo
la clave pública y publica en GitHub, en mi repositorio de F-Droid y en
Zenodo. El README en inglés lo cuenta paso por paso.


Documentación
-------------

- [CHANGELOG_es.md](CHANGELOG_es.md): los cambios de cada versión.
- [docs/DESCRIPCIÓN_es.md](docs/DESCRIPCIÓN_es.md): análisis, diseño,
  implementación y validación.
- [docs/TERCEROS_es.md](docs/TERCEROS_es.md): el software que usa y los
  proyectos de los que aprendió.


Licencia
--------

Copyright © 2026 Nicolas Vaughan.

Este programa es software libre: puede redistribuirlo o modificarlo según
los términos de la Licencia Pública General de GNU publicada por la Free
Software Foundation, ya sea la versión 3 de la Licencia o (a su elección)
cualquier versión posterior. Se distribuye con la esperanza de que sea
útil, pero SIN NINGUNA GARANTÍA; véase el archivo [LICENSE](LICENSE).
