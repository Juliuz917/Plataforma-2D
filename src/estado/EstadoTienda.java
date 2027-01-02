package estado;

import Juego.Juego;
import entidades.Jugador;
import control.Teclado;
import graficos.Pantalla;
import graficos.EstiloUI;
import graficos.RenderState;
import audio.AudioManager;

/**
 * Estado de tienda: permite al jugador gastar monedas en mejoras permanentes.
 * Se abre con la tecla T durante el juego y se cierra con ESC o T.
 */
public class EstadoTienda extends EstadoJuego {

    private Jugador jugador;
    private int seleccion = 0; // Índice de mejora seleccionada (0-3)
    private int tickSeleccion = 0; // Para pop de selección
    private boolean abierta = true;
    // Referencia al estado anterior (EstadoJugando) para volver al cerrar sin perder progreso
    private final EstadoJuego estadoAnterior;

    // Mensaje de feedback tras comprar / intentar comprar
    private String mensaje = "";
    private int mensajeColor = EstiloUI.VERDE;
    private int mensajeTimer = 0;
    private int tick = 0;

    // Mejoras disponibles: nombre, descripción, precio base, incremento de precio por nivel
    private static final String[] NOMBRES = {
        "Vida Máxima", "Ataque", "Velocidad", "Recarga Ataque"
    };
    private static final String[] DESCRIPCIONES = {
        "+20 vida máxima", "+3 daño por ataque", "+0.2 velocidad de movimiento", "-2 frames cooldown ataque"
    };
    private static final int[] PRECIOS_BASE = { 50, 40, 60, 70 };
    private static final int INCREMENTO_PRECIO = 25;

    public EstadoTienda(Juego juego, Teclado teclado, Pantalla pantalla, Jugador jugador, EstadoJuego estadoAnterior) {
        super(juego, teclado, pantalla);
        this.jugador = jugador;
        this.estadoAnterior = estadoAnterior;
    }

    @Override
    public void entrar() {
        abierta = true;
        seleccion = 0;
        mensaje = "";
        mensajeTimer = 0;
    }

    @Override
    public void actualizar() {
        if (!abierta) return;
        tick++;
        if (tickSeleccion < 1000) tickSeleccion++;
        if (mensajeTimer > 0) {
            mensajeTimer--;
            if (mensajeTimer == 0) mensaje = "";
        }

        boolean arriba = teclado.arribaPresionado || teclado.wPresionado;
        boolean abajo = teclado.abajoPresionado || teclado.sPresionado;
        if (arriba && !abajo) {
            seleccion = (seleccion - 1 + NOMBRES.length) % NOMBRES.length;
            tickSeleccion = 0;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        } else if (abajo && !arriba) {
            seleccion = (seleccion + 1) % NOMBRES.length;
            tickSeleccion = 0;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }

        // Comprar mejora con ESPACIO o ENTER
        if (teclado.espacioPresionado || teclado.enterPresionado) {
            int precio = calcularPrecio(seleccion);
            if (jugador.getMonedas() >= precio) {
                comprarMejora(seleccion);
                Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
                mensaje = "MEJORA APLICADA: " + NOMBRES[seleccion].toUpperCase();
                mensajeColor = EstiloUI.VERDE;
                mensajeTimer = 100;
            } else {
                Juego.getAudio().reproducir(AudioManager.SFX_MENU);
                int faltan = precio - jugador.getMonedas();
                mensaje = "MONEDAS INSUFICIENTES (FALTAN " + faltan + ")";
                mensajeColor = EstiloUI.ROJO;
                mensajeTimer = 90;
            }
        }

        // Cerrar tienda con ESC o T — volver al estado anterior sin perder progreso
        if (teclado.escapePresionado || teclado.tPresionado) {
            abierta = false;
            if (estadoAnterior != null) {
                juego.cambiarEstadoInmediato(estadoAnterior);
            } else {
                juego.cambiarEstadoInmediato(new EstadoJugando(juego, teclado, pantalla));
            }
        }
    }

    private static int calcularPrecio(int indice) {
        int nivelActual = Math.max(0, Juego.getNivelesMejoras()[indice]);
        long precio = PRECIOS_BASE[indice] + (long) nivelActual * INCREMENTO_PRECIO;
        return (int) Math.min(Integer.MAX_VALUE, precio);
    }

    private void comprarMejora(int indice) {
        int[] niveles = Juego.getNivelesMejoras();
        if (niveles[indice] == Integer.MAX_VALUE) return;
        int precio = calcularPrecio(indice);

        if (jugador.getMonedas() >= precio) {
            jugador.agregarMoneda(-precio);
            niveles[indice]++;
            aplicarMejora(indice);
            
            // NUEVO: Efecto visual de compra
            if (jugador.getEmisorParticulas() != null) {
                double cx = jugador.getX() + jugador.getAncho() / 2.0;
                double cy = jugador.getY() + jugador.getAlto() / 2.0;
                jugador.getEmisorParticulas().emitirCompra((float)cx, (float)cy);
            }
            Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
        }
    }

    private void aplicarMejora(int indice) {
        switch (indice) {
            case 0: // Vida máxima
                jugador.aumentarVidaMaxima(20);
                jugador.curar(20);
                break;
            case 1: // Ataque
                jugador.aumentarAtaque(3);
                break;
            case 2: // Velocidad
                jugador.aumentarVelocidad(0.2);
                break;
            case 3: // Recarga ataque (cooldown menor)
                jugador.reducirCooldownAtaque(2);
                break;
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();
        float pulso = EstiloUI.pulso(tick, 0.09f);

        // Mundo de fondo congelado detrás de la tienda
        if (estadoAnterior instanceof EstadoJugando) {
            estadoAnterior.construirRenderState(rs);
        } else {
            EstiloUI.fondoDegradado(rs, w, h, 0xFF080C1A, 0xFF10183A);
        }
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // Oscurecer el fondo
        EstiloUI.rect(rs, 0, 0, w, h, 0xD0000610, 0);

        // Panel principal
        int panelW = Math.min(580, w - 40);
        int panelH = 404;
        int panelX = (w - panelW) / 2;
        int panelY = 98 + EstiloUI.deslizEntrada(tick, 14, 28);
        EstiloUI.panel(rs, panelX, panelY, panelW, panelH, EstiloUI.PANEL, EstiloUI.ORO_OSCURO);
        EstiloUI.rect(rs, panelX, panelY, panelW, 4, EstiloUI.ORO, 0);

        // Título y monedas
        EstiloUI.textoSombra(rs, "TIENDA", panelX + 24, panelY + 18, EstiloUI.mezclar(0xFFD4A017, 0xFFFFE066, pulso), 2);
        EstiloUI.textoDerecha(rs, "MONEDAS: " + jugador.getMonedas(), panelX + panelW - 24, panelY + 24, EstiloUI.ORO, 1);
        EstiloUI.separador(rs, panelX + 20, panelY + 44, panelW - 40, EstiloUI.BORDE_SUAVE);

        // Lista de mejoras
        int rowX = panelX + 20;
        int rowW = panelW - 40;
        int rowH = 64;
        int startY = panelY + 54;
        int[] niveles = Juego.getNivelesMejoras();

        // "Pop" del elemento seleccionado al navegar (ease-out)
        int popSeleccion = Math.round((1f - EstiloUI.easeOutCubic(Math.min(1f, tickSeleccion / 8f))) * 4f);

        for (int i = 0; i < NOMBRES.length; i++) {
            boolean seleccionado = (i == seleccion);
            int y = startY + i * (rowH + 8) - (seleccionado ? popSeleccion : 0);
            int nivelActual = niveles[i];
            int precio = calcularPrecio(i);
            boolean puedeComprar = jugador.getMonedas() >= precio;

            EstiloUI.rect(rs, rowX, y, rowW, rowH,
                seleccionado ? EstiloUI.PANEL_SELECCION : 0xA0141424,
                seleccionado ? EstiloUI.ACENTO : EstiloUI.BORDE_SUAVE);
            if (seleccionado) {
                EstiloUI.rect(rs, rowX, y, 4, rowH, EstiloUI.ACENTO, 0);
            }

            // Nombre
            String nombre = (seleccionado ? ">> " : "   ") + NOMBRES[i].toUpperCase();
            EstiloUI.textoSombra(rs, nombre, rowX + 14, y + 9, seleccionado ? EstiloUI.BLANCO : EstiloUI.TEXTO_SUAVE, 1);

            // Descripción
            EstiloUI.texto(rs, DESCRIPCIONES[i], rowX + 14, y + 26, EstiloUI.TEXTO_SUAVE, 1);

            // Pips de nivel (5 casillas, luego "+N")
            int pipX = rowX + 14;
            int pipY = y + 46;
            int pipsMostrados = Math.min(nivelActual, 5);
            for (int p = 0; p < 5; p++) {
                boolean lleno = p < pipsMostrados;
                EstiloUI.rect(rs, pipX + p * 12, pipY, 8, 8, lleno ? EstiloUI.ORO : 0xFF1A1A2A, lleno ? EstiloUI.ORO_OSCURO : 0xFF303048);
            }
            String nivelTexto = "NIVEL " + nivelActual;
            EstiloUI.texto(rs, nivelTexto, pipX + 5 * 12 + 4, pipY + 1, EstiloUI.TEXTO_APAGADO, 1);

            // Precio
            int colorPrecio = puedeComprar ? EstiloUI.VERDE : EstiloUI.ROJO;
            EstiloUI.textoDerecha(rs, "PRECIO: " + precio, rowX + rowW - 14, y + 9, colorPrecio, 1);
            String estado = puedeComprar ? "COMPRABLE" : "INSUFICIENTE";
            EstiloUI.textoDerecha(rs, estado, rowX + rowW - 14, y + 26, puedeComprar ? EstiloUI.VERDE : EstiloUI.TEXTO_APAGADO, 1);
        }

        // Mensaje de feedback
        if (mensajeTimer > 0 && !mensaje.isEmpty()) {
            int alpha = Math.min(255, mensajeTimer * 6);
            EstiloUI.textoCentradoSinSombra(rs, mensaje, w / 2, startY + 4 * (rowH + 8) + 2,
                EstiloUI.conAlpha(mensajeColor, alpha / 255f), 1);
        }

        // Instrucciones
        EstiloUI.textoCentradoSinSombra(rs, "W/S: SELECCIONAR   ESPACIO/ENTER: COMPRAR   ESC/T: CERRAR",
            w / 2, panelY + panelH - 22, EstiloUI.TEXTO_APAGADO, 1);
    }

    @Override
    public void salir() {
        abierta = false;
    }
}
