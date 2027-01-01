package graficos;

/**
 * Ondas expansivas (anillos) para impactos, muertes y cambios de fase de jefe.
 * Pool fijo de 12 ondas sin allocations por frame. La posición es de mundo y se
 * convierte a pantalla con la cámara y el shake igual que las entidades.
 * El radio crece con ease-out y el anillo se desvanece rápido.
 */
public final class OndasImpacto {

    private static final int MAX = 12;

    private static final float[] xs = new float[MAX];
    private static final float[] ys = new float[MAX];
    private static final float[] radioIni = new float[MAX];
    private static final float[] radioFin = new float[MAX];
    private static final int[] vidas = new int[MAX];
    private static final int[] vidasMax = new int[MAX];
    private static final int[] edades = new int[MAX];
    private static final int[] colores = new int[MAX];
    private static final int[] grosores = new int[MAX];

    private static int siguiente = 0;

    private OndasImpacto() {}

    /** Registra una onda expansiva (color ARGB, grosor en píxeles, duración en ticks). */
    public static void agregar(double mundoX, double mundoY, float rIni, float rFin, int duracion, int color, int grosor) {
        int i = siguiente;
        siguiente = (siguiente + 1) % MAX;
        xs[i] = (float) mundoX;
        ys[i] = (float) mundoY;
        radioIni[i] = rIni;
        radioFin[i] = rFin;
        vidas[i] = Math.max(1, duracion);
        vidasMax[i] = Math.max(1, duracion);
        edades[i] = 0;
        colores[i] = color;
        grosores[i] = Math.max(1, grosor);
    }

    /** Anillo pequeño de impacto (más grande y dorado en críticos). */
    public static void ondaImpacto(double x, double y, boolean critico) {
        if (critico) {
            agregar(x, y, 6f, 46f, 20, 0xFFFFD24A, 3);
        } else {
            agregar(x, y, 5f, 26f, 14, 0xFFFFFFFF, 2);
        }
    }

    /** Onda de muerte: pequeña para enemigos normales, grande para jefes. */
    public static void ondaMuerte(double x, double y, boolean jefe) {
        if (jefe) {
            agregar(x, y, 16f, 170f, 36, 0xFFFFD24A, 5);
            agregar(x, y, 8f, 110f, 28, 0xFFFF4D5E, 3);
        } else {
            agregar(x, y, 6f, 46f, 20, 0xFFFFE9A8, 2);
        }
    }

    /** Onda de cambio de fase del jefe (violácea). */
    public static void ondaJefe(double x, double y) {
        agregar(x, y, 14f, 185f, 38, 0xFFCC66FF, 5);
        agregar(x, y, 6f, 120f, 30, 0xFFFFFFFF, 3);
    }

    /** Avanza un tick (hilo de actualización). */
    public static void actualizar() {
        for (int i = 0; i < MAX; i++) {
            if (vidas[i] > 0) {
                vidas[i]--;
                edades[i]++;
            }
        }
    }

    /** Limpia todas las ondas activas (cambio de estado). */
    public static void limpiar() {
        for (int i = 0; i < MAX; i++) {
            vidas[i] = 0;
        }
    }

    public static void construirRenderState(RenderState rs, Pantalla pantalla) {
        construirRenderState(rs, pantalla.obtenerCompensacionX(), pantalla.obtenerCompensacionY(),
            pantalla.obtenerShakeX(), pantalla.obtenerShakeY());
    }

    /** Variante testeable sin Pantalla. */
    public static void construirRenderState(RenderState rs, int camX, int camY, int shakeX, int shakeY) {
        for (int i = 0; i < MAX; i++) {
            if (vidas[i] <= 0) continue;
            float t = 1f - ((float) vidas[i] / Math.max(1, vidasMax[i])); // 0 -> 1
            float eased = EstiloUI.easeOutCubic(t);
            int radio = Math.round(radioIni[i] + (radioFin[i] - radioIni[i]) * eased);
            if (radio <= 0) continue;
            float alfa = (1f - t) * (1f - t);
            int a = Math.max(0, Math.min(255, Math.round(alfa * 255f)));
            if (a <= 0) continue;
            int color = (colores[i] & 0x00FFFFFF) | (a << 24);
            int grosor = Math.max(1, Math.round(grosores[i] * (1f - t * 0.65f)));
            int sx = Math.round(xs[i]) - camX - shakeX;
            int sy = Math.round(ys[i]) - camY - shakeY;
            rs.circulos.add(new RenderState.CirculoSnapshot(sx, sy, radio, grosor, color));
        }
    }
}
