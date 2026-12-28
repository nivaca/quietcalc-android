# quietcalc 1.7: descripción

## Análisis

quietcalc es una app de Android que parece una calculadora, y funciona como tal, pero guarda detrás una bóveda de apps instaladas que permanecen ocultas mientras no se escriba su PIN. Nicolas Vaughan la hizo en diciembre de 2026 para su propio teléfono, un moto g55 5G con Android 16, en el que algunas apps debían quedar fuera de la vista sin dejar de funcionar como antes.

De ahí vienen los requisitos. Una app oculta no debía verse en el lanzador ni en los Ajustes, ni poder abrirse; pero tampoco podía moverse ni copiarse, porque debía conservar sus datos, sus permisos y su acceso a la SIM: la app de un banco que comprueba el número de teléfono por SMS tenía que seguir reconociéndolo. Debía poder abrirse desde la bóveda por un rato y volver a ocultarse sola. La entrada a la bóveda no podía delatarse: una calculadora que funciona, en la que el PIN seguido de `=` abre la bóveda y cualquier otra cosa se calcula.

Las vías que Android ofrece primero no cumplían. El Espacio privado de Android 15 está desactivado por Motorola en ese teléfono; la “carpeta segura” de Motorola es otro perfil, donde el sistema ignora los permisos de SMS y de teléfono, y una app trasladada allí se instala de nuevo, sin sus datos (un banco movido a ella dejó de poder confirmar la identidad por SMS). Shizuku, que da a las apps los poderes de adb, llevaba sin versiones desde mayo de 2025. La idea de la bóveda detrás de una calculadora viene de Calculator-Hide-Files, de Binondi Borthakur, que oculta archivos; el modo de ocultar apps, de Hail, de aistra0528.

## Diseño

La app se nombra una vez propietaria del dispositivo (device owner) con `adb shell dpm set-device-owner`, en un teléfono sin cuentas ni otros usuarios en ese momento. Como propietaria puede llamar a `setApplicationHidden` sobre cualquier app: la app sigue instalada, con sus datos, pero para el usuario es como si no lo estuviera, y no puede ejecutarse.

Los módulos son pocos. `Evaluator.kt` es la calculadora; `Pin.kt`, el PIN; `Owner.kt`, el receptor de administración y lo que oculta, muestra y renuncia al papel de propietaria; `Vault.kt`, la lista de apps de la bóveda (nombres de paquete y etiquetas, en las preferencias de la app) y lo que se hace con ellas: añadir, sacar, abrir, cerrar todo, desinstalar. `MainActivity.kt`, `SetupActivity.kt` y `VaultActivity.kt` son las tres pantallas; `VaultService.kt`, el servicio que vuelve a ocultar las apps, con el receptor del arranque; `UninstallReceiver.kt` recibe el resultado de una desinstalación. `Keys.kt` dibuja las teclas, toma los colores del sistema o los de `Schemes.kt` y carga la letra; `LauncherIcon.kt` cambia el icono; `History.kt` guarda el historial de la calculadora; `Fingerprint.kt` pide la huella; `Recovery.kt` hace y comprueba el código de recuperación, y `Throttle.kt` lleva la cuenta de los PIN equivocados. Las reglas de la bóveda están en `VaultCore`, aparte de Android, tras una interfaz (`Backend`) que en el teléfono guarda la lista y oculta las apps, y en las pruebas es un teléfono en memoria.

Unas cuantas decisiones lo ordenan todo. Una app se anota en la bóveda antes de ocultarse, para que nunca quede una app oculta que la bóveda no conozca. Abrir una app oculta todas las demás. Al apagarse la pantalla, al arrancar el teléfono y al actualizarse quietcalc, todo vuelve a ocultarse. La pantalla de la bóveda no se exporta y solo se abre justo después de un PIN correcto. Puede haber además un PIN señuelo, guardado igual, para quien se vea obligado a abrirla: la muestra vacía, con el mismo menú, cuyas opciones solo fingen (nada cambia la bóveda de verdad, sus PIN ni sus ajustes); se comprueba después del PIN y del código, y la huella se pide igual tras él. Los dos PIN nunca pueden coincidir.

Los colores de las teclas son los de la paleta del teléfono o, si se eligen en el menú de la calculadora, los de uno de dos esquemas fijos, Material y Holo, al estilo de las calculadoras de versiones anteriores de Android. El icono los toma también: cada opción tiene su entrada en el lanzador (un `activity-alias`), y solo una está activa. El cambio espera a que se salga de la app, porque Android cierra la ventana de una app cuando se desactiva la entrada por la que se abrió.

## Implementación

Está escrito en Kotlin 2.2, sin código nativo, sin AndroidX y sin otra biblioteca que la estándar de Kotlin; las pantallas se construyen en código, sin archivos de diseño. Se compila con Gradle 9.9 y el complemento de Android 9.5, para la plataforma 36, desde Android 12. La app tiene unas 2850 líneas de Kotlin; sus pruebas, unas 620.

### La calculadora

Un analizador descendente recursivo calcula `+ − × ÷ %`, paréntesis y las teclas científicas (√, π, e, potencias, factorial, logaritmos y trigonometría, en grados o radianes). Tras + o −, el porcentaje es de lo anterior (50+10% da 55). Un paréntesis abierto al final se da por cerrado, y 2π o 3(4+1) multiplican sin ×. El resultado se muestra mientras se escribe, con quince cifras significativas, y en notación científica si no cabe; las cifras se agrupan de tres en tres, y los operadores llevan un espacio fino, solo en la pantalla. El historial solo guarda cuentas con alguna operación: un número solo, como un PIN, nunca entra. Mantener pulsada la cuenta ofrece copiarla o pegar otra; de lado, las teclas científicas van a la izquierda.

### El aspecto

Imita la Calculadora de Google, la del teléfono, que no es software libre: se estudió solo por sus pantallas, en un emulador, y nada de ella se copió. Sus colores son los de la paleta Material You del sistema, que cualquier app puede usar, y quietcalc los toma de ahí para los mismos papeles, de modo que coinciden al píxel y cambian con el fondo de pantalla. Las teclas son una vista propia: redondas, se vuelven cuadradas al pulsarlas y se aplanan al abrir las filas científicas. Cinco iconos vienen de Material Icons (Apache 2.0). La letra es Google Sans Flex, la de la calculadora de Google, libre desde noviembre de 2025 (SIL Open Font License 1.1): `tools/make_font.py` la recorta, la redondea y la llama quietcalc Sans, pues el nombre original es una marca. El icono es propio: cuatro teselas con + − × = sobre blanco, con una versión de un color para los iconos con tema.

### El PIN

Tiene de 4 a 16 caracteres, cifras y puntos, con al menos una cifra, de modo que `3.1.4159` es un PIN y parece un número cualquiera. Solo se guarda su resumen PBKDF2 (HMAC-SHA256, 120 000 iteraciones, sal aleatoria de 16 bytes), que se compara en tiempo constante, fuera del hilo principal. El PIN se elige con un teclado propio, como el de la calculadora: el del teléfono, para un campo de PIN, no ofrece el punto.

Con cada PIN se hace un código de recuperación de dieciséis cifras al azar, que se muestra una vez y se guarda, como el PIN, solo como resumen PBKDF2; escrito en la calculadora con `=`, abre la bóveda, que pide un PIN nuevo. Tras cinco PIN o códigos equivocados seguidos, nada se comprueba durante cinco minutos desde el último, ni el PIN bueno, y nada lo avisa.

### La huella

Si se pide (en el menú de la bóveda, o al elegir el PIN), un PIN correcto abre la bóveda solo después de la huella, con `BiometricPrompt`; si la huella no se puede usar, sirve el bloqueo de pantalla del teléfono. Sin huella ni bloqueo en el teléfono, basta el PIN, para que la bóveda no quede cerrada para siempre.

### Ocultar de nuevo

Al abrir una app, un servicio en primer plano (de tipo `specialUse`) muestra una notificación y escucha el apagado de la pantalla; entonces oculta todo y se detiene. Si se eligió un tiempo (1, 5, 10 o 30 minutos), hace lo mismo cuando pasa, con la pantalla encendida. La notificación es silenciosa, sin hora y nunca sale en la pantalla de bloqueo; Android no deja quitar su icono. Para que una tienda las actualice (a las demás apps, una oculta les parece desinstalada), el menú las muestra todas hasta que se apague la pantalla, sin que cuente el reloj. Un receptor hace lo mismo al arrancar el teléfono y al actualizarse la app.

### Desinstalar

Una app oculta no puede desinstalarse: la bóveda la muestra antes y pide a `PackageInstaller` que la quite, sin preguntas por ser propietaria; si falla, la oculta de nuevo.

## Validación

Hay 40 pruebas del código de Kotlin, en la JVM: diez de la calculadora (las operaciones, la precedencia y los paréntesis, el porcentaje, el formato de los resultados, los errores, los paréntesis abiertos, los productos sin ×, las teclas científicas y qué textos cuentan como cuenta), dos del PIN, tres del código de recuperación, tres del límite a los PIN equivocados, ocho de las reglas de la bóveda, con un teléfono en memoria (anotar antes de ocultar, olvidar la app que no se deja ocultar, abrir una y ocultar las demás, mostrarlas todas sin olvidarlas, cerrar contando los fallos, renunciar a ser propietaria), tres de lo que se muestra (las cifras agrupadas, el separador de cada idioma, el espacio de los operadores), cuatro de cómo se guardan el PIN y el señuelo, con un almacén en memoria, y siete de los colores (el contraste de cada texto, los del icono, la entrada de cada esquema en el lanzador). Otras 28, en Python, prueban la herramienta de Zenodo de la publicación. `tools/test.sh` las corre todas a la vez.

La app se probó además en el emulador de Android (Android 16, un teléfono de 1080 × 2400): el primer PIN y su comprobación, cuentas en la calculadora, una app ocultada (desapareció de la lista de paquetes y no pudo abrirse), abierta desde la bóveda y ocultada otra vez al apagarse la pantalla, la pantalla de la bóveda rechazada al abrirse desde fuera, las apps ocultas tras reiniciar, una app sacada de la bóveda, otra desinstalada desde ella, el papel de propietaria abandonado y la app desinstalada. Se fijó un PIN con puntos, cuyo campo rechazó letras y signos, y abrió la bóveda. Los mismos pasos se repitieron con el APK firmado y reducido con R8, en un emulador limpio. El autor la probó también en su emulador, y la instaló como propietaria del dispositivo en su teléfono.

Para el aspecto nuevo, quietcalc y la Calculadora de Google se pusieron lado a lado en el emulador con la misma cuenta, y sus colores se compararon píxel por píxel, en claro y en oscuro. Con una huella virtual en el emulador, una huella equivocada no abrió la bóveda, cancelar dejó la calculadora y la huella buena la abrió. Después, con la app como propietaria en el emulador, se probaron el código de recuperación (abrió la bóveda y dejó de servir con el PIN nuevo), el reloj de un minuto, los cinco PIN equivocados y la espera, copiar y pegar, el giro de la pantalla, la letra junto a la de Google, y la bóveda reescrita, que leyó la lista guardada por la 1.1. Mostrar todas para actualizar dejó dos apps a la vista más allá del reloj de un minuto y las ocultó al apagar la pantalla; la Play Store no se pudo probar, por no tener el emulador cuenta de Google. Luego, 50+10% dio 55, los números largos se vieron enteros y agrupados, y el PIN señuelo abrió la bóveda vacía tras la huella, con las apps aún ocultas; ninguno de los dos PIN se aceptó como el otro. Cada opción del menú del señuelo se usó sin que cambiaran la lista, los ajustes ni los PIN. La ayuda se abrió desde la bóveda, y la pantalla de los riesgos salió antes del primer PIN. La app se pasó al español desde su menú y volvió al idioma del teléfono; con el idioma cambiado desde fuera, el separador de miles también lo siguió. Cada esquema de colores se eligió en claro y en oscuro, y su icono se miró en el lanzador.

## Plataforma

Funciona en Android 12 y posteriores, en cualquier procesador, pues no tiene código nativo. Está en inglés y en español: sigue el idioma del teléfono, o el que se elija en el menú de la calculadora, que desde Android 13 es el idioma de la app que guarda el sistema (y se elige también en Ajustes). No necesita internet. Pide mostrar su notificación, ver las apps instaladas, pedir su desinstalación y usar la huella; lo demás lo puede por ser propietaria del dispositivo, que se nombra desde un computador con adb. Como Android 16 dibuja las apps de borde a borde, cada pantalla se aparta de las barras del sistema y el menú es un botón “⋮”.

Oculta las apps de quien usa el teléfono, no de quien lo conecta a un computador con la depuración por USB activada. Una app oculta no funciona en absoluto: no recibe notificaciones y sus alarmas no suenan. Sin el PIN ni el código de recuperación, las apps de la bóveda quedan ocultas hasta un restablecimiento de fábrica.

### Licencias

Es software libre, bajo la Licencia Pública General de GNU, versión 3 o posterior. El APK lleva además la biblioteca estándar de Kotlin, bajo la Licencia Apache 2.0, que permite usarla en un programa bajo la GPL 3, y la letra quietcalc Sans, recorte de Google Sans Flex, bajo la SIL Open Font License 1.1. Sus textos están en `LICENSES/`; `docs/TERCEROS_es.md` dice lo que se aprendió de Calculator-Hide-Files y de Hail (ambos bajo la GPL 3; no se copió código de ninguno) y lo que se tomó de los otros programas del autor.

## Ambiente

Fue desarrollado en diciembre de 2026 en Fedora Linux, con el SDK de Android, Gradle y su emulador. El código está en GitHub (https://github.com/nivaca/quietcalc-android), y cada versión publica allí su APK firmado, con su firma OpenPGP, `SHA256SUMS` y la clave pública; también está en el repositorio de F-Droid del autor (https://nivaca.codeberg.page/fdroid/repo) y se puede seguir con Obtainium. Se instala abriendo el APK en el teléfono y nombrándola propietaria del dispositivo con `adb shell dpm set-device-owner io.github.nivaca.quietcalc/.AdminReceiver`, tras quitar por un rato todas las cuentas y los demás perfiles; el README lo explica paso a paso, con los errores de adb y los riesgos (un PIN y un código olvidados, las apps ocultas que no funcionan, el aviso de teléfono administrado), que la app resume en Ayuda, en el menú de la bóveda, y antes del primer PIN; se compila con `./gradlew assembleRelease` o, para probarla, `./gradlew installDebug`.

La lista de la bóveda, los resúmenes del PIN y del código de recuperación, la cuenta de errores y el reloj se guardan en las preferencias de la app, fuera de las copias de seguridad. El autor, Nicolas Vaughan, recibe comentarios en nicolasvaughan@proton.me.
