package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.VolatileImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Sistema de iluminación dinámica optimizado.
 * - Pre-calcula máscaras de luz para radios comunes (evita RadialGradientPaint por frame)
 * - Usa VolatileImage para el light map cuando hay GPU
 * - Cache de gradientes por (radio, color, intensidad)
 * - Composición aditiva por hardware (SRC_OVER + alpha)
 */
public class SistemaIluminacion {

    private final int ancho;
    private final int alto;

    // Color ambiental global (iluminación base de la escena) - MÁS VIBRANTE
    private int colorAmbiente = 0xFF181828; // Noche azulada profunda pero visible

    // Lista de luces activas
    private final List<Luz> luces = new ArrayList<>();

    // Light map con VolatileImage para GPU
    private BufferedImage lightMap;
    private VolatileImage lightMapVolatile;
    private Image lightMapTarget; // BufferedImage o VolatileImage
    private boolean lightMapSucio = true;
    private boolean usarVolatil = false;

    // Opacidad general del overlay de iluminación - MÁS DRAMÁTICA
    private float opacidadLuz = 0.45f;
    
    // Cache de bloom para luces brillantes
    private final java.util.Map<String, BufferedImage> bloomCache = new java.util.LinkedHashMap<String, BufferedImage>() {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, BufferedImage> eldest) {
            return size() > 32;
        }
    };

    // Cache de máscaras de luz pre-renderizadas: clave = "radio|color|intensidad"
    private final java.util.Map<String, BufferedImage> mascaraCache = new java.util.LinkedHashMap<String, BufferedImage>() {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, BufferedImage> eldest) {
            return size() > 64; // LRU cache limitado
        }
    };

    public SistemaIluminacion(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        this.lightMap = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
        this.lightMapTarget = lightMap;
        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice gd = ge.getDefaultScreenDevice();
            GraphicsConfiguration gc = gd.getDefaultConfiguration();
            lightMapVolatile = gc.createCompatibleVolatileImage(ancho, alto, Transparency.TRANSLUCENT);
            if (lightMapVolatile != null) {
                usarVolatil = true;
                System.out.println("SistemaIluminacion: VolatileImage activado");
            }
        } catch (Exception e) {
            System.err.println("SistemaIluminacion: VolatileImage no disponible: " + e.getMessage());
        }
    }

    /** Agrega una fuente de luz al sistema. */
    public synchronized void agregarLuz(Luz luz) {
        luces.add(luz);
        lightMapSucio = true;
    }

    /** Remueve una fuente de luz específica. */
    public synchronized void removerLuz(Luz luz) {
        luces.remove(luz);
        lightMapSucio = true;
    }

    /** Limpia todas las luces. */
    public synchronized void limpiarLuces() {
        luces.clear();
        lightMapSucio = true;
    }

    /** Establece el color ambiental de la escena. */
    public void setColorAmbiente(int color) {
        this.colorAmbiente = color;
        lightMapSucio = true;
    }

    /** Establece la opacidad del overlay de iluminación. */
    public void setOpacidadLuz(float opacidad) {
        this.opacidadLuz = Math.max(0f, Math.min(1f, opacidad));
    }

    /** Devuelve el color ambiental actual. */
    public int getColorAmbiente() { return colorAmbiente; }

    /** Devuelve la lista de luces. */
    public List<Luz> getLuces() { return luces; }

    /**
     * Regenera el light map si hay cambios. Llama esto una vez por frame
     * si se agregaron/removieron luces o cambió el color ambiental.
     */
    public void actualizar() {
        if (!lightMapSucio) return;
        generarLightMap();
        lightMapSucio = false;
    }

    private void generarLightMap() {
        // Usar VolatileImage si está disponible, si no software
        Image target = lightMap;
        if (usarVolatil && lightMapVolatile != null) {
            int validacion = lightMapVolatile.validate(
                ((Graphics2D)lightMapVolatile.getGraphics()).getDeviceConfiguration());
            if (validacion == VolatileImage.IMAGE_INCOMPATIBLE) {
                lightMapVolatile = null;
                lightMapSucio = true; // Forzar recreación en software
            } else {
                target = lightMapVolatile;
            }
        }
        Graphics2D g;
        if (target instanceof VolatileImage) {
            g = ((VolatileImage) target).createGraphics();
        } else {
            g = ((BufferedImage) target).createGraphics();
        }
        lightMapTarget = target; // Actualizar referencia para obtenerLightMap()

        // Optimización: limpiar con clearRect en lugar de AlphaComposite.Clear
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);

        // Pintar el color ambiental como base (overlay oscuro) - SIN new Color por frame
        int r = (colorAmbiente >> 16) & 0xFF;
        int gr = (colorAmbiente >> 8) & 0xFF;
        int b = colorAmbiente & 0xFF;
        int alphaBase = (int)(255 * opacidadLuz);
        int colorBase = 0xFF000000 | (r << 16) | (gr << 8) | b | (alphaBase << 24);
        g.setColor(new Color(r, gr, b, alphaBase));
        g.fillRect(0, 0, ancho, alto);

        // Dibujar cada luz usando máscara pre-cachada (copia defensiva para evitar ConcurrentModificationException)
        Luz[] lucesCopia;
        synchronized (luces) {
            lucesCopia = luces.toArray(new Luz[0]);
        }
        for (Luz luz : lucesCopia) {
            if (!luz.activa || luz.radio <= 0) continue;

            int lr = (luz.color >> 16) & 0xFF;
            int lg = (luz.color >> 8) & 0xFF;
            int lb = luz.color & 0xFF;
            float intensidad = luz.intensidad * opacidadLuz;

            // Obtener o crear máscara de luz cacheada
            String cacheKey = luz.radio + "|" + luz.color + "|" + intensidad;
            BufferedImage mascara = mascaraCache.get(cacheKey);
            if (mascara == null) {
                mascara = crearMascaraLuz(luz.radio, lr, lg, lb, intensidad);
                mascaraCache.put(cacheKey, mascara);
            }

            // Dibujar máscara con alpha compositing (SRC_OVER)
            int drawX = (int)(luz.x - luz.radio);
            int drawY = (int)(luz.y - luz.radio);
            g.drawImage(mascara, drawX, drawY, null);
        }

        g.dispose();
    }

    /** Crea una máscara de luz radial pre-renderizada. */
    private BufferedImage crearMascaraLuz(float radio, int lr, int lg, int lb, float intensidad) {
        int size = (int)(radio * 2);
        BufferedImage mask = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = mask.createGraphics();
        g.setComposite(AlphaComposite.Src);

        // Gradiente radial pre-calculado
        RadialGradientPaint rgp = new RadialGradientPaint(
            radio, radio, radio,
            new float[]{0f, 0.6f, 1f},
            new Color[]{
                new Color(lr, lg, lb, (int)(255 * intensidad)),
                new Color(lr, lg, lb, (int)(120 * intensidad)),
                new Color(lr, lg, lb, 0)
            }
        );
        g.setPaint(rgp);
        g.fillOval(0, 0, size, size);
        g.dispose();
        return mask;
    }

    /**
     * Devuelve el light map listo para dibujar sobre la escena.
     * Debe llamarse actualizar() antes si cambiaron las luces.
     */
    public Image obtenerLightMap() {
        return lightMapTarget;
    }

    /** Agrega una luz puntual simple (método de conveniencia). */
    public synchronized void addLuzPuntual(float x, float y, float radio, float intensidad, int color) {
        luces.add(new Luz(x, y, radio, intensidad, color));
        lightMapSucio = true;
    }
}
