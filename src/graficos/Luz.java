package graficos;

import java.awt.Color;

/**
 * Representa una fuente de luz dinámica para el sistema de iluminación.
 * Las luces generan un gradiente radial que se combina en un light map
 * y se aplica sobre la escena como overlay aditivo.
 */
public class Luz {
    public float x, y;
    public float radio;
    public float intensidad; // 0.0f a 1.0f
    public int color; // ARGB
    public boolean activa = true;

    public Luz(float x, float y, float radio, float intensidad, int color) {
        this.x = x;
        this.y = y;
        this.radio = radio;
        this.intensidad = Math.max(0f, Math.min(1f, intensidad));
        this.color = color;
    }

    public void setPosicion(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }
}
