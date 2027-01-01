package graficos;

import java.awt.Rectangle;

/**
 * Controles táctiles en pantalla para dispositivos con touch.
 * Gestiona botones rectangulares en espacio de pantalla (coordenadas de ventana).
 * Cada botón mapea a una acción de juego (mover, atacar, dash, giratorio).
 * En Windows los toques se interpretan como eventos de mouse, así que mousePressed/
 * mouseReleased funcionan tanto para ratón como para pantalla táctil.
 *
 * Uso desde Pantalla: llamar a procesarToque(x, y, presionado) en mouse events.
 * Uso desde EstadoJugando: llamar a obtenerAccion() cada frame para aplicar al jugador.
 */
public final class ControlesTactiles {

    /** Acciones disponibles (mapeadas 1:1 con acciones de teclado). */
    public enum Accion {
        MOVER_ARRIBA, MOVER_ABAJO, MOVER_IZQUIERDA, MOVER_DERECHA,
        ATACAR, DASH, GIRATORIO
    }

    private static final int TAM_BOTON = 64;   // Tamaño del botón en píxeles de pantalla
    private static final int MARGEN = 20;      // Margen desde el borde de la pantalla
    private static final int ESPACIO = 12;     // Espacio entre botones

    private final Rectangle[] rects = new Rectangle[Accion.values().length];
    private final boolean[] presionado = new boolean[Accion.values().length];
    private final boolean[] presionadoAnterior = new boolean[Accion.values().length];

    private int pantallaAncho = 816;
    private int pantallaAlto = 639;

    public ControlesTactiles() {
        for (int i = 0; i < rects.length; i++) {
            rects[i] = new Rectangle();
        }
        calcularPosiciones();
    }

    /** Recalcula posiciones de botones según tamaño de pantalla. */
    public void setTamañoPantalla(int ancho, int alto) {
        this.pantallaAncho = ancho;
        this.pantallaAlto = alto;
        calcularPosiciones();
    }

    private void calcularPosiciones() {
        // Columna izquierda: direccional (cruz)
        // Arriba
        rects[Accion.MOVER_ARRIBA.ordinal()].setBounds(
            MARGEN + TAM_BOTON + ESPACIO, MARGEN, TAM_BOTON, TAM_BOTON);
        // Abajo
        rects[Accion.MOVER_ABAJO.ordinal()].setBounds(
            MARGEN + TAM_BOTON + ESPACIO, MARGEN + TAM_BOTON + ESPACIO, TAM_BOTON, TAM_BOTON);
        // Izquierda
        rects[Accion.MOVER_IZQUIERDA.ordinal()].setBounds(
            MARGEN, MARGEN + TAM_BOTON + ESPACIO, TAM_BOTON, TAM_BOTON);
        // Derecha
        rects[Accion.MOVER_DERECHA.ordinal()].setBounds(
            MARGEN + 2 * (TAM_BOTON + ESPACIO), MARGEN + TAM_BOTON + ESPACIO, TAM_BOTON, TAM_BOTON);

        // Columna derecha: acciones
        int xAcciones = pantallaAncho - MARGEN - TAM_BOTON;
        rects[Accion.ATACAR.ordinal()].setBounds(
            xAcciones, MARGEN, TAM_BOTON, TAM_BOTON);
        rects[Accion.DASH.ordinal()].setBounds(
            xAcciones, MARGEN + TAM_BOTON + ESPACIO, TAM_BOTON, TAM_BOTON);
        rects[Accion.GIRATORIO.ordinal()].setBounds(
            xAcciones, MARGEN + 2 * (TAM_BOTON + ESPACIO), TAM_BOTON, TAM_BOTON);
    }

    /**
     * Procesa un toque/clic en pantalla.
     * @param x coordenada X en píxeles de pantalla
     * @param y coordenada Y en píxeles de pantalla
     * @param estaPresionado true si se presionó, false si se soltó
     */
    public synchronized void procesarToque(int x, int y, boolean estaPresionado) {
        for (int i = 0; i < rects.length; i++) {
            if (rects[i].contains(x, y)) {
                presionado[i] = estaPresionado;
            }
        }
    }

    /** Actualiza estado (edge detection). Llamar cada frame. */
    public synchronized void actualizar() {
        System.arraycopy(presionado, 0, presionadoAnterior, 0, presionado.length);
    }

    /** Devuelve true si la acción está actualmente presionada (mantenida). */
    public synchronized boolean estaPresionada(Accion accion) {
        return presionado[accion.ordinal()];
    }

    /** Devuelve true si la acción se acaba de presionar (edge). */
    public synchronized boolean estaPresionadaAhora(Accion accion) {
        return presionado[accion.ordinal()] && !presionadoAnterior[accion.ordinal()];
    }

    /** Devuelve true si la acción se acaba de soltar. */
    public synchronized boolean estaSoltada(Accion accion) {
        return !presionado[accion.ordinal()] && presionadoAnterior[accion.ordinal()];
    }

    /** Dibuja los botones táctiles en el RenderState (solo en EstadoJugando). */
    public void dibujar(RenderState rs, Pantalla pantalla) {
        int camX = pantalla.obtenerCompensacionX();
        int camY = pantalla.obtenerCompensacionY();

        for (int i = 0; i < Accion.values().length; i++) {
            Accion accion = Accion.values()[i];
            boolean p = presionado[i];
            int rx = rects[i].x;
            int ry = rects[i].y;
            int rw = rects[i].width;
            int rh = rects[i].height;

            // Color según acción
            int colorBase;
            switch (accion) {
                case MOVER_ARRIBA: case MOVER_ABAJO: case MOVER_IZQUIERDA: case MOVER_DERECHA:
                    colorBase = EstiloUI.ACENTO; break; // cyan/azul para movimiento
                case ATACAR:
                    colorBase = EstiloUI.ROJO; break;
                case DASH:
                    colorBase = EstiloUI.ORO; break;
                case GIRATORIO:
                default:
                    colorBase = EstiloUI.TEXTO_SUAVE; break;
            }

            int colorFondo = p ? EstiloUI.PANEL_SELECCION : colorBase;
            int colorBorde = p ? EstiloUI.BLANCO : EstiloUI.TEXTO_APAGADO;

            // Dibujar botón como rectángulo UI (sin cámara, espacio de pantalla)
            rs.uiRect(rx, ry, rw, rh, colorFondo, colorBorde, 2);

            // Icono/símbolo simple (texto) centrado
            String simbolo = simboloPara(accion);
            int tx = rx + rw / 2 - EstiloUI.anchoTexto(simbolo, 1) / 2;
            int ty = ry + rh / 2 + 4; // aproximadamente centrado verticalmente
            rs.uiTexto(simbolo, tx, ty, p ? EstiloUI.BLANCO : EstiloUI.TEXTO_APAGADO, 1, true);
        }
    }

    private String simboloPara(Accion accion) {
        switch (accion) {
            case MOVER_ARRIBA: return "▲";
            case MOVER_ABAJO: return "▼";
            case MOVER_IZQUIERDA: return "◀";
            case MOVER_DERECHA: return "▶";
            case ATACAR: return "⚔";
            case DASH: return "▶▶";
            case GIRATORIO: return "↻";
            default: return "?";
        }
    }
}
