package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import java.awt.image.BufferedImage;

/**
 * Proyectil disparado por enemigos a distancia (arquero).
 * Viaja en línea recta y desaparece al colisionar con el jugador o al expirar.
 */
public class Proyectil extends Entidad {
    private double velocidadX, velocidadY;
    private int vida; // frames de vida antes de desaparecer
    private int daño;
    private boolean esDelJugador = false; // Si es disparado por el jugador (futuro)

    public Proyectil(double x, double y, double dirX, double dirY, double velocidad, int daño) {
        super(x, y, Sprite.particula); // Usar sprite de partícula como base
        this.velocidadX = dirX * velocidad;
        this.velocidadY = dirY * velocidad;
        this.vida = 120; // 2 segundos a 60 FPS
        this.daño = daño;
        this.ancho = 6;
        this.alto = 6;
    }

    public Proyectil(double x, double y, double dirX, double dirY, double velocidad, int daño, Sprite spriteProyectil) {
        super(x, y, spriteProyectil);
        this.velocidadX = dirX * velocidad;
        this.velocidadY = dirY * velocidad;
        this.vida = 120;
        this.daño = daño;
        this.ancho = spriteProyectil != null ? spriteProyectil.lado : 6;
        this.alto = spriteProyectil != null ? spriteProyectil.lado : 6;
    }

    @Override
    public void actualizar() {
        x += velocidadX;
        y += velocidadY;
        vida--;

        if (vida <= 0) {
            eliminado = true;
        }
    }

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        if (sprite != null) {
            BufferedImage img = sprite.getImagen();
            if (img != null) {
                float alpha = (float) vida / 120.0f; // Desvanecer al final
                rs.entidades.add(new RenderState.EntitySnapshot(
                    (int) x, (int) y, ancho, alto, img, alpha, false
                ));
            }
        }
    }

    public int getDaño() { return daño; }
    public boolean esDelJugador() { return esDelJugador; }
    public void setDelJugador(boolean delJugador) { this.esDelJugador = delJugador; }
}
