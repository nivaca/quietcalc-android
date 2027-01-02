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
Desde la bóveda se abren por un rato; cuando se apaga la pantalla, o pasado
el tiempo que se elija, vuelven a ocultarse.

Necesita Android 12 o posterior, y hay que hacerla una vez *propietaria del
dispositivo* (device owner) desde un computador, mientras el teléfono no
tenga cuentas ni otros perfiles. No usa internet. Lea “Riesgos” antes de
instalarla: la instalación obliga a quitar por un rato todas las cuentas, y
algunos de sus efectos no tienen vuelta atrás.

quietcalc es software libre, bajo la Licencia Pública General de GNU,
versión 3 o posterior. Su autor es Nicolas Vaughan
(nicolasvaughan@proton.me).


Capturas de pantalla
--------------------

<p>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="La calculadora"></a>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Más teclas, en el tema oscuro"></a>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Los avisos antes de elegir el PIN"></a>
</p>


Por qué propietaria del dispositivo
-----------------------------------

Android tiene dos maneras de apartar apps, y ninguna servía. Un segundo
perfil (el Espacio privado de Android 15 y posteriores, la “carpeta segura”
que añaden algunos fabricantes, un perfil de trabajo) instala allí una
copia nueva de cada app, sin sus datos, y en algunos teléfonos ese perfil no
puede enviar ni leer SMS, así que las apps de los bancos no pueden comprobar
el número. Muchos teléfonos, además, traen el Espacio privado desactivado.

La propietaria del dispositivo, en cambio, puede ocultar cualquier app del
teléfono en su sitio (`setApplicationHidden`). Eso hace quietcalc. El precio
es que solo se puede nombrar desde un computador, con adb, en un teléfono
que en ese momento no tenga cuentas.


Riesgos
-------

Lea esto antes de instalarla. quietcalc hace bien una cosa, ocultar apps en
su sitio, pero la manera de hacerlo tiene costes, y algunos no tienen vuelta
atrás.

- **La propietaria del dispositivo puede hacerle cualquier cosa al
  teléfono.** Es el papel más fuerte que Android da a una app: puede
  ocultar o bloquear cualquier app, cambiar ajustes y hasta borrar el
  teléfono. quietcalc lo usa solo para ocultar y mostrar apps, no tiene
  permiso para usar internet y su código es público; aun así, instálela
  solo desde las versiones publicadas o desde el repositorio de F-Droid que
  se indica abajo, y compruebe las firmas (véase “Versiones y firmas”).
  Nunca haga propietaria del dispositivo a una app en la que no confíe.
- **Olvidar el PIN y perder el código de recuperación obliga a restablecer
  el teléfono.** Las apps ocultas siguen ocultas, y nadie, tampoco yo, puede
  abrir la bóveda. Restablecer el teléfono a los valores de fábrica lo
  borra entero, con las apps ocultas y sus datos. Anote el código de
  recuperación cuando se muestre, lejos del teléfono.
- **Una app oculta no funciona en absoluto.** No recibe notificaciones, sus
  alarmas no suenan, no se sincroniza y no hace sus propias copias de
  seguridad. No oculte una app que necesite para entrar en el teléfono o en
  sus cuentas: la de mensajes, la de teléfono, un autenticador, un gestor
  de contraseñas. Un código enviado por SMS sigue llegando a la app de
  mensajes.
- **Las apps ocultas pueden quedarse sin actualizar.** Para las demás apps,
  una oculta parece desinstalada, así que una tienda puede no actualizarla.
  Use de vez en cuando **Mostrar todas para actualizar**, en la bóveda.
- **Instalarla obliga a quitar por un rato todas las cuentas y todos los
  demás perfiles del teléfono.** Quitar una cuenta solo cierra la sesión;
  pero quitar un perfil (el Espacio privado, una carpeta segura, un perfil
  de trabajo, otro usuario) borra las apps que hay en él, con sus datos.
  Para volver a añadir las cuentas hacen falta sus contraseñas y sus
  segundos factores. Haga antes copias de seguridad (véanse los pasos).
- **El teléfono muestra que está administrado.** Android pone la app (como
  Calculadora) entre las apps de administración del dispositivo, en Ajustes,
  y en muchos teléfonos aparece una línea como “Este dispositivo pertenece a
  tu organización” en la pantalla de bloqueo, al pie de los ajustes rápidos
  o en Ajustes. Quien sepa lo que eso significa sabrá que alguna app es la
  propietaria, aunque no qué apps oculta.
- **Oculta las apps de quien usa el teléfono, no de un experto.** Nada se
  cifra ni se mueve: con la depuración por USB activa, `adb shell pm list
  packages -u` muestra las apps ocultas, y quien conozca quietcalc sabe que
  una calculadora puede ser una bóveda, y que una bóveda puede tener un PIN
  señuelo. En una situación de peligro, su seguridad importa más que lo que
  guarde el teléfono.
- **Algunas cosas cambian mientras quietcalc es propietaria.** Android puede
  no dejar añadir un perfil de trabajo ni un Espacio privado, y algunas
  apps, sobre todo las de empresas, pueden portarse de otro modo en un
  teléfono administrado. Compruebe, justo después de instalarla, que
  funcionan las apps que necesita (la de su banco, ante todo).
- **Quitarla exige un paso previo.** Android no deja desinstalar a una
  propietaria del dispositivo: antes hay que usar **Dejar de ser
  propietaria del dispositivo**, en el menú de la bóveda. Desde un
  computador, adb tampoco puede quitarle el papel; si quietcalc ya no
  pudiera dejarlo, solo quedaría restablecer el teléfono.
- **No hay garantía.** quietcalc es software libre y se ofrece tal cual
  (véase “Licencia”). La uso en mi propio teléfono, pero el suyo y sus apps
  pueden comportarse de otra manera.


Instalación, paso a paso
------------------------

Lleva una media hora, un computador y un cable USB. El orden importa:
Android solo admite una propietaria del dispositivo en un teléfono sin
cuentas y sin otros usuarios ni perfiles, y una sola vez.

**Qué hace falta.** Un computador con
[adb](https://developer.android.com/tools/releases/platform-tools) (las
Platform Tools del SDK de Android, para Linux, macOS o Windows); el cable
USB del teléfono; las contraseñas, y los segundos factores, de todas las
cuentas del teléfono, porque habrá que volver a añadirlas.

**1. Haga copias de seguridad.** Las que querría tener si algo saliera mal:
sus chats (la copia de seguridad de WhatsApp, por ejemplo), las fotos, los
códigos de recuperación de sus inicios de sesión en dos pasos. Saque de
cualquier perfil (el Espacio privado, una carpeta segura, un perfil de
trabajo) los archivos y las apps que quiera conservar, porque el perfil se
borrará.

**2. Instale quietcalc.** Descargue `quietcalc-VERSIÓN.apk` de las
[versiones publicadas](https://github.com/nivaca/quietcalc-android/releases)
y ábralo en el teléfono. También está en mi repositorio de F-Droid,
`https://nicolasvaughan.org/fdroid/repo`, y Obtainium puede seguir este
repositorio. No elija todavía el PIN; eso viene al final.

**3. Quite los demás perfiles y usuarios.** En Ajustes, borre el Espacio
privado, la carpeta segura del fabricante (la de Samsung, la de
Motorola...), el perfil de trabajo, los demás usuarios y el invitado. Cada
teléfono los pone en un sitio distinto: busque en Seguridad, en Privacidad
o en Sistema > Usuarios.

**4. Quite todas las cuentas.** En Ajustes, en Contraseñas y cuentas (o
Cuentas), quite una por una: todas las cuentas de Google, el correo,
WhatsApp, Telegram, Microsoft, la cuenta del fabricante y cualquier otra.
Las apps conservan sus datos; solo se cierra la sesión. Dos cosas suelen
estorbar:

- *Una app vuelve a añadir su cuenta por sí sola* (WhatsApp lo hace).
  Quite esa cuenta al final, justo antes del paso 6; desactivar la app no
  sirve.
- *Una cuenta que Ajustes no deja quitar*, puesta por el fabricante. En
  algunos teléfonos Motorola, por ejemplo, la app de contactos crea dos
  cuentas con los números de servicio de la SIM. Saque la SIM y, con el
  computador conectado (paso 5), busque la app a la que pertenecen y
  quítela por un rato, solo para este usuario:

      adb shell dumpsys account
      adb shell pm uninstall --user 0 NOMBRE.DEL.PAQUETE

  Tras el paso 6, `adb shell cmd package install-existing
  NOMBRE.DEL.PAQUETE` la devuelve, y la SIM puede volver a su sitio.

`adb shell dumpsys account` no debe mostrar ninguna cuenta antes de seguir.

**5. Conecte el teléfono al computador.** Active las Opciones para
desarrolladores (toque siete veces Número de compilación, en Ajustes >
Información del teléfono) y, dentro de ellas, la depuración por USB.
Conecte el cable, acepte el computador en el teléfono y compruebe que
`adb devices` lo muestra.

**6. Haga a quietcalc propietaria del dispositivo:**

    adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver

Responde `Success: Device owner set to package …`. Si no, el mensaje dice
por qué:

- `…already some accounts on the device` o `Non test-only owner can't be
  installed with existing accounts`: queda una cuenta (paso 4).
- `…already several users on the device`: queda un perfil o un usuario
  (paso 3).
- `…device owner is already set`: otra app es la propietaria, como en los
  teléfonos que entrega una empresa. Ahí no se puede instalar quietcalc.
- `Unknown admin`: quietcalc no está instalada (paso 2).

**7. Devuelva todo a su sitio.** Ponga otra vez la SIM, vuelva a añadir sus
cuentas, recupere la app que haya quitado en el paso 4, y abra WhatsApp y
las demás para comprobar que siguen con la sesión abierta.

**8. Desactive la depuración por USB**, y si quiere también las Opciones
para desarrolladores. Mientras esté activa, cualquiera con un computador
puede ver la lista de apps ocultas.

**9. Elija el PIN.** Abra quietcalc, que en el teléfono se llama
**Calculadora**, y elija un PIN: de 4 a 16 caracteres, cifras y, si quiere,
puntos (`3.1.4159`). Luego anote el código de recuperación que se muestra,
lejos del teléfono. Puede pedir ya la huella y, más tarde, desde el menú de
la bóveda, un PIN señuelo y un tiempo de cierre.

**10. Pruébela antes de fiarse de ella.** Oculte una app que no importe,
ábrala desde la bóveda y apague la pantalla: debe haber desaparecido otra
vez. Compruebe luego que las apps que necesita, la de su banco ante todo,
siguen funcionando.


Uso
---

Es una calculadora, con el aspecto de la del propio teléfono: `+ − × ÷ %` y
paréntesis, con el resultado a la vista mientras se escribe, un historial y
teclas científicas bajo las flechas que hay sobre el teclado (√, π, ^, !,
sin, cos, tan, ln, log, e; Inv y Rad/Deg), que están siempre a la vista con
el teléfono de lado. Las cifras se agrupan de tres en tres, como en el
idioma del teléfono (`1,234,567`), con quince cifras significativas. Tras
`+` o `−`, un porcentaje es del número anterior: `50+10%` da 55, como en la
cuenta de una tienda. El menú **⋮** de la calculadora borra el historial,
elige el tema, elige los **colores de las teclas** (la paleta Material You
del teléfono, como de costumbre, o colores fijos al estilo de Material, de
Android 5 a 11, o de Holo, de Android 4, cada uno en claro y en oscuro; el
icono de la app va con ellos) y elige el **idioma**: el del teléfono, inglés
o español (en Android 13 y posteriores, lo mismo que Ajustes > Apps >
Calculadora > Idioma). Mantener pulsada la cuenta ofrece Copiar y Pegar;
mantener pulsado el resultado en curso lo copia. Para abrir la bóveda,
escriba el PIN y pulse `=`. Un PIN equivocado se calcula como cualquier otro
número, así que nada delata que haya una bóveda. Tras cinco PIN equivocados
seguidos, nada de lo que se escriba se comprueba durante cinco minutos, ni
siquiera el PIN bueno, y nada lo dice. Si el teléfono se reinicia, los cinco
minutos empiezan de nuevo.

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
- **Toque** una app para abrirla. Las que ya estaban abiertas siguen así, y
  mientras haya alguna queda una notificación (“Toque para cerrar”,
  silenciosa y nunca en la pantalla de bloqueo); Android no deja quitarle su
  pequeño icono en la barra de estado. Se ocultan todas a la vez: al tocar
  la notificación, al arrancar el teléfono y cuando diga **⋮ > Cerrar
  tras…**.
- **Mantenga pulsada** una app para sacarla de la bóveda (vuelve a verse,
  como antes) o para desinstalarla, con sus datos.
- **⋮ > Cerrar** lo oculta todo de una vez; **⋮ > Cambiar el PIN**; **⋮ >
  Pedir la huella después del PIN** enciende o apaga la huella; **⋮ > Cerrar
  tras…** elige cuándo se ocultan las apps abiertas: al apagarse la pantalla
  (como al principio), de 1 a 60 minutos después de abrir la última, o solo
  a mano. Con las dos últimas, apagar la pantalla no cierra nada, así que
  quien tome el teléfono desbloqueado las encuentra abiertas; **⋮ > Código
  de recuperación nuevo** hace un código nuevo; el anterior deja de servir
  cuando usted dice que ya anotó el nuevo.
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
  propietaria dice que falló. Eso tiene un límite: quien pruebe después un
  PIN elegido ahí verá que no sirve. Los dos PIN nunca pueden ser iguales. La
  misma opción lo cambia o lo quita.
- **⋮ > Ayuda** resume, dentro de la app, cómo funciona la bóveda y los
  riesgos de más abajo. Antes del primer PIN, una pantalla breve recuerda
  además los tres que más importan.
- **⋮ > Dejar de ser propietaria del dispositivo** hace visibles de nuevo
  todas las apps y renuncia a ese papel, para que quietcalc pueda
  desinstalarse como cualquier otra app. Sin ese paso, Android no deja
  desinstalarla.

Las apps vuelven a ocultarse también cuando el teléfono arranca y cuando
quietcalc se actualiza.

Antes de confiar en ella, lea “Riesgos”, más arriba: sobre todo, que una
app oculta no funciona, y que sin el PIN ni el código de recuperación solo
restablecer el teléfono abre la bóveda. La bóveda misma no sale en las
capturas de pantalla ni en la lista de apps recientes.


Quitar quietcalc
----------------

En la bóveda, **⋮ > Dejar de ser propietaria del dispositivo** hace
visibles de nuevo todas las apps de la bóveda y renuncia a ese papel;
después, quietcalc se desinstala como cualquier otra app, y el teléfono
queda como antes del paso 6. Restablecer el teléfono a los valores de
fábrica también la quita, con todo lo demás.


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

Gradle comprueba su propia descarga (`distributionSha256Sum`) y la de cada
biblioteca y complemento (`gradle/verification-metadata.xml`). Si se cambia
la versión de alguno, hay que escribir de nuevo la lista y mirar qué cambió:

    ./gradlew --write-verification-metadata sha256 assembleRelease assembleDebug testDebugUnitTest -x distApk


Versiones y firmas
------------------

`./gradlew assembleRelease` hace el APK de la versión, reducido con R8, y
lo copia a `dist/quietcalc-VERSIÓN.apk`, en lugar de los anteriores. Solo
sale firmado si hay un archivo `keystore.properties`, con las claves
`storeFile`, `storePassword`, `keyAlias` y `keyPassword`; se busca en la
raíz del proyecto, luego en la carpeta que indique `$QUIETCALC_KEYS` y
luego en `~/Dropbox/Varios/quietcalc-keys/`, y `storeFile` es relativo a la
carpeta donde está. La clave y ese archivo no están en git.
Las dos contraseñas pueden faltar en el archivo y estar en el llavero del
escritorio, aparte de la clave; cada comando pide una:

    secret-tool store --label="quietcalc: store" service quietcalc-signing key storePassword
    secret-tool store --label="quietcalc: key" service quietcalc-signing key keyPassword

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
