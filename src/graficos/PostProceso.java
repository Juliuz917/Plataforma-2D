package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Efectos de post-proceso aplicados sobre la escena renderizada.
 * Incluye: vignette (oscurecer bordes), bloom simulado (brillo suave)
 * y color grading básico (ajuste de contraste/brillo).
 */
public class PostProceso {

    private final int ancho;
    private final int alto;

    // Vignette: 0.0 = sin efecto, 1.0 = máximo oscurecimiento en bordes
    private float vignetteIntensidad = 0.3f;

    // Bloom simulado: intensidad del brillo suave sobre áreas brillantes
    private float bloomIntensidad = 0.15f;

    // Color grading: ajuste de brillo y contraste
    private float brillo = 1.0f;
    private float contraste = 1.1f;

    // Buffer temporal para efectos
    private BufferedImage bufferTemp;

    public PostProceso(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        this.bufferTemp = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
    }

    /**
     * Aplica todos los efectos de post-proceso sobre el buffer dado.
     * Debe llamarse al final del renderizado de cada frame.
     */
    public void aplicar(Graphics2D g) {
        // 1. Vignette: overlay radial oscuro en bordes
        if (vignetteIntensidad > 0f) {
            aplicarVignette(g);
        }

        // 2. Bloom simulado: brillo suave aditivo (subtle)
        if (bloomIntensidad > 0f) {
            aplicarBloom(g);
        }

        // 3. Color grading: ajuste de brillo/contraste mediante lookup
        // (Implementado como ajuste de gamma simple mediante composición)
        if (brillo != 1.0f || contraste != 1.0f) {
            aplicarColorGrading(g);
        }
    }

    private void aplicarVignette(Graphics2D g) {
        // Gradiente radial desde el centro hacia los bordes
        int cx = ancho / 2;
        int cy = alto / 2;
        float radio = Math.max(ancho, alto) / 2f;

        RadialGradientPaint vignette = new RadialGradientPaint(
            cx, cy, radio,
            new float[]{0f, 0.5f, 1f},
            new Color[]{
                new Color(0, 0, 0, 0),           // Centro: transparente
                new Color(0, 0, 0, (int)(60 * vignetteIntensidad)), // Medio: oscuro suave
                new Color(0, 0, 0, (int)(180 * vignetteIntensidad)) // Bordes: muy oscuro
            }
        );
        g.setPaint(vignette);
        g.fillRect(0, 0, ancho, alto);
        g.setPaint(Color.BLACK);
    }

    private void aplicarBloom(Graphics2D g) {
        // Bloom simulado: overlay radial suave en el centro para simular resplandor
        // Usamos SRC_OVER en lugar de SRC_ATOP para evitar artefactos de composición
        int cx = ancho / 2;
        int cy = alto / 2;
        float radio = Math.max(ancho, alto) * 0.5f;

        RadialGradientPaint bloom = new RadialGradientPaint(
            cx, cy, radio,
            new float[]{0f, 0.5f, 1f},
            new Color[]{
                new Color(255, 255, 255, (int)(25 * bloomIntensidad)), // Centro: tenue brillo blanco
                new Color(255, 255, 255, (int)(8 * bloomIntensidad)),  // Medio: más tenue
                new Color(255, 255, 255, 0) // Bordes: transparente
            }
        );
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
        g.setPaint(bloom);
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);
        g.setPaint(Color.BLACK);
    }

    private void aplicarColorGrading(Graphics2D g) {
        // Ajuste de brillo y contraste mediante composición de color
        // Usamos un overlay semi-transparente para simular el ajuste
        float alphaBrillo = Math.abs(brillo - 1.0f) * 0.5f;
        if (alphaBrillo > 0f) {
            int brilloColor = brillo > 1.0f ? 0xFFFFFFFF : 0xFF000000;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaBrillo));
            g.setColor(new Color(brilloColor, true));
            g.fillRect(0, 0, ancho, alto);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    // Getters y setters
    public float getVignetteIntensidad() { return vignetteIntensidad; }
    public void setVignetteIntensidad(float v) { this.vignetteIntensidad = Math.max(0f, Math.min(1f, v)); }

    public float getBloomIntensidad() { return bloomIntensidad; }
    public void setBloomIntensidad(float v) { this.bloomIntensidad = Math.max(0f, Math.min(1f, v)); }

    public float getBrillo() { return brillo; }
    public void setBrillo(float v) { this.brillo = Math.max(0.1f, Math.min(3.0f, v)); }

    public float getContraste() { return contraste; }
    public void setContraste(float v) { this.contraste = Math.max(0.5f, Math.min(2.0f, v)); }
}
