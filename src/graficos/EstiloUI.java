package graficos;

/**
 * Utilidades de estilo para construir UI coherente y legible en el RenderState.
 * Todos los métodos son estáticos y no asignan objetos fuera de los snapshots
 * necesarios (una lista de UI por frame, sin allocations en el render thread).
 *
 * Convenciones de la fuente bitmap:
 *  - carácter de 5x7 px, separación de 1 px -> ancho = len * 6 * escala
 *  - alto = 7 * escala
 *  - los colores son ARGB (el canal alfa se respeta porque la fuente se pinta píxel a píxel)
 *  - el texto centrado se calcula aquí (el flag "centrado" de UISnapshot centra en la
 *    pantalla completa, no en un panel concreto).
 */
public final class EstiloUI {

    // Paleta principal (slate oscuro + acento cian + oro)
    public static final int PANEL = 0xE6121220;
    public static final int PANEL_OSCURO = 0xF20A0A14;
    public static final int PANEL_CLARO = 0xF21C1C30;
    public static final int PANEL_SELECCION = 0xF2182A40;
    public static final int BORDE = 0xFF38385A;
    public static final int BORDE_SUAVE = 0xFF26263E;
    public static final int ACENTO = 0xFF00E5FF;
    public static final int ACENTO_OSCURO = 0xFF007A8A;
    public static final int ORO = 0xFFFFD54A;
    public static final int ORO_OSCURO = 0xFFB8860B;
    public static final int BLANCO = 0xFFFFFFFF;
    public static final int TEXTO_SUAVE = 0xFFC8C8DC;
    public static final int TEXTO_APAGADO = 0xFF8080A0;
    public static final int VERDE = 0xFF5CFF7A;
    public static final int VERDE_OSCURO = 0xFF1E8A32;
    public static final int ROJO = 0xFFFF5566;
    public static final int ROJO_OSCURO = 0xFF8A1E28;
    public static final int SOMBRA_TEXTO = 0xCC000000;

    private EstiloUI() {}

    // ==================== MEDIDAS DE TEXTO ====================

    public static int anchoTexto(String texto, int escala) {
        return texto == null ? 0 : texto.length() * 6 * Math.max(1, escala);
    }

    public static int altoTexto(int escala) {
        return 7 * Math.max(1, escala);
    }

    // ==================== PRIMITIVAS ====================

    public static void rect(RenderState rs, int x, int y, int w, int h, int fondo, int borde) {
        if (w <= 0 || h <= 0) return;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(x, y, w, h, fondo, borde)
            .build());
    }

    public static void texto(RenderState rs, String texto, int x, int y, int color, int escala) {
        if (texto == null || texto.isEmpty()) return;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(texto, x, y, color, escala, false)
            .build());
    }

    public static void textoSombra(RenderState rs, String texto, int x, int y, int color, int escala) {
        if (texto == null || texto.isEmpty()) return;
        int off = Math.max(1, escala);
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(texto, x + off, y + off, SOMBRA_TEXTO, escala, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(texto, x, y, color, escala, false)
            .build());
    }

    /** Texto centrado horizontalmente en centroX (no en la pantalla). */
    public static void textoCentrado(RenderState rs, String texto, int centroX, int y, int color, int escala) {
        int x = centroX - anchoTexto(texto, escala) / 2;
        textoSombra(rs, texto, x, y, color, escala);
    }

    public static void textoCentradoSinSombra(RenderState rs, String texto, int centroX, int y, int color, int escala) {
        int x = centroX - anchoTexto(texto, escala) / 2;
        texto(rs, texto, x, y, color, escala);
    }

    /** Texto alineado a la derecha terminando en bordeDerecho. */
    public static void textoDerecha(RenderState rs, String texto, int bordeDerecho, int y, int color, int escala) {
        int x = bordeDerecho - anchoTexto(texto, escala);
        textoSombra(rs, texto, x, y, color, escala);
    }

    // ==================== COMPONENTES ====================

    /** Panel con sombra, cuerpo, borde y brillo interior superior. */
    public static void panel(RenderState rs, int x, int y, int w, int h, int fondo, int borde) {
        if (w <= 0 || h <= 0) return;
        rect(rs, x + 4, y + 4, w, h, 0x55000000, 0);
        rect(rs, x, y, w, h, fondo, borde);
        rect(rs, x + 1, y + 1, w - 2, 1, 0x28FFFFFF, 0);
    }

    /** Panel con barra de acento vertical a la izquierda. */
    public static void panelAcento(RenderState rs, int x, int y, int w, int h,
                                   int fondo, int borde, int acento) {
        panel(rs, x, y, w, h, fondo, borde);
        rect(rs, x, y, 4, h, acento, 0);
    }

    public static void separador(RenderState rs, int x, int y, int w, int color) {
        rect(rs, x, y, w, 1, color, 0);
    }

    /**
     * Barra de progreso con marco oscuro, relleno degradado y brillo superior.
     * @param progreso 0..1 (se satura).
     */
    public static void barra(RenderState rs, int x, int y, int w, int h, double progreso,
                             int colorArriba, int colorAbajo, int colorFondo, int colorMarco) {
        if (w <= 0 || h <= 0) return;
        rect(rs, x - 2, y - 2, w + 4, h + 4, colorFondo, colorMarco);
        double p = progreso;
        if (p < 0.0) p = 0.0;
        if (p > 1.0) p = 1.0;
        int lleno = (int) Math.round(w * p);
        if (lleno > 0) {
            // Relleno en dos tonos (arriba claro / abajo oscuro) + brillo superior.
            // Se dibuja con rects UI (la fase UI va después de la de gradientes, así que
            // un GradienteSnapshot quedaría tapado por el fondo de la barra).
            int mitad = h / 2;
            rect(rs, x, y, lleno, mitad, colorArriba, 0);
            if (h - mitad > 0) {
                rect(rs, x, y + mitad, lleno, h - mitad, colorAbajo, 0);
            }
            int brilloAlto = Math.min(2, Math.max(1, h / 4));
            rect(rs, x, y, lleno, brilloAlto, 0x55FFFFFF, 0);
        }
    }

    /**
     * Botón de menú con resaltado animado cuando está seleccionado.
     * @param y línea superior del texto
     * @param ancho ancho del botón
     * @param pulso 0..1 para animar el color del texto seleccionado
     */
    public static void boton(RenderState rs, String texto, int centroX, int y, int ancho, int escala,
                             boolean seleccionado, int acento, float pulso) {
        int h = altoTexto(escala) + 12;
        int bx = centroX - ancho / 2;
        int by = y - 6;
        if (seleccionado) {
            rect(rs, bx, by, ancho, h, PANEL_SELECCION, acento);
            rect(rs, bx, by, 4, h, acento, 0);
            rect(rs, bx + ancho - 4, by, 4, h, acento, 0);
            int colorTexto = mezclar(BLANCO, acento, pulso);
            textoCentrado(rs, texto, centroX, y, colorTexto, escala);
        } else {
            rect(rs, bx, by, ancho, h, 0xA0101020, BORDE_SUAVE);
            textoCentrado(rs, texto, centroX, y, TEXTO_SUAVE, escala);
        }
    }

    // ==================== COLOR ====================

    public static int conAlpha(int color, float alpha) {
        if (alpha < 0f) alpha = 0f;
        if (alpha > 1f) alpha = 1f;
        int a = (int) (((color >>> 24) & 0xFF) * alpha);
        return (a << 24) | (color & 0x00FFFFFF);
    }

    /** Mezcla lineal de dos colores ARGB (t=0 -> c1, t=1 -> c2). */
    public static int mezclar(int c1, int c2, float t) {
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;
        int a = (int) (((c1 >>> 24) & 0xFF) + ((((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t));
        int r = (int) (((c1 >>> 16) & 0xFF) + ((((c2 >>> 16) & 0xFF) - ((c1 >>> 16) & 0xFF)) * t));
        int g = (int) (((c1 >>> 8) & 0xFF) + ((((c2 >>> 8) & 0xFF) - ((c1 >>> 8) & 0xFF)) * t));
        int b = (int) ((c1 & 0xFF) + (((c2 & 0xFF) - (c1 & 0xFF)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Pulso 0..1 basado en un seno suave. */
    public static float pulso(int tick, float velocidad) {
        return 0.5f + 0.5f * (float) Math.sin(tick * (double) velocidad);
    }

    // ==================== EASING ====================

    /** Ease-out cúbico: arranque rápido y frenado suave (t en 0..1). */
    public static float easeOutCubic(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        float u = 1f - t;
        return 1f - u * u * u;
    }

    /** Ease-out con ligero overshoot, para "pop" de elementos (t en 0..1). */
    public static float easeOutBack(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        final float c1 = 1.70158f;
        final float c3 = c1 + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    /** Ease-in-out cuadrático: arranque y frenado suaves (t en 0..1). */
    public static float easeInOutQuad(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        if (t < 0.5f) return 2f * t * t;
        float u = -2f * t + 2f;
        return 1f - u * u / 2f;
    }

    /**
     * Desplazamiento vertical de entrada para paneles/títulos: empieza en
     * 'distancia' píxeles (más abajo) y sube hasta 0 con ease-out.
     *
     * @param tick     ticks desde que apareció el estado
     * @param duracion duración de la animación en ticks (p.ej. 16)
     * @param distancia píxeles de desplazamiento inicial (positivo = desde abajo)
     */
    public static int deslizEntrada(int tick, int duracion, int distancia) {
        if (duracion <= 0) return 0;
        float t = Math.min(1f, Math.max(0, tick) / (float) duracion);
        return Math.round((1f - easeOutCubic(t)) * distancia);
    }

    /** Degradado de fondo vertical con pulso (0..1) aplicado a dos colores base. */
    public static void fondoDegradado(RenderState rs, int w, int h, int colorArriba, int colorAbajo) {
        rs.gradientes.add(new RenderState.GradienteSnapshot(0, 0, w, h, colorArriba, colorAbajo));
    }
}
