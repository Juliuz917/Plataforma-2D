package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import java.awt.image.BufferedImage;

/**
 * Moneda recolectable que otorga dinero al jugador.
 * Se atrae hacia el jugador cuando está cerca.
 */
public class Moneda extends Entidad {
    private int valor = 1;
    private double velocidadAtraccion = 2.5;
    private double radioAtraccion = 80;
    private Jugador jugador;
    private int vida = 600; // 10 segundos a 60 FPS
    // Animación de bobbing y giro visual
    private float animacion = 0.0f;

    public Moneda(double x, double y, Jugador jugador) {
        super(x, y, Sprite.moneda);
        this.jugador = jugador;
    }

    @Override
    public void actualizar() {
        if (jugador == null || jugador.estaEliminado()) {
            vida--;
            if (vida <= 0) eliminado = true;
            return;
        }

        // Animación de giro/bobbing (avanza cada frame)
        animacion += 0.15f;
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
            jugador.agregarMoneda(valor);
            eliminado = true;
        }

        vida--;
        if (vida <= 0) eliminado = true;
    }

    /**
     * Devuelve el offset Y de bobbing basado en la animación (seno suave).
     */
    public float getBobbingOffset() {
        return (float) (Math.sin(animacion) * 3.0f);
    }

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        if (sprite != null) {
            BufferedImage img = sprite.getImagen();
            if (img != null) {
                rs.entidades.add(new RenderState.EntitySnapshot(
                    (int)x, (int)(y + getBobbingOffset()), ancho, alto, img, 1.0f, false
                ));
            }
        }
    }
}
