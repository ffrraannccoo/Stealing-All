# StealingAll para Android TV

Juego HTML dentro de un WebView a pantalla completa, con soporte de joystick (Bluetooth/USB) y control remoto.
Funciona sin internet (no pide permiso de red).

## Cómo obtener el APK

### Opción A: sin instalar nada (GitHub)
1. Creá un repositorio en github.com y subí **todo el contenido** de esta carpeta (incluida `.github`).
2. Entrá a la pestaña **Actions** → **Build APK** → **Run workflow**.
3. Cuando termine (unos 3-5 min), descargá el artefacto **StealingAll-TV-apk** (adentro está `app-release.apk`).

### Opción B: Android Studio
1. Abrí esta carpeta con Android Studio (File → Open) y esperá el sync.
2. Build → Build Bundle(s) / APK(s) → Build APK(s) con la variante **release**.
3. El APK queda en `app/build/outputs/apk/release/`.

## Instalarlo en la TV
- Con ADB: `adb connect IP_DE_LA_TV:5555` y luego `adb install app-release.apk`
- O copiá el APK a un pendrive / usá "Send Files to TV" y abrilo con un explorador de archivos
  (hay que permitir "instalar apps de orígenes desconocidos").
- Aparece en el launcher de Android TV con su banner (si no está en la fila principal, mirá "Todas las apps").

## Controles
| Joystick | Acción |
|---|---|
| Stick izq. / cruceta | Mover |
| A | Acción (subir/bajar de auto, etc.) |
| B | Freno / golpe |
| X | Acción contextual en pantalla (ROBAR, RECLAMAR SUBE, COMPRAR DEPTO...) o disparar |
| RT | Disparar |
| Y | Cambiar arma |
| LB | Celular |
| RB | Mochila |
| LT | Comer |
| Start | Configuración |
| Select | Silenciar |
| R3 | Mostrar ayuda de controles |

En los menús: cruceta (o stick) para moverte, **A** elegir, **B** volver. En el mapa del celular el stick mueve un cursor y A marca el punto.
Control remoto de la TV: cruceta + OK (= A). **Atrás** abre la configuración durante el juego; en la pantalla de inicio, tocá Atrás dos veces para salir.
Para salir desde el juego: Start → "Salir del juego".

## Si va lento en una TV económica
Start → "Modo para celulares poco potentes" → ACTIVAR.

## Archivos importantes
- `app/src/main/assets/www/index.html`: el juego (con la capa de joystick y el modo TV).
- `app/src/main/java/com/stealingall/game/MainActivity.java`: WebView y lectura de joystick/control remoto.
