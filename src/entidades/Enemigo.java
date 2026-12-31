package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import niveles.Nivel;
import audio.AudioManager;
import Juego.Juego;
import java.awt.image.BufferedImage;

public class Enemigo extends Entidad {
    private int vida;
    private int vidaMaxima;
    private int ataque;
    private int recompensaExp;
    private int tickIA = 0;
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
        JEFE(300, 25, 200, 1.2, 0xAA00AA, true);       // Jefe final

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

    // Estado de movimiento suave
    private double velX = 0, velY = 0;
    private boolean moviendose = false;
    private final double velocidadBase; // Velocidad base del tipo de enemigo
    private double knockbackX = 0, knockbackY = 0; // Retroceso al recibir golpe
    private int tickKnockback = 0; // Cuántos frames dura el knockback
    private int tickCooldownDisparo = 0; // Cooldown de disparo para arqueros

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
            Juego.getAudio().reproducir(AudioManager.SFX_JEFE);
        }
    }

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

        // IA: perseguir al jugador con movimiento suave (aceleración/desaceleración)
        double targetVelX = 0, targetVelY = 0;
        moviendose = false;

        // El jefe tiene rango de detección mayor y IA más frecuente
        int rangoDeteccion = esJefe ? 350 : 220;
        int tickIAFrecuencia = esJefe ? 5 : 10;

        // Si hay knockback activo, priorizarlo sobre la IA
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
        } else {
            if (tickIA >= tickIAFrecuencia) {
                tickIA = 0;

                double dx = objetivo.getX() - x;
                double dy = objetivo.getY() - y;
                double dist = Math.sqrt(dx * dx + dy * dy);

                if (dist > 0 && dist < rangoDeteccion) {
                    targetVelX = (dx / dist) * velocidadBase;
                    targetVelY = (dy / dist) * velocidadBase;
                    moviendose = true;
                }
            }

            // Interpolar velocidad actual hacia objetivo (suavizado de movimiento)
            velX += (targetVelX - velX) * 0.3;
            velY += (targetVelY - velY) * 0.3;
            x += velX;
            y += velY;
        }

        // Daño al jugador por contacto (con cooldown)
        if (colisiona(objetivo) && tickAtaque >= COOLDOWN_ATAQUE) {
            objetivo.recibirDanio(ataque);
            tickAtaque = 0;
            // Generar partículas de impacto usando el pool (más partículas para jefe)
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
        vida -= cantidad;
        // Aplicar knockback: el enemigo es empujado en dirección opuesta al ataque
        int fuerzaKnockback = esJefe ? 3 : 6; // Jefe resiste más el knockback
        knockbackX = dirX * fuerzaKnockback;
        knockbackY = dirY * fuerzaKnockback;
        tickKnockback = 10; // Duración del knockback en frames

        if (vida <= 0) {
            eliminado = true;
            Juego.getAudio().reproducir(esJefe ? AudioManager.SFX_JEFE : AudioManager.SFX_GOLPE);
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
            // Soltar orbe de XP en la posición del enemigo (más XP para jefe)
            int xpDrop = esJefe ? recompensaExp * 3 : recompensaExp;
            if (nivelRef != null && objetivo != null) {
                OrbeXP orbe = new OrbeXP(x, y, xpDrop, objetivo);
                nivelRef.agregarEntidad(orbe);
            }
            // El jefe suelta un orbe de vida al morir
            if (esJefe && nivelRef != null) {
                OrbeXP vidaOrb = new OrbeXP(x, y, 0, objetivo);
                vidaOrb.setTipoVida(true);
                nivelRef.agregarEntidad(vidaOrb);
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

    @Override
    public void renderizar(Pantalla pantalla) {
        // Sombra bajo el enemigo (más grande para jefe)
        float sombraAlpha = esJefe ? 0.45f : 0.35f;
        pantalla.dibujarSombra((int) x, (int) y, ancho, alto, 0x000000, sombraAlpha);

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
        // Usar dibujarSpriteConAlpha para aprovechar el alpha del sprite
        pantalla.dibujarSpriteConAlpha((int) x, (int) y, sprite, 1.0f, false);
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

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        // 1. Sombra bajo el enemigo (más alpha para jefe)
        float sombraAlpha = esJefe ? 0.45f : 0.35f;
        rs.sombras.add(new RenderState.SombraSnapshot(
            (int)x, (int)y, ancho, alto, 0x000000, sombraAlpha
        ));

        // 2. Bobbing suave basado en TIEMPO REAL cuando se mueve
        int offsetY = 0;
        if (moviendose) {
            long tiempo = pantalla.getTiempoAnimacion();
            double frecuencia = esJefe ? 0.5 : 0.9;
            double fase = (x + y) * 0.01;
            offsetY = (int) (Math.sin(tiempo * frecuencia + fase) * (esJefe ? 1.0 : 1.5));
        }

        // 3. Sprite del enemigo
        if (sprite != null) {
            BufferedImage img = sprite.getImagen();
            if (img != null) {
                rs.entidades.add(new RenderState.EntitySnapshot(
                    (int)x, (int)y + offsetY, ancho, alto, img, 1.0f, false
                ));
            }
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