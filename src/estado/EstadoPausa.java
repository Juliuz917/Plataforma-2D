package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.EstiloUI;
import graficos.RenderState;
import control.Teclado;
import audio.AudioManager;

public class EstadoPausa extends EstadoJuego {
    private EstadoJugando estadoAnterior;
    private int opcionSeleccionada = 0;
    private String[] opciones = {"Continuar", "Menu Principal", "Salir"};
    private int tickTitulo = 0;
    private int tickSeleccion = 0;

    public EstadoPausa(Juego juego, Teclado teclado, Pantalla pantalla, EstadoJugando anterior) {
        super(juego, teclado, pantalla);
        this.estadoAnterior = anterior;
    }

    @Override
    public void actualizar() {
        tickTitulo++;
        if (tickSeleccion < 1000) tickSeleccion++;

        if (teclado.escapePresionado) {
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
            juego.cambiarEstado(estadoAnterior);
            return;
        }
        boolean arriba = teclado.arribaPresionado || teclado.wPresionado;
        boolean abajo = teclado.abajoPresionado || teclado.sPresionado;
        if (arriba && !abajo) {
            opcionSeleccionada = (opcionSeleccionada - 1 + opciones.length) % opciones.length;
            tickSeleccion = 0;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        } else if (abajo && !arriba) {
            opcionSeleccionada = (opcionSeleccionada + 1) % opciones.length;
            tickSeleccion = 0;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }
        if (teclado.enterPresionado) {
            Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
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
        float pulso = EstiloUI.pulso(tickTitulo, 0.08f);

        // 2. Overlay semitransparente azul oscuro
        rs.overlayColor = 0xFF000030;
        rs.overlayAlpha = 0.62f;

        // 3. Panel central (entrada deslizante con ease-out)
        int panelW = 340;
        int panelH = 238;
        int panelX = (w - panelW) / 2;
        int panelY = (h - panelH) / 2 + EstiloUI.deslizEntrada(tickTitulo, 12, 26);
        EstiloUI.panel(rs, panelX, panelY, panelW, panelH, EstiloUI.PANEL, EstiloUI.ACENTO);
        EstiloUI.rect(rs, panelX, panelY, panelW, 4, EstiloUI.ACENTO, 0);

        // Título PAUSA
        EstiloUI.textoCentrado(rs, "PAUSA", w / 2 + 2, panelY + 24, 0xFF000000, 2);
        EstiloUI.textoCentrado(rs, "PAUSA", w / 2, panelY + 22, EstiloUI.mezclar(EstiloUI.BLANCO, EstiloUI.ACENTO, pulso), 2);
        EstiloUI.separador(rs, panelX + 24, panelY + 48, panelW - 48, EstiloUI.BORDE_SUAVE);

        // 4. Opciones (con "pop" del botón seleccionado)
        int popSeleccion = Math.round((1f - EstiloUI.easeOutCubic(Math.min(1f, tickSeleccion / 8f))) * 4f);
        for (int i = 0; i < opciones.length; i++) {
            boolean seleccionado = (i == opcionSeleccionada);
            int y = panelY + 74 + i * 46 - (seleccionado ? popSeleccion : 0);
            String texto = (seleccionado ? ">> " : "   ") + opciones[i].toUpperCase() + (seleccionado ? " <<" : "   ");
            EstiloUI.boton(rs, texto, w / 2, y, panelW - 44, 2, seleccionado, EstiloUI.ACENTO, pulso);
        }

        // Instrucciones
        EstiloUI.textoCentradoSinSombra(rs, "ESC: REANUDAR", w / 2, panelY + panelH - 24, EstiloUI.TEXTO_APAGADO, 1);
    }
}
