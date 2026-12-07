# quietcalc 1.0: descripción

## Análisis

quietcalc es una app de Android que parece una calculadora, y funciona como tal, pero guarda detrás una bóveda de apps instaladas que permanecen ocultas mientras no se escriba su PIN. Nicolas Vaughan la hizo en diciembre de 2026 para su propio teléfono, un moto g55 5G con Android 16, en el que algunas apps debían quedar fuera de la vista sin dejar de funcionar como antes.

De ahí vienen los requisitos. Una app oculta no debía verse en el lanzador ni en los Ajustes, ni poder abrirse; pero tampoco podía moverse ni copiarse, porque debía conservar sus datos, sus permisos y su acceso a la SIM: la app de un banco que comprueba el número de teléfono por SMS tenía que seguir reconociéndolo. Debía poder abrirse desde la bóveda por un rato y volver a ocultarse sola. La entrada a la bóveda no podía delatarse: una calculadora que funciona, en la que el PIN seguido de `=` abre la bóveda y cualquier otra cosa se calcula.

Las vías que Android ofrece primero no cumplían. El Espacio privado de Android 15 está desactivado por Motorola en ese teléfono; la «carpeta segura» de Motorola es otro perfil, donde el sistema ignora los permisos de SMS y de teléfono, y una app trasladada allí se instala de nuevo, sin sus datos (un banco movido a ella dejó de poder confirmar la identidad por SMS). Shizuku, que da a las apps los poderes de adb, llevaba sin versiones desde mayo de 2025. La idea de la bóveda detrás de una calculadora viene de Calculator-Hide-Files, de Binondi Borthakur, que oculta archivos; el modo de ocultar apps, de Hail, de aistra0528.

## Diseño

La app se nombra una vez propietaria del dispositivo (device owner) con `adb shell dpm set-device-owner`, en un teléfono sin cuentas ni otros usuarios en ese momento. Como propietaria puede llamar a `setApplicationHidden` sobre cualquier app: la app sigue instalada, con sus datos, pero para el usuario es como si no lo estuviera, y no puede ejecutarse.

Los módulos son pocos. `Evaluator.kt` es la calculadora; `Pin.kt`, el PIN; `Owner.kt`, el receptor de administración y lo que oculta, muestra y renuncia al papel de propietaria; `Vault.kt`, la lista de apps de la bóveda (nombres de paquete y etiquetas, en las preferencias de la app) y lo que se hace con ellas: añadir, sacar, abrir, cerrar todo, desinstalar. `CalculatorActivity.kt`, `SetupActivity.kt` y `VaultActivity.kt` son las tres pantallas; `VaultService.kt`, el servicio que vuelve a ocultar las apps, con el receptor del arranque; `UninstallReceiver.kt` recibe el resultado de una desinstalación. `Keys.kt` dibuja las teclas y toma los colores del sistema; `History.kt` guarda el historial de la calculadora, y `Fingerprint.kt` pide la huella.

Unas cuantas decisiones lo ordenan todo. Una app se anota en la bóveda antes de ocultarse, para que nunca quede una app oculta que la bóveda no conozca. Abrir una app oculta todas las demás. Al apagarse la pantalla, al arrancar el teléfono y al actualizarse quietcalc, todo vuelve a ocultarse. La pantalla de la bóveda no se exporta y solo se abre justo después de un PIN correcto.

## Implementación

Está escrito en Kotlin 2.2, sin código nativo, sin AndroidX y sin otra biblioteca que la estándar de Kotlin; las pantallas se construyen en código, sin archivos de diseño. Se compila con Gradle 9.9 y el complemento de Android 9.5, para la plataforma 36, desde Android 12. La app tiene unas 1820 líneas de Kotlin; sus pruebas, unas 150.

### La calculadora

Un analizador descendente recursivo calcula `+ − × ÷ %` y paréntesis, y acepta también `-`, `*` y `/`; con las teclas científicas, √, π, e, potencias, factorial, ln, log y las funciones trigonométricas y sus inversas, en grados o en radianes. Un paréntesis abierto al final se da por cerrado, y 2π o 3(4+1) multiplican sin ×. El resultado se muestra mientras se escribe, con diez cifras significativas, y en notación científica si no cabe. El historial solo guarda cuentas con alguna operación: un número solo, como un PIN, nunca entra.

### El aspecto

Imita la Calculadora de Google, la del teléfono, que no es software libre: se estudió solo por sus pantallas, en un emulador, y nada de ella se copió. Sus colores son los de la paleta Material You del sistema, que cualquier app puede usar, y quietcalc los toma de ahí para los mismos papeles, de modo que coinciden al píxel y cambian con el fondo de pantalla. Las teclas son una vista propia: redondas, se vuelven cuadradas de esquinas redondas al pulsarlas; al abrir las filas científicas, todas se aplanan en el mismo espacio. Cinco iconos vienen de Material Icons (Apache 2.0). La letra es la del sistema, pues la de Google no es libre. El icono es nuevo y propio, para no desentonar entre los del teléfono: cuatro teselas con + − × = sobre blanco, con una versión de un color para los iconos con tema.

### El PIN

Tiene de 4 a 16 caracteres, cifras y puntos, con al menos una cifra, de modo que `3.1.4159` es un PIN y parece un número cualquiera. Solo se guarda su resumen PBKDF2 (HMAC-SHA256, 120 000 iteraciones, sal aleatoria de 16 bytes), que se compara en tiempo constante, fuera del hilo principal. El PIN se elige con un teclado propio, como el de la calculadora: el del teléfono, para un campo de PIN, no ofrece el punto.

### La huella

Si se pide (en el menú de la bóveda, o al elegir el PIN), un PIN correcto abre la bóveda solo después de la huella, con `BiometricPrompt`; si la huella no se puede usar, sirve el bloqueo de pantalla del teléfono. Sin huella ni bloqueo en el teléfono, basta el PIN, para que la bóveda no quede cerrada para siempre.

### Ocultar de nuevo

Al abrir una app, un servicio en primer plano (de tipo `specialUse`) muestra una notificación y escucha el apagado de la pantalla; entonces oculta todo y se detiene. Un receptor hace lo mismo al arrancar el teléfono y al actualizarse la app.

### Desinstalar

Una app oculta no puede desinstalarse: la bóveda la muestra primero y pide a `PackageInstaller` que la quite, lo que Android hace sin preguntar a una propietaria del dispositivo. Si falla, la vuelve a ocultar.

### Android 16

Android 16 dibuja todas las apps de borde a borde: cada pantalla se aparta de las barras del sistema, sin barra de título, y el menú es un botón «⋮».

## Validación

Hay 12 pruebas del código de Kotlin, en la JVM: diez de la calculadora (las operaciones, la precedencia y los paréntesis, el porcentaje, el formato de los resultados, los errores, como la división por cero o un número mal escrito, los paréntesis abiertos, los productos sin ×, las teclas científicas en grados y radianes, y qué textos cuentan como cuenta) y dos del PIN (qué textos valen y que la derivación dependa solo del PIN y de la sal). Otras 20, en Python, prueban la herramienta de Zenodo de la publicación. `tools/test.sh` las corre todas a la vez.

La app se probó además en el emulador de Android (Android 16, un teléfono de 1080 × 2400): el primer PIN y su comprobación, cuentas en la calculadora, una app ocultada (desapareció de la lista de paquetes y no pudo abrirse), abierta desde la bóveda y ocultada otra vez al apagarse la pantalla, la pantalla de la bóveda rechazada al abrirse desde fuera, las apps ocultas tras reiniciar, una app sacada de la bóveda, otra desinstalada desde ella, el papel de propietaria abandonado y la app desinstalada. Se fijó un PIN con puntos, cuyo campo rechazó letras y signos, y abrió la bóveda. Los mismos pasos se repitieron con el APK firmado y reducido con R8, en un emulador limpio. El autor la probó también en su emulador, y la instaló como propietaria del dispositivo en su teléfono.

Para el aspecto nuevo, quietcalc y la Calculadora de Google se pusieron lado a lado en el emulador con la misma cuenta, y sus colores se compararon píxel por píxel, en claro y en oscuro. Con una huella virtual en el emulador, una huella equivocada no abrió la bóveda, cancelar dejó la calculadora y la huella buena la abrió.

## Plataforma

Funciona en Android 12 y posteriores, en cualquier procesador, pues no tiene código nativo. No necesita internet. Pide mostrar su notificación, ver las apps instaladas, pedir su desinstalación y usar la huella; lo demás lo puede por ser propietaria del dispositivo, que se nombra desde un computador con adb.

Oculta las apps de quien usa el teléfono, no de quien lo conecta a un computador con la depuración por USB activada. Una app oculta no funciona en absoluto: no recibe notificaciones y sus alarmas no suenan. El PIN no se puede recuperar.

### Licencias

Es software libre, bajo la Licencia Pública General de GNU, versión 3 o posterior. El APK lleva además la biblioteca estándar de Kotlin, bajo la Licencia Apache 2.0, que permite usarla en un programa bajo la GPL 3. Sus textos están en `LICENSES/`; `docs/TERCEROS_es.md` dice lo que se aprendió de Calculator-Hide-Files y de Hail (ambos bajo la GPL 3; no se copió código de ninguno) y lo que se tomó de los otros programas del autor.

## Ambiente

Fue desarrollado en diciembre de 2026 en Fedora Linux, con el SDK de Android, Gradle y su emulador. El código está en GitHub (https://github.com/nivaca/quietcalc-android), y cada versión publica allí su APK firmado, con su firma OpenPGP, `SHA256SUMS` y la clave pública; también está en el repositorio de F-Droid del autor (https://nivaca.codeberg.page/fdroid/repo) y se puede seguir con Obtainium. Se instala abriendo el APK en el teléfono y nombrándola propietaria del dispositivo con `adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver`, como explica el README; se compila con `./gradlew assembleRelease` o, para probarla, `./gradlew installDebug`.

La lista de la bóveda y el resumen del PIN se guardan en las preferencias de la app, fuera de las copias de seguridad. El autor, Nicolas Vaughan, recibe comentarios en nicolasvaughan@proton.me.
