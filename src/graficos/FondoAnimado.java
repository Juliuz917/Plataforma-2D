package graficos;

/**
 * Fondo animado ligero para menús: campo de estrellas con parpadeo y deriva lenta,
 * luciérnagas doradas flotantes y estrellas fugaces ocasionales.
 * Todo es determinista a partir del tick (sin estado mutable ni aleatoriedad por frame)
 * y se dibuja con rectángulos UI de bajo coste.
 */
public final class FondoAnimado {

    private static final int NUM_ESTRELLAS = 56;
    private static final int NUM_LUCIERNAGAS = 5;
    private static final int CICLO_FUGACES = 520; // frames entre estrella fugaz y estrella fugaz

    private FondoAnimado() {}

    /** Pseudo-aleatorio determinista 0..1 a partir de una semilla entera. */
    private static float hash(int semilla) {
        int x = semilla * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        x ^= (x >>> 16);
        return (x & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
    }

    /**
     * Dibuja el fondo animado sobre el degradado actual del RenderState.
     * Debe llamarse DESPUÉS de EstiloUI.fondoDegradado y ANTES de paneles/textos.
     */
    public static void dibujar(RenderState rs, int w, int h, int tick) {
        if (w <= 0 || h <= 0) return;

        // ---- Estrellas: parpadeo + deriva vertical muy lenta ----
        for (int i = 0; i < NUM_ESTRELLAS; i++) {
            float rx = hash(i * 7 + 1);
            float ry = hash(i * 13 + 3);
            float rFase = hash(i * 29 + 5);
            float rVel = hash(i * 41 + 9);
            float rTam = hash(i * 53 + 11);

            int bx = (int) (rx * w);
            int tam = (rTam > 0.86f) ? 2 : 1;
            // Deriva descendente, envuelve al salir por abajo
            int drift = (int) ((tick * (0.08f + rVel * 0.22f)) + ry * h);
            int y = drift % (h + 8) - 4;

            // Parpadeo senoidal individual
            float twinkle = 0.45f + 0.55f * (float) Math.abs(Math.sin(tick * (0.02f + rFase * 0.045f) + rFase * 6.283f));
            int alpha = (int) (twinkle * (tam == 2 ? 190 : 130));
            if (alpha <= 6) continue;

            // Tinte: mayormente blanco azulado, algunas doradas
            int rgb = (rFase > 0.82f) ? 0xFFE8D48A : (rFase > 0.55f ? 0xFF9FD8FF : 0xFFDCE8FF);
            int color = (alpha << 24) | (rgb & 0x00FFFFFF);
            EstiloUI.rect(rs, bx, y, tam, tam, color, 0);
        }

        // ---- Luciérnagas: puntos dorados que flotan con trayectoria senoidal ----
        for (int i = 0; i < NUM_LUCIERNAGAS; i++) {
            float fx = hash(i * 61 + 17);
            float fy = hash(i * 67 + 19);
            float fFase = hash(i * 71 + 23);
            float fVel = 0.6f + hash(i * 73 + 29) * 0.8f;

            int baseX = (int) (fx * w);
            int baseY = (int) (fy * h * 0.85f) + 12;
            int x = baseX + (int) (Math.sin(tick * 0.018 * fVel + fFase * 6.283f) * 26);
            int y = baseY + (int) (Math.cos(tick * 0.013 * fVel + fFase * 4.0f) * 14);
            if (x < -4 || x > w + 4) continue;
            y = ((y % (h + 16)) + (h + 16)) % (h + 16) - 8;

            float brillo = 0.5f + 0.5f * (float) Math.sin(tick * 0.055 * fVel + fFase * 6.283f);
            int alphaNucleo = (int) (60 + brillo * 150);
            int alphaHalo = (int) (18 + brillo * 42);

            // Halo muy tenue 3x3 y núcleo 1x1 para que no parezca un cuadrado sólido
            EstiloUI.rect(rs, x - 1, y - 1, 3, 3, ((alphaHalo / 3) << 24) | 0xFFFFE08A, 0);
            EstiloUI.rect(rs, x, y, 1, 1, (alphaNucleo << 24) | 0xFFFFF0B8, 0);
        }

        // ---- Estrella fugaz ocasional (una cada ~8.5 s) ----
        int fase = Math.floorMod(tick, CICLO_FUGACES);
        int duracion = 26;
        if (fase < duracion) {
            float t = fase / (float) duracion;
            // Recorre diagonal desde zona superior izquierda hacia derecha-abajo
            int inicioX = (int) (w * 0.55f);
            int inicioY = (int) (h * 0.06f);
            int x = inicioX + (int) (t * 220f);
            int y = inicioY + (int) (t * 140f);
            float desvanecer = (float) Math.sin(t * Math.PI); // aparece y desaparece suave
            for (int k = 0; k < 7; k++) {
                int px = x - k * 5;
                int py = y - k * 3;
                int alpha = (int) (desvanecer * (200 - k * 26));
                if (alpha <= 0) continue;
                int color = (alpha << 24) | 0xFFF2FBFF;
                EstiloUI.rect(rs, px, py, k == 0 ? 3 : 2, k == 0 ? 3 : 2, color, 0);
            }
        }
    }
}
