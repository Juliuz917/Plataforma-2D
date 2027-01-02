package graficos;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import java.util.*;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

/**
 * Pantalla de renderizado con aceleración GPU real - Versión optimizada.
 * Mejoras:
 * - Batch rendering de entidades por imagen (minimiza cambios de estado GPU)
 * - Culling frustum optimizado con AABB
 * - Pool de objetos reutilizables para evitar allocations/GC
 * - Cache de tiles con atlas (drawImage con source rect)
 * - Text rendering via cached bitmap atlas (1 drawImage por string)
 * - VolatileImage con validación y fallback robusto
 * - Compositing por hardware (SRC_OVER, AlphaComposite)
 */
public class Pantalla {
    public static final int LADO_SPRITE = 32;
    
    private final int ancho;
    private final int alto;
    
    // Buffer principal: VolatileImage (GPU) con fallback a BufferedImage (software)
    private BufferedImage bufferSoftware;
    private Graphics2D g2dSoftware;
    private VolatileImage bufferVolatil;
    private Graphics2D g2dVolatil;
    private boolean usarVolatil = false;
    private Graphics2D g2d; // Referencia al buffer activo (volatil o software)
    
    // Caché de tiles renderizados (Sprite -> BufferedImage)
    private final Map<Sprite, BufferedImage> cacheTiles = new IdentityHashMap<>();
    
    // Screen shake - modelo de trauma (trauma * trauma para punch inicial y decaimiento suave)
    private float shakeTrauma = 0f; // 0.0 a 1.0
    private float shakeOffsetX = 0f;
    private float shakeOffsetY = 0f;
    private static final float SHAKE_INTENSIDAD_BASE = 12f; // píxeles máximos de offset
    private static final float SHAKE_TRAUMA_DECAY = 0.92f; // decaimiento por frame
    private final Random shakeRandom = new Random();
    
    // Fade transition
    private float fadeAlpha = 0f;

    // Crossfade de transición: copia del último fotograma del estado saliente
    private BufferedImage snapshotTransicion;
    private volatile boolean snapshotSolicitado = false;
    private boolean snapshotDisponible = false;

    // Cache de trazos para ondas expansivas (grosor -> BasicStroke)
    private final Map<Integer, BasicStroke> strokeCache = new HashMap<>();
    
    // Compensación de cámara
    private int compensacionX = 0;
    private int compensacionY = 0;
    
    // Tiempo global para animaciones suaves (volatile para visibilidad cross-thread)
    private volatile long tiempoAnimacion = 0;
    
    // Pool de objetos reutilizables para evitar allocations en hot path
    private final Color colorCache = new Color(0, 0, 0, 0);
    private final AlphaComposite alphaCacheSrc = AlphaComposite.Src;
    private final AlphaComposite alphaCacheSrcOver = AlphaComposite.SrcOver;
    private final AlphaComposite[] alphaCache = new AlphaComposite[256]; // cache alpha 0-255
    
    // Cache de GradientPaint para gradientes UI/fondos
    private final Map<Integer, GradientPaint> gradienteCache = new HashMap<>();
    
    // Cache de Color para UI (evita new Color por frame)
    private final Map<Integer, Color> colorCacheUI = new HashMap<>();
    
    // Cache de Color para flash rojo (alpha variable)
    private final Map<Integer, Color> colorCacheFlash = new HashMap<>() {{
        for (int a = 0; a <= 255; a++) put(a, new Color(255, 0, 0, a));
    }};
    
    // Fuente bitmap para renderizado de texto
    private FuenteBitmap fuenteBitmap;

    // Sistema de iluminación dinámica (light map con gradientes radiales)
    private SistemaIluminacion iluminacion;

    // Post-proceso (vignette, bloom, color grading)
    private PostProceso postProceso;

    public Pantalla(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        
        // Pre-calcular cache de alpha (0-255)
        for (int i = 0; i < 256; i++) {
            alphaCache[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / 255f);
        }
        
        // Buffer software con Graphics2D
        bufferSoftware = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
        g2dSoftware = bufferSoftware.createGraphics();
        // Pixel-art: AA OFF, RENDER_SPEED, bilinear para escalado
        g2dSoftware.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2dSoftware.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g2dSoftware.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g2dSoftware.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        
        // Intentar VolatileImage para aceleración por GPU
        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice gd = ge.getDefaultScreenDevice();
            GraphicsConfiguration gc = gd.getDefaultConfiguration();
            bufferVolatil = gc.createCompatibleVolatileImage(ancho, alto, Transparency.TRANSLUCENT);
            if (bufferVolatil != null) {
                g2dVolatil = (Graphics2D) bufferVolatil.getGraphics();
                g2dVolatil.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
                g2dVolatil.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
                g2dVolatil.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
                g2dVolatil.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                usarVolatil = true;
                g2d = g2dVolatil;
                System.out.println("Pantalla: VolatileImage (GPU) activado");
            }
        } catch (Exception e) {
            System.err.println("Pantalla: VolatileImage no disponible, usando software: " + e.getMessage());
            usarVolatil = false;
        }
        
        if (!usarVolatil) {
            g2d = g2dSoftware;
        }
        
        // Inicializar fuente bitmap para texto
        fuenteBitmap = new FuenteBitmap(this);

        // Inicializar sistema de iluminación (valores suaves para no oscurecer demasiado)
        iluminacion = new SistemaIluminacion(ancho, alto);
        iluminacion.setColorAmbiente(0xFF151525); // Noche oscura pero no negra
        iluminacion.setOpacidadLuz(0.55f); // Opacidad reducida para mejor visibilidad

        // Sin luces permanentes: los halos dañaban la legibilidad del mapa.
        // La iluminación dinámica puede reactivarse desde el nivel en el futuro.
        iluminacion.limpiarLuces();

        // Inicializar post-proceso (valores reducidos para mejor FPS)
        postProceso = new PostProceso(ancho, alto);
        postProceso.setVignetteIntensidad(0.15f);
        postProceso.setBloomIntensidad(0.05f);
        postProceso.setBrillo(1.0f);

        // Configurar sprite de sombra pre-renderizado para dibujar sombras sin RadialGradientPaint cada frame
        setSombraSprite(Sprite.sombraSprite);
    }

    /**
     * Actualiza la posición de la luz del jugador (primera luz agregada).
     * Se llama desde EstadoJugando cada frame con la posición del jugador.
     */
    public void actualizarLuzJugador(float x, float y) {
        if (!iluminacion.getLuces().isEmpty()) {
            Luz l = iluminacion.getLuces().get(0);
            l.setPosicion(x, y);
        }
    }

    /**
     * Devuelve el sistema de iluminación para acceso externo (ej. agregar luces de antorchas en Nivel).
     */
    public SistemaIluminacion getIluminacion() { return iluminacion; }

    /**
     * Aplica el light map como overlay sobre la escena renderizada.
     * Debe llamarse al final de renderizarRenderState(), después de dibujar todo lo demás.
     */
    public void aplicarIluminacion(Graphics2D g) {
        Image lm = iluminacion.obtenerLightMap();
        if (lm == null) return;

        // Dibujar el light map con SRC_OVER para oscurecer y resaltar luces
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(lm, 0, 0, null);
    }

    /**
     * Aplica efectos de post-proceso (vignette, bloom, color grading).
     * Debe llamarse después de aplicarIluminacion().
     */
    public void aplicarPostProceso(Graphics2D g) {
        postProceso.aplicar(g);
    }

    /**
     * Devuelve el sistema de post-proceso para acceso externo.
     */
    public PostProceso getPostProceso() { return postProceso; }
    
    /**
     * Actualiza la vida normalizada del jugador (0 = crítica, 1 = llena) para
     * intensificar la vignette cuando hay poca vida.
     */
    public void setVidaJugador(float vidaNormalizada) {
        postProceso.setVidaJugador(vidaNormalizada);
    }
    
    public int obtenerAncho() { return ancho; }
    public int obtenerAlto() { return alto; }
    
    // Debe llamarse una vez por frame para actualizar tiempo y shake
    public void actualizarFrame() {
        tiempoAnimacion++;
        actualizarShake();

        // Actualizar light map si cambió algo
        iluminacion.actualizar();
        
    }

    /** Valida el buffer acelerado justo antes de cada render/reintento. */
    public void validarBufferFinal() {
        if (!usarVolatil || bufferVolatil == null || g2dVolatil == null) return;
        int validacion = bufferVolatil.validate(g2dVolatil.getDeviceConfiguration());
        if (validacion != VolatileImage.IMAGE_INCOMPATIBLE) return;

        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice gd = ge.getDefaultScreenDevice();
            GraphicsConfiguration gc = gd.getDefaultConfiguration();
            g2dVolatil.dispose();
            bufferVolatil.flush();
            bufferVolatil = gc.createCompatibleVolatileImage(ancho, alto, Transparency.TRANSLUCENT);
            g2dVolatil = (Graphics2D) bufferVolatil.getGraphics();
            g2dVolatil.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g2dVolatil.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g2dVolatil.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            g2dVolatil.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d = g2dVolatil;
        } catch (Exception e) {
            if (g2dVolatil != null) g2dVolatil.dispose();
            if (bufferVolatil != null) bufferVolatil.flush();
            g2dVolatil = null;
            bufferVolatil = null;
            usarVolatil = false;
            g2d = g2dSoftware;
            System.err.println("Pantalla: VolatileImage perdido; usando buffer software: " + e.getMessage());
        }
    }
    
    public long getTiempoAnimacion() { return tiempoAnimacion; }
    
    // Limpiar buffer activo
    public void limpiar() {
        Graphics2D g = obtenerG2D();
        // Usar clearRect en lugar de AlphaComposite.Clear para compatibilidad con VolatileImage
        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(0, 0, 0, 0));
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);
    }
    
    // Package-private para acceso desde Nivel (mismo módulo lógico)
    Graphics2D obtenerG2D() {
        // Retornar el g2d del buffer activo (ya validado en actualizarFrame())
        // Nunca mezclar: si usarVolatil, dibujar siempre en bufferVolatil para que
        // obtenerBufferFinal() muestre lo mismo que se dibujó.
        return g2d;
    }

    /**
     * Dibuja una imagen con rectángulo de origen (source rect) para atlas/spritesheet.
     * Útil para renderizar partes de un sprite (ej. copa de árbol con alpha).
     */
    public void dibujarImagenConSourceRect(BufferedImage img, int dx, int dy, int dw, int dh,
            int sx, int sy, int sw, int sh) {
        Graphics2D g = obtenerG2D();
        if (img != null && g != null) {
            g.drawImage(img, dx, dy, dx + dw, dy + dh, sx, sy, sx + sw, sy + sh, null);
        }
    }
    
    // ==================== DIBUJADO DE SPRITES CON ALPHA BLENDING POR GPU ====================
    
    // Dibujar un sprite usando drawImage (acelerado por GPU)
    public void dibujarSprite(int x, int y, Sprite sprite, boolean fijo) {
        int xp = x;
        int yp = y;
        if (!fijo) {
            xp -= compensacionX + (int)shakeOffsetX;
            yp -= compensacionY + (int)shakeOffsetY;
        }
        
        // Culling básico
        if (xp + sprite.lado < 0 || xp >= ancho || yp + sprite.lado < 0 || yp >= alto) {
            return;
        }
        
        Graphics2D g = obtenerG2D();
        BufferedImage img = sprite.getImagen();
        if (img != null) {
            g.drawImage(img, xp, yp, null);
        }
    }
    
    // Dibujar sprite con alpha adicional (para partículas, flash, etc.)
    public void dibujarSpriteConAlpha(int x, int y, Sprite sprite, float alphaExtra, boolean fijo) {
        int xp = x;
        int yp = y;
        if (!fijo) {
            xp -= compensacionX + (int)shakeOffsetX;
            yp -= compensacionY + (int)shakeOffsetY;
        }
        
        if (xp + sprite.lado < 0 || xp >= ancho || yp + sprite.lado < 0 || yp >= alto) {
            return;
        }
        
        Graphics2D g = obtenerG2D();
        BufferedImage img = sprite.getImagen();
        if (img != null) {
            AlphaComposite composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaExtra);
            g.setComposite(composite);
            g.drawImage(img, xp, yp, null);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }
    
    // Dibujar una BufferedImage arbitraria con alpha adicional (para animaciones de enemigos, etc.)
    public void dibujarImagenConAlpha(int x, int y, BufferedImage img, int w, int h, float alphaExtra, boolean fijo) {
        int xp = x;
        int yp = y;
        if (!fijo) {
            xp -= compensacionX + (int)shakeOffsetX;
            yp -= compensacionY + (int)shakeOffsetY;
        }

        if (xp + w < 0 || xp >= ancho || yp + h < 0 || yp >= alto) {
            return;
        }

        Graphics2D g = obtenerG2D();
        if (img != null) {
            AlphaComposite composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaExtra);
            g.setComposite(composite);
            g.drawImage(img, xp, yp, w, h, null);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    // ==================== CACHÉ DE TILES OPTIMIZADO (drawImage directo) ====================
    
    // Dibujar tile usando caché: genera BufferedImage una vez, luego drawImage directo
    public void dibujarTileConCache(Sprite sprite, int x, int y, boolean fijo) {
        BufferedImage cached = cacheTiles.get(sprite);
        if (cached == null) {
            cached = new BufferedImage(sprite.lado, sprite.lado, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D cg = cached.createGraphics();
            cg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            BufferedImage spriteImg = sprite.getImagen();
            if (spriteImg != null) {
                cg.drawImage(spriteImg, 0, 0, null);
            }
            cg.dispose();
            cacheTiles.put(sprite, cached);
        }
        
        int dx = x;
        int dy = y;
        if (!fijo) {
            dx -= compensacionX + (int)shakeOffsetX;
            dy -= compensacionY + (int)shakeOffsetY;
        }
        
        // Culling
        int lado = sprite.lado;
        if (dx + lado < 0 || dx >= ancho || dy + lado < 0 || dy >= alto) {
            return;
        }
        
        obtenerG2D().drawImage(cached, dx, dy, null);
    }
    
    public void dibujarTileConCache(Sprite sprite, int x, int y) {
        dibujarTileConCache(sprite, x, y, false);
    }
    
    public void limpiarCacheTiles() {
        cacheTiles.clear();
    }
    
    /**
     * Obtiene la imagen cacheada de un tile (para RenderState).
     * Si no existe en caché, la genera y la guarda.
     */
    public BufferedImage obtenerTileCache(Sprite sprite) {
        BufferedImage cached = cacheTiles.get(sprite);
        if (cached == null) {
            cached = new BufferedImage(sprite.lado, sprite.lado, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D cg = cached.createGraphics();
            cg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            BufferedImage spriteImg = sprite.getImagen();
            if (spriteImg != null) {
                cg.drawImage(spriteImg, 0, 0, null);
            }
            cg.dispose();
            cacheTiles.put(sprite, cached);
        }
        return cached;
    }
    
    // ==================== DIBUJADO DE FIGURAS (Graphics2D) ====================
    
    public void dibujarRectangulo(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        Graphics2D g = obtenerG2D();
        g.setColor(new Color(color, true));
        g.fillRect(x, y, w, h);
    }
    
    public void dibujarRectanguloDegradado(int x, int y, int w, int h, int colorArriba, int colorAbajo) {
        if (w <= 0 || h <= 0) return;
        Graphics2D g = obtenerG2D();
        GradientPaint gp = new GradientPaint(x, y, new Color(colorArriba, true), x, y + h, new Color(colorAbajo, true));
        g.setPaint(gp);
        g.fillRect(x, y, w, h);
    }
    
    public void dibujarPanel(int x, int y, int w, int h, int colorFondo, int colorBorde) {
        Graphics2D g = obtenerG2D();
        g.setColor(new Color(colorFondo, true));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(colorBorde, true));
        g.drawRect(x, y, w - 1, h - 1);
    }
    
    // ==================== EFECTOS DE PANTALLA (Graphics2D compositing) ====================
    
    // Flash rojo: overlay aditivo
    public void aplicarFlashRojo(int intensidad) {
        Graphics2D g = obtenerG2D();
        int alpha = Math.min(255, Math.max(0, intensidad));
        float alphaFloat = alpha / 255f;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaFloat));
        g.setColor(new Color(255, 0, 0, alpha));
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);
    }
    
    // Overlay semitransparente
    public void aplicarOverlay(int color, float alpha) {
        Graphics2D g = obtenerG2D();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setColor(new Color(color, true));
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);
    }
    
    // ==================== SCREEN SHAKE - FÍSICA DE RESORTE SUAVE ====================
    
    public synchronized void activarShake(int duracionFrames, float intensidad) {
        // Convertir intensidad a trauma (0-1): intensidad 10 = trauma 1.0 (máximo)
        float nuevoTrauma = Math.min(1.0f, intensidad / 10.0f);
        // Acumular trauma (no reemplazar, para permitir golpes consecutivos)
        shakeTrauma = Math.min(1.0f, shakeTrauma + nuevoTrauma);
    }
    
    /**
     * Activa screen shake direccional (ej. impacto desde un lado).
     * @param direccionX componente X de la dirección del impacto (-1 a 1)
     * @param direccionY componente Y de la dirección del impacto (-1 a 1)
     * @param intensidad fuerza del shake (0-10+)
     */
    public synchronized void activarShakeDireccional(float direccionX, float direccionY, float intensidad) {
        float nuevoTrauma = Math.min(1.0f, intensidad / 10.0f);
        shakeTrauma = Math.min(1.0f, shakeTrauma + nuevoTrauma);
        // Guardar dirección para sesgo del shake
        shakeDirX = direccionX;
        shakeDirY = direccionY;
    }
    
    public synchronized void actualizarShake() {
        // Decaimiento exponencial del trauma
        shakeTrauma *= SHAKE_TRAUMA_DECAY;
        if (shakeTrauma < 0.01f) {
            shakeTrauma = 0f;
            shakeOffsetX = 0f;
            shakeOffsetY = 0f;
            shakeDirX = 0f;
            shakeDirY = 0f;
            return;
        }
        
        // Intensidad del shake: trauma * trauma (cuadrático = punch inicial fuerte, decaimiento suave)
        float intensidad = shakeTrauma * shakeTrauma;
        float offset = SHAKE_INTENSIDAD_BASE * intensidad;
        
        // Shake aleatorio con sesgo direccional
        float rx = (shakeRandom.nextFloat() - 0.5f) * 2.0f;
        float ry = (shakeRandom.nextFloat() - 0.5f) * 2.0f;
        
        // Aplicar sesgo direccional (el shake tiende a ir en la dirección del impacto)
        shakeOffsetX = (rx + shakeDirX * 0.5f) * offset;
        shakeOffsetY = (ry + shakeDirY * 0.5f) * offset;
        
        // Pequeña rotación simulada (desplazamiento diferencial en esquinas)
        // No se puede rotar fácilmente en el pipeline actual, pero el offset diferencial
        // da una sensación de "golpe" más realista.
    }
    
    public synchronized int obtenerShakeX() { return (int)shakeOffsetX; }
    public synchronized int obtenerShakeY() { return (int)shakeOffsetY; }
    
    // Dirección del shake para sesgo (impacto desde un lado)
    private float shakeDirX = 0f;
    private float shakeDirY = 0f;
    
    // ==================== FADE TRANSITION ====================
    
    public void setFade(float alpha) {
        this.fadeAlpha = Math.max(0f, Math.min(1f, alpha));
    }
    
    public float getFade() { return fadeAlpha; }
    
    public void aplicarFade() {
        if (fadeAlpha <= 0f) return;
        Graphics2D g = obtenerG2D();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fadeAlpha));
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);
    }
    
    // ==================== SOMBRAS ====================
    
    public void dibujarSombra(int x, int y, int w, int h, int color, float alpha) {
        Graphics2D g = obtenerG2D();
        int altoSombra = Math.max(2, h / 8);
        int cx = x + w / 2;
        int cy = y + h - altoSombra / 2;

        // Usar sprite de sombra pre-renderizado en lugar de crear RadialGradientPaint cada frame
        if (sombraSpriteRef != null) {
            BufferedImage imgSombra = sombraSpriteRef.getImagen();
            if (imgSombra != null) {
                int sxDraw = cx - imgSombra.getWidth(null) / 2;
                int syDraw = cy - altoSombra / 2;
                AlphaComposite comp = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha);
                g.setComposite(comp);
                g.drawImage(imgSombra, sxDraw, syDraw, null);
                g.setComposite(AlphaComposite.SrcOver);
                return;
            }
        }

        // Fallback: ovalo sólido si no hay sprite de sombra disponible
        int r = (color >> 16) & 0xFF;
        int gr = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = (int) (alpha * 255);
        g.setColor(new Color(r, gr, b, a));
        g.fillOval(cx - w / 2, cy - altoSombra / 2, w, altoSombra);
        g.setColor(Color.BLACK); // Reset
    }
    
    // ==================== CÁMARA ====================
    
    public int obtenerCompensacionX() { return compensacionX; }
    public int obtenerCompensacionY() { return compensacionY; }
    
    public void establecerCompensacion(int x, int y) {
        this.compensacionX = x;
        this.compensacionY = y;
    }
    
    // ==================== TEXTO BITMAP (para RenderState) ====================
    
    private static final int[][] PATRONES_TEXTO = new int[256][];
    
    static {
        PATRONES_TEXTO['0'] = new int[]{0x1F, 0x11, 0x11, 0x11, 0x11, 0x11, 0x1F};
        PATRONES_TEXTO['1'] = new int[]{0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E};
        PATRONES_TEXTO['2'] = new int[]{0x1F, 0x01, 0x01, 0x1F, 0x10, 0x10, 0x1F};
        PATRONES_TEXTO['3'] = new int[]{0x1F, 0x01, 0x01, 0x1F, 0x01, 0x01, 0x1F};
        PATRONES_TEXTO['4'] = new int[]{0x11, 0x11, 0x11, 0x1F, 0x01, 0x01, 0x01};
        PATRONES_TEXTO['5'] = new int[]{0x1F, 0x10, 0x10, 0x1F, 0x01, 0x01, 0x1F};
        PATRONES_TEXTO['6'] = new int[]{0x1F, 0x10, 0x10, 0x1F, 0x11, 0x11, 0x1F};
        PATRONES_TEXTO['7'] = new int[]{0x1F, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01};
        PATRONES_TEXTO['8'] = new int[]{0x1F, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x1F};
        PATRONES_TEXTO['9'] = new int[]{0x1F, 0x11, 0x11, 0x1F, 0x01, 0x01, 0x1F};
        PATRONES_TEXTO['A'] = new int[]{0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11};
        PATRONES_TEXTO['B'] = new int[]{0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E};
        PATRONES_TEXTO['C'] = new int[]{0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E};
        PATRONES_TEXTO['D'] = new int[]{0x1C, 0x12, 0x11, 0x11, 0x11, 0x12, 0x1C};
        PATRONES_TEXTO['E'] = new int[]{0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F};
        PATRONES_TEXTO['F'] = new int[]{0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10};
        PATRONES_TEXTO['G'] = new int[]{0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F};
        PATRONES_TEXTO['H'] = new int[]{0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11};
        PATRONES_TEXTO['I'] = new int[]{0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x1F};
        PATRONES_TEXTO['J'] = new int[]{0x1F, 0x01, 0x01, 0x01, 0x01, 0x11, 0x0E};
        PATRONES_TEXTO['K'] = new int[]{0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11};
        PATRONES_TEXTO['L'] = new int[]{0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F};
        PATRONES_TEXTO['M'] = new int[]{0x11, 0x1B, 0x15, 0x11, 0x11, 0x11, 0x11};
        PATRONES_TEXTO['N'] = new int[]{0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11};
        PATRONES_TEXTO['O'] = new int[]{0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E};
        PATRONES_TEXTO['P'] = new int[]{0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10};
        PATRONES_TEXTO['Q'] = new int[]{0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D};
        PATRONES_TEXTO['R'] = new int[]{0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11};
        PATRONES_TEXTO['S'] = new int[]{0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E};
        PATRONES_TEXTO['T'] = new int[]{0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04};
        PATRONES_TEXTO['U'] = new int[]{0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E};
        PATRONES_TEXTO['V'] = new int[]{0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04};
        PATRONES_TEXTO['W'] = new int[]{0x11, 0x11, 0x11, 0x11, 0x15, 0x15, 0x0A};
        PATRONES_TEXTO['X'] = new int[]{0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11};
        PATRONES_TEXTO['Y'] = new int[]{0x11, 0x11, 0x11, 0x0A, 0x04, 0x04, 0x04};
        PATRONES_TEXTO['Z'] = new int[]{0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F};
        for (char c = 'a'; c <= 'z'; c++) {
            PATRONES_TEXTO[c] = PATRONES_TEXTO[Character.toUpperCase(c)];
        }
        // Vocales acentuadas y signos español -> mismo glifo que su base
        PATRONES_TEXTO['á'] = PATRONES_TEXTO['a']; PATRONES_TEXTO['Á'] = PATRONES_TEXTO['A'];
        PATRONES_TEXTO['é'] = PATRONES_TEXTO['e']; PATRONES_TEXTO['É'] = PATRONES_TEXTO['E'];
        PATRONES_TEXTO['í'] = PATRONES_TEXTO['i']; PATRONES_TEXTO['Í'] = PATRONES_TEXTO['I'];
        PATRONES_TEXTO['ó'] = PATRONES_TEXTO['o']; PATRONES_TEXTO['Ó'] = PATRONES_TEXTO['O'];
        PATRONES_TEXTO['ú'] = PATRONES_TEXTO['u']; PATRONES_TEXTO['Ú'] = PATRONES_TEXTO['U'];
        PATRONES_TEXTO['ü'] = PATRONES_TEXTO['u']; PATRONES_TEXTO['Ü'] = PATRONES_TEXTO['U'];
        PATRONES_TEXTO['ñ'] = PATRONES_TEXTO['n']; PATRONES_TEXTO['Ñ'] = PATRONES_TEXTO['N'];
        PATRONES_TEXTO['¡'] = PATRONES_TEXTO['!']; PATRONES_TEXTO['¿'] = PATRONES_TEXTO['?'];
        PATRONES_TEXTO['·'] = PATRONES_TEXTO['-'];
        PATRONES_TEXTO[' '] = new int[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        PATRONES_TEXTO['.'] = new int[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x04, 0x04};
        PATRONES_TEXTO[','] = new int[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x04, 0x0E};
        PATRONES_TEXTO[':'] = new int[]{0x00, 0x04, 0x04, 0x00, 0x04, 0x04, 0x00};
        PATRONES_TEXTO[';'] = new int[]{0x00, 0x04, 0x04, 0x00, 0x04, 0x04, 0x0E};
        PATRONES_TEXTO['!'] = new int[]{0x04, 0x04, 0x04, 0x04, 0x04, 0x00, 0x04};
        PATRONES_TEXTO['?'] = new int[]{0x1F, 0x01, 0x02, 0x04, 0x00, 0x04, 0x04};
        PATRONES_TEXTO['-'] = new int[]{0x00, 0x00, 0x00, 0x0E, 0x00, 0x00, 0x00};
        PATRONES_TEXTO['_'] = new int[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x1F};
        PATRONES_TEXTO['+'] = new int[]{0x00, 0x04, 0x04, 0x1F, 0x04, 0x04, 0x00};
        PATRONES_TEXTO['='] = new int[]{0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00};
        PATRONES_TEXTO['/'] = new int[]{0x01, 0x02, 0x04, 0x08, 0x10, 0x00, 0x00};
        PATRONES_TEXTO['\\'] = new int[]{0x00, 0x10, 0x08, 0x04, 0x02, 0x01, 0x00};
        PATRONES_TEXTO['|'] = new int[]{0x04, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04};
        PATRONES_TEXTO['&'] = new int[]{0x0E, 0x11, 0x0E, 0x14, 0x14, 0x15, 0x0E};
        PATRONES_TEXTO['@'] = new int[]{0x0E, 0x11, 0x11, 0x15, 0x17, 0x11, 0x0E};
        PATRONES_TEXTO['#'] = new int[]{0x00, 0x1F, 0x05, 0x1F, 0x05, 0x1F, 0x00};
        PATRONES_TEXTO['$'] = new int[]{0x0E, 0x10, 0x1C, 0x12, 0x0C, 0x01, 0x0E};
        PATRONES_TEXTO['%'] = new int[]{0x11, 0x0A, 0x04, 0x08, 0x09, 0x01, 0x11};
        PATRONES_TEXTO['*'] = new int[]{0x00, 0x05, 0x0A, 0x1F, 0x0A, 0x05, 0x00};
        PATRONES_TEXTO['('] = new int[]{0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E};
        PATRONES_TEXTO[')'] = new int[]{0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E};
        PATRONES_TEXTO['['] = new int[]{0x1F, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F};
        PATRONES_TEXTO[']'] = new int[]{0x1F, 0x01, 0x01, 0x01, 0x01, 0x01, 0x1F};
        PATRONES_TEXTO['{'] = new int[]{0x0C, 0x12, 0x11, 0x11, 0x13, 0x0A, 0x06};
        PATRONES_TEXTO['}'] = new int[]{0x06, 0x0A, 0x13, 0x11, 0x11, 0x12, 0x0C};
        PATRONES_TEXTO['<'] = new int[]{0x00, 0x08, 0x0C, 0x0E, 0x0C, 0x08, 0x00};
        PATRONES_TEXTO['>'] = new int[]{0x00, 0x02, 0x06, 0x0E, 0x06, 0x02, 0x00};
        PATRONES_TEXTO['\"'] = new int[]{0x00, 0x0A, 0x0A, 0x00, 0x00, 0x00, 0x00};
        PATRONES_TEXTO['\''] = new int[]{0x00, 0x04, 0x04, 0x00, 0x00, 0x00, 0x00};
        PATRONES_TEXTO['`'] = new int[]{0x00, 0x04, 0x04, 0x00, 0x00, 0x00, 0x00};
        PATRONES_TEXTO['~'] = new int[]{0x00, 0x00, 0x0A, 0x1F, 0x00, 0x00, 0x00};
    }
    
    private static final class ClaveTextoBitmap {
        final String texto;
        final int color;
        final int escala;

        ClaveTextoBitmap(String texto, int color, int escala) {
            this.texto = texto;
            this.color = color;
            this.escala = escala;
        }

        @Override
        public int hashCode() {
            int resultado = texto.hashCode();
            resultado = 31 * resultado + color;
            return 31 * resultado + escala;
        }

        @Override
        public boolean equals(Object otro) {
            if (this == otro) return true;
            if (!(otro instanceof ClaveTextoBitmap)) return false;
            ClaveTextoBitmap clave = (ClaveTextoBitmap) otro;
            return color == clave.color && escala == clave.escala && texto.equals(clave.texto);
        }
    }

    // Limitar el caché para que los textos dinámicos (p. ej. números del HUD) no crezcan sin límite.
    private final Map<ClaveTextoBitmap, BufferedImage> cacheTextoBitmap = new LinkedHashMap<ClaveTextoBitmap, BufferedImage>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ClaveTextoBitmap, BufferedImage> eldest) {
            return size() > 256;
        }
    };

    /**
     * Dibuja texto bitmap desde una imagen cacheada: un drawImage por cadena, en vez de
     * decenas de fillRect por carácter en cada frame.
     */
    private void dibujarTextoBitmap(Graphics2D g, String texto, int x, int y, int color, float escala) {
        if (texto == null || texto.isEmpty()) return;
        int escalaInt = Math.max(1, (int) escala);
        ClaveTextoBitmap clave = new ClaveTextoBitmap(texto, color, escalaInt);
        BufferedImage imagen;
        synchronized (cacheTextoBitmap) {
            imagen = cacheTextoBitmap.get(clave);
            if (imagen == null) {
                imagen = crearImagenTextoBitmap(texto, color, escalaInt);
                cacheTextoBitmap.put(clave, imagen);
            }
        }
        g.drawImage(imagen, x, y, null);
        g.setColor(Color.BLACK);
    }

    private BufferedImage crearImagenTextoBitmap(String texto, int color, int escala) {
        int anchoTexto = Math.max(1, texto.length() * 6 * escala);
        int altoTexto = 7 * escala;
        BufferedImage imagen = new BufferedImage(anchoTexto, altoTexto, BufferedImage.TYPE_INT_ARGB);
        int[] pixeles = ((DataBufferInt) imagen.getRaster().getDataBuffer()).getData();
        for (int indice = 0; indice < texto.length(); indice++) {
            char caracter = texto.charAt(indice);
            int[] patron = caracter < PATRONES_TEXTO.length ? PATRONES_TEXTO[caracter] : null;
            if (patron == null) continue;
            int origenX = indice * 6 * escala;
            for (int fila = 0; fila < 7; fila++) {
                int bits = patron[fila];
                for (int columna = 0; columna < 5; columna++) {
                    if ((bits & (1 << (4 - columna))) == 0) continue;
                    int px = origenX + columna * escala;
                    int py = fila * escala;
                    for (int dy = 0; dy < escala; dy++) {
                        int inicio = (py + dy) * anchoTexto + px;
                        for (int dx = 0; dx < escala; dx++) {
                            pixeles[inicio + dx] = color;
                        }
                    }
                }
            }
        }
        return imagen;
    }
    
    // Referencia al sprite de sombra pre-renderizado (para dibujar sombras sin RadialGradientPaint cada frame)
    private Sprite sombraSpriteRef;

    public void setSombraSprite(Sprite sombra) {
        this.sombraSpriteRef = sombra;
    }

    // ==================== RENDERIZAR RENDER STATE (para hilo de render) ====================
    
    /**
     * Renderiza todo el RenderState en el buffer activo.
     * Dibujo directo sin crear estructuras temporales por frame (reduce GC y lag).
     * Debe llamarse cada frame desde el hilo de renderizado.
     */
    public void renderizarRenderState(RenderState rs) {
        renderizarRenderState(rs, null, 0f);
    }

    /**
     * Variante con interpolación de render entre el estado anterior y el actual.
     * @param anterior estado del tick previo (null para desactivar interpolación)
     * @param alpha factor 0..1 entre el tick anterior y el actual
     */
    public void renderizarRenderState(RenderState rs, RenderState anterior, float alphaInterp) {
        // Antes de limpiar el buffer, si se pidió un snapshot para crossfade,
        // copiar el fotograma anterior (aún contenido en el buffer).
        capturarSnapshotSiSolicitado();
        boolean interpolar = anterior != null && alphaInterp > 0f && alphaInterp < 1f;
        // Interpolación suave de la cámara (solo si el salto es razonable; cambios de
        // estado o teletransportes grandes usan la cámara actual sin interpolar).
        int camX = rs.camaraX;
        int camY = rs.camaraY;
        if (interpolar) {
            if (Math.abs(rs.camaraX - anterior.camaraX) < 64) {
                camX = Math.round(anterior.camaraX + (rs.camaraX - anterior.camaraX) * alphaInterp);
            }
            if (Math.abs(rs.camaraY - anterior.camaraY) < 64) {
                camY = Math.round(anterior.camaraY + (rs.camaraY - anterior.camaraY) * alphaInterp);
            }
        }

        Graphics2D g = obtenerG2D();
        
        // Diagnóstico: contar elementos del RenderState
        if (rs.tiles.isEmpty() && rs.ui.isEmpty() && rs.entidades.isEmpty() && rs.gradientes.isEmpty()) {
            System.err.println("Pantalla: RenderState VACÍO - nada que renderizar!");
        }
        
        // Limpiar buffer activo al inicio de cada frame
        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(0, 0, 0, 0));
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);
        
        // --- 1. Tiles: dibujo directo con atlas (drawImage con source rect) ---
        int shakeX = (int) rs.shakeOffsetX;
        int shakeY = (int) rs.shakeOffsetY;
        for (RenderState.TileSnapshot ts : rs.tiles) {
            int dx = ts.x - camX - shakeX;
            int dy = ts.y - camY - shakeY;
            // Frustum culling con bounds del tile renderizado
            if (dx + ts.width < 0 || dx >= ancho || dy + ts.height < 0 || dy >= alto) continue;
            g.drawImage(ts.imagen,
                dx, dy, dx + ts.width, dy + ts.height,
                ts.sourceX, ts.sourceY, ts.sourceX + ts.width, ts.sourceY + ts.height,
                null);
        }
        
        // --- 2. Sombras usando sprite pre-renderizado (sin RadialGradientPaint por frame) ---
        if (sombraSpriteRef != null) {
            BufferedImage imgSombra = sombraSpriteRef.getImagen();
            if (imgSombra != null) {
                for (RenderState.SombraSnapshot ss : rs.sombras) {
                    int sx = ss.x - camX - shakeX;
                    int sy = ss.y - camY - shakeY;
                    // Centrar sombra en la entidad
                    int sxDraw = sx + (ss.w - imgSombra.getWidth(null)) / 2;
                    int syDraw = sy + ss.h - imgSombra.getHeight(null) / 2;
                    if (sxDraw + imgSombra.getWidth(null) < 0 || sxDraw >= ancho ||
                        syDraw + imgSombra.getHeight(null) < 0 || syDraw >= alto) continue;
                    // Dibujar con alpha de la sombra
                    AlphaComposite comp = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ss.alpha);
                    g.setComposite(comp);
                    g.drawImage(imgSombra, sxDraw, syDraw, null);
                    g.setComposite(AlphaComposite.SrcOver);
                }
            }
        }
        
        // --- 3. Entidades (mundo, con cámara y shake) - dibujo directo por grupo de imagen ---
        renderizarEntidadesBatch(g, rs.entidades, interpolar ? anterior.entidades : null, alphaInterp, true, shakeX, shakeY, camX, camY);
        
        // --- 4. Entidades fijas (UI, partículas fijas - sin cámara ni shake) ---
        renderizarEntidadesBatch(g, rs.entidadesFijas, null, 0f, false, 0, 0, 0, 0);
        
        // --- 4b. Ondas expansivas (anillos de impacto en espacio de mundo ya convertidos) ---
        if (!rs.circulos.isEmpty()) {
            for (RenderState.CirculoSnapshot cs : rs.circulos) {
                if (cs.radio <= 0) continue;
                Color color = colorCacheUI.get(cs.color);
                if (color == null) {
                    color = new Color(cs.color, true);
                    colorCacheUI.put(cs.color, color);
                }
                int gKey = cs.grosor;
                BasicStroke stroke = strokeCache.get(gKey);
                if (stroke == null) {
                    stroke = new BasicStroke(gKey);
                    strokeCache.put(gKey, stroke);
                }
                g.setColor(color);
                g.setStroke(stroke);
                g.drawOval(cs.x - cs.radio, cs.y - cs.radio, cs.radio * 2, cs.radio * 2);
            }
            g.setStroke(new BasicStroke(1f));
        }
        
        // --- 5. Gradientes: cache de GradientPaint por (x,y,w,h,colorArriba,colorAbajo) ---
        for (RenderState.GradienteSnapshot gs : rs.gradientes) {
            if (gs.w <= 0 || gs.h <= 0) continue;
            // Clave simple para cache
            int gradKey = gs.x ^ gs.y ^ gs.w ^ gs.h ^ gs.colorArriba ^ gs.colorAbajo;
            GradientPaint gp = gradienteCache.get(gradKey);
            if (gp == null) {
                gp = new GradientPaint(
                    gs.x, gs.y, new Color(gs.colorArriba, true),
                    gs.x, gs.y + gs.h, new Color(gs.colorAbajo, true)
                );
                gradienteCache.put(gradKey, gp);
            }
            g.setPaint(gp);
            g.fillRect(gs.x, gs.y, gs.w, gs.h);
        }
        g.setPaint(Color.BLACK);
        
        // --- 6. UI / Paneles / Rectángulos (cache de Color para evitar allocations) ---
        for (RenderState.UISnapshot us : rs.ui) {
            if (us.w > 0 && us.h > 0) {
                if (us.colorFondo != 0 || us.colorBorde != 0) {
                    // Cache de colores UI (clave = color int)
                    Color colorFondo = colorCacheUI.get(us.colorFondo);
                    if (colorFondo == null) {
                        colorFondo = new Color(us.colorFondo, true);
                        colorCacheUI.put(us.colorFondo, colorFondo);
                    }
                    Color colorBorde = colorCacheUI.get(us.colorBorde);
                    if (colorBorde == null) {
                        colorBorde = new Color(us.colorBorde, true);
                        colorCacheUI.put(us.colorBorde, colorBorde);
                    }
                    g.setColor(colorFondo);
                    g.fillRect(us.x, us.y, us.w, us.h);
                    if (us.colorBorde != 0) {
                        g.setColor(colorBorde);
                        g.drawRect(us.x, us.y, us.w - 1, us.h - 1);
                    }
                }
            }
            
            // Renderizar texto del elemento UI si existe
            if (us.texto != null && !us.texto.isEmpty()) {
                int tx = us.textoX;
                int ty = us.textoY;
                if (us.centrado) {
                    int escalaInt = Math.max(1, (int) us.escala);
                    int anchoTexto = us.texto.length() * 6 * escalaInt;
                    tx = ancho / 2 - anchoTexto / 2;
                }
                // Dibujar texto píxel a píxel usando fuente bitmap
                dibujarTextoBitmap(g, us.texto, tx, ty, us.textoColor, us.escala);
            }
        }
        
        // --- 7. Flash rojo (daño) - usa alpha cache ---
        if (rs.flashRojoIntensidad > 0) {
            int alpha = Math.min(255, Math.max(0, rs.flashRojoIntensidad));
            g.setComposite(alphaCache[alpha]);
            g.setColor(colorCacheFlash.get(alpha));
            g.fillRect(0, 0, ancho, alto);
            g.setComposite(alphaCacheSrcOver);
        }
        
        // --- 8. Overlay (pausa, etc.) - usa alpha cache ---
        if (rs.overlayAlpha > 0f) {
            int alphaIdx = (int)(rs.overlayAlpha * 255f);
            g.setComposite(alphaCache[alphaIdx]);
            g.setColor(new Color(rs.overlayColor, true));
            g.fillRect(0, 0, ancho, alto);
            g.setComposite(alphaCacheSrcOver);
        }
        
        // --- 9. Fade transition - usa alpha cache ---
        if (rs.fadeAlpha > 0f) {
            int alphaIdx = (int)(rs.fadeAlpha * 255f);
            g.setComposite(alphaCache[alphaIdx]);
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, ancho, alto);
            g.setComposite(alphaCacheSrcOver);
        }

        // --- 10. Iluminación dinámica (light map) ---
        if (rs.usarIluminacion) {
            aplicarIluminacion(g);
        }

        // --- 11. Post-proceso (vignette, bloom, color grading) ---
        if (rs.usarPostProceso) {
            aplicarPostProceso(g);
        }

        // --- 12. Crossfade de transición: último fotograma anterior que se desvanece ---
        if (rs.snapshotAlpha > 0f && snapshotDisponible && snapshotTransicion != null) {
            float alphaSnap = Math.max(0f, Math.min(1f, rs.snapshotAlpha));
            int alphaIdx = (int)(alphaSnap * 255f);
            // Transición direccional: el snapshot saliente se desliza y se desvanece,
            // revelando el nuevo estado por el borde opuesto (sin dejar bandas negras).
            int offsetX = 0, offsetY = 0;
            if (rs.snapshotDirX != 0 || rs.snapshotDirY != 0) {
                float avance = 1f - alphaSnap;
                float eased = avance * avance * (3f - 2f * avance);
                offsetX = Math.round(rs.snapshotDirX * eased * 96f);
                offsetY = Math.round(rs.snapshotDirY * eased * 96f);
            }
            g.setComposite(alphaCache[alphaIdx]);
            g.drawImage(snapshotTransicion, offsetX, offsetY, null);
            g.setComposite(alphaCacheSrcOver);
        }
    }

    /** Pide que el próximo frame copie el buffer actual como snapshot de crossfade. */
    public void solicitarSnapshotTransicion() {
        snapshotSolicitado = true;
    }

    /**
     * Captura el contenido actual del buffer como snapshot del estado saliente.
     * Se ejecuta al inicio de renderizarRenderState, antes de limpiar el buffer.
     */
    private void capturarSnapshotSiSolicitado() {
        if (!snapshotSolicitado) return;
        snapshotSolicitado = false;
        Image origen = obtenerBufferFinal();
        if (origen == null) {
            snapshotDisponible = false;
            return;
        }
        try {
            if (snapshotTransicion == null || snapshotTransicion.getWidth() != ancho || snapshotTransicion.getHeight() != alto) {
                snapshotTransicion = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
            }
            Graphics2D gs = snapshotTransicion.createGraphics();
            gs.setComposite(AlphaComposite.SrcOver);
            gs.setColor(Color.BLACK);
            gs.fillRect(0, 0, ancho, alto);
            gs.drawImage(origen, 0, 0, null);
            gs.dispose();
            snapshotDisponible = true;
        } catch (Exception e) {
            snapshotDisponible = false;
        }
    }
    
    /**
     * Renderiza entidades agrupadas por (imagen, alpha) para minimizar cambios de estado GPU.
     * - Agrupa por BufferedImage + alpha bucket
     * - Usa cache de AlphaComposite (0-255) para evitar allocations
     * - Frustum culling AABB optimizado
     * - Sin allocations en el hot path
     */
    private void renderizarEntidadesBatch(Graphics2D g, List<RenderState.EntitySnapshot> entidades,
            List<RenderState.EntitySnapshot> previas, float alpha, boolean conCamara,
            int shakeX, int shakeY, int camaraX, int camaraY) {
        int n = entidades.size();
        if (n == 0) return;
        boolean puedeInterpolar = previas != null && alpha > 0f && previas.size() == n;

        // --- BATCH RENDERING: agrupar entidades por imagen para minimizar cambios de estado GPU ---
        // Ordenamos las entidades por imagen (identity) para que drawImage se llame
        // con la misma imagen consecutivamente, reduciendo draw calls y estado GPU.
        java.util.Map<BufferedImage, java.util.List<Integer>> grupos = new java.util.LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            RenderState.EntitySnapshot es = entidades.get(i);
            if (es.imagen == null) continue;
            java.util.List<Integer> idxs = grupos.get(es.imagen);
            if (idxs == null) {
                idxs = new java.util.ArrayList<>();
                grupos.put(es.imagen, idxs);
            }
            idxs.add(i);
        }

        // Fase 1: opacos (alpha >= 1.0f), agrupados por imagen
        for (java.util.Map.Entry<BufferedImage, java.util.List<Integer>> e : grupos.entrySet()) {
            BufferedImage img = e.getKey();
            List<Integer> idxs = e.getValue();
            for (int i : idxs) {
                RenderState.EntitySnapshot es = entidades.get(i);
                if (es.alpha < 1.0f) continue;
                int ex = es.x, ey = es.y;
                if (puedeInterpolar) {
                    RenderState.EntitySnapshot pe = previas.get(i);
                    if (pe.imagen == es.imagen && pe.w == es.w && pe.h == es.h
                            && Math.abs(pe.x - es.x) + Math.abs(pe.y - es.y) < 80) {
                        ex = Math.round(pe.x + (es.x - pe.x) * alpha);
                        ey = Math.round(pe.y + (es.y - pe.y) * alpha);
                    }
                }
                int dx = ex;
                int dy = ey;
                if (conCamara) {
                    dx -= camaraX + shakeX;
                    dy -= camaraY + shakeY;
                }
                // Frustum culling AABB
                if (dx + es.w < 0 || dx >= ancho || dy + es.h < 0 || dy >= alto) continue;
                g.drawImage(img, dx, dy, null);
            }
        }

        // Fase 2: translúcidos (alpha < 1.0f) - agrupar por imagen Y alpha para minimizar setComposite
        int lastAlphaIdx = -1;
        BufferedImage lastImg = null;
        for (java.util.Map.Entry<BufferedImage, java.util.List<Integer>> e : grupos.entrySet()) {
            BufferedImage img = e.getKey();
            List<Integer> idxs = e.getValue();
            for (int i : idxs) {
                RenderState.EntitySnapshot es = entidades.get(i);
                if (es.alpha >= 1.0f) continue;
                int ex = es.x, ey = es.y;
                if (puedeInterpolar) {
                    RenderState.EntitySnapshot pe = previas.get(i);
                    if (pe.imagen == es.imagen && pe.w == es.w && pe.h == es.h
                            && Math.abs(pe.x - es.x) + Math.abs(pe.y - es.y) < 80) {
                        ex = Math.round(pe.x + (es.x - pe.x) * alpha);
                        ey = Math.round(pe.y + (es.y - pe.y) * alpha);
                    }
                }
                int dx = ex;
                int dy = ey;
                if (conCamara) {
                    dx -= camaraX + shakeX;
                    dy -= camaraY + shakeY;
                }
                if (dx + es.w < 0 || dx >= ancho || dy + es.h < 0 || dy >= alto) continue;

                int alphaIdx = (int)(es.alpha * 255f);
                if (alphaIdx != lastAlphaIdx || img != lastImg) {
                    g.setComposite(alphaCache[alphaIdx]);
                    lastAlphaIdx = alphaIdx;
                    lastImg = img;
                }
                g.drawImage(img, dx, dy, null);
            }
        }
        if (lastAlphaIdx != -1) {
            g.setComposite(alphaCacheSrcOver);
        }
    }
    
    // ==================== OBTENER BUFFER FINAL PARA BufferStrategy ====================
    
    // Devuelve la imagen renderizada lista para blit a pantalla
    public Image obtenerBufferFinal() {
        if (usarVolatil && bufferVolatil != null) {
            return bufferVolatil;
        }
        return bufferSoftware;
    }

    /** Indica si hay que reconstruir el buffer acelerado tras perder contenido. */
    public boolean contenidoBufferFinalPerdido() {
        return usarVolatil && bufferVolatil != null && bufferVolatil.contentsLost();
    }
    
    // Para compatibilidad: acceso al array de píxeles (ahora delega a bufferSoftware)
    // SOLO USAR PARA DEBUG O COMPATIBILIDAD LEGACY
    public int[] obtenerPixeles() {
        // Sincronizar bufferSoftware desde VolatileImage si es necesario
        if (usarVolatil && bufferVolatil != null) {
            Graphics2D g = bufferSoftware.createGraphics();
            g.drawImage(bufferVolatil, 0, 0, null);
            g.dispose();
        }
        return ((DataBufferInt) bufferSoftware.getRaster().getDataBuffer()).getData();
    }

    // Tamaño real de la ventana (puede diferir del buffer si hay escalado)
    private int pantallaAnchoReal = 816;
    private int pantallaAltoReal = 639;

    public void setTamañoVentanaReal(int ancho, int alto) {
        this.pantallaAnchoReal = ancho;
        this.pantallaAltoReal = alto;
    }
}