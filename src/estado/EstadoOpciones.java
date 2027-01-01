package estado;

import Juego.Juego;
import audio.AudioManager;
import graficos.Pantalla;
import graficos.EstiloUI;
import graficos.FondoAnimado;
import graficos.RenderState;
import save.OpcionesSistema;
import control.Teclado;

/**
 * Menú de opciones del juego.
 * Opciones: pantalla completa (borderless), sonido on/off y volumen (0-100%).
 * Navegación: arriba/abajo selecciona, izquierda/derecha o enter ajusta, ESC vuelve.
 */
public class EstadoOpciones extends EstadoJuego {
    private static final String[] ETIQUETAS = {
        "Pantalla completa", "Sonido", "Volumen",
        "Calidad Partículas", "Post-Proceso", "Límite FPS", "V-Sync", "Volver"
    };
    private static final int OPCION_PANTALLA = 0;
    private static final int OPCION_SONIDO = 1;
    private static final int OPCION_VOLUMEN = 2;
    private static final int OPCION_CALIDAD_PARTICULAS = 3;
    private static final int OPCION_POST_PROCESO = 4;
    private static final int OPCION_LIMITE_FPS = 5;
    private static final int OPCION_VSYNC = 6;
    private static final int OPCION_VOLVER = 7;

    private int opcionSeleccionada = 0;
    private int tick = 0;
    private float brillo = 0.0f;
    private boolean brilloSubiendo = true;

    public EstadoOpciones(Juego juego, Teclado teclado, Pantalla pantalla) {
        super(juego, teclado, pantalla);
    }

    @Override
    public void actualizar() {
        tick++;

        // Animación de brillo pulsante para el título
        if (brilloSubiendo) {
            brillo += 0.03f;
            if (brillo >= 1.0f) {
                brillo = 1.0f;
                brilloSubiendo = false;
            }
        } else {
            brillo -= 0.03f;
            if (brillo <= 0.4f) {
                brillo = 0.4f;
                brilloSubiendo = true;
            }
        }

        if (teclado.escapePresionado) {
            volver();
            return;
        }

        if (teclado.arribaPresionado || teclado.wPresionado) {
            opcionSeleccionada = (opcionSeleccionada - 1 + ETIQUETAS.length) % ETIQUETAS.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }
        if (teclado.abajoPresionado || teclado.sPresionado) {
            opcionSeleccionada = (opcionSeleccionada + 1) % ETIQUETAS.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }

        boolean izquierda = teclado.izquierdaPresionada;
        boolean derecha = teclado.derechaPresionada;
        boolean enter = teclado.enterPresionado;

        if (enter || izquierda || derecha) {
            switch (opcionSeleccionada) {
                case OPCION_PANTALLA -> {
                    if (enter) {
                        Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
                        // El cambio se aplica en el EDT de forma sincronizada con el render
                        Juego.alternarPantallaCompleta();
                    }
                }
                case OPCION_SONIDO -> {
                    if (enter) {
                        AudioManager audio = Juego.getAudio();
                        boolean nuevoEstado = !audio.isHabilitado();
                        audio.setHabilitado(nuevoEstado);
                        if (nuevoEstado) {
                            audio.reproducir(AudioManager.SFX_MENU);
                        }
                        OpcionesSistema.guardar(audio);
                    }
                }
                case OPCION_VOLUMEN -> {
                    AudioManager audio = Juego.getAudio();
                    int pasoActual = Math.round(audio.getVolumenMaestro() * 10f);
                    int delta = 0;
                    if (derecha) delta = 1;
                    else if (izquierda) delta = -1;
                    else if (enter) delta = 1; // Enter sube 10% (vuelve a 0 al pasar 100%)
                    int nuevoPaso = Math.floorMod(pasoActual + delta, 11); // 0..10
                    audio.setVolumenMaestro(nuevoPaso / 10f);
                    if (audio.isHabilitado()) {
                        audio.reproducir(AudioManager.SFX_MENU);
                    }
                    OpcionesSistema.guardar(audio);
                }
                case OPCION_CALIDAD_PARTICULAS -> {
                    if (izquierda || derecha || enter) {
                        int nuevo = Juego.getCalidadParticulas();
                        if (izquierda) nuevo--;
                        else nuevo++; // derecha o enter sube
                        Juego.setCalidadParticulas(nuevo);
                        OpcionesSistema.guardar(Juego.getAudio());
                        Juego.getAudio().reproducir(AudioManager.SFX_MENU);
                    }
                }
                case OPCION_POST_PROCESO -> {
                    if (enter || izquierda || derecha) {
                        Juego.setPostProceso(!Juego.isPostProceso());
                        OpcionesSistema.guardar(Juego.getAudio());
                        Juego.getAudio().reproducir(AudioManager.SFX_MENU);
                    }
                }
                case OPCION_LIMITE_FPS -> {
                    if (izquierda || derecha || enter) {
                        int modo = Juego.getLimiteFPS();
                        if (izquierda) modo--;
                        else modo++; // derecha o enter sube
                        Juego.setLimiteFPS(modo);
                        OpcionesSistema.guardar(Juego.getAudio());
                        Juego.getAudio().reproducir(AudioManager.SFX_MENU);
                    }
                }
                case OPCION_VSYNC -> {
                    if (enter || izquierda || derecha) {
                        Juego.setVSync(!Juego.isVSync());
                        OpcionesSistema.guardar(Juego.getAudio());
                        Juego.getAudio().reproducir(AudioManager.SFX_MENU);
                    }
                }
                case OPCION_VOLVER -> {
                    if (enter) {
                        Juego.getAudio().reproducir(AudioManager.SFX_MENU);
                        volver();
                    }
                }
            }
        }
    }

    private void volver() {
        juego.cambiarEstado(new EstadoMenu(juego, teclado, pantalla));
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // Fondo azul oscuro degradado con pulso
        float pulso = EstiloUI.pulso(tick, 0.06f);
        int colorArriba = EstiloUI.mezclar(0xFF070B1A, 0xFF0D1634, brillo * 0.6f + pulso * 0.2f);
        int colorAbajo = EstiloUI.mezclar(0xFF0E1836, 0xFF1A2A5E, brillo * 0.6f + pulso * 0.2f);
        EstiloUI.fondoDegradado(rs, w, h, colorArriba, colorAbajo);
        FondoAnimado.dibujar(rs, w, h, tick);

        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        EstiloUI.rect(rs, 0, 0, w, 3, EstiloUI.ACENTO, 0);
        EstiloUI.rect(rs, 0, h - 3, w, 3, EstiloUI.ACENTO_OSCURO, 0);

        // Animación de entrada
        int desliz = EstiloUI.deslizEntrada(tick, 18, 30);
        int balanceo = (int) Math.round(Math.sin(tick * 0.045) * 2.0);

        // Título
        int tituloY = 56 + balanceo + desliz;
        int colorTitulo = EstiloUI.mezclar(0xFF29B6D8, 0xFF7DF3FF, pulso);
        EstiloUI.textoCentrado(rs, "OPCIONES", w / 2 + 2, tituloY + 3, 0xFF000000, 2);
        EstiloUI.textoCentrado(rs, "OPCIONES", w / 2, tituloY, colorTitulo, 2);

        // Panel principal (compacto: 8 filas caben dentro de la ventana)
        int panelW = Math.min(500, w - 60);
        int rowH = 44;
        int rowGap = 4;
        int startOffset = 22;
        int panelH = startOffset + ETIQUETAS.length * (rowH + rowGap) + 8;
        int panelX = (w - panelW) / 2;
        int panelY = 100 + desliz;
        EstiloUI.panel(rs, panelX, panelY, panelW, panelH, EstiloUI.PANEL, EstiloUI.BORDE);
        EstiloUI.separador(rs, panelX + 20, panelY + 6, panelW - 40, EstiloUI.BORDE_SUAVE);

        AudioManager audio = Juego.getAudio();
        int rowX = panelX + 20;
        int rowW = panelW - 40;
        int startY = panelY + startOffset;

        for (int i = 0; i < ETIQUETAS.length; i++) {
            boolean seleccionado = (i == opcionSeleccionada);
            int y = startY + i * (rowH + rowGap);
            int fondo = seleccionado ? EstiloUI.PANEL_SELECCION : 0xA0141424;
            int borde = seleccionado ? EstiloUI.ACENTO : EstiloUI.BORDE_SUAVE;
            EstiloUI.rect(rs, rowX, y, rowW, rowH, fondo, borde);
            if (seleccionado) {
                EstiloUI.rect(rs, rowX, y, 4, rowH, EstiloUI.ACENTO, 0);
            }

            int colorEtiqueta = seleccionado ? EstiloUI.BLANCO : EstiloUI.TEXTO_SUAVE;
            String etiqueta = (seleccionado ? ">> " : "   ") + ETIQUETAS[i].toUpperCase();
            EstiloUI.textoSombra(rs, etiqueta, rowX + 14, y + 6, colorEtiqueta, 1);

            switch (i) {
                case OPCION_PANTALLA -> {
                    boolean completa = Juego.isPantallaCompleta();
                    String valor = completa ? "PANTALLA COMPLETA" : "VENTANA";
                    int colorValor = seleccionado ? (completa ? EstiloUI.VERDE : EstiloUI.ACENTO) : EstiloUI.TEXTO_APAGADO;
                    EstiloUI.textoDerecha(rs, valor, rowX + rowW - 14, y + 6, colorValor, 1);
                    EstiloUI.texto(rs, "ENTER: CAMBIAR MODO", rowX + 14, y + 24, EstiloUI.TEXTO_APAGADO, 1);
                }
                case OPCION_SONIDO -> {
                    boolean activo = audio.isHabilitado();
                    String valor = activo ? "ACTIVADO" : "DESACTIVADO";
                    int colorValor = activo ? EstiloUI.VERDE : EstiloUI.ROJO;
                    EstiloUI.textoDerecha(rs, valor, rowX + rowW - 14, y + 6, seleccionado ? colorValor : EstiloUI.TEXTO_APAGADO, 1);
                    EstiloUI.texto(rs, "ENTER: ACTIVAR / DESACTIVAR", rowX + 14, y + 24, EstiloUI.TEXTO_APAGADO, 1);
                }
                case OPCION_VOLUMEN -> {
                    int porcentaje = Math.round(audio.getVolumenMaestro() * 100f);
                    EstiloUI.textoDerecha(rs, porcentaje + "%", rowX + rowW - 14, y + 6, seleccionado ? EstiloUI.ACENTO : EstiloUI.TEXTO_APAGADO, 1);
                    int barraX = rowX + 14;
                    int barraY = y + 24;
                    int barraW = rowW - 28;
                    EstiloUI.barra(rs, barraX, barraY, barraW, 8, audio.getVolumenMaestro(),
                        EstiloUI.ACENTO, EstiloUI.ACENTO_OSCURO, 0xFF0A0A14, EstiloUI.BORDE_SUAVE);
                }
                case OPCION_CALIDAD_PARTICULAS -> {
                    String[] valores = { "BAJA", "MEDIA", "ALTA" };
                    String valor = valores[Juego.getCalidadParticulas()];
                    int colorValor = seleccionado ? EstiloUI.ACENTO : EstiloUI.TEXTO_APAGADO;
                    EstiloUI.textoDerecha(rs, valor, rowX + rowW - 14, y + 6, colorValor, 1);
                    EstiloUI.texto(rs, "IZQ/DER: CAMBIAR CALIDAD", rowX + 14, y + 24, EstiloUI.TEXTO_APAGADO, 1);
                }
                case OPCION_POST_PROCESO -> {
                    boolean activo = Juego.isPostProceso();
                    String valor = activo ? "ACTIVADO" : "DESACTIVADO";
                    int colorValor = activo ? EstiloUI.VERDE : EstiloUI.ROJO;
                    EstiloUI.textoDerecha(rs, valor, rowX + rowW - 14, y + 6, seleccionado ? colorValor : EstiloUI.TEXTO_APAGADO, 1);
                    EstiloUI.texto(rs, "IZQ/DER/ENTER: ACTIVAR / DESACTIVAR", rowX + 14, y + 24, EstiloUI.TEXTO_APAGADO, 1);
                }
                case OPCION_LIMITE_FPS -> {
                    String[] valores = { "60 FPS", "120 FPS", "144 FPS", "SIN LÍMITE" };
                    String valor = valores[Juego.getLimiteFPS()];
                    int colorValor = seleccionado ? EstiloUI.ACENTO : EstiloUI.TEXTO_APAGADO;
                    EstiloUI.textoDerecha(rs, valor, rowX + rowW - 14, y + 6, colorValor, 1);
                    EstiloUI.texto(rs, "IZQ/DER/ENTER: CAMBIAR LÍMITE", rowX + 14, y + 24, EstiloUI.TEXTO_APAGADO, 1);
                }
                case OPCION_VSYNC -> {
                    boolean activo = Juego.isVSync();
                    String valor = activo ? "ACTIVADO" : "DESACTIVADO";
                    int colorValor = activo ? EstiloUI.VERDE : EstiloUI.ROJO;
                    EstiloUI.textoDerecha(rs, valor, rowX + rowW - 14, y + 6, seleccionado ? colorValor : EstiloUI.TEXTO_APAGADO, 1);
                    EstiloUI.texto(rs, "IZQ/DER/ENTER: ACTIVAR / DESACTIVAR", rowX + 14, y + 24, EstiloUI.TEXTO_APAGADO, 1);
                }
                case OPCION_VOLVER -> {
                    EstiloUI.textoDerecha(rs, "VOLVER AL MENU", rowX + rowW - 14, y + 6, EstiloUI.TEXTO_APAGADO, 1);
                }
            }
        }

        // Ayuda inferior
        int ayudaY = panelY + panelH + 16;
        EstiloUI.textoCentradoSinSombra(rs, "ARRIBA/ABAJO: NAVEGAR   IZQ/DER: AJUSTAR   ENTER: CAMBIAR   ESC: VOLVER", w / 2, ayudaY, EstiloUI.TEXTO_SUAVE, 1);
    }
}
