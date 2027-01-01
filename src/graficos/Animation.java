package graficos;

import java.awt.image.BufferedImage;

/**
 * Animación de sprites basada en frames.
 * Recorre un array de imágenes a una velocidad dada (frames por imagen).
 * Soporta bucle o animación única (one-shot).
 */
public final class Animation {

    private final BufferedImage[] frames;
    private final int framesPorImagen; // cuántos ticks se muestra cada frame
    private final boolean bucle;
    private int indiceActual = 0;
    private int tickContador = 0;
    private boolean terminada = false;

    public Animation(BufferedImage[] frames, int framesPorImagen, boolean bucle) {
        this.frames = frames;
        this.framesPorImagen = framesPorImagen;
        this.bucle = bucle;
    }

    /** Avanza la animación un tick. Debe llamarse cada frame. */
    public void actualizar() {
        if (terminada && !bucle) return;
        tickContador++;
        if (tickContador >= framesPorImagen) {
            tickContador = 0;
            indiceActual++;
            if (indiceActual >= frames.length) {
                if (bucle) {
                    indiceActual = 0;
                } else {
                    indiceActual = frames.length - 1;
                    terminada = true;
                }
            }
        }
    }

    /** Devuelve el frame actual. */
    public BufferedImage getFrameActual() {
        if (frames == null || frames.length == 0) return null;
        return frames[indiceActual];
    }

    /** Reinicia la animación desde el principio. */
    public void reiniciar() {
        indiceActual = 0;
        tickContador = 0;
        terminada = false;
    }

    /** Indica si la animación (no-bucle) ha terminado. */
    public boolean estaTerminada() { return terminada; }

    /** Número total de frames. */
    public int getTotalFrames() { return frames.length; }

    /** Índice actual del frame. */
    public int getIndiceActual() { return indiceActual; }
}
