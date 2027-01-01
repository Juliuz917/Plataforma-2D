package graficos;

/**
 * Números de daño/curación flotantes ("pop text").
 * Pool fijo sin allocations por frame: los textos se crean al dispararse el
 * evento y las posiciones/edades/tamaños viven en arrays reutilizables.
 *
 * Se dibujan como texto UI (espacio de pantalla) convertido desde coordenadas
 * de mundo con la cámara y el shake actuales. La subida usa ease-out y el
 * tamaño hace un "pop" (2x -> 1x) los primeros ticks.
 */
public final class NumerosDanio {

    private static final int MAX = 48;

    private static final String[] textos = new String[MAX];
    private static final float[] xs = new float[MAX];
    private static final float[] ys = new float[MAX];
    private static final int[] vidas = new int[MAX];
    private static final int[] vidasMax = new int[MAX];
    private static final int[] edades = new int[MAX];
    private static final int[] colores = new int[MAX];
    private static final boolean[] criticos = new boolean[MAX];

    private static int siguiente = 0;

    private NumerosDanio() {}

    /** Daño infligido a un enemigo. */
    public static void agregar(double mundoX, double mundoY, int cantidad, boolean critico) {
        if (cantidad <= 0) return;
        String texto = (critico ? "!" + cantidad + "!" : "-" + cantidad);
        int color = critico ? EstiloUI.ORO : 0xFFFFFFFF;
        activar(mundoX, mundoY, texto, color, critico ? 46 : 36, critico);
    }

    /** Daño recibido por el jugador (rojo). */
    public static void agregarJugador(double mundoX, double mundoY, int cantidad) {
        if (cantidad <= 0) return;
        activar(mundoX, mundoY, "-" + cantidad, EstiloUI.ROJO, 42, true);
    }

    /** Curación (verde, con signo +). */
    public static void agregarCuracion(double mundoX, double mundoY, int cantidad) {
        if (cantidad <= 0) return;
        activar(mundoX, mundoY, "+" + cantidad, EstiloUI.VERDE, 36, false);
    }

    private static void activar(double mundoX, double mundoY, String texto, int color, int duracion, boolean critico) {
        int i = siguiente;
        siguiente = (siguiente + 1) % MAX;
        textos[i] = texto;
        xs[i] = (float) mundoX;
        ys[i] = (float) mundoY;
        vidas[i] = duracion;
        vidasMax[i] = duracion;
        edades[i] = 0;
        colores[i] = color;
        criticos[i] = critico;
    }

    /** Avanza la animación un tick (llamado desde el hilo de actualización). */
    public static void actualizar() {
        for (int i = 0; i < MAX; i++) {
            if (vidas[i] > 0) {
                vidas[i]--;
                edades[i]++;
            }
        }
    }

    /** Limpia todos los números activos (cambio de estado). */
    public static void limpiar() {
        for (int i = 0; i < MAX; i++) {
            vidas[i] = 0;
            textos[i] = null;
        }
    }

    /**
     * Puebla el RenderState con los números activos.
     * @param pantalla usada para leer cámara y shake (mismas compensaciones que el mundo)
     */
    public static void construirRenderState(RenderState rs, Pantalla pantalla) {
        construirRenderState(rs, pantalla.obtenerCompensacionX(), pantalla.obtenerCompensacionY(),
            pantalla.obtenerShakeX(), pantalla.obtenerShakeY());
    }

    /** Variante testeable sin Pantalla: recibe cámara y shake ya resueltos. */
    public static void construirRenderState(RenderState rs, int camX, int camY, int shakeX, int shakeY) {
        for (int i = 0; i < MAX; i++) {
            if (vidas[i] <= 0 || textos[i] == null) continue;

            float t = 1f - ((float) vidas[i] / Math.max(1, vidasMax[i])); // 0 al nacer -> 1 al morir
            float subida = EstiloUI.easeOutCubic(t) * (criticos[i] ? 32f : 24f);

            int sx = Math.round(xs[i]) - camX - shakeX;
            int sy = Math.round(ys[i]) - camY - shakeY - Math.round(subida);

            // Pop de escala: 2x durante los primeros ticks, luego 1x
            int edad = edades[i];
            int escala = (edad < (criticos[i] ? 5 : 2)) ? 2 : 1;

            // Desvanecido en los últimos 10 ticks
            float alpha = 1f;
            if (vidas[i] < 10) {
                alpha = vidas[i] / 10f;
                if (alpha < 0f) alpha = 0f;
            }
            int color = EstiloUI.conAlpha(colores[i], alpha);

            String texto = textos[i];
            int tx = sx - EstiloUI.anchoTexto(texto, escala) / 2;
            // Sombra + texto (ambos respetan el alfa final del texto)
            EstiloUI.texto(rs, texto, tx + 1, sy + 1, EstiloUI.conAlpha(0xFF000000, alpha * 0.8f), escala);
            EstiloUI.texto(rs, texto, tx, sy, color, escala);
        }
    }
}
