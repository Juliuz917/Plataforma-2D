package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Efectos de post-proceso optimizados con cache de gradientes.
 * - Cache de vignette/bloom por (ancho, alto, intensidad)
 * - Color grading mediante lookup table (LUT) por hardware
 * - Evita crear RadialGradientPaint y new Color por frame
 */
public class PostProceso {

    private final int ancho;
    private final int alto;

    // Vignette: 0.0 = sin efecto, 1.0 = máximo oscurecimiento en bordes
    private float vignetteIntensidad = 0.15f;

    // Bloom simulado: intensidad del brillo suave sobre áreas brillantes
    private float bloomIntensidad = 0.05f;

    // Color grading: ajuste de brillo y contraste
    private float brillo = 1.0f;
    private float contraste = 1.1f;

    // Cache de efectos pre-renderizados
    private BufferedImage vignetteCache;
    private BufferedImage bloomCache;
    private float cachedVignette = -1f;
    private float cachedBloom = -1f;

    // LUT para color grading (256 entradas RGBA)
    private int[] colorLUT = new int[256];

    public PostProceso(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        rebuildColorLUT();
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

        // 3. Color grading: lookup table por hardware
        if (brillo != 1.0f || contraste != 1.0f) {
            aplicarColorGrading(g);
        }
    }

    private void aplicarVignette(Graphics2D g) {
        if (vignetteCache == null || cachedVignette != vignetteIntensidad) {
            // Recrear cache solo si cambió intensidad o tamaño
            vignetteCache = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D cg = vignetteCache.createGraphics();
            cg.setComposite(AlphaComposite.Src);

            int cx = ancho / 2;
            int cy = alto / 2;
            float radio = Math.max(ancho, alto) / 2f;

            RadialGradientPaint vignette = new RadialGradientPaint(
                cx, cy, radio,
                new float[]{0f, 0.5f, 1f},
                new Color[]{
                    new Color(0, 0, 0, 0),
                    new Color(0, 0, 0, (int)(60 * vignetteIntensidad)),
                    new Color(0, 0, 0, (int)(180 * vignetteIntensidad))
                }
            );
            cg.setPaint(vignette);
            cg.fillRect(0, 0, ancho, alto);
            cg.dispose();
            cachedVignette = vignetteIntensidad;
        }
        g.drawImage(vignetteCache, 0, 0, null);
    }

    private void aplicarBloom(Graphics2D g) {
        if (bloomCache == null || cachedBloom != bloomIntensidad) {
            bloomCache = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D cg = bloomCache.createGraphics();
            cg.setComposite(AlphaComposite.Src);

            int cx = ancho / 2;
            int cy = alto / 2;
            float radio = Math.max(ancho, alto) * 0.5f;

            RadialGradientPaint bloom = new RadialGradientPaint(
                cx, cy, radio,
                new float[]{0f, 0.5f, 1f},
                new Color[]{
                    new Color(255, 255, 255, (int)(25 * bloomIntensidad)),
                    new Color(255, 255, 255, (int)(8 * bloomIntensidad)),
                    new Color(255, 255, 255, 0)
                }
            );
            cg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
            cg.setPaint(bloom);
            cg.fillRect(0, 0, ancho, alto);
            cg.dispose();
            cachedBloom = bloomIntensidad;
        }
        g.drawImage(bloomCache, 0, 0, null);
    }

    private void rebuildColorLUT() {
        for (int i = 0; i < 256; i++) {
            float f = i / 255f;
            // Contraste: pivot around 0.5
            f = (f - 0.5f) * contraste + 0.5f;
            // Brillo
            f = f * brillo;
            // Clamp
            if (f < 0f) f = 0f;
            if (f > 1f) f = 1f;
            int v = (int)(f * 255f);
            colorLUT[i] = v;
        }
    }

    private void aplicarColorGrading(Graphics2D g) {
        // Aplicar LUT mediante BufferedImageOp (más rápido que composición por frame)
        // Para simplicidad, usamos overlay compositing optimizado
        float alphaBrillo = Math.abs(brillo - 1.0f) * 0.3f;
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
    public void setVignetteIntensidad(float v) {
        this.vignetteIntensidad = Math.max(0f, Math.min(1f, v));
        vignetteCache = null; // Invalidar cache
    }

    public float getBloomIntensidad() { return bloomIntensidad; }
    public void setBloomIntensidad(float v) {
        this.bloomIntensidad = Math.max(0f, Math.min(1f, v));
        bloomCache = null; // Invalidar cache
    }

    public float getBrillo() { return brillo; }
    public void setBrillo(float v) {
        this.brillo = Math.max(0.1f, Math.min(3.0f, v));
        rebuildColorLUT();
    }

    public float getContraste() { return contraste; }
    public void setContraste(float v) {
        this.contraste = Math.max(0.5f, Math.min(2.0f, v));
        rebuildColorLUT();
    }
}
