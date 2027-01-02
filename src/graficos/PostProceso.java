package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Efectos de post-proceso optimizados con cache de gradientes.
 * - Cache de vignette/bloom por (ancho, alto, intensidad)
 * - Vignette dinámica según salud del jugador (más oscura con poca vida)
 * - Scanline estilo retro para dar textura de pantalla
 * - Color grading mediante lookup table (LUT) por hardware
 * - Evita crear RadialGradientPaint y new Color por frame
 */
public class PostProceso {

    private final int ancho;
    private final int alto;

    // Vignette: 0.0 = sin efecto, 1.0 = máximo oscurecimiento en bordes
    // REDUCIDO significativamente para evitar sensación de "opaco/oscuro"
    private float vignetteIntensidad = 0.02f;

    // Bloom simulado: intensidad del brillo suave sobre áreas brillantes
    private float bloomIntensidad = 0.03f;

    // Color grading: ajuste de brillo y contraste - MÁS BRILLANTE
    private float brillo = 1.15f;
    private float contraste = 1.08f;

    // Scanline: intensidad de las líneas horizontales (0 = desactivado)
    private float scanlineIntensidad = 0.0f;

    // Vignette dinámica: intensidad adicional basada en vida baja (0-1)
    private float vidaNormalizada = 1.0f; // 1 = vida llena, 0 = vida crítica

    // Cache de efectos pre-renderizados
    private BufferedImage vignetteCache;
    private BufferedImage scanlineCache;
    private BufferedImage bloomCache;
    private float cachedVignette = -1f;
    private float cachedScanline = -1f;
    private float cachedBloom = -1f;

    // LUT para color grading (256 entradas RGBA)
    private int[] colorLUT = new int[256];

    // Cache de colores para evitar new Color() por frame en color grading
    private final java.util.Map<Integer, Color> colorCacheUI = new java.util.HashMap<>();

    public PostProceso(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        rebuildColorLUT();
    }

    /**
     * Actualiza la vida normalizada del jugador (0 = crítica, 1 = llena).
     * Se usa para intensificar la vignette cuando hay poca vida.
     */
    public void setVidaJugador(float vidaNormalizada) {
        this.vidaNormalizada = Math.max(0f, Math.min(1f, vidaNormalizada));
        vignetteCache = null; // Invalidar cache de vignette
    }

    /**
     * Activa/desactiva el efecto scanline retro y su intensidad.
     */
    public void setScanlineIntensidad(float intensidad) {
        this.scanlineIntensidad = Math.max(0f, Math.min(0.5f, intensidad));
        scanlineCache = null;
    }

    /**
     * Aplica todos los efectos de post-proceso sobre el buffer dado.
     * Debe llamarse al final del renderizado de cada frame.
     */
    public void aplicar(Graphics2D g) {
        // 1. Vignette (base + dinámica por vida baja)
        if (vignetteIntensidad > 0f) {
            aplicarVignette(g);
        }

        // 2. Scanline retro
        if (scanlineIntensidad > 0f) {
            aplicarScanline(g);
        }

        // 3. Bloom simulado: brillo suave aditivo (subtle)
        if (bloomIntensidad > 0f) {
            aplicarBloom(g);
        }

        // 4. Color grading: lookup table por hardware
        if (brillo != 1.0f || contraste != 1.0f) {
            aplicarColorGrading(g);
        }
    }

    private void aplicarVignette(Graphics2D g) {
        // Intensidad efectiva: base + penalización por vida baja (hasta +10% cuando vida crítica) - REDUCIDO
        float intensidadEfectiva = vignetteIntensidad + (1f - vidaNormalizada) * 0.10f;
        if (intensidadEfectiva <= 0f) return;

        if (vignetteCache == null || cachedVignette != intensidadEfectiva) {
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
                    new Color(0, 0, 0, (int)(30 * intensidadEfectiva)),
                    new Color(0, 0, 0, (int)(80 * intensidadEfectiva))
                }
            );
            cg.setPaint(vignette);
            cg.fillRect(0, 0, ancho, alto);
            cg.dispose();
            cachedVignette = intensidadEfectiva;
        }
        g.drawImage(vignetteCache, 0, 0, null);
    }

    private void aplicarScanline(Graphics2D g) {
        if (scanlineCache == null || cachedScanline != scanlineIntensidad) {
            scanlineCache = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D cg = scanlineCache.createGraphics();
            cg.setComposite(AlphaComposite.Src);

            // Líneas horizontales oscuras cada 2 píxeles
            int espesor = 2;
            int paso = 4;
            int alphaLinea = (int)(scanlineIntensidad * 60);

            for (int y = 0; y < alto; y += paso) {
                cg.setColor(new Color(0, 0, 0, alphaLinea));
                cg.fillRect(0, y, ancho, espesor);
            }
            cg.dispose();
            cachedScanline = scanlineIntensidad;
        }
        g.drawImage(scanlineCache, 0, 0, null);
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
        float alphaBrillo = Math.abs(brillo - 1.0f) * 0.3f;
        if (alphaBrillo > 0f) {
            // Evitar new Color() por frame: usar color cacheado (blanco o negro con alpha)
            int brilloColor = brillo > 1.0f ? 0xFFFFFFFF : 0xFF000000;
            Color c = colorCacheUI.computeIfAbsent(brilloColor, k -> new Color(k, true));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaBrillo));
            g.setColor(c);
            g.fillRect(0, 0, ancho, alto);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    // Getters y setters
    public float getVignetteIntensidad() { return vignetteIntensidad; }
    public void setVignetteIntensidad(float v) {
        this.vignetteIntensidad = Math.max(0f, Math.min(1f, v));
        vignetteCache = null;
    }

    public float getBloomIntensidad() { return bloomIntensidad; }
    public void setBloomIntensidad(float v) {
        this.bloomIntensidad = Math.max(0f, Math.min(1f, v));
        bloomCache = null;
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

    public float getScanlineIntensidad() { return scanlineIntensidad; }
    public float getVidaNormalizada() { return vidaNormalizada; }
}
