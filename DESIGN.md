# Diseño: ISXI-COUNTDOWN 2627

## Regla: estilo galaxia

Todo elemento nuevo de la interfaz sigue el estilo galaxia. Aplica de aquí en adelante a botones, ventanas, tarjetas y cualquier componente que se agregue.

| Elemento | Cómo se hace |
|---|---|
| Botón | Clase `.btn`: relleno `var(--galaxy-fill)`, borde claro `#cfe0ff`, forma de cápsula, texto blanco |
| Tarjeta o ventana | Borde galaxia `var(--galaxy-rim)`; `<dialog>` ya lo trae |
| Celebración | Explosión de galaxia (`.burst`), solo para momentos importantes como un desbloqueo |

- Los colores galaxia se definen una sola vez, en `:root` de `index.html`. No copiar los degradados.
- Fondo espacial: `#04101f`. Base galaxia: `#0b1030`, violeta `#7b2f9e`, azul `#1670c4`, rosa `#d45fae`.
- Texto sobre galaxia siempre blanco y legible (contraste mínimo 4.5:1).
- Respetar `prefers-reduced-motion` en toda animación.

## Excepciones

- **Botones de la portada y la historia** (`.capsule`): doble anillo blanco, igual que la cápsula "2627" del logo.
- **Colores de escenario:** EARTH, GALAXY, COSMO y MOON conservan su color; el galaxia va en el borde.
- **Mayor match en la lista de comparar:** borde arcoíris giratorio.
- **Sellos OK:** rojo para lo propio, azul para la persona comparada.
- **Controles de navegación** (fechas y cambio de nickname): planos, para que se lea cuál está activo.
