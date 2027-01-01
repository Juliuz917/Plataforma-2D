package estado;

import Juego.Juego;
import entidades.Jugador;
import control.Teclado;
import graficos.Pantalla;
import graficos.RenderState;
import graficos.FuenteBitmap;
import audio.AudioManager;

/**
 * Estado de tienda: permite al jugador gastar monedas en mejoras permanentes.
 * Se abre con la tecla T durante el juego y se cierra con ESC o T.
 */
public class EstadoTienda extends EstadoJuego {

    private Jugador jugador;
    private Teclado teclado;
    private FuenteBitmap fuente;
    private int seleccion = 0; // Índice de mejora seleccionada (0-3)
    private boolean abierta = true;
    // Referencia al estado anterior (EstadoJugando) para volver al cerrar sin perder progreso
    private final EstadoJuego estadoAnterior;

    // Mejoras disponibles: nombre, descripción, precio base, incremento de precio por nivel
    private static final String[] NOMBRES = {
        "Vida Máxima", "Ataque", "Velocidad", "Recarga Ataque"
    };
    private static final String[] DESCRIPCIONES = {
        "+20 vida máxima",
        "+3 daño por ataque",
        "+0.2 velocidad de movimiento",
        "-2 frames cooldown ataque"
    };
    private static final int[] PRECIOS_BASE = { 50, 40, 60, 70 };

    // Niveles actuales de cada mejora (sincronizados con Juego.nivelesMejoras para persistencia)
    // Nota: nivelMejora se eliminó; ahora se usa Juego.getNivelesMejoras() directamente

    public EstadoTienda(Juego juego, Teclado teclado, Pantalla pantalla, Jugador jugador, EstadoJuego estadoAnterior) {
        super(juego, teclado, pantalla);
        this.teclado = teclado;
        this.jugador = jugador;
        this.estadoAnterior = estadoAnterior;
        this.fuente = new FuenteBitmap(pantalla);
    }

    @Override
    public void entrar() {
        abierta = true;
        seleccion = 0;
    }

    @Override
    public void actualizar() {
        if (!abierta) return;

        // Navegación con W/S o arriba/abajo
        if (teclado.arribaPresionado || teclado.wPresionado || teclado.abajoPresionado || teclado.sPresionado) {
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }
        if (teclado.arribaPresionado || teclado.wPresionado) {
            seleccion--;
            if (seleccion < 0) seleccion = 3;
        }
        if (teclado.abajoPresionado || teclado.sPresionado) {
            seleccion++;
            if (seleccion > 3) seleccion = 0;
        }

        // Comprar mejora con ESPACIO o ENTER
        if (teclado.espacioPresionado || teclado.enterPresionado) {
            int precio = calcularPrecio(seleccion);
            if (jugador.getMonedas() >= precio) {
                comprarMejora(seleccion);
                Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
            } else {
                Juego.getAudio().reproducir(AudioManager.SFX_MENU);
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
        long precio = PRECIOS_BASE[indice] + (long) nivelActual * 25L;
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
        }
        // Si no hay suficientes monedas, no pasa nada (se puede añadir feedback visual)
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
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // Fondo oscuro semi-transparente
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(0, 0, w, h, 0xAA000000, 0xAA000000)
            .build());

        // Título
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("TIENDA", w / 2 - 40, 20, 0xFFFFD700, 2, true)
            .build());

        // Monedas del jugador
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("Monedas: " + jugador.getMonedas(), w / 2 - 60, 50, 0xFFFFD700, 1, true)
            .build());

        // Lista de mejoras
        int inicioY = 100;
        for (int i = 0; i < 4; i++) {
            boolean seleccionado = (i == seleccion);
            int colorTexto = seleccionado ? 0xFF00ffff : 0xFFFFFFFF;
            int nivelActual = Juego.getNivelesMejoras()[i];
            int precio = PRECIOS_BASE[i] + nivelActual * 25;
            boolean puedeComprar = jugador.getMonedas() >= precio;
            String sufijo = puedeComprar ? "" : " (insuficiente)";
            int colorPrecio = puedeComprar ? 0xFF00ff00 : 0xFFff4444;

            int y = inicioY + i * 55;

            // Fondo del ítem (resaltar seleccionado)
            if (seleccionado) {
                rs.ui.add(new RenderState.UISnapshot.Builder()
                    .rect(40, y - 8, w - 80, 48, 0xFF2a2a2a, 0xFF444444)
                    .build());
            }

            // Nombre
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(">" + NOMBRES[i] + (seleccionado ? " <" : ""), 60, y, colorTexto, 1, false)
                .build());

            // Descripción
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(DESCRIPCIONES[i], 60, y + 14, 0xFFcccccc, 1, false)
                .build());

            // Nivel y precio
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto("Nivel: " + nivelActual + "   Precio: " + precio + sufijo, 60, y + 28, colorPrecio, 1, false)
                .build());
        }

        // Instrucciones
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("W/S: Seleccionar   ESPACIO/ENTER: Comprar   ESC/T: Cerrar", w / 2 - 150, h - 30, 0xFFcccccc, 1, true)
            .build());
    }

    @Override
    public void salir() {
        abierta = false;
    }
}
