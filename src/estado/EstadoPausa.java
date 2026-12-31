package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.FuenteBitmap;
import graficos.RenderState;
import control.Teclado;

public class EstadoPausa extends EstadoJuego {
    private EstadoJugando estadoAnterior;
    private int opcionSeleccionada = 0;
    private String[] opciones = {"Continuar", "Menu Principal", "Salir"};
    private int tickTitulo = 0;
    private FuenteBitmap fuente;

    public EstadoPausa(Juego juego, Teclado teclado, Pantalla pantalla, EstadoJugando anterior) {
        super(juego, teclado, pantalla);
        this.estadoAnterior = anterior;
        this.fuente = new FuenteBitmap(pantalla);
    }

    @Override
    public void actualizar() {
        tickTitulo++;

        if (teclado.escapePresionado) {
            juego.cambiarEstado(estadoAnterior);
        }
        if (teclado.arribaPresionado) {
            opcionSeleccionada = (opcionSeleccionada - 1 + opciones.length) % opciones.length;
        }
        if (teclado.abajoPresionado) {
            opcionSeleccionada = (opcionSeleccionada + 1) % opciones.length;
        }
        if (teclado.enterPresionado) {
            switch (opcionSeleccionada) {
                case 0: juego.cambiarEstado(estadoAnterior); break;
                case 1: juego.cambiarEstado(new EstadoMenu(juego, teclado, pantalla)); break;
                case 2: System.exit(0); break;
            }
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        // 1. Renderizar el estado de juego detrás (fondo) - poblar rs con el mundo del juego
        if (estadoAnterior != null) {
            estadoAnterior.construirRenderState(rs);
        }

        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // 2. Overlay semitransparente azul oscuro
        rs.overlayColor = 0xFF000040;
        rs.overlayAlpha = 0.55f;

        // 3. Título PAUSA
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("PAUSA", w / 2 - 30, h / 3, 0xFFFFFFFF, 2, true)
            .build());

        // Línea decorativa
        int lineaY = h / 3 + 15;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(w / 2 - 50, lineaY, 100, 1, 0xFFFFFFFF, 0xFFFFFFFF)
            .build());

        // 4. Opciones
        for (int i = 0; i < opciones.length; i++) {
            int color = (i == opcionSeleccionada) ? 0xFF00ff00 : 0xFFFFFFFF;
            String prefijo = (i == opcionSeleccionada) ? ">> " : "   ";
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(prefijo + opciones[i], w / 2 - 42, h / 2 + i * 35, color, 1, true)
                .build());
        }

        // Instrucciones
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ESC: Continuar  |  ARRIBA/ABAJO: Navegar  |  ENTER: Seleccionar", w / 2 - 155, h - 50, 0xFF888888, 1, true)
            .build());
    }
}