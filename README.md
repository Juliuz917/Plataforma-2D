# Dungeons & Raids - Plataforma 2D de Acción y Supervivencia

![Java](https://img.shields.io/badge/Java-17+-orange)
![License](https://img.shields.io/badge/License-MIT-green)
![Status](https://img.shields.io/badge/Status-Playable-brightgreen)

> Un action-roguelike 2D con combate visceral, progresión permanente y game feel pulido.

---

## 🚀 **EJECUCIÓN RÁPIDA (Windows)**

### Opción 1: Doble clic (Recomendado)
```bash
# En la carpeta del proyecto, doble clic en:
Jugar.bat
```

### Opción 2: Compilar y ejecutar manualmente
```bash
# 1. Compilar
Compilar.bat

# 2. Ejecutar
Jugar.bat
```

### Opción 3: Línea de comandos (PowerShell)
```powershell
Set-Location 'F:\Dev\Juego\Juego-main'
& 'C:\Program Files\Common Files\Oracle\Java\javapath\java.exe' -Xmx1g -cp 'C:\Users\Julian\AppData\Local\Temp\opencode\plataforma2d-juice-verify' Juego.Juego
```

---

## ⚙️ **REQUISITOS**
- **Java 17+** (testeado en Java 21)
- Windows / Linux / macOS
- 1GB RAM recomendado

---

## 🎮 **Gameplay Core**

---

## 🎮 **Gameplay Core**

| Mecánica | Descripción |
|----------|-------------|
| **Combate direccional** | WASD mover · J atacar (mantén=carga) · X giro 360° · Shift dash |
| **Enemigo más cercano** | El ataque golpea SOLO al enemigo más cercano en tu dirección |
| **Críticos** | 15% base · 2x daño · hit-stop 4f · partículas épicas |
| **Dash** | Invencibilidad 10f · atraviesa enemigos · estela sutil |
| **Oleadas infinitas** | Dificultad escala · jefes cada 5 oleadas · 3 fases por jefe |

---

## 🧠 **Progresión Permanente (Talents)**

| Talento | Efecto | Coste base |
|---------|--------|------------|
| **Crítico Letal** | +5% prob. crítico / nivel | 50 monedas |
| **Golpe Demoledor** | +3 daño / nivel | 75 monedas |
| **Reflejos Felinos** | +0.15 velocidad / nivel | 100 monedas |
| **Vida Extra** | +25 vida máx / nivel | 80 monedas |
| **Dash Mejorado** | -10 frames cooldown / nivel | 60 monedas |
| **Armadura** | +2 armadura / nivel | 90 monedas |
| **Resistencia** | +8% reducción daño / nivel | 120 monedas |

> Se compran en **L** (menú talentos) usando monedas como puntos.

---

## 🏪 **Tienda (T)**

| Mejora | Efecto | Precio base |
|--------|--------|-------------|
| Vida máxima | +20 HP | 30 monedas |
| Ataque | +3 daño | 40 monedas |
| Velocidad | +0.2 mov | 50 monedas |
| Recarga ataque | -2 frames CD | 60 monedas |

---

## 👹 **Tipos de Enemigos (17 variantes)**

### Básicos
- **Slime Verde** · **Slime Rojo** (más vida/daño) · **Slime Azul** (rápido) · **Slime Gris** (tanque) · **Slime Negro** (sigilo) · **Slime Dorado** (raro, mucho XP/monedas)

### Élites
- **Arquero** · **Venenoso** · **Explosivo** · **Espectro** (atraviesa paredes) · **Silvano** (cura en césped) · **Berserker** (dash) · **Invocador** (séquitos) · **Tanque Pesado**

### Únicos (sprites detallados)
- **💀 ESQUELETO** - Cráneo grietas, ojos mágicos, espada ósea con filo
- **🧟 ZOMBIE** - Piel putrefacta, vísceras expuestas, garra, pie roto
- **🦇 MURCIÉLAGO** - Alas 4 dedos, orejas radar, ondas eco-localización
- **👑 JEFE ÉPICO** - Armadura rúnica, yelmo cuernos, alas sombra, espada legendaria runas/gemas, 3 fases

---

## ⚡ **Screen Juice / Game Feel**

| Evento | Feedback |
|--------|----------|
| **Golpe normal** | Shake 5f/4.0 + hit-stop 0f + 18 partículas + onda 55px |
| **Golpe cargado** | Shake 8f/6.0 + hit-stop 5f + 25 partículas + onda 80px |
| **Crítico** | + Hit-stop 4f + `emitirCritico()` (anillo dorado + chispas mágicas) |
| **Kill** | `emitirKillConfirm()` (explosión color enemigo + orbes XP) |
| **Level Up** | `emitirSubidaNivelEpica()` (columna luz + 4 anillos + estrellas) |
| **Chest** | `emitirCofreAbierto()` (arco monedas + destello) |
| **Compra** | `emitirCompra()` (anillo verde + confirmación) |
| **Talento** | `emitirTalentoAprendido()` (runas subiendo + brillo pulsante) |

---

## 🌈 **Visuales**

- **PostProceso**: vignette 0.02 · brillo 1.15 · contraste 1.08 · scanline 0.08
- **Iluminación**: colorAmbiente 0xFF252535 · opacidadLuz 0.35 · luz jugador 0xFFF8E0 (cálida)
- **Árboles**: 7 variantes (roble, pino, seco, otoñal, invernal, selva, corrupto) · tronco/copa separados
- **Biomas**: 8 tipos (césped, arena, lava, hielo, bosque, pantano, cristal, niebla) con partículas clima

---

## 🎯 **Controles**

| Tecla | Acción |
|-------|--------|
| `WASD` / Flechas | Mover |
| `J` / `Z` | Atacar (mantén = carga) |
| `X` | Ataque giratorio 360° |
| `Shift` | Dash (invencibilidad) |
| `E` | Interactuar (cofres/puertas) |
| `T` | Abrir tienda |
| `L` | Menú talentos |
| `ESC` | Pausa |
| `F11` | Pantalla completa (borderless) |
| `Arriba/Abajo` | Navegar menús |
| `Enter` | Seleccionar / Ajustar opciones |
| `Izq/Der` | Cambiar valores en opciones |

---

## ⚙️ **Opciones (Guardadas en `~/.dungeonsraids_opciones.properties`)**

- **Pantalla completa** (Enter): Ventana ↔ Borderless
- **Sonido** (Enter): On/Off
- **Volumen** (Izq/Der/Enter): 0-100% pasos 10%
- **Calidad partículas** (Izq/Der/Enter): Baja (0.3x) · Media (0.6x) · Alta (1.0x)
- **Post-Proceso** (Izq/Der/Enter): On/Off
- **Límite FPS** (Izq/Der/Enter): 60 · 120 · 144 · Sin límite
- **V-Sync** (Izq/Der/Enter): On/Off (page flipping real)

---

## 🏗️ **Arquitectura Técnica**

```
┌─────────────────────────────────────────────────────┐
│                    JAVA 17+                         │
├─────────────────────────────────────────────────────┤
│  Update Thread (60 APS fixed timestep)             │
│  ├── Input → Entidades → Colisiones → IA           │
│  ├── Hit-stop (congela simulación, no render)      │
│  └── Construye RenderState inmutable                │
├─────────────────────────────────────────────────────┤
│  Render Thread (VSync / Hz monitor)                │
│  ├── Triple buffer RenderState                     │
│  ├── Interpolación posiciones (pantallas >65Hz)    │
│  ├── VolatileImage (GPU) para lightmap/tiles       │
│  └── Post-proceso cacheado (vignette/bloom/LUT)    │
├─────────────────────────────────────────────────────┤
│  Sprites programáticos con alpha real (BufferedImage)│
│  Particle Pool (500 partículas, 0 allocations/frame)│
│  Audio sintético (sin assets externos)              │
└─────────────────────────────────────────────────────┘
```

### Hilos
- **Update**: 60 APS fijo, sleep adaptativo, max 5 catch-up ticks
- **Render**: VSync real (BufferStrategy page flipping) o Hz monitor con interpolación

### RenderState (Thread-safe)
- Double-buffered: update escribe en buffer libre, render consume último publicado
- Snapshots inmutables: tiles, entidades, UI, sombras, ondas, números daño

---

## 📦 **Estructura Paquetes**

```
src/
├── Juego/           # Main, loop, estado global, opciones
├── audio/           # AudioManager (sintético, pool Clips)
├── control/         # Teclado (KeyEventDispatcher singleton)
├── entidades/       # Jugador, Enemigos, Partículas, PowerUps, Proyectiles
├── estado/          # Menú, Jugando, Pausa, Opciones, Tienda, Talentos, GameOver
├── graficos/        # Sprite, Pantalla, RenderThread, PostProceso, Iluminación, UI
├── niveles/         # Nivel (tiles, biomas, oleadas, spawn)
├── progresion/      # Talentos, misiones, stats persistentes
└── save/            # OpcionesSistema, SaveSystem (guardado atómico)
```

---

## ▶️ **Ejecutar**

### Requisitos
- **Java 17+** (testeado en 21)
- Windows / Linux / macOS

### Compilar y Ejecutar
```bash
# Compilar
javac -encoding UTF-8 -d out src/**/*.java

# Ejecutar
java -Xmx1g -cp out Juego.Juego
```

### PowerShell (Windows)
```powershell
Set-Location 'F:\Dev\Juego\Juego-main'
$out='C:\Users\Julian\AppData\Local\Temp\opencode\plataforma2d-juice-verify'
$sources=Get-ChildItem 'src' -Recurse -Filter '*.java' | ForEach-Object FullName
& 'C:\Program Files\Common Files\Oracle\Java\javapath\javac.exe' -encoding UTF-8 -d $out $sources
& 'C:\Program Files\Common Files\Oracle\Java\javapath\java.exe' -Xmx1g -cp $out Juego.Juego
```

---

## 💾 **Persistencia**

| Archivo | Contenido |
|---------|-----------|
| `~/.dungeonsraids_opciones.properties` | Volumen, sonido, fullscreen, calidad, FPS, VSync |
| `~/.dungeonsraids_save.dat` | Talentos, mejoras tienda, oleada máx, monedas totales |

> Escritura atómica (temp + atomic move) · Manejo errores silencioso

---

## 🐛 **Debug / Logs**

Consola muestra en tiempo real:
```
=== GAME LOOP INICIADO (Update Thread) ===
=== OLEADA 1 INICIADA ===
¡GOLPE DIRECTO! CRÍTICO! -> SLIME VERDE vida: 0 (dist: 31px)
¡Subiste al nivel 2! Ataque: 13, Vel: 2.3
=== JEFE FASE 2 ===
Oleada 5 completa. Respiro antes de la siguiente.
```

Ventana: `Dungeons & Raids ||| APS: <60> || FPS: <85>`

---

## 📜 **Licencia**

MIT License - Libre para uso personal, educativo y comercial.

---

## 🙏 **Créditos**

- **Motor**: Java 2D (AWT/Swing) - Sin dependencias externas
- **Arte**: 100% sprites programáticos (código puro)
- **Audio**: Síntesis FM/aditiva en runtime
- **Inspiración**: Vampire Survivors, Hades, Enter the Gungeon, Dead Cells

---

## 🚀 **Roadmap / Ideas Futuras**

- [ ] Multijugador local (coop 2P)
- [ ] Editor de niveles
- [ ] Modo endless con leaderboards
- [ ] Más biomas (ciudad ruin, templo, void)
- [ ] Armas equipables (espada, arco, vara, puños)
- [ ] Mascotas / familiares
- [ ] Sistema de runas (modificadores de run)
- [ ] Shader support (GLSL via LWJGL opcional)

---

**¡Disfruta la mazmorra!** ⚔️🏰

*Última actualización: 2027-01-02 · Commit: 745d385*