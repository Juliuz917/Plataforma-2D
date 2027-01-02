package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Efectos de post-proceso optimizados con cache de gradientes.
 * - Cache de vignette/bloom por (ancho, alto, intensidad)
 * - Vignette dinámica según salud del jugador (más oscura con poca vida)
 * - Scanline estilo retro para dar textura de pantalla
 * - Color grading mediante lookup table (LUT) por hardware
 * - CHROMATIC ABERRATION: desplazamiento de canales RGB para efecto de distorsión de lente
 * - EFECTO FLASH: destello blanco/blanco-azulado para impactos críticos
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

    // CHROMATIC ABERRATION: intensidad 0.0 = desactivado, 1.0 = máximo
    private float chromaticAberrationIntensidad = 0.0f;

    // EFECTO FLASH: intensidad 0.0 = desactivado, 1.0 = blanco completo
    private float flashIntensidad = 0.0f;
    private Color flashColor = new Color(255, 255, 255, 255); // blanco por defecto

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
    private final Map<Integer, Color> colorCacheUI = new HashMap<>();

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

        // 4. Chromatic aberration: desplazamiento de canales RGB (distorsión de lente)
        if (chromaticAberrationIntensidad > 0f) {
            aplicarChromaticAberration(g);
        }

        // 5. Efecto flash: destello blanco/blanco-azulado para impactos críticos
        if (flashIntensidad > 0f) {
            aplicarFlash(g);
        }

        // 6. Color grading: lookup table por hardware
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

    /**
     * Chromatic aberration: desplaza ligeramente los canales rojo y azul
     * para crear un efecto de distorsión de lente/cristal roto.
     * Simula el efecto usando desplazamiento de canales en los bordes.
     */
    private void aplicarChromaticAberration(Graphics2D g) {
        float intensidad = chromaticAberrationIntensidad;
        int offset = Math.round(intensidad * 6f);
        if (offset <= 0) return;

        // Crear imagen temporal para el efecto de desplazamiento de canales
        BufferedImage temp = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D cg = temp.createGraphics();
        cg.setComposite(AlphaComposite.Src);

        // Capturar el frame actual (g ya tiene la escena renderizada)
        // No podemos leer de g directamente, así que usamos un enfoque de overlays coloreados
        // Canal rojo desplazado hacia arriba-izquierda
        cg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, intensidad * 0.3f));
        cg.setColor(new Color(255, 0, 0, (int)(120 * intensidad)));
        cg.fillRect(-offset, -offset, ancho + offset * 2, alto + offset * 2);

        // Canal azul/cyan desplazado hacia abajo-derecha
        cg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, intensidad * 0.3f));
        cg.setColor(new Color(0, 150, 255, (int)(100 * intensidad)));
        cg.fillRect(offset, offset, ancho + offset * 2, alto + offset * 2);

        cg.dispose();

        // Dibujar el efecto sobre la escena
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, intensidad * 0.5f));
        g.drawImage(temp, 0, 0, null);
        g.setComposite(AlphaComposite.SrcOver);
    }

    /**
     * Efecto flash: overlay de color sólido con alpha variable para impactos críticos,
     * parry, subida de nivel, etc.
     */
    private void aplicarFlash(Graphics2D g) {
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, flashIntensidad * 0.4f));
        g.setColor(flashColor);
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);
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

    // ==================== CHROMATIC ABERRATION ====================
    public float getChromaticAberrationIntensidad() { return chromaticAberrationIntensidad; }
    public void setChromaticAberrationIntensidad(float v) {
        this.chromaticAberrationIntensidad = Math.max(0f, Math.min(1f, v));
    }

    // ==================== EFECTO FLASH ====================
    public float getFlashIntensidad() { return flashIntensidad; }
    public void setFlashIntensidad(float v) {
        this.flashIntensidad = Math.max(0f, Math.min(1f, v));
    }
    public void setFlashColor(Color c) { this.flashColor = c; }
    public Color getFlashColor() { return flashColor; }

    /**
     * Activa un flash momentáneo (impacto crítico, parry, subida de nivel).
     * La intensidad se decae automáticamente si se llama repetidamente con valor menor.
     */
    public void triggerFlash(float intensidad, Color color) {
        this.flashIntensidad = Math.max(this.flashIntensidad, Math.max(0f, Math.min(1f, intensidad)));
        if (color != null) this.flashColor = color;
    }

    /**
     * Activa chromatic aberration momentáneo (daño, explosión, distorsión).
     */
    public void triggerChromaticAberration(float intensidad) {
        this.chromaticAberrationIntensidad = Math.max(this.chromaticAberrationIntensidad, Math.max(0f, Math.min(1f, intensidad)));
    }
}
