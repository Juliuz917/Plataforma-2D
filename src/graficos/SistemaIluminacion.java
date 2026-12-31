package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Sistema de iluminación dinámica.
 * Gestiona fuentes de luz y genera un light map (BufferedImage) que se aplica
 * como overlay aditivo sobre la escena para crear efectos de luz, antorchas,
 * resplandor de orbes XP, etc.
 */
public class SistemaIluminacion {

    private final int ancho;
    private final int alto;

    // Color ambiental global (iluminación base de la escena)
    private int colorAmbiente = 0xFF0A0A2E; // Azul muy oscuro (noche)

    // Lista de luces activas
    private final List<Luz> luces = new ArrayList<>();

    // Light map generado (se regenera cuando cambian las luces)
    private BufferedImage lightMap;
    private boolean lightMapSucio = true;

    // Opacidad general del overlay de iluminación (0.0 = sin efecto, 1.0 = máximo)
    private float opacidadLuz = 0.85f;

    public SistemaIluminacion(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        this.lightMap = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
    }

    /** Agrega una fuente de luz al sistema. */
    public void agregarLuz(Luz luz) {
        luces.add(luz);
        lightMapSucio = true;
    }

    /** Remueve una fuente de luz específica. */
    public void removerLuz(Luz luz) {
        luces.remove(luz);
        lightMapSucio = true;
    }

    /** Limpia todas las luces. */
    public void limpiarLuces() {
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
        Graphics2D g = lightMap.createGraphics();
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, ancho, alto);
        g.setComposite(AlphaComposite.SrcOver);

        // Pintar el color ambiental como base (overlay oscuro)
        int r = (colorAmbiente >> 16) & 0xFF;
        int gr = (colorAmbiente >> 8) & 0xFF;
        int b = colorAmbiente & 0xFF;
        g.setColor(new Color(r, gr, b, (int)(255 * opacidadLuz)));
        g.fillRect(0, 0, ancho, alto);

        // Dibujar cada luz como gradiente radial aditivo
        for (Luz luz : luces) {
            if (!luz.activa || luz.radio <= 0) continue;

            int lr = (luz.color >> 16) & 0xFF;
            int lg = (luz.color >> 8) & 0xFF;
            int lb = luz.color & 0xFF;
            float intensidad = luz.intensidad * opacidadLuz;

            // Gradiente radial: centro brillante, bordes transparentes
            RadialGradientPaint rgp = new RadialGradientPaint(
                luz.x, luz.y, luz.radio,
                new float[]{0f, 0.6f, 1f},
                new Color[]{
                    new Color(lr, lg, lb, (int)(255 * intensidad)),
                    new Color(lr, lg, lb, (int)(120 * intensidad)),
                    new Color(lr, lg, lb, 0)
                }
            );
            g.setPaint(rgp);
            g.fillOval(
                (int)(luz.x - luz.radio), (int)(luz.y - luz.radio),
                (int)(luz.radio * 2), (int)(luz.radio * 2)
            );
        }

        g.dispose();
    }

    /**
     * Devuelve el light map listo para dibujar sobre la escena.
     * Debe llamarse actualizar() antes si cambiaron las luces.
     */
    public BufferedImage obtenerLightMap() {
        return lightMap;
    }

    /** Agrega una luz puntual simple (método de conveniencia). */
    public void addLuzPuntual(float x, float y, float radio, float intensidad, int color) {
        luces.add(new Luz(x, y, radio, intensidad, color));
        lightMapSucio = true;
    }
}
