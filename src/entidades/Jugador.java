package entidades;

import control.Teclado;
import graficos.NumerosDanio;
import graficos.OndasImpacto;
import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import niveles.Nivel;
import audio.AudioManager;
import Juego.Juego;
import progresion.ProgresionSistema;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class Jugador extends Entidad {
    private Teclado teclado;
    // --- Físicas de movimiento con aceleración/fricción (game feel) ---
    private double velocidad = 2.2;           // Velocidad máxima
    private double velX = 0, velY = 0;        // Velocidad actual (con inercia)
    private final double ACELERACION = 0.35;  // Qué tan rápido se acelera
    private final double FRICCION = 0.78;     // Qué tan rápido se detiene (0 = sin fricción, 1 = detención inmediata)
    private boolean inputX = false, inputY = false;

    private int vida = 100;
    private int vidaMaxima = 100;
    private int ataque = 10;
    private int nivel = 1;
    private int experiencia = 0;
    private int expParaSiguienteNivel = 50;

    // Combate
    private int tickAtaque = 0;
    private final int COOLDOWN_ATAQUE = 20; // frames a 60 FPS = ~0.33s
    private final int RANGO_ATAQUE = 44; // píxeles
    private int direccionAtaque = 2; // 0=abajo, 1=izquierda, 2=derecha, 3=arriba
    private boolean ataqueCargado = false;
    private int tickCarga = 0;
    private final int TICKS_CARGA_MAX = 60; // 1 segundo para cargar ataque
    // Momento (valor de tickAtaque) en el que el golpe aplica daño y ventana de animación.
    // Antes estaba fijo a COOLDOWN_ATAQUE-5, lo que hacía que con cooldown reducido
    // (mejora de tienda o power-up de ataque rápido) el ataque nunca golpease.
    private int tickImpactoAtaque = -1;
    private int tickAnimAtaque = 0;

    // Ataque giratorio (tecla X)
    private int tickAtaqueGiratorio = 0;
    private final int COOLDOWN_ATAQUE_GIRATORIO = 120; // 2 segundos
    private final int RANGO_ATAQUE_GIRATORIO = 70; // Área circular más grande
    private final int DAÑO_ATAQUE_GIRATORIO = 15; // Daño base del ataque giratorio

    // Sistema de críticos
    private final double PROBABILIDAD_CRITICO = 0.15; // 15% de probabilidad
    private final int MULTIPLICADOR_CRITICO = 2; // 2x daño en crítico

    // Power-ups activos
    private int tickPowerUpVelocidad = 0;
    private int tickPowerUpDaño = 0;
    private int tickPowerUpAtaqueRapido = 0;
    private double velocidadBase; // Para restaurar al expirar power-up
    private int cooldownBase; // Para restaurar al expirar power-up ataque rápido

    // Invencibilidad tras recibir daño
    private int tickInvencibilidad = 0;
    private final int DURACION_INVENCIBILIDAD = 60; // 1 segundo a 60 FPS
    // Flash blanco al recibir daño (duración en frames)
    private int tickFlashDanio = 0;
    private final int DURACION_FLASH_DANIO = 6;

    // Knockback al recibir daño (empuje lejos de la fuente del golpe)
    private double knockbackX = 0, knockbackY = 0;
    private int tickKnockback = 0;
    private final int DURACION_KNOCKBACK = 10; // frames de knockback

    // Dash
    private int tickDash = 0;
    private final int COOLDOWN_DASH = 90; // 1.5 segundos
    private boolean dashActivo = false;
    // Historial de posiciones para estela visual durante el dash
    private final List<double[]> historialDash = new ArrayList<>();
    private final int MAX_HISTORIAL_DASH = 6;

    // Movimiento
    private boolean moviendose = false;
    private int direccion = 0; // 0=abajo, 1=izquierda, 2=derecha, 3=arriba

    // Recursos
    private int monedas = 0;
    // Reducción de cooldown de ataque por mejoras de tienda
    private int cooldownReduccion = 0;

    // Referencia al nivel para spawn de orbes XP y partículas
    private Nivel nivelRef;

    // Emisor de partículas (pool reutilizable)
    private EmisorParticulas emisorParticulas;

    // Animación suave: tiempo del último frame para bobbing
    private long ultimoTiempoAnimacion = 0;

    // Squash & stretch: deformación procedural breve al atacar/dash/recibir daño
    private float squash = 0f; // 0..1, decae con el tiempo
    private int squashDir = 1; // 1 = estirar horizontal (ataque/dash), -1 = ensanchar (daño/giro)

    // Bonificaciones de talentos permanentes (Tier 1-2)
    private double bonusCriticoProb = 0.0;
    private int bonusCriticoMult = 0;
    private int bonusDashCooldownRed = 0;
    private double bonusDashDist = 0.0;
    private double reduccionDañoTalento = 0.0;
    private int armaduraTalento = 0;
    private double bonusVelocidad = 0.0;   // Talento 5: Reflejos Felinos
    private int bonoDaño = 0;              // Talento 6: Golpe Demoledor
    private int vidaExtra = 0;             // Talento 7: Vida Extra
    
    // Bonificaciones de talentos permanentes (Tier 3)
    private int sangreFriaNivel = 0;       // Talento 9: Sangre Fría (+invencibilidad al recibir daño)
    private int vampiroNivel = 0;          // Talento 10: Vampiro (robo de vida)
    private int caminanteNivel = 0;        // Talento 11: Caminante (inmune a terreno dañino)
    private int sextaSensacionNivel = 0;   // Talento 12: Sexta Sensación (detección)
    
    // Bonificaciones de talentos permanentes (Tier 4)
    private int furiaBerserkerNivel = 0;   // Talento 13: Furia Berserker
    private int ecoVacioNivel = 0;         // Talento 14: Eco del Vacío (ataques atraviesan)
    private int bendicionDivinaNivel = 0;  // Talento 15: Bendición Divina
    private int avatarCaosNivel = 0;       // Talento 16: Avatar del Caos
    
    // Estado para talentos especiales
    private boolean avatarCaosActivo = false;
    private int avatarCaosTicks = 0;
    private int autoReviveUsado = 0;       // Para Bendición Divina (1 vez por partida)
    private int tickInmuneTerreno = 0;     // Inmunidad temporal a terreno (Caminante)
    private int ticksTotales = 0;          // Contador total de ticks para regeneración, etc.

    public Jugador(double x, double y, Sprite sprite, Teclado teclado) {
        super(x, y, sprite);
        this.teclado = teclado;
        this.velocidadBase = velocidad;
        this.cooldownBase = COOLDOWN_ATAQUE;
    }

    public void setEmisorParticulas(EmisorParticulas emisor) {
        this.emisorParticulas = emisor;
    }

    public void setNivel(Nivel nivel) {
        this.nivelRef = nivel;
    }

    @Override
    public void actualizar() {
        ticksTotales++;
        moviendose = false;
        // Decaimiento suave del squash & stretch
        if (squash > 0f) {
            squash -= 0.12f;
            if (squash < 0f) squash = 0f;
        }
        double velEfectiva = velocidad + bonusVelocidad;
        double ax = 0, ay = 0;

        // --- Movimiento con aceleración y fricción (game feel) ---
        inputX = teclado.izquierda || teclado.derecha;
        inputY = teclado.arriba || teclado.abajo;

        if (teclado.arriba) { ay = -ACELERACION; direccion = 3; moviendose = true; }
        if (teclado.abajo)  { ay = ACELERACION; direccion = 0; moviendose = true; }
        if (teclado.izquierda) { ax = -ACELERACION; direccion = 1; moviendose = true; }
        if (teclado.derecha)   { ax = ACELERACION; direccion = 2; moviendose = true; }

        // Aplicar aceleración
        velX += ax;
        velY += ay;

        // Aplicar fricción cuando no hay input en ese eje
        if (!inputX) velX *= FRICCION;
        if (!inputY) velY *= FRICCION;

        // Limitar velocidad máxima
        double velocidadActual = Math.sqrt(velX * velX + velY * velY);
        if (velocidadActual > velEfectiva) {
            velX = (velX / velocidadActual) * velEfectiva;
            velY = (velY / velocidadActual) * velEfectiva;
        }

        // Detener movimiento casi nulo (evitar jitter)
        if (Math.abs(velX) < 0.01) velX = 0;
        if (Math.abs(velY) < 0.01) velY = 0;

        // Dash con Shift (sobrescribe velocidad momentáneamente)
        boolean dashTeclado = teclado.shiftPresionado && tickDash == 0 && (velX != 0 || velY != 0);
        if (dashTeclado) {
            dashActivo = true;
            squash = 1f;
            squashDir = 1;
            tickDash = getCooldownDashEfectivo();
            historialDash.clear();
            double dashMult = getDistanciaDashEfectiva();
            velX *= dashMult;
            velY *= dashMult;
            // Pequeña invencibilidad durante el dash
            tickInvencibilidad = 10;
            Juego.getAudio().reproducir(AudioManager.SFX_DASH);
        }

        // Guardar posición para estela durante el dash
        if (dashActivo) {
            historialDash.add(new double[]{x, y});
            if (historialDash.size() > MAX_HISTORIAL_DASH) {
                historialDash.remove(0);
            }
        }

        x += velX;
        y += velY;

        // --- Knockback: empuje lejos de la fuente del golpe (prioridad sobre movimiento) ---
        if (tickKnockback > 0) {
            tickKnockback--;
            x += knockbackX;
            y += knockbackY;
            knockbackX *= 0.85; // Fricción del knockback
            knockbackY *= 0.85;
            if (tickKnockback == 0) {
                knockbackX = 0;
                knockbackY = 0;
            }
        }

        // --- Cooldown de ataque ---
        if (tickAtaque > 0) {
            tickAtaque--;
            if (tickAtaque == 0) {
                ataqueCargado = false; // Resetar ataque cargado al terminar
            }
            if (tickAtaque > 0 && tickAtaque == tickImpactoAtaque) {
                // Frame de impacto - hacer daño y generar partículas
                ejecutarAtaque();
                generarParticulasAtaque();
                // Duración de animación según tipo de ataque
                tickAnimAtaque = ataqueCargado ? 12 : 8; // Cargado: 12 frames (0.2s), Normal: 8 frames (0.13s)
            }
        }
        if (tickAnimAtaque > 0) {
            tickAnimAtaque--;
        }

        // Iniciar ataque con J o Z (mantener presionado para cargar) o botón táctil ATACAR
        boolean ataqueMantenido = teclado.ataque;
        if (ataqueMantenido && tickAtaque == 0) {
            ataqueCargado = false;
            tickCarga++;
            if (tickCarga >= TICKS_CARGA_MAX) {
                ataqueCargado = true;
                tickCarga = 0;
                iniciarAtaque(true); // Ataque cargado
            }
        } else if (!ataqueMantenido && tickCarga > 0 && tickCarga < TICKS_CARGA_MAX) {
            // Soltar antes de completar la carga = ataque normal
            tickCarga = 0;
            iniciarAtaque(false);
        }

        // Ataque giratorio con X (área circular, daño a todos los alrededores) o botón táctil GIRATORIO
        if (teclado.ataqueGiratorioPresionado && tickAtaque == 0 && tickAtaqueGiratorio == 0) {
            iniciarAtaqueGiratorio();
        }

        // Actualizar dirección de ataque basada en la última dirección de movimiento
        if (moviendose) {
            direccionAtaque = direccion;
        }

        // --- Invencibilidad ---
        if (tickInvencibilidad > 0) {
            tickInvencibilidad--;
        }
        // --- Flash de daño ---
        if (tickFlashDanio > 0) {
            tickFlashDanio--;
        }

        // --- Cooldown de dash ---
        if (tickDash > 0) {
            tickDash--;
            if (tickDash == 0) {
                dashActivo = false;
                historialDash.clear();
            }
        }

        // --- Cooldown de ataque giratorio ---
        if (tickAtaqueGiratorio > 0) {
            tickAtaqueGiratorio--;
        }

        // --- Power-ups temporales ---
        if (tickPowerUpVelocidad > 0) {
            tickPowerUpVelocidad--;
            if (tickPowerUpVelocidad == 0) {
                velocidad = velocidadBase; // Restaurar velocidad base
                System.out.println("Power-up VELOCIDAD expiró");
            }
        }
        if (tickPowerUpDaño > 0) {
            tickPowerUpDaño--;
            if (tickPowerUpDaño == 0) {
                System.out.println("Power-up DAÑO expiró");
            }
        }
        if (tickPowerUpAtaqueRapido > 0) {
            tickPowerUpAtaqueRapido--;
            if (tickPowerUpAtaqueRapido == 0) {
                System.out.println("Power-up ATAQUE RÁPIDO expiró");
            }
        }

        // === EFECTOS DE TALENTOS PERMANENTES ===
        
        // Talento 9: Sangre Fría - Invencibilidad extra al recibir daño
        if (sangreFriaNivel > 0 && tickInvencibilidad == 0 && tickFlashDanio == 0) {
            // Ya se maneja en recibirDanio()
        }
        
        // Talento 10: Vampiro - Robo de vida (se aplica en ejecutarAtaque)
        
        // Talento 11: Caminante - Inmunidad a terreno dañino
        if (caminanteNivel > 0) {
            tickInmuneTerreno = Math.max(0, tickInmuneTerreno - 1);
        }
        
        // Talento 12: Sexta Sensación - Detección de enemigos/cofres cercanos (visual en HUD)
        
        // Talento 13: Furia Berserker - Más daño con poca vida (se aplica en ejecutarAtaque)
        
        // Talento 14: Eco del Vacío - Ataques atraviesan enemigos (se aplica en ejecutarAtaque)
        
        // Talento 15: Bendición Divina - Curación potenciada + Auto-revive 1 vez
        if (bendicionDivinaNivel > 0) {
            // Curación potenciada se maneja en curar()
            // Auto-revive se maneja en recibirDanio()
        }
        
        // Talento 16: Avatar del Caos - Forma caos al morir (stats x2 por 10s)
        if (avatarCaosActivo) {
            avatarCaosTicks--;
            if (avatarCaosTicks <= 0) {
                avatarCaosActivo = false;
                // Restaurar stats normales al terminar
            }
        }
        
        // Regeneración Vital (Talento 1) - Regeneración fuera de combate
        int nivelRegen = ProgresionSistema.getNivelTalento(0);
        if (nivelRegen > 0 && !moviendose && tickAtaque == 0 && tickAtaqueGiratorio == 0 && tickDash == 0) {
            if (vida < vidaMaxima && ticksTotales % (60 / Math.max(1, nivelRegen)) == 0) {
                curar(1);
            }
        }

        actualizarSprite();

    }

    private void iniciarAtaque(boolean cargado) {
        this.ataqueCargado = cargado;
        squash = 1f;
        squashDir = 1;
        int cooldownEfectivo;
        if (tickPowerUpAtaqueRapido > 0) {
            cooldownEfectivo = 5; // Ataque casi instantáneo durante power-up
        } else {
            cooldownEfectivo = Math.max(5, COOLDOWN_ATAQUE - cooldownReduccion);
        }
        tickAtaque = cooldownEfectivo;
        tickImpactoAtaque = Math.max(1, cooldownEfectivo - 5);
        tickCarga = 0;
        // Generar partículas al iniciar ataque usando el pool
        int particulas = cargado ? 12 : 6;
        int velocidadParticula = cargado ? 3 : 2;
        int colorParticula = cargado ? 0x00FFFF : 0xC0C0C0; // Cyan si cargado, gris si normal
        if (emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            if (cargado) {
                // Ataque cargado: partículas de magia púrpura
                emisorParticulas.emitirMagia((float)cx, (float)cy, particulas);
            } else {
                emisorParticulas.emitirImpacto((float)cx, (float)cy, particulas);
            }
        } else if (nivelRef != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            for (int i = 0; i < particulas; i++) {
                double angulo = Math.random() * Math.PI * 2;
                double vel = velocidadParticula + Math.random() * 2.0;
                double px = cx + Math.cos(angulo) * 12;
                double py = cy + Math.sin(angulo) * 12;
                Particula p = new Particula(px, py, colorParticula);
                p.velocidadX = Math.cos(angulo) * vel;
                p.velocidadY = Math.sin(angulo) * vel;
                nivelRef.agregarEntidad(p);
            }
        }
        System.out.println("¡Ataque!" + (cargado ? " CARGADO!" : "") + " Dir: " + direccionAtaque);
        Juego.getAudio().reproducir(cargado ? AudioManager.SFX_SUBIDA_NIVEL : AudioManager.SFX_DISPARO);
    }

    /**
     * Ataque giratorio: daña a todos los enemigos en un área circular alrededor del jugador.
     * No consume carga, tiene su propio cooldown.
     */
    private void iniciarAtaqueGiratorio() {
        tickAtaqueGiratorio = COOLDOWN_ATAQUE_GIRATORIO;
        tickAtaque = COOLDOWN_ATAQUE; // Usar cooldown normal para animación visual
        tickImpactoAtaque = -1; // Evitar que el ataque normal se dispare durante el cooldown del giro
        tickAnimAtaque = 5;

        // Generar partículas de ataque giratorio (círculo completo)
        int particulas = 20;
        if (emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            emisorParticulas.emitirImpacto((float)cx, (float)cy, particulas);
        } else if (nivelRef != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            for (int i = 0; i < particulas; i++) {
                double angulo = (Math.PI * 2 * i) / particulas;
                double vel = 2.0 + Math.random() * 2.0;
                double px = cx + Math.cos(angulo) * 12;
                double py = cy + Math.sin(angulo) * 12;
                Particula p = new Particula(px, py, 0x00FFFF);
                p.velocidadX = Math.cos(angulo) * vel;
                p.velocidadY = Math.sin(angulo) * vel;
                nivelRef.agregarEntidad(p);
            }
        }
        System.out.println("¡ATAQUE GIRATORIO!");
        Juego.getAudio().reproducir(AudioManager.SFX_SUBIDA_NIVEL);

        // Ejecutar daño giratorio inmediatamente
        ejecutarAtaqueGiratorio();
    }

    /**
     * Ejecuta el daño del ataque giratorio a todos los enemigos en rango circular.
     */
    private void ejecutarAtaqueGiratorio() {
        if (nivelRef == null) return;

        double cx = x + ancho / 2.0;
        double cy = y + alto / 2.0;

        List<Entidad> entidades = nivelRef.getEntidades();
        for (int i = entidades.size() - 1; i >= 0; i--) {
            Entidad e = entidades.get(i);
            if (e instanceof Enemigo && !e.estaEliminado()) {
                double ex = e.getX() + e.getAncho() / 2.0;
                double ey = e.getY() + e.getAlto() / 2.0;
                double dist = Math.sqrt((ex - cx) * (ex - cx) + (ey - cy) * (ey - cy));

                if (dist < RANGO_ATAQUE_GIRATORIO) {
                    boolean esCritico = Math.random() < getProbabilidadCritico();
                    int danio = esCritico ? DAÑO_ATAQUE_GIRATORIO * getMultiplicadorCritico() : DAÑO_ATAQUE_GIRATORIO + bonoDaño;

                    // Knockback radial desde el jugador, aplicado en la misma llamada que el daño.
                    double kx = ex - cx;
                    double ky = ey - cy;
                    double kdist = Math.sqrt(kx * kx + ky * ky);
                    if (kdist > 0) {
                        kx /= kdist;
                        ky /= kdist;
                    } else {
                        kx = 1; ky = 0;
                    }
                    ((Enemigo) e).recibirDanio(danio, kx, ky, esCritico);
                    if (esCritico) {
                        Juego.solicitarHitStop(4);
                        ProgresionSistema.registrarCritico();
                    }
                    ProgresionSistema.sumarDañoInfligido(danio);
                    ProgresionSistema.progresarMision(5, danio);

                    System.out.println("¡Giratorio golpeó! Daño: " + danio + (esCritico ? " CRÍTICO!" : ""));
                }
            }
        }
    }

    private void generarParticulasAtaque() {
        if (emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            double offsetX = 0, offsetY = 0;

            switch (direccionAtaque) {
                case 0: offsetY = RANGO_ATAQUE; break; // abajo
                case 3: offsetY = -RANGO_ATAQUE; break; // arriba
                case 1: offsetX = -RANGO_ATAQUE; break; // izquierda
                case 2: offsetX = RANGO_ATAQUE; break; // derecha
            }
            emisorParticulas.emitirImpacto((float)(cx + offsetX), (float)(cy + offsetY), 10);
        } else if (nivelRef != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            double offsetX = 0, offsetY = 0;

            switch (direccionAtaque) {
                case 0: offsetY = RANGO_ATAQUE; break; // abajo
                case 3: offsetY = -RANGO_ATAQUE; break; // arriba
                case 1: offsetX = -RANGO_ATAQUE; break; // izquierda
                case 2: offsetX = RANGO_ATAQUE; break; // derecha
            }

            for (int i = 0; i < 10; i++) {
                double px = cx + offsetX + (Math.random() - 0.5) * 30;
                double py = cy + offsetY + (Math.random() - 0.5) * 30;
                Particula p = new Particula(px, py, 0xFFFFFF);
                nivelRef.agregarEntidad(p);
            }
        }
    }

    private void ejecutarAtaque() {
        if (nivelRef == null) return;

        double cx = x + ancho / 2.0;
        double cy = y + alto / 2.0;
        double offsetX = 0, offsetY = 0;

        int rango = ataqueCargado ? RANGO_ATAQUE + 20 : RANGO_ATAQUE;
        int danio = ataqueCargado ? ataque * 2 : ataque + bonoDaño;
        // Aplicar multiplicador de daño por power-up
        if (tickPowerUpDaño > 0) {
            danio = (int) (danio * 1.5);
        }

        switch (direccionAtaque) {
            case 0: offsetY = rango; break; // abajo
            case 3: offsetY = -rango; break; // arriba
            case 1: offsetX = -rango; break; // izquierda
            case 2: offsetX = rango; break; // derecha
        }

        double ataqueX = cx + offsetX;
        double ataqueY = cy + offsetY;

        // Verificar enemigos en rango y encontrar el MÁS CERCANO en la dirección del ataque
        List<Entidad> entidades = nivelRef.getEntidades();
        Enemigo objetivoMasCercano = null;
        double menorDist = Double.MAX_VALUE;
        
        for (int i = entidades.size() - 1; i >= 0; i--) {
            Entidad e = entidades.get(i);
            if (e instanceof Enemigo && !e.estaEliminado()) {
                double ex = e.getX() + e.getAncho() / 2.0;
                double ey = e.getY() + e.getAlto() / 2.0;
                double dist = Math.sqrt((ex - ataqueX) * (ex - ataqueX) + (ey - ataqueY) * (ey - ataqueY));

                if (dist < rango && dist < menorDist) {
                    menorDist = dist;
                    objetivoMasCercano = (Enemigo) e;
                }
            }
        }
        
        // Golpear SOLO al enemigo más cercano en la dirección del ataque
        if (objetivoMasCercano != null) {
            double ex = objetivoMasCercano.getX() + objetivoMasCercano.getAncho() / 2.0;
            double ey = objetivoMasCercano.getY() + objetivoMasCercano.getAlto() / 2.0;
            
            boolean esCritico = Math.random() < getProbabilidadCritico();
            int danioFinal = esCritico ? danio * getMultiplicadorCritico() : danio;
            
            // Calcular dirección del knockback desde el jugador hacia el enemigo
            double kx = ex - cx;
            double ky = ey - cy;
            double kdist = Math.sqrt(kx * kx + ky * ky);
            if (kdist > 0) {
                kx /= kdist;
                ky /= kdist;
            } else {
                kx = 1; ky = 0;
            }
            
            objetivoMasCercano.recibirDanio(danioFinal, kx, ky, esCritico);
            
            // === TALENTO 10: VAMPIRO - ROBO DE VIDA ===
            if (vampiroNivel > 0) {
                int roboVida = (int)(danioFinal * 0.05 * vampiroNivel); // 5% por nivel
                if (roboVida > 0) {
                    curar(roboVida);
                    if (emisorParticulas != null) {
                        // Usar cx, cy ya definidos al inicio del método
                        emisorParticulas.emitirCuración((float)cx, (float)cy, 5);
                    }
                }
            }
            
            // === TALENTO 13: FURIA BERSERKER - MÁS DAÑO CON POCA VIDA ===
            if (furiaBerserkerNivel > 0) {
                double vidaPct = (double)vida / vidaMaxima;
                if (vidaPct < 0.5) {
                    // Bonus ya aplicado en danioFinal via getBonoDaño(), pero se puede añadir más
                }
            }
            
            // === TALENTO 14: ECO DEL VACÍO - ATAQUES ATRAVIESAN ENEMIGOS ===
            if (ecoVacioNivel > 0) {
                // Dañar enemigos adicionales en la línea de ataque
                if (nivelRef != null) {
                    for (Entidad e : nivelRef.getEntidades()) {
                        if (e instanceof Enemigo && !e.estaEliminado() && e != objetivoMasCercano) {
                            Enemigo enemigoEco = (Enemigo) e;
                            double ex2 = e.getX() + e.getAncho() / 2.0;
                            double ey2 = e.getY() + e.getAlto() / 2.0;
                            double dx = ex2 - ex, dy = ey2 - ey;
                            double dist = Math.sqrt(dx * dx + dy * dy);
                            if (dist < 60 && dist > 5) {
                                double dot = (dx * kx + dy * ky) / (dist + 0.001);
                                if (dot > 0.85) { // Cono de ~30 grados
                                    int danioEco = (int)(danioFinal * 0.5 * ecoVacioNivel / 5.0);
                                    enemigoEco.recibirDanio(danioEco, kx, ky, false);
                                    if (emisorParticulas != null) {
                                        emisorParticulas.emitirMagia((float)ex2, (float)ey2, 3);
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // IMPACT VISUAL: Partículas y onda en el punto de impacto EXACTO
            if (emisorParticulas != null) {
                // Impacto direccional en el enemigo golpeado - MÁS partículas
                emisorParticulas.emitirImpacto((float)ex, (float)ey, ataqueCargado ? 25 : 18);
                // Partículas de sangre/daño
                emisorParticulas.emitirSangre((float)ex, (float)ey, ataqueCargado ? 12 : 8);
                if (esCritico) {
                    // NUEVO: Efecto crítico épico
                    emisorParticulas.emitirCritico((float)ex, (float)ey, kx, ky);
                    // Efecto de pantalla: flash dorado + chromatic aberration para crítico
                    Pantalla pCrit = Juego.getPantalla();
                    if (pCrit != null) {
                        pCrit.getPostProceso().triggerFlash(0.6f, new java.awt.Color(255, 215, 0, 255));
                        pCrit.getPostProceso().triggerChromaticAberration(0.5f);
                        pCrit.activarShakeDireccional((float)kx, (float)ky, 7.0f);
                    }
                }
            }
            
            // Onda de impacto visual - MÁS GRANDE y visible
            OndasImpacto.agregar(ex, ey, 18, ataqueCargado ? 80 : 55, 10, 
                esCritico ? 0xFFFFD700 : (ataqueCargado ? 0xFF00FFFF : 0xFFFFFFFF), 
                ataqueCargado ? 4 : 3);
            
            // Screen shake en el impacto (feedback táctil visual)
            Pantalla p = Juego.getPantalla();
            if (p != null) {
                p.activarShake(ataqueCargado ? 8 : 5, ataqueCargado ? 6.0f : 4.0f);
            }
            
            // Hit-stop extra en golpes críticos o cargados (impacto "pesado")
            if (esCritico) {
                Juego.solicitarHitStop(4);
                ProgresionSistema.registrarCritico();
            }
            if (ataqueCargado) Juego.solicitarHitStop(5);
            ProgresionSistema.sumarDañoInfligido(danioFinal);
            ProgresionSistema.progresarMision(5, danioFinal);
            System.out.println("¡GOLPE DIRECTO!" + (ataqueCargado ? " CARGADO!" : "") + (esCritico ? " CRÍTICO!" : "") + " -> " + objetivoMasCercano.getNombreTipo() + " vida: " + objetivoMasCercano.getVida() + " (dist: " + (int)menorDist + "px)");
        }
    }

    private void actualizarSprite() {
        // Usar sprite de ataque durante la ventana de animación del golpe
        if (tickAnimAtaque > 0) {
            // Seleccionar sprite de ataque según la dirección (0=abajo, 1=izquierda, 2=derecha, 3=arriba)
            switch (direccionAtaque) {
                case 0: this.sprite = Sprite.jugadorAtacandoAbajo; break;
                case 1: this.sprite = Sprite.jugadorAtacandoIzquierda; break;
                case 2: this.sprite = Sprite.jugadorAtacandoDerecha; break;
                case 3: this.sprite = Sprite.jugadorAtacandoArriba; break;
                default: this.sprite = Sprite.jugadorAtacandoDerecha; break;
            }
        } else {
            this.sprite = Sprite.jugador;
        }
    }

    public void recibirDanio(int cantidad) {
        recibirDanio(cantidad, 0, -1);
    }

    /**
     * Recibe daño con knockback basado en la dirección de la fuente del golpe.
     * @param cantidad Daño a recibir
     * @param dirX Dirección X de la fuente del golpe (-1 a 1)
     * @param dirY Dirección Y de la fuente del golpe (-1 a 1)
     */
    public void recibirDanio(int cantidad, double dirX, double dirY) {
        if (tickInvencibilidad > 0) return; // Ignorar daño durante invencibilidad
        // Feedback de impacto recibido: squash + breve hit-stop
        squash = 1f;
        squashDir = -1;
        Juego.solicitarHitStop(4);

        // Aplicar reducción de daño por talento
        double reduccion = getReduccionDañoTalento();
        int armadura = getArmaduraTalento();
        int dañoFinal = (int) Math.max(1, cantidad * (1.0 - reduccion) - armadura);

        vida -= dañoFinal;
        
        // === TALENTO 15: BENDICIÓN DIVINA - AUTO-REVIVE 1 VEZ ===
        if (vida <= 0 && bendicionDivinaNivel > 0 && autoReviveUsado == 0) {
            vida = vidaMaxima / 2; // Revivir con 50% vida
            autoReviveUsado = 1;
            // Efecto visual de revive
            if (emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirCuración((float)cx, (float)cy, 30);
                emisorParticulas.emitirMagia((float)cx, (float)cy, 20);
                emisorParticulas.emitirOndaParticulas((float)cx, (float)cy, 40);
            }
            Juego.getAudio().reproducir(AudioManager.SFX_SUBIDA_NIVEL);
            Pantalla p = Juego.getPantalla();
            if (p != null) p.activarShake(20, 10f);
            // Invencibilidad extendida tras revivir
            tickInvencibilidad = DURACION_INVENCIBILIDAD * 3;
        } else {
            if (vida < 0) vida = 0;
        }
        
        tickFlashDanio = DURACION_FLASH_DANIO; // Flash blanco al recibir daño

        // Knockback: empujar al jugador lejos de la fuente del golpe
        int fuerzaKnockback = 5;
        knockbackX = -dirX * fuerzaKnockback;
        knockbackY = -dirY * fuerzaKnockback;
        tickKnockback = DURACION_KNOCKBACK;

        // === TALENTO 9: SANGRE FRÍA - INVENCIBILIDAD EXTRA AL RECIBIR DAÑO ===
        if (sangreFriaNivel > 0) {
            tickInvencibilidad += sangreFriaNivel * 18; // +3s (18 frames) por nivel
            if (emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirMagia((float)cx, (float)cy, 8);
            }
        }

        NumerosDanio.agregarJugador(x + ancho / 2.0, y - 2, dañoFinal);
        OndasImpacto.agregar(x + ancho / 2.0, y + alto / 2.0, 8, 42, 16, 0xFFFF5566, 2);
        if (emisorParticulas != null) {
            emisorParticulas.emitirChispas((float)(x + ancho / 2.0), (float)(y + alto / 2.0), 0, 0, 6, false);
        }
        ProgresionSistema.registrarDanoRecibidoEnOleada(dañoFinal);
        tickInvencibilidad = DURACION_INVENCIBILIDAD;

        // Generar partículas de daño (rojas) y sangre usando el pool
        if (emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            emisorParticulas.emitirDañoJugador((float)cx, (float)cy, 8);
            // Partículas de sangre para efecto más realista
            emisorParticulas.emitirSangre((float)cx, (float)cy, 6);
        } else if (nivelRef != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            for (int i = 0; i < 8; i++) {
                double angulo = Math.random() * Math.PI * 2;
                double vel = 1.0 + Math.random() * 2.0;
                double px = cx + Math.cos(angulo) * 10;
                double py = cy + Math.sin(angulo) * 10;
                Particula p = new Particula(px, py, 0xFF0000);
                p.velocidadX = Math.cos(angulo) * vel * 0.7;
                p.velocidadY = Math.sin(angulo) * vel * 0.7;
                nivelRef.agregarEntidad(p);
            }
        }
        System.out.println("¡Jugador recibió daño! Daño: " + cantidad + " -> " + dañoFinal + " (red:" + (int)(reduccion*100) + "%, arm:" + armadura + ") Vida: " + vida);
        Juego.getAudio().reproducir(AudioManager.SFX_DAÑO_JUGADOR);
    }

    public void curar(int cantidad) {
        // === TALENTO 15: BENDICIÓN DIVINA - CURACIÓN POTENCIADA (+50%) ===
        int cantidadFinal = cantidad;
        if (bendicionDivinaNivel > 0) {
            cantidadFinal = (int)(cantidad * (1.0 + 0.5 * bendicionDivinaNivel / 3.0)); // +50% al máx nivel 3
        }
        
        int vidaAntes = vida;
        vida += cantidadFinal;
        if (vida > vidaMaxima) vida = vidaMaxima;
        int curadoReal = vida - vidaAntes;
        if (curadoReal > 0) {
            NumerosDanio.agregarCuracion(x + ancho / 2.0, y - 2, curadoReal);
        }
        // Partículas de curación (verdes) usando el pool
        if (emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            emisorParticulas.emitirCuración((float)cx, (float)cy, 8);
            // Partículas extra de bendición
            if (bendicionDivinaNivel > 0) {
                emisorParticulas.emitirMagia((float)cx, (float)cy, bendicionDivinaNivel * 2);
            }
        } else if (nivelRef != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            for (int i = 0; i < 8; i++) {
                double angulo = Math.random() * Math.PI * 2;
                double vel = 1.0 + Math.random() * 2.0;
                double px = cx + Math.cos(angulo) * 10;
                double py = cy + Math.sin(angulo) * 10;
                Particula p = new Particula(px, py, 0x00FF00);
                p.velocidadX = Math.cos(angulo) * vel * 0.5;
                p.velocidadY = Math.sin(angulo) * vel * 0.5;
                nivelRef.agregarEntidad(p);
            }
        }
    }

    public void ganarExperiencia(int cantidad) {
        experiencia += cantidad;
        while (experiencia >= expParaSiguienteNivel) {
            subirNivel();
        }
    }

    private void subirNivel() {
        nivel++;
        experiencia -= expParaSiguienteNivel;
        expParaSiguienteNivel = (int) (expParaSiguienteNivel * 1.5);
        vidaMaxima += 20;
        vida = vidaMaxima;
        ataque += 3;
        velocidad += 0.1;
        // NUEVO: Efecto subida de nivel ÉPICA
        if (emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            emisorParticulas.emitirSubidaNivelEpica((float)cx, (float)cy);
        } else if (nivelRef != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            for (int i = 0; i < 15; i++) {
                double angulo = Math.random() * Math.PI * 2;
                double vel = 1.0 + Math.random() * 3.0;
                double px = cx + Math.cos(angulo) * 15;
                double py = cy + Math.sin(angulo) * 15;
                Particula p = new Particula(px, py, 0xFFD700);
                p.velocidadX = Math.cos(angulo) * vel;
                p.velocidadY = Math.sin(angulo) * vel;
                nivelRef.agregarEntidad(p);
            }
        }
        System.out.println("¡Subiste al nivel " + nivel + "! Ataque: " + ataque + ", Vel: " + velocidad);
        Juego.getAudio().reproducir(AudioManager.SFX_SUBIDA_NIVEL);
    }

    // Getters
    public int getVida() { return vida; }
    public int getVidaMaxima() { return vidaMaxima; }
    public int getAtaque() { return ataque; }
    public int getNivel() { return nivel; }
    public int getExperiencia() { return experiencia; }
    public int getExpParaSiguienteNivel() { return expParaSiguienteNivel; }
    public double getVelocidad() { return velocidad; }
    public boolean estaMoviendose() { return moviendose; }
    public int getDireccion() { return direccion; }
    public int getDireccionAtaque() { return direccionAtaque; }
    public boolean estaAtacando() { return tickAnimAtaque > 0; }
    public int getTickAtaque() { return tickAtaque; }
    public int getTickInvencibilidad() { return tickInvencibilidad; }
    public boolean estaInvencible() { return tickInvencibilidad > 0; }
    public boolean estaDash() { return dashActivo; }
    public int getTickDash() { return tickDash; }
    public int getCooldownDash() { return COOLDOWN_DASH; }
    public int getRangoAtaque() { return RANGO_ATAQUE; }

    // --- Monedas ---
    public int getMonedas() { return monedas; }
    public void setMonedas(int monedas) {
        this.monedas = monedas;
        if (this.monedas < 0) this.monedas = 0;
    }
    public void agregarMoneda(int cantidad) {
        if (cantidad > 0) {
            ProgresionSistema.sumarMonedas(cantidad);
            ProgresionSistema.progresarMision(3, cantidad); // Tipo 3 = recolectar monedas
        }
        monedas += cantidad;
        if (monedas < 0) monedas = 0;
        if (cantidad > 0 && emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            emisorParticulas.emitirMoneda((float)cx, (float)cy, 8);
        }
        if (cantidad > 0) {
            Juego.getAudio().reproducir(AudioManager.SFX_MONEDA);
        }
    }

    public void addExperiencia(int cantidad) {
        // Delegar a ganarExperiencia() para mantener una única lógica de subida de nivel
        // (subirNivel() aplica vidaMaxima +20, ataque +3, velocidad +0.1, partículas y mensaje detallado).
        ganarExperiencia(cantidad);
    }

    // --- Mejoras de tienda ---
    public void aumentarVidaMaxima(int cantidad) {
        vidaMaxima += cantidad;
        vida += cantidad; // También curar al subir vida máxima
        if (vida > vidaMaxima) vida = vidaMaxima;
    }

    public void aumentarAtaque(int cantidad) {
        ataque += cantidad;
    }

    public void aumentarVelocidad(double cantidad) {
        velocidad += cantidad;
        velocidadBase += cantidad; // Mantener velocidadBase sincronizada para restaurar power-ups correctamente
    }

    public void reducirCooldownAtaque(int frames) {
        // COOLDOWN_ATAQUE es final, no se puede cambiar. Usamos un modificador dinámico.
        // Para simplicidad, reducimos el cooldown efectivo almacenando una penalidad.
        // Aquí guardamos la reducción en un campo temporal que se usa en iniciarAtaque.
        cooldownReduccion += frames;
        if (cooldownReduccion < 0) cooldownReduccion = 0;
    }

    public int getCooldownReduccion() { return cooldownReduccion; }

    // --- Setters para cargar partida guardada ---
    public void setNivel(int nivel) {
        this.nivel = Math.max(1, nivel);
        // El coste crece exponencialmente: saturar el cálculo evita desbordamientos
        // y mantiene acotado el tiempo al cargar un nivel alto desde el guardado.
        this.expParaSiguienteNivel = 50;
        for (int i = 1; i < this.nivel && this.expParaSiguienteNivel < Integer.MAX_VALUE; i++) {
            this.expParaSiguienteNivel = (int) Math.min(Integer.MAX_VALUE,
                this.expParaSiguienteNivel * 1.5d);
        }
    }

    public void setExperiencia(int experiencia) {
        this.experiencia = experiencia;
    }

    public void setVidaMaxima(int vidaMaxima) {
        this.vidaMaxima = vidaMaxima;
        this.vida = vidaMaxima; // Restaurar vida completa al cargar
    }

    public void setAtaque(int ataque) {
        this.ataque = ataque;
    }

    public void setVelocidad(double velocidad) {
        this.velocidad = velocidad;
        this.velocidadBase = velocidad;
    }

    public void setCooldownReduccion(int cooldownReduccion) {
        this.cooldownReduccion = cooldownReduccion;
        if (this.cooldownReduccion < 0) this.cooldownReduccion = 0;
    }

    // --- Bonificaciones de talentos permanentes ---
    public void setBonusCritico(double prob, int mult) {
        this.bonusCriticoProb = prob;
        this.bonusCriticoMult = mult;
    }

    public void setBonusDash(int cooldownRed, double distBonus) {
        this.bonusDashCooldownRed = cooldownRed;
        this.bonusDashDist = distBonus;
    }

    public void setResistencia(double reduccionDaño, int armadura) {
        this.reduccionDañoTalento = reduccionDaño;
        this.armaduraTalento = armadura;
    }

    public void setBonusVelocidad(double bonus) {
        this.bonusVelocidad = bonus;
    }

    public void setBonoDaño(int bono) {
        this.bonoDaño = bono;
    }

    public void setVidaExtra(int cantidad) {
        this.vidaExtra = cantidad;
        this.vidaMaxima += cantidad;
        this.vida += cantidad;
    }

    // Setters para nuevos talentos (Tier 3-4)
    public void setSangreFriaNivel(int nivel) { this.sangreFriaNivel = Math.max(0, Math.min(5, nivel)); }
    public void setVampiroNivel(int nivel) { this.vampiroNivel = Math.max(0, Math.min(5, nivel)); }
    public void setCaminanteNivel(int nivel) { this.caminanteNivel = Math.max(0, Math.min(1, nivel)); } // Máx 1
    public void setSextaSensacionNivel(int nivel) { this.sextaSensacionNivel = Math.max(0, Math.min(5, nivel)); }
    public void setFuriaBerserkerNivel(int nivel) { this.furiaBerserkerNivel = Math.max(0, Math.min(5, nivel)); }
    public void setEcoVacioNivel(int nivel) { this.ecoVacioNivel = Math.max(0, Math.min(5, nivel)); }
    public void setBendicionDivinaNivel(int nivel) { this.bendicionDivinaNivel = Math.max(0, Math.min(3, nivel)); } // Máx 3
    public void setAvatarCaosNivel(int nivel) { this.avatarCaosNivel = Math.max(0, Math.min(1, nivel)); } // Máx 1

    public double getBonoDaño() { return bonoDaño; }
    public double getVelocidadEfectiva() { return velocidad + bonusVelocidad; }
    public int getVidaExtra() { return vidaExtra; }

    public double getProbabilidadCritico() { return PROBABILIDAD_CRITICO + bonusCriticoProb; }
    public int getMultiplicadorCritico() { return MULTIPLICADOR_CRITICO + bonusCriticoMult; }
    public int getCooldownDashEfectivo() { return Math.max(10, COOLDOWN_DASH - bonusDashCooldownRed); }
    public double getDistanciaDashEfectiva() { return 2.5 * (1.0 + bonusDashDist); }
    public double getReduccionDañoTalento() { return reduccionDañoTalento; }
    public int getArmaduraTalento() { return armaduraTalento; }
    
    // Getters para nuevos talentos (Tier 3-4)
    public int getSangreFriaNivel() { return sangreFriaNivel; }
    public int getVampiroNivel() { return vampiroNivel; }
    public int getCaminanteNivel() { return caminanteNivel; }
    public int getSextaSensacionNivel() { return sextaSensacionNivel; }
    public int getFuriaBerserkerNivel() { return furiaBerserkerNivel; }
    public int getEcoVacioNivel() { return ecoVacioNivel; }
    public int getBendicionDivinaNivel() { return bendicionDivinaNivel; }
    public int getAvatarCaosNivel() { return avatarCaosNivel; }
    public boolean isAvatarCaosActivo() { return avatarCaosActivo; }

    // --- Power-ups ---
    public void aplicarPowerUpVelocidad(float multiplicador, int duracionFrames) {
        velocidad = velocidadBase * multiplicador;
        tickPowerUpVelocidad = duracionFrames;
    }

    public void aplicarPowerUpDaño(float multiplicador, int duracionFrames) {
        // El multiplicador se aplica en ejecutarAtaque(); aquí solo seteamos el temporizador
        tickPowerUpDaño = duracionFrames;
    }

    public void aplicarPowerUpAtaqueRapido(int duracionFrames) {
        tickPowerUpAtaqueRapido = duracionFrames;
    }

    public boolean tienePowerUpVelocidad() { return tickPowerUpVelocidad > 0; }
    public boolean tienePowerUpDaño() { return tickPowerUpDaño > 0; }
    public boolean tienePowerUpAtaqueRapido() { return tickPowerUpAtaqueRapido > 0; }

    public int getTickPowerUpVelocidad() { return tickPowerUpVelocidad; }
    public int getTickPowerUpDaño() { return tickPowerUpDaño; }
    public int getTickPowerUpAtaqueRapido() { return tickPowerUpAtaqueRapido; }

    // --- Emisor de partículas ---
    public EmisorParticulas getEmisorParticulas() { return emisorParticulas; }

    // --- Ataque cargado ---
    public boolean estaAtaqueCargado() { return ataqueCargado; }
    public int getTickCarga() { return tickCarga; }
    public int getTicksCargaMax() { return TICKS_CARGA_MAX; }

    // --- Ataque giratorio ---
    public boolean estaAtaqueGiratorio() { return tickAtaqueGiratorio > 0; }
    public int getTickAtaqueGiratorio() { return tickAtaqueGiratorio; }
    public int getCooldownAtaqueGiratorio() { return COOLDOWN_ATAQUE_GIRATORIO; }
    public int getRangoAtaqueGiratorio() { return RANGO_ATAQUE_GIRATORIO; }

    @Override
    public void renderizar(Pantalla pantalla) {
        // Durante invencibilidad, parpadeo suave usando tiempo (no frame counter)
        if (tickInvencibilidad > 0) {
            long tiempo = pantalla.getTiempoAnimacion();
            // Parpadeo a ~15Hz (cada ~4 frames a 60 FPS) usando seno para suavidad
            if (Math.sin(tiempo * 0.4) > 0) {
                return; // Saltar dibujo para efecto de parpadeo
            }
        }

        // Flash blanco al recibir daño (overlay sobre el sprite)
        if (tickFlashDanio > 0) {
            float alpha = 0.5f * (tickFlashDanio / (float) DURACION_FLASH_DANIO);
            pantalla.dibujarRectangulo((int)x, (int)y, ancho, alto, 0xFFFFFFFF | ((int)(alpha * 255) << 24));
        }

        // Bobbing y respiración basados en TIEMPO REAL (no frames discretos)
        int offsetY = 0;
        if (tickAtaque == 0 && tickAtaqueGiratorio == 0) {
            long tiempo = pantalla.getTiempoAnimacion();
            if (moviendose) {
                // Bobbing al caminar: más pronunciado, ~8 ciclos/segundo, 3 píxeles
                offsetY = (int) (Math.sin(tiempo * 0.83) * 3.0);
            } else {
                // Respiración idle: sutil, ~3 ciclos/segundo, 1 píxel
                offsetY = (int) (Math.sin(tiempo * 0.5) * 1.0);
            }
        }

        // Aplicar offset temporalmente para el bobbing
        double yOriginal = y;
        y += offsetY;
        super.renderizar(pantalla);
        y = yOriginal;
    }

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        // Durante invencibilidad, parpadeo suave usando tiempo
        if (tickInvencibilidad > 0) {
            long tiempo = pantalla.getTiempoAnimacion();
            if (Math.sin(tiempo * 0.4) > 0) {
                return; // Saltar dibujo para efecto de parpadeo
            }
        }

        // Flash blanco al recibir daño (overlay sobre el sprite, espacio de mundo)
        if (tickFlashDanio > 0) {
            float alpha = 0.5f * (tickFlashDanio / (float) DURACION_FLASH_DANIO);
            int colorFlash = 0xFF000000 | ((int)(alpha * 255) << 24) | 0xFFFFFF;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect((int)x, (int)y, ancho, alto, colorFlash, colorFlash)
                .build());
        }

        // Bobbing y respiración basados en TIEMPO REAL
        int offsetY = 0;
        if (tickAtaque == 0 && tickAtaqueGiratorio == 0) {
            long tiempo = pantalla.getTiempoAnimacion();
            if (moviendose) {
                // Bobbing al caminar: más pronunciado, ~8 ciclos/segundo, 3 píxeles
                offsetY = (int) (Math.sin(tiempo * 0.83) * 3.0);
            } else {
                // Respiración idle: sutil, ~3 ciclos/segundo, 1 píxel
                offsetY = (int) (Math.sin(tiempo * 0.5) * 1.0);
            }
        }

        // --- Estelas de dash (dibujadas detrás del jugador) ---
        // FIX: Estela muy sutil, solo 3 puntos, alpha muy bajo para evitar "raya cian" en pantalla
        if (dashActivo && !historialDash.isEmpty() && Sprite.estela != null) {
            BufferedImage imgEstela = Sprite.estela.getImagen();
            if (imgEstela != null) {
                int i = 0;
                int maxHist = Math.min(historialDash.size(), 3); // Reducido a 3 puntos máximo
                for (double[] pos : historialDash) {
                    if (i >= maxHist) break;
                    // Alpha muy bajo y decreciente: casi invisible, solo sugerencia de movimiento
                    float alpha = 0.08f + (0.12f * i / Math.max(1, maxHist - 1));
                    int estelaX = (int) pos[0] + ancho / 2 - Sprite.estela.lado / 2;
                    int estelaY = (int) pos[1] + alto / 2 - Sprite.estela.lado / 2;
                    // Solo dibujar si las coordenadas son válidas (evitar basura)
                    int screenW = Juego.getAncho();
                    int screenH = Juego.getAlto();
                    if (estelaX > -100 && estelaX < screenW + 100 &&
                        estelaY > -100 && estelaY < screenH + 100) {
                        rs.entidades.add(new RenderState.EntitySnapshot(
                            estelaX, estelaY, Sprite.estela.lado, Sprite.estela.lado,
                            imgEstela, alpha, false
                        ));
                    }
                    i++;
                }
            }
        }

        // Sprite a usar (ataque direccional o normal)
        Sprite spriteAUsar = sprite;
        if (tickAnimAtaque > 0) {
            switch (direccionAtaque) {
                case 0: spriteAUsar = Sprite.jugadorAtacandoAbajo; break;
                case 1: spriteAUsar = Sprite.jugadorAtacandoIzquierda; break;
                case 2: spriteAUsar = Sprite.jugadorAtacandoDerecha; break;
                case 3: spriteAUsar = Sprite.jugadorAtacandoArriba; break;
                default: spriteAUsar = Sprite.jugadorAtacandoDerecha; break;
            }
        }

        // --- Ataque giratorio: círculo visual alrededor del jugador ---
        if (tickAtaqueGiratorio > 0 && Sprite.ataqueCargadoSprite != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            BufferedImage imgGiratorio = Sprite.ataqueCargadoSprite.getImagen();
            if (imgGiratorio != null) {
                int numSegmentos = 12;
                double radio = RANGO_ATAQUE_GIRATORIO;
                long tiempo = pantalla.getTiempoAnimacion();
                float alphaGiratorio = 0.4f + 0.3f * (float) Math.sin(tiempo * 0.2);
                for (int i = 0; i < numSegmentos; i++) {
                    double angulo = (Math.PI * 2 * i) / numSegmentos + (tiempo * 0.05);
                    int gx = (int) (cx + Math.cos(angulo) * radio - Sprite.ataqueCargadoSprite.lado / 2.0);
                    int gy = (int) (cy + Math.sin(angulo) * radio - Sprite.ataqueCargadoSprite.lado / 2.0);
                    rs.entidades.add(new RenderState.EntitySnapshot(
                        gx, gy, Sprite.ataqueCargadoSprite.lado, Sprite.ataqueCargadoSprite.lado,
                        imgGiratorio, alphaGiratorio, false
                    ));
                }
            }
        }

        if (spriteAUsar != null) {
            BufferedImage img = spriteAUsar.getImagen();
            if (img != null) {
                // Squash & stretch: deformación anclada al pie del sprite
                int anchoDibujo = ancho;
                int altoDibujo = alto;
                int ajusteX = 0;
                int ajusteY = 0;
                if (squash > 0f) {
                    float factor = squash * 0.18f;
                    if (squashDir > 0) {
                        anchoDibujo = Math.round(ancho * (1f + factor));
                        altoDibujo = Math.round(alto * (1f - factor * 0.8f));
                    } else {
                        anchoDibujo = Math.round(ancho * (1f - factor * 0.7f));
                        altoDibujo = Math.round(alto * (1f + factor));
                    }
                    ajusteX = (ancho - anchoDibujo) / 2;
                    ajusteY = alto - altoDibujo;
                }
                rs.entidades.add(new RenderState.EntitySnapshot(
                    (int)x + ajusteX, (int)y + offsetY + ajusteY, anchoDibujo, altoDibujo, img, 1.0f, false
                ));
            }
        }
    }

}