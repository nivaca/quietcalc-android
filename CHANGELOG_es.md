# Registro de cambios

Los cambios de quietcalc, una calculadora que guarda una bóveda de apps
ocultas. El código está en [GitHub](https://github.com/nivaca/quietcalc-android).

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
