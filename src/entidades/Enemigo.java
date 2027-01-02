package entidades;

import graficos.Animation;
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

public class Enemigo extends Entidad {
    private int vida;
    private int vidaMaxima;
    private int ataque;
    private int recompensaExp;
    private int tickIA = 0;
    private double velObjetivoX = 0;
    private double velObjetivoY = 0;
    private int tickAtaque = 0;
    private final int COOLDOWN_ATAQUE = 60; // 1 segundo entre golpes al jugador
    private Jugador objetivo;
    private Nivel nivelRef;

    // Emisor de partículas (pool reutilizable)
    private EmisorParticulas emisorParticulas;

    // Tipo de enemigo
    public enum TipoEnemigo {
        SLIME_VERDE(30, 5, 20, 1.0, 0x00FF00, false),
        SLIME_ROJO(60, 10, 50, 0.8, 0xFF0000, false),
        SLIME_NEGRO(40, 8, 35, 1.4, 0x222222, false),
        SLIME_AZUL(20, 3, 15, 2.0, 0x00AAFF, false),   // Rápido, poca vida
        SLIME_GRIS(80, 12, 60, 0.6, 0x888888, false),  // Tanque, mucha vida
        SLIME_DORADO(35, 5, 40, 1.8, 0xFFD700, false), // Dorado, raro, da muchas monedas
        ARQUERO(25, 8, 30, 0.7, 0x0088FF, false),       // Arquero a distancia, dispara flechas
        VENENOSO(45, 7, 35, 1.2, 0x00AA00, false),      // Venenoso, deja gotas de veneno al morir
        EXPLOSIVO(50, 6, 30, 1.0, 0xAA0000, false),     // Explosivo, explota al morir dañando alrededor
        ESPECTRO(35, 12, 40, 1.5, 0xAA00AA, false),     // Espectro, atraviesa paredes, translúcido
        SILVANO(40, 9, 35, 1.1, 0x4CAF50, false),       // Silvano, se cura en césped
        BERSERKER(50, 15, 45, 1.8, 0x8B0000, false),     // Berserker, rápido y alto daño
        INVOCADOR(35, 8, 40, 0.9, 0x4B0082, false),      // Invocador, invoca séquitos de slimes
        TANQUE_PESADO(120, 8, 50, 0.5, 0x444444, false), // Tanque pesado, mucha vida, lento
        ESQUELETO(35, 12, 45, 1.1, 0xFFFFFF, false),     // Esqueleto: huesos, ataque a distancia, delgado
        ZOMBIE(70, 10, 35, 0.7, 0x88AA44, false),        // Zombie: lenta, mucha vida, resistente
        MURCIELAGO(25, 8, 30, 1.6, 0x442244, false),      // Murciélago: volador, rápido, atraviesa paredes
        
        // === NUEVOS TIPOS DE ENEMIGOS ===
        GOLEM_PIEDRA(150, 18, 80, 0.4, 0x999999, false),    // Gólem: muy lento, inmune knockback, roca
        NIGROMANTE(60, 10, 60, 0.8, 0x440044, false),       // Nigromante: invoca esqueletos, magia oscura
        ELEMENTAL_FUEGO(50, 14, 55, 1.3, 0xFF6600, false),  // Elemental fuego: rápido, deja estela fuego
        ELEMENTAL_HIELO(55, 12, 55, 0.9, 0x00CCFF, false),  // Elemental hielo: ralentiza, proyectiles hielo
        MIMIC(80, 20, 100, 0.5, 0x8B4513, false),           // Mimic: disfrazado de cofre, emboscada
        CABALLERO_CAIDO(90, 16, 70, 0.6, 0x663300, false),  // Caballero caído: armadura, contraataque
        ALMA_PENADA(40, 15, 50, 1.4, 0xCCCCFF, false),      // Alma en pena: atraviesa paredes, drena vida
        CENTINELA(70, 12, 65, 0.8, 0x555555, false),        // Centinela: torreta, dispara láser
        
        JEFE(300, 25, 200, 1.2, 0xAA00AA, true);       // Jefe final con múltiples fases

        public final int vida;
        public final int ataque;
        public final int recompensaExp;
        public final double velocidad;
        public final int color;
        public final boolean esJefe;

        TipoEnemigo(int vida, int ataque, int recompensaExp, double velocidad, int color, boolean esJefe) {
            this.vida = vida;
            this.ataque = ataque;
            this.recompensaExp = recompensaExp;
            this.velocidad = velocidad;
            this.color = color;
            this.esJefe = esJefe;
        }
    }

    private TipoEnemigo tipo;
    private boolean esJefe;
    private int faseActual = 1; // Fase actual del jefe (1, 2 o 3)
    private int faseVidaUmbral1 = 0; // Umbral de vida para fase 2 (60%)
    private int faseVidaUmbral2 = 0; // Umbral de vida para fase 3 (30%)
    private int tickDisparoFase2 = 0; // Cooldown de disparo en fase 2 del jefe
    private int tickInvocarSiguientes = 0; // Cooldown para invocar séquitos en fase 3
    private int tickInvocar = 0; // Cooldown de invocación para INVOCADOR
    private boolean puedeAtravesarParedes = false; // ESPECTRO puede atravesar paredes
    private boolean seCuraEnCesped = false; // SILVANO se cura en césped
    private int tickCuracion = 0; // Cooldown de curación para SILVANO
    // Fases del jefe - estados de ataque especiales
    private int tickDashJefe = 0; // Cooldown de dash del jefe (fase 2+)
    private int tickAtaqueCircular = 0; // Cooldown de disparo circular (fase 3)
    private boolean enFaseTransicion = false; // Si el jefe está en transición de fase
    private int tickTransicion = 0; // Duración de la transición visual
    private boolean puedeVolar = false; // MURCIELAGO puede volar sobre paredes y obstáculos
    private boolean ataqueADistancia = false; // ESQUELETO puede disparar proyectiles

    // Estado de movimiento suave
    private double velX = 0, velY = 0;
    private boolean moviendose = false;
    private double velocidadBase; // Velocidad base del tipo de enemigo (no final para permitir cambios por fase)
    private double knockbackX = 0, knockbackY = 0; // Retroceso al recibir golpe
    private int tickKnockback = 0; // Cuántos frames dura el knockback
    private int tickCooldownDisparo = 0; // Cooldown de disparo para arqueros
    // Flash blanco al recibir daño
    private int tickFlashDanio = 0;
    private final int DURACION_FLASH_DANIO = 6;

    public Enemigo(double x, double y, Sprite sprite, TipoEnemigo tipo, Jugador objetivo, Nivel nivelRef) {
        super(x, y, sprite);
        this.tipo = tipo;
        this.esJefe = tipo.esJefe;
        this.vida = tipo.vida;
        this.vidaMaxima = tipo.vida;
        this.ataque = tipo.ataque;
        this.recompensaExp = tipo.recompensaExp;
        this.velocidadBase = tipo.velocidad;
        this.objetivo = objetivo;
        this.nivelRef = nivelRef;
        
        // Ajustar tamaño para jefe
        if (esJefe) {
            this.ancho = 48;
            this.alto = 48;
            this.faseActual = 1;
            this.faseVidaUmbral1 = (int) (vidaMaxima * 0.6); // Fase 2 al 60% de vida
            this.faseVidaUmbral2 = (int) (vidaMaxima * 0.3); // Fase 3 al 30% de vida
            Juego.getAudio().reproducir(AudioManager.SFX_JEFE);
        }

        // Habilidades especiales por tipo
        this.puedeAtravesarParedes = (tipo == TipoEnemigo.ESPECTRO || tipo == TipoEnemigo.ALMA_PENADA);
        this.seCuraEnCesped = (tipo == TipoEnemigo.SILVANO);
        this.puedeVolar = (tipo == TipoEnemigo.MURCIELAGO || tipo == TipoEnemigo.ELEMENTAL_FUEGO || tipo == TipoEnemigo.ELEMENTAL_HIELO);
        this.ataqueADistancia = (tipo == TipoEnemigo.ESQUELETO || tipo == TipoEnemigo.ARQUERO || tipo == TipoEnemigo.CENTINELA);
        
        // Nuevas habilidades
        this.inmuneKnockback = (tipo == TipoEnemigo.GOLEM_PIEDRA || tipo == TipoEnemigo.TANQUE_PESADO);
        this.invocaEsqueletos = (tipo == TipoEnemigo.NIGROMANTE);
        this.dejaEstelaFuego = (tipo == TipoEnemigo.ELEMENTAL_FUEGO);
        this.ralentizaGolpe = (tipo == TipoEnemigo.ELEMENTAL_HIELO);
        this.esMimic = (tipo == TipoEnemigo.MIMIC);
        this.mimicRevelado = false;
        this.contraataca = (tipo == TipoEnemigo.CABALLERO_CAIDO);
        this.drenaVida = (tipo == TipoEnemigo.ALMA_PENADA);
        this.esTorreta = (tipo == TipoEnemigo.CENTINELA);
        
        // Tamaños especiales
        if (tipo == TipoEnemigo.GOLEM_PIEDRA || tipo == TipoEnemigo.TANQUE_PESADO) {
            this.ancho = 40;
            this.alto = 40;
        } else if (tipo == TipoEnemigo.MIMIC) {
            this.ancho = 32;
            this.alto = 32;
        }

        // Asignar animación de sprite según tipo de enemigo
        this.animacion = crearAnimacionEnemigo(tipo, sprite);
    }
    
    // Nuevos campos para habilidades especiales
    private boolean inmuneKnockback = false;
    private boolean invocaEsqueletos = false;
    private int tickInvocacionNigromante = 0;
    private boolean dejaEstelaFuego = false;
    private boolean ralentizaGolpe = false;
    private boolean esMimic = false;
    private boolean mimicRevelado = false;
    private boolean contraataca = false;
    private boolean drenaVida = false;
    private boolean esTorreta = false;
    private int tickDisparoCentinela = 0;

    public void setEmisorParticulas(EmisorParticulas emisor) {
        this.emisorParticulas = emisor;
    }

    // Constructor legacy para compatibilidad
    public Enemigo(double x, double y, Sprite sprite, int vida, int ataque, int recompensaExp, Jugador objetivo, Nivel nivelRef) {
        super(x, y, sprite);
        this.tipo = TipoEnemigo.SLIME_VERDE;
        this.esJefe = false;
        this.vida = vida;
        this.vidaMaxima = vida;
        this.ataque = ataque;
        this.recompensaExp = recompensaExp;
        this.velocidadBase = TipoEnemigo.SLIME_VERDE.velocidad;
        this.objetivo = objetivo;
        this.nivelRef = nivelRef;
    }

    @Override
    public void actualizar() {
        if (objetivo == null || objetivo.estaEliminado()) return;

        tickIA++;
        tickAtaque++;
        tickCuracion++;
        if (tickFlashDanio > 0) tickFlashDanio--;

        // --- Jefe: transiciones de fase ---
        if (esJefe) {
            actualizarFaseJefe();
        }

        // IA: perseguir al jugador con movimiento suave (aceleración/desaceleración).
        // La velocidad objetivo se conserva entre ticks de IA: antes se reseteaba a 0
        // cada tick, por lo que el enemigo solo recibía un impulso cada 5-10 ticks y
        // avanzaba ~2-3 px/s en lugar de su velocidad real.
        moviendose = false;

        // Los enemigos siempre persiguen al jugador (antes el rango de 220 px era
        // menor que la distancia mínima de spawn de 8 tiles = 256 px, así que muchos
        // enemigos se quedaban quietos en su punto de aparición toda la oleada).
        // El jefe usa IA más frecuente y un rango aún mayor en fases 2 y 3.
        int rangoDeteccion = 10000;
        int tickIAFrecuencia = esJefe ? 5 : 10;

        // Fase 2 y 3 del jefe: IA más frecuente
        if (esJefe && faseActual >= 2) {
            tickIAFrecuencia = 3;
        }

        // Si hay knockback activo, priorizarlo sobre la IA (excepto TANQUE_PESADO que gestiona su propio knockback)
        if (tickKnockback > 0 && tipo != TipoEnemigo.TANQUE_PESADO) {
            tickKnockback--;
            x += knockbackX;
            y += knockbackY;
            knockbackX *= 0.85; // Fricción del knockback
            knockbackY *= 0.85;
            if (tickKnockback == 0) {
                knockbackX = 0;
                knockbackY = 0;
            }
        } else {
            if (tickIA >= tickIAFrecuencia) {
                tickIA = 0;

                double dx = objetivo.getX() - x;
                double dy = objetivo.getY() - y;
                double dist = Math.sqrt(dx * dx + dy * dy);

                if (dist > 0 && dist < rangoDeteccion) {
                    velObjetivoX = (dx / dist) * velocidadBase;
                    velObjetivoY = (dy / dist) * velocidadBase;
                } else {
                    velObjetivoX = 0;
                    velObjetivoY = 0;
                }
            }

            // Interpolar velocidad actual hacia la objetivo cada tick (suavizado)
            velX += (velObjetivoX - velX) * 0.3;
            velY += (velObjetivoY - velY) * 0.3;
            
            // Evitar paredes/estructuras sólidas (separación de tiles) - MEJORADO
            if (nivelRef != null && !puedeAtravesarParedes && !puedeVolar) {
                double nextX = x + velX;
                double nextY = y + velY;
                int tileSize = Nivel.LADO_TILE;
                
                // Verificar colisión con tiles sólidos en las esquinas del hitbox
                int left = (int)((nextX) / tileSize);
                int right = (int)((nextX + ancho - 1) / tileSize);
                int top = (int)((nextY) / tileSize);
                int bottom = (int)((nextY + alto - 1) / tileSize);
                
                boolean colX = false, colY = false;
                
                // Check horizontal collision
                if (velX != 0) {
                    int checkX = velX > 0 ? right : left;
                    if (checkX >= 0 && checkX < nivelRef.getAncho()) {
                        if (nivelRef.esTileSolido(checkX, top) || nivelRef.esTileSolido(checkX, bottom)) {
                            colX = true;
                        }
                    }
                }
                
                // Check vertical collision
                if (velY != 0) {
                    int checkY = velY > 0 ? bottom : top;
                    if (checkY >= 0 && checkY < nivelRef.getAlto()) {
                        if (nivelRef.esTileSolido(left, checkY) || nivelRef.esTileSolido(right, checkY)) {
                            colY = true;
                        }
                    }
                }
                
                // Deslizar a lo largo de la pared (solo cancelar el eje que choca)
                if (colX) { velX = 0; }
                if (colY) { velY = 0; }
                
                // FIX: Separación activa - empujar fuera del muro si está dentro
                // Verificar posición ACTUAL también (no solo la siguiente)
                int curLeft = (int)(x / tileSize);
                int curRight = (int)((x + ancho - 1) / tileSize);
                int curTop = (int)(y / tileSize);
                int curBottom = (int)((y + alto - 1) / tileSize);
                
                boolean insideWall = false;
                double pushX = 0, pushY = 0;
                
                // Comprobar si el enemigo está DENTRO de un tile sólido
                for (int tx = curLeft; tx <= curRight; tx++) {
                    for (int ty = curTop; ty <= curBottom; ty++) {
                        if (tx >= 0 && tx < nivelRef.getAncho() && ty >= 0 && ty < nivelRef.getAlto()) {
                            if (nivelRef.esTileSolido(tx, ty)) {
                                insideWall = true;
                                // Calcular dirección de empuje hacia el centro del tile libre más cercano
                                double tileCenterX = tx * tileSize + tileSize / 2.0;
                                double tileCenterY = ty * tileSize + tileSize / 2.0;
                                double enemyCenterX = x + ancho / 2.0;
                                double enemyCenterY = y + alto / 2.0;
                                double dx = enemyCenterX - tileCenterX;
                                double dy = enemyCenterY - tileCenterY;
                                double dist = Math.sqrt(dx * dx + dy * dy);
                                if (dist > 0) {
                                    pushX += dx / dist * 2.0; // Fuerza de empuje
                                    pushY += dy / dist * 2.0;
                                }
                            }
                        }
                    }
                }
                
                // Aplicar empuje si está dentro de un muro
                if (insideWall) {
                    x += pushX;
                    y += pushY;
                }
                
                // Si ambos bloqueados en la siguiente posición, intentar empujar hacia afuera
                if (colX && colY) {
                    int cx = (int)(x / tileSize);
                    int cy = (int)(y / tileSize);
                    if (cx > 0 && cx < nivelRef.getAncho() - 1 && cy > 0 && cy < nivelRef.getAlto() - 1) {
                        // Buscar dirección libre más cercana
                        double bestDist = Double.MAX_VALUE;
                        double bestPushX = 0, bestPushY = 0;
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                if (dx == 0 && dy == 0) continue;
                                int nx = cx + dx;
                                int ny = cy + dy;
                                if (nx >= 0 && nx < nivelRef.getAncho() && ny >= 0 && ny < nivelRef.getAlto()) {
                                    if (!nivelRef.esTileSolido(nx, ny)) {
                                        double dist = dx * dx + dy * dy;
                                        if (dist < bestDist) {
                                            bestDist = dist;
                                            bestPushX = dx * 2.0;
                                            bestPushY = dy * 2.0;
                                        }
                                    }
                                }
                            }
                        }
                        if (bestDist < Double.MAX_VALUE) {
                            x += bestPushX;
                            y += bestPushY;
                        }
                    }
                }
            }
            
            x += velX;
            y += velY;
            if (Math.abs(velX) > 0.05 || Math.abs(velY) > 0.05) {
                moviendose = true;
            }
        }

        // SILVANO: se cura lentamente cuando está en césped
        if (seCuraEnCesped && vida < vidaMaxima && tickCuracion >= 180) {
            tickCuracion = 0;
            if (nivelRef != null) {
                int tileX = (int) (x / Nivel.LADO_TILE);
                int tileY = (int) (y / Nivel.LADO_TILE);
                if (nivelRef.getTile(tileX, tileY) == Nivel.TILE_CESPED) {
                    vida = Math.min(vidaMaxima, vida + 1);
                }
            }
        }

        // BERSERKER: velocidad de ataque más rápida (cooldown reducido) y dash ocasional
        if (tipo == TipoEnemigo.BERSERKER && tickAtaque % 20 == 0 && tickKnockback == 0) {
            // Cada 20 ticks hace un pequeño impulso hacia el jugador (dash corto)
            double dx = objetivo.getX() - x;
            double dy = objetivo.getY() - y;
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist > 0 && dist < 120) {
                knockbackX = (dx / dist) * 4.0;
                knockbackY = (dy / dist) * 4.0;
                tickKnockback = 6;
            }
        }

        // INVOCADOR: invoca 1-2 slimes verdes alrededor cada ~4 segundos
        if (tipo == TipoEnemigo.INVOCADOR && tickInvocar >= 240 && nivelRef != null
                && nivelRef.getEnemigos().size() < nivelRef.getEnemigosMaximosOleada()) {
            tickInvocar = 0;
            invocarSecuacesInvocador();
        }
        if (tipo == TipoEnemigo.INVOCADOR) tickInvocar++;

        // TANQUE_PESADO: resiste más el knockback (duración menor)
        if (tipo == TipoEnemigo.TANQUE_PESADO && tickKnockback > 0) {
            tickKnockback--;
            if (tickKnockback == 0) { knockbackX = 0; knockbackY = 0; }
        }

        // GOLEM_PIEDRA: inmune a knockback, deja estela de roca
        if (tipo == TipoEnemigo.GOLEM_PIEDRA) {
            if (tickKnockback > 0) { tickKnockback = 0; knockbackX = 0; knockbackY = 0; }
            if (moviendose && tickIA % 10 == 0 && emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirPolvo((float)cx, (float)cy, 20, 20, 2);
            }
        }

        // NIGROMANTE: invoca esqueletos cada ~5 segundos
        if (tipo == TipoEnemigo.NIGROMANTE) {
            tickInvocacionNigromante++;
            if (tickInvocacionNigromante >= 300 && nivelRef != null
                    && nivelRef.getEnemigos().size() < nivelRef.getEnemigosMaximosOleada()) {
                tickInvocacionNigromante = 0;
                invocarEsqueleto();
            }
        }

        // ELEMENTAL_FUEGO: deja estela de fuego, partículas de fuego al moverse
        if (tipo == TipoEnemigo.ELEMENTAL_FUEGO) {
            if (moviendose && emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirFuego((float)cx, (float)cy, 3);
            }
            // Inmune a fuego/lava
        }

        // ELEMENTAL_HIELO: ralentiza al jugador al golpear
        if (tipo == TipoEnemigo.ELEMENTAL_HIELO) {
            if (emisorParticulas != null && tickIA % 15 == 0) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirNieve((float)cx, (float)cy, 20, 20, 2);
            }
        }

        // MIMIC: se revela cuando el jugador está cerca
        if (tipo == TipoEnemigo.MIMIC) {
            if (!mimicRevelado && objetivo != null) {
                double dx = objetivo.getX() - x;
                double dy = objetivo.getY() - y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist < 80) { // Radio de detección
                    mimicRevelado = true;
                    // Cambiar sprite a forma real
                    this.sprite = Sprite.enemigoMimic != null ? Sprite.enemigoMimic : Sprite.enemigo;
                    // Sorpresa: burst de partículas
                    if (emisorParticulas != null) {
                        double cx = x + ancho / 2.0;
                        double cy = y + alto / 2.0;
                        emisorParticulas.emitirImpacto((float)cx, (float)cy, 15);
                        Juego.getAudio().reproducir(AudioManager.SFX_JEFE);
                    }
                }
            }
            if (!mimicRevelado) {
                velX = 0; velY = 0; // Quieto hasta revelarse
                return; // Saltar IA normal
            }
        }

        // CABALLERO_CAIDO: contraataque al recibir daño
        // (se maneja en recibirDanio)

        // ALMA_PENADA: atraviesa paredes, drena vida al contacto
        if (tipo == TipoEnemigo.ALMA_PENADA) {
            this.puedeAtravesarParedes = true;
            if (colisiona(objetivo) && tickAtaque >= COOLDOWN_ATAQUE) {
                objetivo.recibirDanio(ataque);
                // Drenar vida: curarse a sí mismo
                vida = Math.min(vidaMaxima, vida + 3);
                if (emisorParticulas != null) {
                    double cx = x + ancho / 2.0;
                    double cy = y + alto / 2.0;
                    emisorParticulas.emitirMagia((float)cx, (float)cy, 5);
                }
                tickAtaque = 0;
            }
        }

        // CENTINELA: torreta estática que dispara láser
        if (tipo == TipoEnemigo.CENTINELA) {
            velX = 0; velY = 0; // No se mueve
            tickDisparoCentinela++;
            if (tickDisparoCentinela >= 120 && objetivo != null && nivelRef != null) { // Cada 2 seg
                tickDisparoCentinela = 0;
                dispararLaserCentinela();
            }
        }

        // Daño al jugador por contacto (con cooldown)
        if (colisiona(objetivo) && tickAtaque >= COOLDOWN_ATAQUE) {
            objetivo.recibirDanio(ataque);
            tickAtaque = 0;
            // Generar partículas de impacto (más partículas para jefe)
            int particulasImpacto = esJefe ? 10 : 4;
            if (emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirImpacto((float)cx, (float)cy, particulasImpacto);
            } else if (nivelRef != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                for (int i = 0; i < particulasImpacto; i++) {
                    double angulo = Math.random() * Math.PI * 2;
                    double vel = 0.5 + Math.random() * 1.0;
                    Particula p = new Particula(cx, cy, 0xFFFFFF);
                    p.velocidadX = Math.cos(angulo) * vel;
                    p.velocidadY = Math.sin(angulo) * vel;
                    nivelRef.agregarEntidad(p);
                }
            }
        }
        actualizarAnimacion();
    }

    /**
     * Gestiona las fases del jefe: cambia comportamiento según % de vida restante.
     * Fase 1 (100%-60%): Movimiento normal, ataque por contacto, salto ocasional.
     * Fase 2 (60%-30%): Más rápido, dispara proyectiles, dash, invoca élites, aura naranja.
     * Fase 3 (30%-0%): Muy rápido, disparo circular 8 dirs, invoca frecuente, aura roja, teletransporte.
     */
    private void actualizarFaseJefe() {
        int nuevaFase = faseActual;
        if (vida <= faseVidaUmbral2 && faseActual < 3) {
            nuevaFase = 3;
        } else if (vida <= faseVidaUmbral1 && faseActual < 2) {
            nuevaFase = 2;
        }

        if (nuevaFase != faseActual) {
            int faseAnterior = faseActual;
            faseActual = nuevaFase;
            enFaseTransicion = true;
            tickTransicion = 90; // 1.5 segundos de transición visual más dramática
            System.out.println("=== JEFE FASE " + faseActual + " ===");
            
            // Onda expansiva masiva + sacudida fuerte al cambiar de fase
            double jcx = x + ancho / 2.0;
            double jcy = y + alto / 2.0;
            OndasImpacto.ondaJefe(jcx, jcy);
            
            if (emisorParticulas != null) {
                // Efectos específicos por fase
                switch (faseActual) {
                    case 2: // FASE 2: FURIA - Naranja/Fuego
                        emisorParticulas.emitirOndaParticulas((float) jcx, (float) jcy, 40);
                        emisorParticulas.emitirFuego((float) jcx, (float) jcy, 35);
                        emisorParticulas.emitirMagia((float) jcx, (float) jcy, 20);
                        // Anillo de fuego expansivo
                        for (int i = 0; i < 16; i++) {
                            double ang = (Math.PI * 2 * i) / 16;
                            float vx = (float)(Math.cos(ang) * 8);
                            float vy = (float)(Math.sin(ang) * 8);
                            emisorParticulas.emitirFuego((float)jcx, (float)jcy, 1);
                        }
                        break;
                    case 3: // FASE 3: IRA - Rojo/Sangre + Teletransporte
                        emisorParticulas.emitirOndaParticulas((float) jcx, (float) jcy, 50);
                        emisorParticulas.emitirFuego((float) jcx, (float) jcy, 40);
                        emisorParticulas.emitirSangre((float) jcx, (float) jcy, 30);
                        emisorParticulas.emitirMagia((float) jcx, (float) jcy, 25);
                        // Explosión de runas
                        for (int i = 0; i < 24; i++) {
                            double ang = (Math.PI * 2 * i) / 24;
                            float vx = (float)(Math.cos(ang) * 10);
                            float vy = (float)(Math.sin(ang) * 10);
                            emisorParticulas.emitirMagia((float)jcx, (float)jcy, 1);
                        }
                        break;
                }
            }
            
            Pantalla pantalla = Juego.getPantalla();
            if (pantalla != null) {
                pantalla.activarShake(faseActual == 3 ? 30 : 20, faseActual == 3 ? 15f : 12f);
            }
            Juego.getAudio().reproducir(AudioManager.SFX_JEFE);
            
            // Aumentar stats en fases posteriores
            if (faseActual == 2) {
                velocidadBase = tipo.velocidad * 1.5;
                ataque = (int)(tipo.ataque * 1.3);
            } else if (faseActual == 3) {
                velocidadBase = tipo.velocidad * 2.0;
                ataque = (int)(tipo.ataque * 1.6);
                // Regeneración de vida en fase 3
                tickCuracion = -180; // Empezar a curarse pronto
            }
        }

        // Manejar transición de fase (contador regresivo con efectos visuales)
        if (enFaseTransicion) {
            tickTransicion--;
            // Efectos durante la transición
            if (tickTransicion % 10 == 0 && emisorParticulas != null) {
                double jcx = x + ancho / 2.0;
                double jcy = y + alto / 2.0;
                emisorParticulas.emitirFuego((float)jcx, (float)jcy, 3);
                emisorParticulas.emitirMagia((float)jcx, (float)jcy, 2);
            }
            if (tickTransicion <= 0) {
                enFaseTransicion = false;
                // Flash final al terminar transición
                if (emisorParticulas != null) {
                    double jcx = x + ancho / 2.0;
                    double jcy = y + alto / 2.0;
                    emisorParticulas.emitirOndaParticulas((float)jcx, (float)jcy, 20);
                }
            }
        }

        // EFECTOS PASIVOS POR FASE (activos continuamente)
        if (emisorParticulas != null) {
            double jcx = x + ancho / 2.0;
            double jcy = y + alto / 2.0;
            
            switch (faseActual) {
                case 2: // FASE 2: Aura de fuego constante
                    if (tickIA % 8 == 0) {
                        emisorParticulas.emitirFuego((float)jcx, (float)jcy, 2);
                        // Chispas naranjas alrededor
                        double ang = Math.random() * Math.PI * 2;
                        float vx = (float)(Math.cos(ang) * 3);
                        float vy = (float)(Math.sin(ang) * 3);
                        emisorParticulas.emitirMagia((float)jcx, (float)jcy, 1);
                    }
                    // Partículas de humo ocasionales
                    if (tickIA % 30 == 0) {
                        emisorParticulas.emitirHumo((float)jcx, (float)jcy, 3);
                    }
                    break;
                case 3: // FASE 3: Aura de sangre + teletransporte visual
                    if (tickIA % 5 == 0) {
                        emisorParticulas.emitirSangre((float)jcx, (float)jcy, 2);
                        // Runas flotantes
                        double ang = Math.random() * Math.PI * 2;
                        float vx = (float)(Math.cos(ang) * 4);
                        float vy = (float)(Math.sin(ang) * 4);
                        emisorParticulas.emitirMagia((float)jcx, (float)jcy, 1);
                    }
                    // Teletransporte visual cada 10 segundos
                    if (tickIA % 600 == 0 && objetivo != null) {
                        teletransportarCercaJugador();
                    }
                    break;
            }
        }

        // Fase 1: salto ocasional hacia el jugador
        if (faseActual == 1 && tickAtaque % 120 == 0 && tickKnockback == 0) {
            saltoHaciaJugador();
        }

        // Fase 2 y 3: jefe dispara proyectiles hacia el jugador
        if (faseActual >= 2) {
            tickDisparoFase2++;
            // Fase 2: cada 1.2s, Fase 3: cada 0.8s
            int cooldownDisparo = (faseActual == 3) ? 50 : 75;
            if (tickDisparoFase2 >= cooldownDisparo) {
                tickDisparoFase2 = 0;
                dispararProyectilJefe();
            }
        }

        // Fase 2: dash ocasional hacia el jugador (embestida)
        if (faseActual == 2 && tickDashJefe > 0) {
            tickDashJefe--;
        }
        if (faseActual == 2 && tickDashJefe == 0 && tickAtaque % 150 == 0 && tickKnockback == 0) {
            dashHaciaJugador();
            tickDashJefe = 150; // 2.5 segundos de cooldown
        }

        // Fase 3: disparo circular en 8 direcciones + teletransporte
        if (faseActual == 3) {
            tickAtaqueCircular++;
            if (tickAtaqueCircular >= 100) { // 1.67 segundos - más agresivo
                tickAtaqueCircular = 0;
                dispararProyectilCircular();
            }

            // Fase 3: invoca élites más frecuentes (no solo slimes)
            tickInvocarSiguientes++;
            if (tickInvocarSiguientes >= 150 && nivelRef != null && nivelRef.getEnemigos().size() < nivelRef.getEnemigosMaximosOleada()) {
                tickInvocarSiguientes = 0;
                invocarElites();
                // Efecto visual de invocación élite
                double icx = x + ancho / 2.0;
                double icy = y + alto / 2.0;
                if (emisorParticulas != null) {
                    emisorParticulas.emitirOndaParticulas((float) icx, (float) icy, 20);
                    emisorParticulas.emitirMagia((float) icx, (float) icy, 15);
                }
                Pantalla pantalla = Juego.getPantalla();
                if (pantalla != null) pantalla.activarShake(10, 6f);
            }
            
            // Regeneración de vida en fase 3 (1 HP cada 3 segundos)
            tickCuracion++;
            if (tickCuracion >= 180) {
                tickCuracion = 0;
                vida = Math.min(vidaMaxima, vida + 2);
                if (emisorParticulas != null) {
                    double cx = x + ancho / 2.0;
                    double cy = y + alto / 2.0;
                    emisorParticulas.emitirCuración((float)cx, (float)cy, 5);
                }
            }
        }
    }

    private void dispararProyectilJefe() {
        if (objetivo == null || nivelRef == null) return;

        double dx = objetivo.getX() + objetivo.getAncho() / 2.0 - (x + ancho / 2.0);
        double dy = objetivo.getY() + objetivo.getAlto() / 2.0 - (y + alto / 2.0);
        double dist = Math.sqrt(dx * dx + dy * dy);

        if (dist > 0 && dist < 500) { // Rango grande del jefe
            dx = (dx / dist);
            dy = (dy / dist);
            int dañoFase = faseActual == 2 ? 10 : 15;
            Proyectil proj = new Proyectil(
                x + ancho / 2.0, y + alto / 2.0,
                dx, dy,
                5.0,           // Velocidad
                dañoFase,      // Daño
                Sprite.proyectilJefe // Orbe compacto; no usar el sprite grande del efecto de carga
            );
            nivelRef.agregarProyectil(proj);
            Juego.getAudio().reproducir(AudioManager.SFX_DISPARO);
        }
    }

    /**
     * Fase 3: Dispara proyectiles en 8 direcciones alrededor del jefe.
     * Crea un patrón de "explosión" que obliga al jugador a moverse.
     */
    private void dispararProyectilCircular() {
        if (objetivo == null || nivelRef == null) return;

        int numProyectiles = 8;
        double anguloBase = Math.random() * Math.PI * 2;
        int dañoFase3 = 8;

        for (int i = 0; i < numProyectiles; i++) {
            double angulo = anguloBase + (Math.PI * 2 * i) / numProyectiles;
            double dx = Math.cos(angulo);
            double dy = Math.sin(angulo);
            Proyectil proj = new Proyectil(
                x + ancho / 2.0, y + alto / 2.0,
                dx, dy,
                4.0,           // Velocidad un poco más lenta
                dañoFase3,     // Daño moderado
                Sprite.proyectilJefe
            );
            nivelRef.agregarProyectil(proj);
        }
        Juego.getAudio().reproducir(AudioManager.SFX_DISPARO);

        // Efecto visual: partículas en el centro al disparar
        double jcx = x + ancho / 2.0;
        double jcy = y + alto / 2.0;
        if (emisorParticulas != null) {
            emisorParticulas.emitirImpacto((float) jcx, (float) jcy, 12);
        }
        Pantalla pantalla = Juego.getPantalla();
        if (pantalla != null) pantalla.activarShake(6, 4f);
    }

    /**
     * Fase 1: El jefe salta hacia la posición del jugador.
     * Aplica knockback breve al aterrizar para dar impacto visual.
     */
    private void saltoHaciaJugador() {
        if (objetivo == null || nivelRef == null) return;

        double dx = objetivo.getX() + objetivo.getAncho() / 2.0 - (x + ancho / 2.0);
        double dy = objetivo.getY() + objetivo.getAlto() / 2.0 - (y + alto / 2.0);
        double dist = Math.sqrt(dx * dx + dy * dy);

        if (dist > 0) {
            dx = (dx / dist) * 6.0;  // Fuerza del salto
            dy = (dy / dist) * 6.0;
            knockbackX = dx;
            knockbackY = dy;
            tickKnockback = 12; // Duración del salto
            Juego.getAudio().reproducir(AudioManager.SFX_DASH);

            // Partículas al iniciar el salto
            double jcx = x + ancho / 2.0;
            double jcy = y + alto / 2.0;
            if (emisorParticulas != null) {
                emisorParticulas.emitirImpacto((float) jcx, (float) jcy, 8);
            }
        }
    }

    /**
     * Fase 2: El jefe hace un dash rápido hacia el jugador (embestida).
     * Más veloz que el salto normal, con knockback fuerte.
     */
    private void dashHaciaJugador() {
        if (objetivo == null || nivelRef == null) return;

        double dx = objetivo.getX() + objetivo.getAncho() / 2.0 - (x + ancho / 2.0);
        double dy = objetivo.getY() + objetivo.getAlto() / 2.0 - (y + alto / 2.0);
        double dist = Math.sqrt(dx * dx + dy * dy);

        if (dist > 0) {
            dx = (dx / dist) * 9.0;  // Fuerza del dash (más rápido que salto)
            dy = (dy / dist) * 9.0;
            knockbackX = dx;
            knockbackY = dy;
            tickKnockback = 10;
            Juego.getAudio().reproducir(AudioManager.SFX_DASH);

            // Partículas al iniciar el dash
            double jcx = x + ancho / 2.0;
            double jcy = y + alto / 2.0;
            if (emisorParticulas != null) {
                emisorParticulas.emitirImpacto((float) jcx, (float) jcy, 15);
            }
            Pantalla pantalla = Juego.getPantalla();
            if (pantalla != null) pantalla.activarShake(10, 6f);
        }
    }

    private void invocarSecuaces() {
        if (nivelRef == null) return;
        // Invocar 1-2 slimes verdes alrededor del jefe
        int numSecuaces = 1 + (int) (Math.random() * 2);
        for (int i = 0; i < numSecuaces; i++) {
            double angulo = Math.random() * Math.PI * 2;
            double dist = 60 + Math.random() * 40;
            double sx = x + Math.cos(angulo) * dist;
            double sy = y + Math.sin(angulo) * dist;
            Enemigo secuaz = new Enemigo(
                sx, sy, Sprite.enemigo, TipoEnemigo.SLIME_VERDE, objetivo, nivelRef
            );
            if (emisorParticulas != null) {
                secuaz.setEmisorParticulas(emisorParticulas);
            }
            nivelRef.agregarEnemigoSecuaz(secuaz);
        }
    }

    /**
     * Jefe Fase 3: Invoca enemigos élite (no solo slimes).
     * Puede invocar: Berserker, Invocador, Tanque Pesado, Espectro, Elementales.
     */
    private void invocarElites() {
        if (nivelRef == null) return;
        // Invocar 1-2 enemigos élite
        int numElites = 1 + (int) (Math.random() * 2);
        TipoEnemigo[] elitesPosibles = {
            TipoEnemigo.BERSERKER, TipoEnemigo.INVOCADOR, 
            TipoEnemigo.TANQUE_PESADO, TipoEnemigo.ESPECTRO,
            TipoEnemigo.ELEMENTAL_FUEGO, TipoEnemigo.ELEMENTAL_HIELO,
            TipoEnemigo.CABALLERO_CAIDO, TipoEnemigo.ALMA_PENADA
        };
        
        for (int i = 0; i < numElites; i++) {
            double angulo = Math.random() * Math.PI * 2;
            double dist = 80 + Math.random() * 50;
            double sx = x + Math.cos(angulo) * dist;
            double sy = y + Math.sin(angulo) * dist;
            
            TipoEnemigo tipoElite = elitesPosibles[(int)(Math.random() * elitesPosibles.length)];
            Sprite spriteElite = obtenerSpriteParaTipo(tipoElite);
            
            Enemigo elite = new Enemigo(
                sx, sy, spriteElite, tipoElite, objetivo, nivelRef
            );
            // Los élites del jefe son más fuertes
            elite.vida = (int)(elite.vida * 1.3);
            elite.vidaMaxima = elite.vida;
            elite.ataque = (int)(elite.ataque * 1.2);
            
            if (emisorParticulas != null) {
                elite.setEmisorParticulas(emisorParticulas);
            }
            nivelRef.agregarEnemigoSecuaz(elite);
        }
        
        // Efecto visual de invocación élite
        if (emisorParticulas != null) {
            double icx = x + ancho / 2.0;
            double icy = y + alto / 2.0;
            emisorParticulas.emitirOndaParticulas((float) icx, (float) icy, 25);
            emisorParticulas.emitirMagia((float) icx, (float) icy, 20);
        }
        Pantalla pantalla = Juego.getPantalla();
        if (pantalla != null) pantalla.activarShake(12, 7f);
        Juego.getAudio().reproducir(AudioManager.SFX_JEFE);
    }

    /**
     * Teletransporta al jefe cerca del jugador (Fase 3).
     * Efecto visual dramático.
     */
    private void teletransportarCercaJugador() {
        if (objetivo == null || nivelRef == null) return;
        
        double jcx = x + ancho / 2.0;
        double jcy = y + alto / 2.0;
        
        // Efecto de salida
        if (emisorParticulas != null) {
            emisorParticulas.emitirOndaParticulas((float)jcx, (float)jcy, 30);
            emisorParticulas.emitirMagia((float)jcx, (float)jcy, 20);
            emisorParticulas.emitirHumo((float)jcx, (float)jcy, 15);
        }
        
        // Calcular posición cerca del jugador (pero no encima)
        double px = objetivo.getX() + objetivo.getAncho() / 2.0;
        double py = objetivo.getY() + objetivo.getAlto() / 2.0;
        double ang = Math.random() * Math.PI * 2;
        double dist = 100 + Math.random() * 80; // 100-180px de distancia
        double nx = px + Math.cos(ang) * dist;
        double ny = py + Math.sin(ang) * dist;
        
        // Asegurar que esté en zona válida
        int tileX = (int)(nx / Nivel.LADO_TILE);
        int tileY = (int)(ny / Nivel.LADO_TILE);
        if (nivelRef != null && tileX >= 0 && tileX < nivelRef.getAncho() && 
            tileY >= 0 && tileY < nivelRef.getAlto() && 
            !nivelRef.esTileSolido(tileX, tileY)) {
            
            // Efecto de entrada
            if (emisorParticulas != null) {
                emisorParticulas.emitirOndaParticulas((float)nx, (float)ny, 30);
                emisorParticulas.emitirMagia((float)nx, (float)ny, 20);
                emisorParticulas.emitirFuego((float)nx, (float)ny, 15);
            }
            
            x = nx - ancho / 2.0;
            y = ny - alto / 2.0;
            
            Pantalla pantalla = Juego.getPantalla();
            if (pantalla != null) pantalla.activarShake(15, 8f);
            Juego.getAudio().reproducir(AudioManager.SFX_DASH);
        }
    }

    private void invocarSecuacesInvocador() {
        if (nivelRef == null) return;
        // Invocar 1 slime verde alrededor del invocador
        double angulo = Math.random() * Math.PI * 2;
        double dist = 50 + Math.random() * 30;
        double sx = x + Math.cos(angulo) * dist;
        double sy = y + Math.sin(angulo) * dist;
        Enemigo secuaz = new Enemigo(
            sx, sy, Sprite.enemigo, TipoEnemigo.SLIME_VERDE, objetivo, nivelRef
        );
        if (emisorParticulas != null) {
            secuaz.setEmisorParticulas(emisorParticulas);
        }
        nivelRef.agregarEnemigoSecuaz(secuaz);
        // Onda de invocación
        double icx = x + ancho / 2.0;
        double icy = y + alto / 2.0;
        OndasImpacto.ondaImpacto(icx, icy, false);
        if (emisorParticulas != null) {
            emisorParticulas.emitirOndaParticulas((float) icx, (float) icy, 12);
        }
        Pantalla pantalla = Juego.getPantalla();
        if (pantalla != null) pantalla.activarShake(6, 4f);
    }

    /**
     * Nigromante: invoca un esqueleto alrededor.
     */
    private void invocarEsqueleto() {
        if (nivelRef == null) return;
        double angulo = Math.random() * Math.PI * 2;
        double dist = 50 + Math.random() * 30;
        double sx = x + Math.cos(angulo) * dist;
        double sy = y + Math.sin(angulo) * dist;
        Enemigo secuaz = new Enemigo(
            sx, sy, Sprite.enemigoEsqueleto, TipoEnemigo.ESQUELETO, objetivo, nivelRef
        );
        if (emisorParticulas != null) {
            secuaz.setEmisorParticulas(emisorParticulas);
        }
        nivelRef.agregarEnemigoSecuaz(secuaz);
        // Onda de invocación mágica
        double icx = x + ancho / 2.0;
        double icy = y + alto / 2.0;
        OndasImpacto.ondaImpacto(icx, icy, false);
        if (emisorParticulas != null) {
            emisorParticulas.emitirMagia((float) icx, (float) icy, 15);
        }
        Pantalla pantalla = Juego.getPantalla();
        if (pantalla != null) pantalla.activarShake(8, 5f);
        Juego.getAudio().reproducir(AudioManager.SFX_JEFE);
    }

    /**
     * Centinela: dispara un láser hacia el jugador.
     */
    private void dispararLaserCentinela() {
        if (objetivo == null || nivelRef == null) return;
        
        double dx = objetivo.getX() + objetivo.getAncho() / 2.0 - (x + ancho / 2.0);
        double dy = objetivo.getY() + objetivo.getAlto() / 2.0 - (y + alto / 2.0);
        double dist = Math.sqrt(dx * dx + dy * dy);
        
        if (dist > 0 && dist < 600) { // Rango muy largo
            dx = dx / dist;
            dy = dy / dist;
            Proyectil proj = new Proyectil(
                x + ancho / 2.0, y + alto / 2.0,
                dx, dy,
                8.0,           // Muy rápido
                12,            // Daño moderado
                Sprite.flechaProyectil
            );
            nivelRef.agregarProyectil(proj);
            
            // Efecto visual: línea láser
            if (emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                // Partículas a lo largo del láser
                for (int i = 0; i < 10; i++) {
                    double px = cx + dx * (i * 30);
                    double py = cy + dy * (i * 30);
                    emisorParticulas.emitirMagia((float)px, (float)py, 2);
                }
            }
            Juego.getAudio().reproducir(AudioManager.SFX_DISPARO);
            Pantalla pantalla = Juego.getPantalla();
            if (pantalla != null) pantalla.activarShake(4, 3f);
        }
    }

    /**
    /**
     * Obtiene el sprite apropiado para un tipo de enemigo.
     * Usado para invocar élites con el sprite correcto.
     */
    private static Sprite obtenerSpriteParaTipo(TipoEnemigo tipo) {
        return switch (tipo) {
            case BERSERKER -> Sprite.enemigoBerserker;
            case INVOCADOR -> Sprite.enemigoInvocador;
            case TANQUE_PESADO -> Sprite.enemigoTanquePesado;
            case ESQUELETO -> Sprite.enemigoEsqueleto;
            case ZOMBIE -> Sprite.enemigoZombie;
            case ESPECTRO -> Sprite.enemigoEspectro;
            case ELEMENTAL_FUEGO -> Sprite.enemigoElementalFuego;
            case ELEMENTAL_HIELO -> Sprite.enemigoElementalHielo;
            case CABALLERO_CAIDO -> Sprite.enemigoCaballeroCaido;
            case ALMA_PENADA -> Sprite.enemigoAlmaPenada;
            default -> Sprite.enemigo;
        };
    }

    /**
     * Crea una Animation para el tipo de enemigo dado.
     * Los slimes y tipos similares usan rotación suave para simular salto.
     * El jefe y el invocador tienen animaciones más marcadas.
     */
    private static Animation crearAnimacionEnemigo(TipoEnemigo tipo, Sprite sprite) {
        int velocidad = 8; // ticks por frame (menor = más rápido)
        switch (tipo) {
            case SLIME_VERDE:
            case SLIME_ROJO:
            case SLIME_AZUL:
            case SLIME_NEGRO:
            case SLIME_GRIS:
            case SLIME_DORADO:
                return Sprite.crearAnimacionSlime(sprite, velocidad, true);
            case ESPECTRO:
                // Espectro se mueve más suavemente, menos rotación
                return Sprite.crearAnimacionSlime(sprite, 10, true);
            case JEFE:
                // Jefe más lento y majestuoso
                return Sprite.crearAnimacionSlime(sprite, 12, true);
            case BERSERKER:
                // Berserker más nervioso (más rápido)
                return Sprite.crearAnimacionSlime(sprite, 6, true);
            case INVOCADOR:
                // Invocador flota, movimiento sutil
                return Sprite.crearAnimacionSlime(sprite, 10, true);
            case TANQUE_PESADO:
                // Tanque pesado, muy lento
                return Sprite.crearAnimacionSlime(sprite, 15, true);
            case ESQUELETO:
                // Esqueleto: movimiento huesudo, animación marcada
                return Sprite.crearAnimacionSlime(sprite, 10, true);
            case ZOMBIE:
                // Zombie: lento y pesado, animación más lenta
                return Sprite.crearAnimacionSlime(sprite, 14, true);
            case MURCIELAGO:
                // Murciélago: aleteo rápido y nervioso
                return Sprite.crearAnimacionSlime(sprite, 5, true);
            
            // === NUEVOS TIPOS ===
            case GOLEM_PIEDRA:
                // Gólem: casi estático, animación muy lenta
                return Sprite.crearAnimacionSlime(sprite, 20, true);
            case NIGROMANTE:
                // Nigromante: flotación misteriosa
                return Sprite.crearAnimacionSlime(sprite, 12, true);
            case ELEMENTAL_FUEGO:
                // Elemental fuego: llama danzante rápida
                return Sprite.crearAnimacionSlime(sprite, 4, true);
            case ELEMENTAL_HIELO:
                // Elemental hielo: lento, cristales
                return Sprite.crearAnimacionSlime(sprite, 16, true);
            case MIMIC:
                // Mimic: quieto hasta revelarse
                return Sprite.crearAnimacionSlime(sprite, 30, true);
            case CABALLERO_CAIDO:
                // Caballero: pesado, armadura
                return Sprite.crearAnimacionSlime(sprite, 18, true);
            case ALMA_PENADA:
                // Alma: etérea, flotación suave
                return Sprite.crearAnimacionSlime(sprite, 8, true);
            case CENTINELA:
                // Centinela: estático, solo gira
                return Sprite.crearAnimacionSlime(sprite, 25, true);
                
            case ARQUERO:
            case EXPLOSIVO:
            case VENENOSO:
            case SILVANO:
            default:
                return Sprite.crearAnimacionSlime(sprite, velocidad, true);
        }
    }

    public void recibirDanio(int cantidad) {
        // Sobrecarga sin dirección: knockback neutral (hacia arriba)
        recibirDanio(cantidad, 0, -1);
    }

    /**
     * Recibe daño y aplica knockback (retroceso) basado en la dirección del ataque.
     * @param cantidad Daño a recibir
     * @param dirX Dirección X del ataque (-1 a 1)
     * @param dirY Dirección Y del ataque (-1 a 1)
     */
    public void recibirDanio(int cantidad, double dirX, double dirY) {
        recibirDanio(cantidad, dirX, dirY, false);
    }

    /**
     * Recibe daño con indicador de crítico para el número flotante.
     */
    public void recibirDanio(int cantidad, double dirX, double dirY, boolean critico) {
        if (eliminado || cantidad <= 0) return;
        vida -= cantidad;
        double fx = x + ancho / 2.0;
        double fy = y + alto / 2.0;
        NumerosDanio.agregar(x + ancho / 2.0, y + 4, cantidad, critico);
        // Efectos de impacto: anillo expansivo + chispas direccionales en el cono del golpe
        if (vida > 0) {
            OndasImpacto.ondaImpacto(fx, fy, critico);
            if (emisorParticulas != null) {
                emisorParticulas.emitirChispas((float) fx, (float) fy, dirX, dirY,
                    critico ? 10 : (esJefe ? 6 : 4), critico);
            }
        }
        // Aplicar knockback: el enemigo es empujado en dirección opuesta al ataque
        int fuerzaKnockback = esJefe ? 3 : 6; // Jefe resiste más el knockback
        
        // GOLEM_PIEDRA: inmune a knockback
        if (tipo != TipoEnemigo.GOLEM_PIEDRA && !inmuneKnockback) {
            knockbackX = dirX * fuerzaKnockback;
            knockbackY = dirY * fuerzaKnockback;
            tickKnockback = 10; // Duración del knockback en frames
        }
        
        // CABALLERO_CAIDO: contraataque al recibir daño
        if (tipo == TipoEnemigo.CABALLERO_CAIDO && !eliminado) {
            // Contraataque instantáneo si el jugador está cerca
            if (objetivo != null) {
                double dx = objetivo.getX() - x;
                double dy = objetivo.getY() - y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist < 60) {
                    objetivo.recibirDanio(ataque / 2);
                    if (emisorParticulas != null) {
                        double cx = x + ancho / 2.0;
                        double cy = y + alto / 2.0;
                        emisorParticulas.emitirChispas((float)cx, (float)cy, -dirX, -dirY, 8, false);
                    }
                    Juego.getAudio().reproducir(AudioManager.SFX_GOLPE);
                }
            }
        }

        tickFlashDanio = DURACION_FLASH_DANIO; // Flash blanco al recibir daño

        if (vida <= 0) {
            eliminado = true;
            // Onda de muerte (grande y dorada para jefes) + sacudida fuerte
            OndasImpacto.ondaMuerte(fx, fy, esJefe);
            if (esJefe) {
                Pantalla pantallaMuerte = Juego.getPantalla();
                if (pantallaMuerte != null) pantallaMuerte.activarShake(16, 9f);
                if (emisorParticulas != null) {
                    emisorParticulas.emitirOndaParticulas((float) fx, (float) fy, 24);
                }
            }
            // Hit-stop al derrotar: más largo para jefes, da peso al golpe final
            Juego.solicitarHitStop(esJefe ? 8 : 3);
            Juego.getAudio().reproducir(esJefe ? AudioManager.SFX_JEFE : AudioManager.SFX_GOLPE);
            if (esJefe) {
                ProgresionSistema.sumarJefeEliminado();
            }
            // Generar partículas de muerte (más para jefe)
            int particulasMuerte = esJefe ? 25 : 12;
            if (emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirMuerteEnemigo((float)cx, (float)cy, tipo.ordinal(), particulasMuerte);
            } else if (nivelRef != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                for (int i = 0; i < particulasMuerte; i++) {
                    double angulo = Math.random() * Math.PI * 2;
                    double vel = 1.0 + Math.random() * 2.0;
                    Particula p = new Particula(cx, cy, tipo.color);
                    p.velocidadX = Math.cos(angulo) * vel;
                    p.velocidadY = Math.sin(angulo) * vel;
                    nivelRef.agregarEntidad(p);
                }
            }

            // EXPLOSIVO: explota al morir, dañando a entidades cercanas
            if (tipo == TipoEnemigo.EXPLOSIVO && nivelRef != null) {
                explotarAlMorir();
            }

            // VENENOSO: deja zona de veneno al morir
            if (tipo == TipoEnemigo.VENENOSO && nivelRef != null) {
                dejarZonaVeneno();
            }

            // NUEVO: Efecto kill confirm satisfactorio
            if (emisorParticulas != null) {
                double kcX = x + ancho / 2.0;
                double kcY = y + alto / 2.0;
                emisorParticulas.emitirKillConfirm((float)kcX, (float)kcY, tipo.color, esJefe);
            }
            
            // Soltar orbe de XP en la posición del enemigo (más XP para jefe)
            int xpDrop = esJefe ? recompensaExp * 3 : recompensaExp;
            if (nivelRef != null && objetivo != null) {
                OrbeXP orbe = new OrbeXP(x, y, xpDrop, objetivo);
                nivelRef.agregarEntidad(orbe);
            }
        } else {
            // Partículas de daño leve (más para jefe)
            int particulasDanio = esJefe ? 6 : 3;
            if (emisorParticulas != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                emisorParticulas.emitirImpacto((float)cx, (float)cy, particulasDanio);
            } else if (nivelRef != null) {
                double cx = x + ancho / 2.0;
                double cy = y + alto / 2.0;
                for (int i = 0; i < particulasDanio; i++) {
                    double angulo = Math.random() * Math.PI * 2;
                    double vel = 0.5 + Math.random() * 1.0;
                    Particula p = new Particula(cx, cy, 0xFFFFFF);
                    p.velocidadX = Math.cos(angulo) * vel;
                    p.velocidadY = Math.sin(angulo) * vel;
                    nivelRef.agregarEntidad(p);
                }
            }
        }
    }

    /**
     * EXPLOSIVO: Explota al morir, dañando al jugador y generando partículas si está cerca.
     */
    private void explotarAlMorir() {
        if (nivelRef == null) return;

        // Daño al jugador si está cerca del punto de explosión.
        // La entidad puede no tener objetivo durante pruebas o transiciones de nivel.
        if (objetivo != null && !objetivo.estaEliminado()) {
            double dx = objetivo.getX() + objetivo.getAncho() / 2.0 - (x + ancho / 2.0);
            double dy = objetivo.getY() + objetivo.getAlto() / 2.0 - (y + alto / 2.0);
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist > 0 && dist < 100) { // Radio de explosión 100px
                objetivo.recibirDanio(15); // Daño explosivo
            }
        }

        // Partículas de explosión (rojas y naranjas)
        if (emisorParticulas != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            for (int i = 0; i < 20; i++) {
                double angulo = Math.random() * Math.PI * 2;
                double vel = 2.0 + Math.random() * 3.0;
                Particula p = new Particula(cx, cy, 0xFFFF4400);
                p.velocidadX = Math.cos(angulo) * vel;
                p.velocidadY = Math.sin(angulo) * vel;
                nivelRef.agregarEntidad(p);
            }
        } else if (nivelRef != null) {
            double cx = x + ancho / 2.0;
            double cy = y + alto / 2.0;
            for (int i = 0; i < 20; i++) {
                double angulo = Math.random() * Math.PI * 2;
                double vel = 2.0 + Math.random() * 3.0;
                Particula p = new Particula(cx, cy, 0xFFFF4400);
                p.velocidadX = Math.cos(angulo) * vel;
                p.velocidadY = Math.sin(angulo) * vel;
                nivelRef.agregarEntidad(p);
            }
        }
    }

    /**
     * VENENOSO: Deja una zona de veneno que daña al jugador si pisa el área.
     * Implementado como partículas venenosas que persisten brevemente.
     */
    private void dejarZonaVeneno() {
        if (nivelRef == null) return;

        double cx = x + ancho / 2.0;
        double cy = y + alto / 2.0;
        for (int i = 0; i < 8; i++) {
            double angulo = Math.random() * Math.PI * 2;
            double vel = 0.5 + Math.random() * 1.5;
            Particula p = new Particula(cx, cy, 0xFF00AA00);
            p.velocidadX = Math.cos(angulo) * vel;
            p.velocidadY = Math.sin(angulo) * vel;
            nivelRef.agregarEntidad(p);
        }
    }

    @Override
    public void renderizar(Pantalla pantalla) {
        // Sombra bajo el enemigo (más grande para jefe)
        float sombraAlpha = esJefe ? 0.45f : 0.35f;
        pantalla.dibujarSombra((int) x, (int) y, ancho, alto, 0x000000, sombraAlpha);

        // Flash blanco al recibir daño
        if (tickFlashDanio > 0) {
            float alpha = 0.5f * (tickFlashDanio / (float) DURACION_FLASH_DANIO);
            pantalla.dibujarRectangulo((int)x, (int)y, ancho, alto, 0xFF000000 | ((int)(alpha * 255) << 24) | 0xFFFFFF);
        }

        // Bobbing suave basado en TIEMPO REAL cuando se mueve
        int offsetY = 0;
        if (moviendose) {
            long tiempo = pantalla.getTiempoAnimacion();
            // Jefe se mueve más lento, menos bobbing
            double frecuencia = esJefe ? 0.5 : 0.9;
            double fase = (x + y) * 0.01;
            offsetY = (int) (Math.sin(tiempo * frecuencia + fase) * (esJefe ? 1.0 : 1.5));
        }

        double yOriginal = y;
        y += offsetY;
        // Usar frame de animación si existe, si no el sprite estático
        BufferedImage imgActual = obtenerImagenActual();
        if (imgActual != null) {
            pantalla.dibujarImagenConAlpha((int) x, (int) y, imgActual, ancho, alto, 1.0f, false);
        } else {
            pantalla.dibujarSpriteConAlpha((int) x, (int) y, sprite, 1.0f, false);
        }
        y = yOriginal;

        // Barra de vida sobre la cabeza (siempre visible para jefe, solo si recibió daño para otros)
        boolean mostrarBarraVida = esJefe || vida < vidaMaxima;
        if (mostrarBarraVida) {
            int bx = (int) x;
            int by = (int) y - 12 + offsetY; // Más alto para jefe
            int anchoBarra = ancho;
            int altoBarra = esJefe ? 6 : 4;

            // Fondo rojo oscuro
            int colorFondo = 0xCC440000;
            pantalla.dibujarRectangulo(bx, by, anchoBarra, altoBarra, colorFondo);

            // Vida restante con color del tipo
            int vidaAncho = (int) (anchoBarra * ((double) vida / vidaMaxima));
            int colorVida = 0xFF000000 | tipo.color;
            pantalla.dibujarRectangulo(bx, by, vidaAncho, altoBarra, colorVida);

        }
    }

    // Getters
    public int getVida() { return vida; }
    public int getVidaMaxima() { return vidaMaxima; }
    public int getAtaque() { return ataque; }
    public int getRecompensaExp() { return recompensaExp; }
    public TipoEnemigo getTipo() { return tipo; }
    public boolean esJefe() { return esJefe; }
    public int getTickCooldownDisparo() { return tickCooldownDisparo; }
    public void decrementarCooldownDisparo() { if (tickCooldownDisparo > 0) tickCooldownDisparo--; }
    public void resetearCooldownDisparo() { tickCooldownDisparo = 90; } // 1.5 segundos a 60 FPS
    public int getFaseActual() { return faseActual; }
    public boolean atraviesaParedes() { return puedeAtravesarParedes; }
    public boolean puedeVolar() { return puedeVolar; }

    public String getNombreTipo() {
        return switch (tipo) {
            case SLIME_VERDE -> "SLIME VERDE";
            case SLIME_ROJO -> "SLIME ROJO";
            case SLIME_NEGRO -> "SLIME NEGRO";
            case SLIME_AZUL -> "SLIME AZUL";
            case SLIME_GRIS -> "SLIME GRIS";
            case SLIME_DORADO -> "SLIME DORADO";
            case ARQUERO -> "ARQUERO";
            case VENENOSO -> "VENENOSO";
            case EXPLOSIVO -> "EXPLOSIVO";
            case ESPECTRO -> "ESPECTRO";
            case SILVANO -> "SILVANO";
            case BERSERKER -> "BERSERKER";
            case INVOCADOR -> "INVOCADOR";
            case TANQUE_PESADO -> "TANQUE PESADO";
            case ESQUELETO -> "ESQUELETO";
            case ZOMBIE -> "ZOMBIE";
            case MURCIELAGO -> "MURCIÉLAGO";
            case JEFE -> "JEFE FINAL";
            default -> "ENEMIGO";
        };
    }

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        // 1. Sombra bajo el enemigo (más alpha para jefe)
        float sombraAlpha = esJefe ? 0.45f : 0.35f;
        rs.sombras.add(new RenderState.SombraSnapshot(
            (int)x, (int)y, ancho, alto, 0x000000, sombraAlpha
        ));

        // Flash blanco al recibir daño (espacio de mundo)
        if (tickFlashDanio > 0) {
            float alpha = 0.5f * (tickFlashDanio / (float) DURACION_FLASH_DANIO);
            int colorFlash = 0xFF000000 | ((int)(alpha * 255) << 24) | 0xFFFFFF;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect((int)x, (int)y + (moviendose ? (int)(Math.sin(pantalla.getTiempoAnimacion() * (esJefe ? 0.5 : 0.9) + (x + y) * 0.01) * (esJefe ? 1.0 : 1.5)) : 0), ancho, alto, colorFlash, colorFlash)
                .build());
        }

        // 2. Bobbing suave basado en TIEMPO REAL cuando se mueve
        int offsetY = 0;
        if (moviendose) {
            long tiempo = pantalla.getTiempoAnimacion();
            double frecuencia = esJefe ? 0.5 : 0.9;
            double fase = (x + y) * 0.01;
            offsetY = (int) (Math.sin(tiempo * frecuencia + fase) * (esJefe ? 1.0 : 1.5));
        }

        // 3. Sprite del enemigo (frame de animación si existe, si no el sprite estático)
        BufferedImage img = obtenerImagenActual();
        if (img != null) {
            rs.entidades.add(new RenderState.EntitySnapshot(
                (int)x, (int)y + offsetY, ancho, alto, img, 1.0f, false
            ));
        }

        // 4. Barra de vida (siempara para jefe, solo si recibió daño para otros)
        boolean mostrarBarraVida = esJefe || vida < vidaMaxima;
        if (mostrarBarraVida) {
            int bx = (int) x;
            int by = (int) y - 12 + offsetY;
            int anchoBarra = ancho;
            int altoBarra = esJefe ? 6 : 4;
            int vidaAncho = (int) (anchoBarra * ((double) vida / vidaMaxima));

            // Fondo
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(bx, by, anchoBarra, altoBarra, 0xCC440000, 0xCC440000)
                .build());
            // Vida restante
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(bx, by, vidaAncho, altoBarra, 0xFF000000 | tipo.color, 0xFF000000 | tipo.color)
                .build());

            // Nombre del jefe
            if (esJefe) {
                rs.ui.add(new RenderState.UISnapshot.Builder()
                    .texto("JEFE", bx + anchoBarra/2 - 14, by - 10, 0xFFFF0000, 1, true)
                    .build());
            }
        }
    }
}