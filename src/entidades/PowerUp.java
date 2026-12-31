package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import audio.AudioManager;
import Juego.Juego;
import java.awt.image.BufferedImage;

/**
 * Power-up temporal que aparece aleatoriamente en el nivel.
 * Otorga mejoras temporales al jugador: velocidad, daño, ataque rápido, curación.
 */
public class PowerUp extends Entidad {
    public enum TipoPowerUp {
        VELOCIDAD(0x00FFFF, "VELOCIDAD", 600, 1.5f),     // Cyan - +50% velocidad por 10s
        DAÑO(0xFF0000, "DAÑO", 600, 1.5f),               // Rojo - +50% daño por 10s
        ATAQUE_RAPIDO(0xFFFF00, "ATAQUE RÁPIDO", 600, 1.0f), // Amarillo - cooldown a 0 por 10s
        CURACION(0x00FF00, "CURACIÓN", 300, 1.0f);        // Verde - curar 50 al instante

        public final int color;
        public final String nombre;
        public final int duracionFrames; // frames que dura el efecto (0 = instantáneo)
        public final float multiplicador;

        TipoPowerUp(int color, String nombre, int duracionFrames, float multiplicador) {
            this.color = color;
            this.nombre = nombre;
            this.duracionFrames = duracionFrames;
            this.multiplicador = multiplicador;
        }
    }

    private TipoPowerUp tipo;
    private int vida; // frames hasta que desaparece si no se recoge
    private double velocidadAtraccion = 2.0;
    private double radioAtraccion = 100;
    private Jugador jugador;
    private float animacion = 0.0f;

    public PowerUp(double x, double y, TipoPowerUp tipo, Jugador jugador) {
        super(x, y, obtenerSpriteParaTipo(tipo));
        this.tipo = tipo;
        this.jugador = jugador;
        this.vida = 900; // 15 segundos para ser recogido
        this.ancho = 24;
        this.alto = 24;
    }

    private static Sprite obtenerSpriteParaTipo(TipoPowerUp tipo) {
        switch (tipo) {
            case VELOCIDAD: return Sprite.particula;    // Usar partícula azul por ahora
            case DAÑO: return Sprite.particulaRoja;
            case ATAQUE_RAPIDO: return Sprite.particulaDorada;
            case CURACION: return Sprite.particulaVerde;
            default: return Sprite.particula;
        }
    }

    @Override
    public void actualizar() {
        if (jugador == null || jugador.estaEliminado()) {
            vida--;
            if (vida <= 0) eliminado = true;
            return;
        }

        // Animación de flotar (seno)
        animacion += 0.1f;
        if (animacion > 6.28f) animacion = 0.0f;

        // Atraer hacia el jugador si está cerca
        double dx = jugador.getX() + jugador.getAncho() / 2.0 - (x + ancho / 2.0);
        double dy = jugador.getY() + jugador.getAlto() / 2.0 - (y + alto / 2.0);
        double dist = Math.sqrt(dx * dx + dy * dy);

        if (dist < radioAtraccion && dist > 0) {
            dx = (dx / dist) * velocidadAtraccion;
            dy = (dy / dist) * velocidadAtraccion;
            x += dx;
            y += dy;
        }

        // Recoger si toca al jugador
        if (colisiona(jugador)) {
            aplicarEfecto();
            eliminado = true;
            Juego.getAudio().reproducir(AudioManager.SFX_CURA);
        }

        vida--;
        if (vida <= 0) eliminado = true;
    }

    private void aplicarEfecto() {
        if (jugador == null) return;

        switch (tipo) {
            case VELOCIDAD:
                jugador.aplicarPowerUpVelocidad(tipo.multiplicador, tipo.duracionFrames);
                System.out.println("Power-up: VELOCIDAD +50% por 10s");
                break;
            case DAÑO:
                jugador.aplicarPowerUpDaño(tipo.multiplicador, tipo.duracionFrames);
                System.out.println("Power-up: DAÑO +50% por 10s");
                break;
            case ATAQUE_RAPIDO:
                jugador.aplicarPowerUpAtaqueRapido(tipo.duracionFrames);
                System.out.println("Power-up: ATAQUE RÁPIDO por 10s");
                break;
            case CURACION:
                jugador.curar(50);
                System.out.println("Power-up: CURACIÓN +50 vida");
                break;
        }
    }

    public TipoPowerUp getTipo() { return tipo; }
    public int getVidaRestante() { return vida; }

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        if (sprite != null) {
            BufferedImage img = sprite.getImagen();
            if (img != null) {
                // Bobbing visual usando animación
                float offsetY = (float) (Math.sin(animacion) * 3.0f);
                // Alpha parpadeante cuando queda poco tiempo
                float alpha = vida < 120 ? 0.5f + 0.5f * (float) (Math.sin(animacion * 2)) : 1.0f;
                rs.entidades.add(new RenderState.EntitySnapshot(
                    (int) x, (int) (y + offsetY), ancho, alto, img, alpha, false
                ));
            }
        }
    }
}
