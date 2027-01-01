package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.EstiloUI;
import graficos.FondoAnimado;
import graficos.RenderState;
import control.Teclado;
import audio.AudioManager;

public class EstadoMenu extends EstadoJuego {
    private int opcionSeleccionada = 0;
    private String[] opciones = {"Jugar", "Opciones", "Salir"};
    private int tickTitulo = 0;
    private int tickSeleccion = 0;
    private float brilloTitulo = 0.0f;
    private boolean brilloSubiendo = true;

    public EstadoMenu(Juego juego, Teclado teclado, Pantalla pantalla) {
        super(juego, teclado, pantalla);
    }

    @Override
    public void actualizar() {
        tickTitulo++;
        if (tickSeleccion < 1000) tickSeleccion++;

        // Animación de brillo del título (pulsante)
        if (brilloSubiendo) {
            brilloTitulo += 0.03f;
            if (brilloTitulo >= 1.0f) {
                brilloTitulo = 1.0f;
                brilloSubiendo = false;
            }
        } else {
            brilloTitulo -= 0.03f;
            if (brilloTitulo <= 0.3f) {
                brilloTitulo = 0.3f;
                brilloSubiendo = true;
            }
        }

        boolean navegarArriba = teclado.arribaPresionado || teclado.wPresionado;
        boolean navegarAbajo = teclado.abajoPresionado || teclado.sPresionado;
        if (navegarArriba && !navegarAbajo) {
            opcionSeleccionada = (opcionSeleccionada + opciones.length - 1) % opciones.length;
            tickSeleccion = 0;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        } else if (navegarAbajo && !navegarArriba) {
            opcionSeleccionada = (opcionSeleccionada + 1) % opciones.length;
            tickSeleccion = 0;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }
        if (teclado.enterPresionado) {
            switch (opcionSeleccionada) {
                case 0: juego.cambiarEstado(new EstadoJugando(juego, teclado, pantalla)); break;
                case 1: juego.cambiarEstado(new EstadoOpciones(juego, teclado, pantalla)); break;
                case 2: System.exit(0); break;
            }
            Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // Fondo degradado azul profundo con pulso lento
        float pulso = EstiloUI.pulso(tickTitulo, 0.06f);
        int colorArriba = EstiloUI.mezclar(0xFF070B1A, 0xFF0D1634, brilloTitulo * 0.6f + pulso * 0.2f);
        int colorAbajo = EstiloUI.mezclar(0xFF0E1836, 0xFF1A2A5E, brilloTitulo * 0.6f + pulso * 0.2f);
        EstiloUI.fondoDegradado(rs, w, h, colorArriba, colorAbajo);
        FondoAnimado.dibujar(rs, w, h, tickTitulo);

        // Los menús no necesitan iluminación dinámica ni post-proceso pesado
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // Bandas decorativas de los bordes superior e inferior
        EstiloUI.rect(rs, 0, 0, w, 3, EstiloUI.ACENTO, 0);
        EstiloUI.rect(rs, 0, h - 3, w, 3, EstiloUI.ACENTO_OSCURO, 0);

        // Animación de entrada (deslizamiento con ease-out) + balanceo sutil del título
        int desliz = EstiloUI.deslizEntrada(tickTitulo, 18, 34);
        int balanceo = (int) Math.round(Math.sin(tickTitulo * 0.045) * 2.0);

        // Título con sombra y brillo pulsante
        int tituloY = 84 + balanceo + desliz;
        int colorTitulo = EstiloUI.mezclar(0xFFC8961E, 0xFFFFE066, pulso);
        EstiloUI.textoCentrado(rs, "DUNGEONS & RAIDS", w / 2 + 3, tituloY + 4, 0xFF000000, 3);
        EstiloUI.textoCentrado(rs, "DUNGEONS & RAIDS", w / 2, tituloY, colorTitulo, 3);

        // Subtítulo
        EstiloUI.textoCentradoSinSombra(rs, "PLATAFORMA 2D DE ACCION Y SUPERVIVENCIA", w / 2, tituloY + 35, EstiloUI.TEXTO_SUAVE, 1);

        // Separador decorativo con rombo central
        int sepY = tituloY + 54;
        EstiloUI.separador(rs, w / 2 - 170, sepY, 336, 0xFF2E3A5E);
        EstiloUI.rect(rs, w / 2 - 4, sepY - 3, 9, 7, EstiloUI.ACENTO, 0);

        // Panel de opciones
        int panelW = 290;
        int panelH = 138;
        int panelX = (w - panelW) / 2;
        int panelY = 224 + desliz;
        EstiloUI.panel(rs, panelX, panelY, panelW, panelH, EstiloUI.PANEL, EstiloUI.BORDE);

        // "Pop" del botón seleccionado al cambiar de opción (ease-out)
        int popSeleccion = Math.round((1f - EstiloUI.easeOutCubic(Math.min(1f, tickSeleccion / 8f))) * 4f);
        for (int i = 0; i < opciones.length; i++) {
            boolean seleccionado = (i == opcionSeleccionada);
            int y = panelY + 22 + i * 40 - (seleccionado ? popSeleccion : 0);
            String texto = (seleccionado ? ">> " : "   ") + opciones[i].toUpperCase() + (seleccionado ? " <<" : "   ");
            EstiloUI.boton(rs, texto, w / 2, y, panelW - 24, 2, seleccionado, EstiloUI.ACENTO, pulso);
        }

        // Panel de ayuda inferior (entra un poco más tarde y con la mitad de recorrido)
        int infoY = h - 74 + desliz / 2;
        EstiloUI.panel(rs, w / 2 - 250, infoY, 500, 50, 0xB0101020, EstiloUI.BORDE_SUAVE);
        EstiloUI.textoCentradoSinSombra(rs, "ARRIBA/ABAJO O W/S: NAVEGAR    ENTER: SELECCIONAR", w / 2, infoY + 12, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.textoCentradoSinSombra(rs, "F11: PANTALLA COMPLETA", w / 2, infoY + 28, EstiloUI.TEXTO_APAGADO, 1);

        // Versión en la esquina
        EstiloUI.texto(rs, "V2.0", w - 38, h - 16, EstiloUI.TEXTO_APAGADO, 1);
    }
}
