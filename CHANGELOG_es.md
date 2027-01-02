# Registro de cambios

Los cambios de quietcalc, una calculadora que guarda una bóveda de apps
ocultas. El código está en
[GitHub](https://github.com/nivaca/quietcalc-android).

## 1.11 — 2027-01-01

- La documentación, revisada en español y en inglés, con comillas “ ” en
  español.

## 1.10 — 2026-12-30

- **Las apps abiertas desde la bóveda siguen abiertas hasta cuando se
  quiera.** Con un tiempo elegido en “Cerrar tras…”, apagar la pantalla ya
  no las oculta: solo lo hace el tiempo, contado desde la última app que se
  abrió, también mientras el teléfono duerme. Son nuevos “Solo cuando yo la
  cierre” y los 60 minutos; “Al apagar la pantalla” sigue siendo lo elegido
  al principio. **Si había elegido unos minutos, ahora las apps siguen
  abiertas con la pantalla apagada hasta que pasen.**
- Abrir una app desde la bóveda ya no cierra la que se abrió antes; se
  cierran todas a la vez.
- Si Android detiene quietcalc y lo vuelve a iniciar, o si se actualiza, las
  apps abiertas siguen así hasta su hora; antes se ocultaban enseguida.

## 1.9 — 2026-12-28

- **En el teléfono la app se llama Calculadora** (Calculator en inglés): en
  el lanzador, en Ajustes > Apps, en su notificación y sobre la huella. El
  nombre quietcalc era lo primero que llamaba la atención. El proyecto y el
  paquete conservan el suyo, así que se instala sobre la 1.8 y mantiene la
  propiedad del dispositivo, el PIN y la bóveda.
- **Iconos nuevos, de colores fijos**: + − × = en una sola placa, con la
  esquina del = en otro color; gris azulado y verde con los colores del
  teléfono, verde azulado con Material, gris oscuro y cian con Holo. El
  anterior tomaba los colores de la paleta del teléfono y cambiaba en modo
  oscuro, y los de las demás apps no lo hacen: en un lanzador sin iconos con
  tema era el que desentonaba.
- `tools/check_reproducible.py` compila sin la clave de firma esté donde
  esté; se detenía si la clave estaba en su carpeta de costumbre.

## 1.8 — 2026-12-28

- El repositorio de F-Droid está ahora en
  `https://nicolasvaughan.org/fdroid/repo`, en GitHub Pages; la dirección
  anterior, en Codeberg, ya no se actualiza. La clave es la misma, pero hay
  que volver a añadirlo en F-Droid.
- **La bóveda del señuelo queda aparte de la de verdad.** “Mostrar todas
  para actualizar” mostraba también desde ahí las apps de la bóveda de
  verdad; ahora todo su menú trabaja sobre una lista propia, vacía, y esa
  opción sale apagada.
- **La pantalla de cambiar el PIN se cierra al dejarla**, como la bóveda.
  Si se salía con el botón de inicio, podía encontrarse otra vez entre las
  apps recientes y elegir un PIN nuevo sin saber el anterior.
- **La espera tras cinco PIN equivocados ya no mira la hora**, que
  cualquiera cambia en Ajustes: adelantada y atrasada, podía alargar la
  espera años. Se mide desde que arrancó el teléfono; un reinicio empieza
  de nuevo los cinco minutos.
- El PIN señuelo ya no borra la cuenta de los PIN equivocados.
- Los diálogos de la bóveda, entre ellos el del código de recuperación, no
  salen en las capturas de pantalla, como la bóveda misma.
- Un código de recuperación nuevo reemplaza al anterior solo cuando usted
  dice que ya lo anotó. La pantalla no se apaga mientras se muestra, y girar
  el teléfono ya no lo cierra.
- Si al teléfono no le queda espacio, un PIN que no se puede guardar deja
  el anterior, y una app que no se puede anotar en la bóveda no se oculta.
  quietcalc sigue siendo propietaria del dispositivo si alguna app no se
  pudo mostrar de nuevo.
- Pegar en la calculadora toma solo texto, y no abre archivos de otra app.
- Gradle comprueba lo que descarga (`distributionSha256Sum`,
  `gradle/verification-metadata.xml`); el script de publicación comprueba
  el certificado del APK; las contraseñas de la clave de firma pueden estar
  en el llavero.

## 1.7 — 2026-12-27

- **En el teléfono la app vuelve a llamarse quietcalc**, como el proyecto
  (en el lanzador, en Ajustes > Apps, en su notificación y sobre la
  huella), en lugar de nv-calculator, el nombre de la 1.6. Se instala
  sobre la 1.6 y conserva la propiedad del dispositivo, el PIN y la
  bóveda.
- **El icono de la app toma los colores de las teclas**: las teselas de + −
  × llevan el color de las operaciones y la de = el de la tecla =, sobre el
  fondo de la calculadora, en claro y en oscuro. Con la paleta del teléfono,
  también el icono sigue a Material You. Cada esquema tiene su entrada en el
  lanzador (un `activity-alias`). Elegidos los colores, su entrada se activa
  y las demás se desactivan al salir de la app (al inicio, al apagar la
  pantalla o al abrir una app desde la bóveda): hecho en el acto, Android
  cerraba la app (`LauncherIcon.kt`). Un aviso breve lo dice. El lanzador
  puede tardar unos segundos en mostrar el icono nuevo, y un acceso directo
  del anterior en la pantalla de inicio puede tener que ponerse otra vez. La
  primera entrada conserva el nombre `.CalculatorActivity`, de modo que un
  acceso directo de antes sigue sirviendo; la calculadora misma se llama
  ahora `MainActivity`. Las pruebas comprueban que los iconos tengan los
  colores de las teclas y que cada esquema tenga su entrada.
- El separador de miles cambia enseguida con el idioma cuando este se
  elige en los Ajustes de Android con la app en segundo plano; antes, la
  calculadora ya en español podía seguir agrupando con comas.
- `GPG-KEY-quietcalc.asc`, la clave pública que acompaña cada versión,
  vuelve a tener las dos identidades de la clave de firma; la que salió
  con la 1.6 tenía solo una. La clave y sus firmas son las mismas.

## 1.6 — 2026-12-27

- **En el teléfono la app se llama nv-calculator** (en el lanzador, en
  Ajustes > Apps, en su notificación y sobre la huella), en inglés y en
  español; antes era “Calculator” y “Calculadora”. El paquete
  (`io.github.nivaca.quietcalc`) no cambia: se instala sobre la 1.5 y
  conserva la propiedad del dispositivo, el PIN y la bóveda.
- **Colores de las teclas**, en el menú de la calculadora: la paleta
  Material You del teléfono (la de siempre, que sigue siendo la
  predeterminada) o colores fijos al estilo de las calculadoras de
  versiones anteriores de Android, Material (Android 5 a 11: teclas
  grises, operaciones en verde azulado) u Holo (Android 4: negro y cian),
  en claro y en oscuro (`Schemes.kt`). La pantalla del PIN los toma
  también. Una prueba comprueba que todo texto sobre ellos tenga un
  contraste de 4,5:1 por lo menos (`SchemesTest`).
- El depósito de Zenodo lleva el código de la etiqueta en un `.zip`
  (`quietcalc-VERSIÓN-source.zip`, hecho con `git archive`), con su firma,
  un `SHA256SUMS` firmado y la clave pública; antes era un `.tar.gz`.
  `tools/zenodo.py` sigue aceptando un depósito con `.tar.gz`, como los
  borradores de antes.
- `tools/zenodo.py` reúne el depósito en `build/zenodo/` y ya no en
  `dist/`, donde solo quedan los paquetes. Con `upload --resume` termina
  un borrador cuya subida se cortó (Zenodo responde a veces 500, 502 o
  504): conserva los archivos que llegaron enteros y sube solo los demás.
- El guion de publicación (`tools/release.py`) pone la etiqueta con la
  dirección de la clave de firma como la de quien etiqueta, para que
  GitHub la muestre como verificada; los commits conservan la suya.

## 1.5 — 2026-12-07

- Los README explican la instalación paso a paso (copias de seguridad,
  quitar todos los perfiles y las cuentas, las cuentas que vuelven o no se
  dejan quitar, los errores de adb y lo que significan, devolver todo a su
  sitio, una primera prueba) y tienen una sección nueva sobre los riesgos:
  lo que puede hacer la propietaria del dispositivo, un PIN y un código
  olvidados, las apps ocultas que no funcionan ni se actualizan, el aviso de
  teléfono administrado, lo que aún ve un experto y cómo quitar quietcalc.
  Los textos de la tienda remiten a ellos.
- Ayuda en el menú de la bóveda (también en el del señuelo): cómo funciona
  la bóveda y sus riesgos, en una ventana sobre la bóveda, con un enlace a
  la guía completa. Antes del primer PIN, una pantalla breve recuerda los
  tres riesgos que más importan: el código de recuperación, las apps ocultas
  que no funcionan y lo que aún ve un experto.
- Un elemento Idioma en el menú de la calculadora: el del teléfono, inglés o
  español. Desde Android 13 es el idioma de la app que guarda Android, el
  mismo que se elige en Ajustes > Apps.

## 1.4 — 2026-12-07

- Las reglas del PIN y del señuelo (PinCore) aparte de Android, como las de
  la bóveda, con cuatro pruebas: cada uno abre solo lo suyo, uno nuevo no
  toca el otro, y quitar el señuelo deja el PIN. Las claves guardadas son
  las mismas.
- La bóveda del señuelo tiene el mismo menú que la de verdad, y cada opción
  finge: añadir una app dice que no se pudo ocultar, un PIN, un PIN señuelo
  o un código de recuperación nuevos se muestran pero no se guardan, el
  reloj y la huella no guardan nada, y dejar de ser propietaria dice que
  falló. Nada de lo que se haga ahí cambia la bóveda de verdad, sus PIN ni
  sus ajustes.

## 1.3 — 2026-12-07

- Mostrar todas para actualizar, en el menú de la bóveda: para las demás
  apps, una app oculta parece desinstalada, así que una tienda puede no
  actualizarla. Esto muestra todas las apps de la bóveda hasta que se apague
  la pantalla (el reloj no cuenta mientras tanto), para que la tienda las
  actualice.
- El porcentaje como en la calculadora del teléfono: tras + o −, es del
  número anterior, así que 50+10% da 55 y 50−10% da 45 (antes, 50.1 y 49.9).
  Con × o ÷ sigue siendo un número más: 50×10% da 5.
- Los números grandes como en la calculadora del teléfono: agrupados de tres
  en tres en la pantalla (1,234,567; con un espacio estrecho en los idiomas
  que escriben coma decimal, pues la tecla decimal es un punto), y con
  quince cifras significativas en lugar de diez. Al copiar, el número sale
  sin separadores. Un número solo seguido de = queda como se escribió, sin
  redondear.
- Un espacio fino a cada lado de + − × ÷ en la pantalla, como en la
  calculadora del teléfono; el − que empieza un número queda pegado a él.
- Un PIN señuelo (⋮ > PIN señuelo…), por si alguien le obliga a abrir la
  bóveda: se escribe en la calculadora como el de verdad, seguido de la
  huella si se pide, y abre la bóveda vacía, con solo Cerrar en el menú; las
  apps ocultas siguen ocultas. Se guarda como el PIN, con PBKDF2, y ninguno
  de los dos PIN puede ser igual al otro.

## 1.2 — 2026-12-07

- Un código de recuperación: dieciséis cifras, que se muestran una vez al
  elegir el PIN (o se hacen de nuevo desde el menú de la bóveda), y que
  abren la bóveda si se escriben en la calculadora seguidas de =, como el
  PIN. La bóveda pide entonces un PIN nuevo. Una bóveda sin código (como las
  de la 1.0 o la 1.1) ofrece hacer uno.
- Un reloj, en el menú de la bóveda (Cerrar tras…): una app abierta desde la
  bóveda vuelve a ocultarse tras 1, 5, 10 o 30 minutos, aunque la pantalla
  siga encendida. Viene apagado; la bóveda sigue cerrándose al apagar la
  pantalla.
- La notificación que se ve mientras una app está fuera de la bóveda es más
  discreta: silenciosa, sin la hora, nunca en la pantalla de bloqueo, y dice
  “Toque para cerrar”.
- Un límite callado a los PIN equivocados: tras cinco seguidos, nada de lo
  que se escriba se comprueba durante cinco minutos desde el último; hasta
  el PIN bueno se calcula como un número, sin aviso. Luego se permite un
  intento más, y otro PIN equivocado vuelve a esperar.
- Copiar y pegar: mantener pulsada la cuenta ofrece Copiar y Pegar (un texto
  pegado solo se toma si es una cuenta), y mantener pulsado el resultado en
  curso lo copia.
- Una disposición apaisada: de lado, la calculadora muestra siempre las
  teclas científicas, a la izquierda del teclado, bajo una pantalla más
  baja.
- La letra de la calculadora es ahora Google Sans Flex, la misma familia que
  la de la calculadora del teléfono, que Google hizo libre (SIL Open Font
  License 1.1): un recorte, redondeado y llamado quietcalc Sans, que hace
  tools/make_font.py. Es la misma en cualquier teléfono, en lugar de la
  letra del teléfono.
- Pruebas de las reglas de la bóveda (añadir, sacar, abrir una app, cerrar,
  renunciar a ser propietaria), que se corren en el computador con un
  teléfono en memoria.

## 1.1 — 2026-12-06

- La calculadora tiene el aspecto de la calculadora del propio teléfono:
  teclas redondas con los colores del teléfono (Material You), en claro o en
  oscuro, que se vuelven cuadradas de esquinas redondas al pulsarlas; la
  expresión grande, con su cursor, y el resultado en curso debajo; un
  historial de las cuentas; la elección del tema.
- Teclas científicas, bajo las flechas que hay sobre el teclado: √, π, ^, !,
  sin, cos, tan, ln, log y e, con Inv para sus inversas y Rad/Deg para la
  unidad de los ángulos. Un paréntesis abierto al final se da por cerrado,
  y 2π o 3(4+1) multiplican sin ×.
- La huella después del PIN, si se pide (en el menú de la bóveda, o al
  elegir el PIN): un PIN correcto abre entonces la bóveda solo tras la
  huella, o tras el bloqueo de pantalla del teléfono si la huella no se
  puede usar.
- El PIN se elige con un teclado propio, como el de la calculadora. El
  teclado del teléfono no ofrecía el punto para un PIN, así que un PIN con
  puntos no se podía escribir.
- Un icono nuevo: los cuatro signos de una calculadora (+ − × =) en cuatro
  teselas de esquinas redondas, sobre blanco, con una versión de un color
  para los iconos con tema del teléfono.

## 1.0 — 2026-12-06

- La primera versión. Una calculadora (`+ − × ÷ %`, paréntesis, el
  resultado a la vista mientras se escribe) que abre una bóveda de apps
  cuando se escribe su PIN y se pulsa `=`. El PIN tiene de 4 a 16
  caracteres, cifras y puntos, y solo se guarda su resumen PBKDF2 con sal.
- Nombrada una vez propietaria del dispositivo con adb, oculta en su sitio
  las apps de la bóveda: conservan sus datos, sus permisos y la SIM. Una app
  se abre desde la bóveda por un rato, y vuelve a ocultarse cuando se apaga
  la pantalla, cuando arranca el teléfono y cuando quietcalc se actualiza.
- Las apps se añaden a la bóveda, se sacan de ella o se desinstalan desde
  ella; el menú también lo cierra todo de una vez, cambia el PIN y renuncia
  a ser propietaria del dispositivo para que la app pueda desinstalarse.
- En inglés y en español.
