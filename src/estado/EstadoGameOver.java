package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.EstiloUI;
import graficos.RenderState;
import control.Teclado;
import audio.AudioManager;
import progresion.ProgresionSistema;

public class EstadoGameOver extends EstadoJuego {
    private int opcionSeleccionada = 0;
    private String[] opciones = {"Reintentar", "Menu Principal", "Salir"};
    private int tickTitulo = 0;
    private int tickSeleccion = 0;
    private float brillo = 0.0f;
    private boolean brilloSubiendo = true;

    // Resumen de la partida (puede quedar en 0 si no se proporciona)
    private final int oleadaAlcanzada;
    private final int nivelJugador;
    private final int monedasObtenidas;

    public EstadoGameOver(Juego juego, Teclado teclado, Pantalla pantalla) {
        this(juego, teclado, pantalla, 0, 0, 0);
    }

    public EstadoGameOver(Juego juego, Teclado teclado, Pantalla pantalla,
                          int oleadaAlcanzada, int nivelJugador, int monedasObtenidas) {
        super(juego, teclado, pantalla);
        this.oleadaAlcanzada = oleadaAlcanzada;
        this.nivelJugador = nivelJugador;
        this.monedasObtenidas = monedasObtenidas;
    }

    @Override
    public void actualizar() {
        tickTitulo++;
        if (tickSeleccion < 1000) tickSeleccion++;

        // Animación de brillo pulsante para el texto GAME OVER
        if (brilloSubiendo) {
            brillo += 0.04f;
            if (brillo >= 1.0f) {
                brillo = 1.0f;
                brilloSubiendo = false;
            }
        } else {
            brillo -= 0.04f;
            if (brillo <= 0.4f) {
                brillo = 0.4f;
                brilloSubiendo = true;
            }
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
                case 0: juego.cambiarEstado(new EstadoJugando(juego, teclado, pantalla)); break;
                case 1: juego.cambiarEstado(new EstadoMenu(juego, teclado, pantalla)); break;
                case 2: System.exit(0); break;
            }
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();
        float pulso = EstiloUI.pulso(tickTitulo, 0.09f);

        // Fondo rojo oscuro degradado
        int colorArriba = EstiloUI.mezclar(0xFF1A0508, 0xFF3A0A10, pulso * 0.5f + brillo * 0.2f);
        int colorAbajo = EstiloUI.mezclar(0xFF2A070C, 0xFF5A1018, pulso * 0.5f + brillo * 0.2f);
        EstiloUI.fondoDegradado(rs, w, h, colorArriba, colorAbajo);

        // Limpiar luces acumuladas de la partida anterior (evita manchas cian persistentes)
        if (pantalla != null) {
            pantalla.getIluminacion().limpiarLuces();
        }
        // GameOver no necesita iluminación dinámica ni post-proceso pesado
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        EstiloUI.rect(rs, 0, 0, w, 3, 0xFFA8202C, 0);
        EstiloUI.rect(rs, 0, h - 3, w, 3, 0xFF5A1018, 0);

        // Animación de entrada con ease-out (el game over "cae" ligeramente)
        int desliz = EstiloUI.deslizEntrada(tickTitulo, 20, 36);
        int balanceo = (int) Math.round(Math.sin(tickTitulo * 0.05) * 2.0);

        // Título GAME OVER con brillo pulsante
        int tituloY = 56 + balanceo + desliz;
        int colorTitulo = EstiloUI.mezclar(0xFFE03A3A, 0xFFFF7070, pulso);
        EstiloUI.textoCentrado(rs, "GAME OVER", w / 2 + 3, tituloY + 4, 0xFF2A0000, 2);
        EstiloUI.textoCentrado(rs, "GAME OVER", w / 2, tituloY, colorTitulo, 2);

        // Panel de resumen + opciones
        int panelW = 420;
        int panelH = 360;
        int panelX = (w - panelW) / 2;
        int panelY = 132 + desliz;
        EstiloUI.panel(rs, panelX, panelY, panelW, panelH, EstiloUI.PANEL, 0xFF7A2028);

        EstiloUI.textoCentradoSinSombra(rs, "HAS CAIDO EN LA MAZMORRA", w / 2, panelY + 14, 0xFFD08088, 1);
        EstiloUI.separador(rs, panelX + 24, panelY + 30, panelW - 48, 0xFF3E2028);

        // Estadísticas de la partida
        int statY = panelY + 44;
        EstiloUI.textoSombra(rs, "OLEADA ALCANZADA", panelX + 30, statY, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.textoDerecha(rs, String.valueOf(oleadaAlcanzada), panelX + panelW - 30, statY, EstiloUI.ORO, 1);
        EstiloUI.textoSombra(rs, "NIVEL DEL JUGADOR", panelX + 30, statY + 20, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.textoDerecha(rs, String.valueOf(nivelJugador), panelX + panelW - 30, statY + 20, EstiloUI.ACENTO, 1);
        EstiloUI.textoSombra(rs, "MONEDAS", panelX + 30, statY + 40, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.textoDerecha(rs, String.valueOf(monedasObtenidas), panelX + panelW - 30, statY + 40, EstiloUI.ORO, 1);
        EstiloUI.textoSombra(rs, "ENEMIGOS ELIMINADOS", panelX + 30, statY + 60, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.textoDerecha(rs, String.valueOf(ProgresionSistema.getEnemigosEliminadosTotal()), panelX + panelW - 30, statY + 60, EstiloUI.ACENTO, 1);
        EstiloUI.textoSombra(rs, "JEFES DERROTADOS", panelX + 30, statY + 80, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.textoDerecha(rs, String.valueOf(ProgresionSistema.getJefesEliminadosTotal()), panelX + panelW - 30, statY + 80, EstiloUI.ORO, 1);
        EstiloUI.textoSombra(rs, "GOLPES CRÍTICOS", panelX + 30, statY + 100, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.textoDerecha(rs, String.valueOf(ProgresionSistema.getCriticosTotales()), panelX + panelW - 30, statY + 100, EstiloUI.ACENTO, 1);

        EstiloUI.separador(rs, panelX + 24, panelY + 160, panelW - 48, 0xFF3E2028);

        // Opciones (con "pop" del botón seleccionado)
        int popSeleccion = Math.round((1f - EstiloUI.easeOutCubic(Math.min(1f, tickSeleccion / 8f))) * 4f);
        for (int i = 0; i < opciones.length; i++) {
            boolean seleccionado = (i == opcionSeleccionada);
            int y = panelY + 175 + i * 44 - (seleccionado ? popSeleccion : 0);
            String texto = (seleccionado ? ">> " : "   ") + opciones[i].toUpperCase() + (seleccionado ? " <<" : "   ");
            EstiloUI.boton(rs, texto, w / 2, y, panelW - 70, 2, seleccionado, 0xFFFF5566, pulso);
        }

        // Instrucciones
        EstiloUI.textoCentradoSinSombra(rs, "ARRIBA/ABAJO: NAVEGAR    ENTER: SELECCIONAR", w / 2, panelY + panelH - 22, EstiloUI.TEXTO_APAGADO, 1);
    }
}
