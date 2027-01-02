package estado;

import Juego.Juego;
import entidades.Jugador;
import graficos.Pantalla;
import graficos.EstiloUI;
import graficos.RenderState;
import control.Teclado;
import audio.AudioManager;
import progresion.ProgresionSistema;
import java.awt.event.KeyEvent;

/**
 * Pantalla de talentos permanentes.
 * Se abre con L durante el juego.
 */
public class EstadoTalentos extends EstadoJuego {

    private final Jugador jugador;
    private final EstadoJugando estadoJugando;
    private int opcionSeleccionada = 0;
    private int tickAnimacion = 0;

    public EstadoTalentos(Juego juego, Teclado teclado, Pantalla pantalla, Jugador jugador, EstadoJugando estadoJugando) {
        super(juego, teclado, pantalla);
        this.jugador = jugador;
        this.estadoJugando = estadoJugando;
    }

    @Override
    public void actualizar() {
        tickAnimacion++;

        // Cerrar con Escape o L
        if (teclado.escapePresionado || teclado.estaPresionado(KeyEvent.VK_L)) {
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
            juego.cambiarEstado(estadoJugando);
            return;
        }

        // Navegación
        boolean arriba = teclado.arribaPresionado || teclado.wPresionado;
        boolean abajo = teclado.abajoPresionado || teclado.sPresionado;
        if (arriba && !abajo) {
            opcionSeleccionada = (opcionSeleccionada - 1 + ProgresionSistema.NOMBRES_TALENTOS.length) % ProgresionSistema.NOMBRES_TALENTOS.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        } else if (abajo && !arriba) {
            opcionSeleccionada = (opcionSeleccionada + 1) % ProgresionSistema.NOMBRES_TALENTOS.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }

        // Subir talento con Enter
        if (teclado.enterPresionado) {
            int coste = ProgresionSistema.getCosteTalento(opcionSeleccionada);
            int puntos = jugador.getMonedas(); // Usamos monedas como puntos de talento
            if (coste > 0 && puntos >= coste) {
                if (ProgresionSistema.subirTalento(opcionSeleccionada, puntos)) {
                    jugador.agregarMoneda(-coste);
                    // Re-aplicar talentos al jugador
                    ProgresionSistema.aplicarTalentosAJugador(jugador);
                    
                    // NUEVO: Efecto visual de talento aprendido
                    if (jugador.getEmisorParticulas() != null) {
                        double cx = jugador.getX() + jugador.getAncho() / 2.0;
                        double cy = jugador.getY() + jugador.getAlto() / 2.0;
                        // Color según tipo de talento
                        int talentoColor = switch (opcionSeleccionada) {
                            case 0 -> 0xFFFF0000; // Crítico - rojo
                            case 1 -> 0xFFFFD700; // Daño - dorado
                            case 2 -> 0xFF00FFFF; // Dash - cian
                            case 3 -> 0xFF00FF00; // Vida - verde
                            case 4 -> 0xFF8888FF; // Velocidad - azul
                            case 5 -> 0xFF88AAFF; // Armadura - azul claro
                            case 6 -> 0xFFFFAA00; // Resistencia - naranja
                            default -> 0xFFFFD700;
                        };
                        jugador.getEmisorParticulas().emitirTalentoAprendido((float)cx, (float)cy, talentoColor);
                    }
                    Juego.getAudio().reproducir(AudioManager.SFX_SUBIDA_NIVEL);
                } else {
                    Juego.getAudio().reproducir(AudioManager.SFX_DAÑO_JUGADOR);
                }
            } else {
                Juego.getAudio().reproducir(AudioManager.SFX_DAÑO_JUGADOR);
            }
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();
        float pulso = EstiloUI.pulso(tickAnimacion, 0.07f);

        // Mundo de fondo congelado detrás
        if (estadoJugando != null) {
            estadoJugando.construirRenderState(rs);
        } else {
            EstiloUI.fondoDegradado(rs, w, h, 0xFF060A18, 0xFF101838);
        }
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // Oscurecer fondo
        EstiloUI.rect(rs, 0, 0, w, h, 0xD0000410, 0);

        // Panel central
        int panelW = Math.min(560, w - 40);
        int panelH = h - 60;
        int panelX = (w - panelW) / 2;
        int panelY = 30 + EstiloUI.deslizEntrada(tickAnimacion, 14, 28);
        EstiloUI.panel(rs, panelX, panelY, panelW, panelH, EstiloUI.PANEL, EstiloUI.ACENTO);
        EstiloUI.rect(rs, panelX, panelY, panelW, 4, EstiloUI.ACENTO, 0);

        // Título
        int colorTitulo = EstiloUI.mezclar(0xFF29B6D8, 0xFF9AF7FF, pulso);
        EstiloUI.textoSombra(rs, "TALENTOS PERMANENTES", panelX + 20, panelY + 16, colorTitulo, 2);
        EstiloUI.textoDerecha(rs, "MONEDAS: " + jugador.getMonedas(), panelX + panelW - 20, panelY + 20, EstiloUI.ORO, 1);
        EstiloUI.separador(rs, panelX + 16, panelY + 42, panelW - 32, EstiloUI.BORDE_SUAVE);

        // Lista de talentos
        int startY = panelY + 52;
        int itemH = 70;
        int[] talentos = ProgresionSistema.getTalentos();
        int itemX = panelX + 12;
        int itemW = panelW - 24;

        for (int i = 0; i < ProgresionSistema.NOMBRES_TALENTOS.length; i++) {
            int itemY = startY + i * itemH;
            if (itemY + itemH > panelY + panelH - 34) break;

            boolean seleccionado = (i == opcionSeleccionada);
            int nivel = talentos[i];
            int maxNivel = ProgresionSistema.MAX_NIVEL_TALENTO;
            int coste = ProgresionSistema.getCosteTalento(i);
            boolean maxeado = nivel >= maxNivel;

            // Fondo del item
            EstiloUI.rect(rs, itemX, itemY, itemW, itemH - 6,
                seleccionado ? EstiloUI.PANEL_SELECCION : 0xA0141424,
                seleccionado ? EstiloUI.ACENTO : EstiloUI.BORDE_SUAVE);
            if (seleccionado) {
                EstiloUI.rect(rs, itemX, itemY, 4, itemH - 6, EstiloUI.ACENTO, 0);
            }

            // Nombre del talento
            String nombre = (seleccionado ? ">> " : "   ") + ProgresionSistema.NOMBRES_TALENTOS[i].toUpperCase();
            EstiloUI.textoSombra(rs, nombre, itemX + 14, itemY + 6, seleccionado ? EstiloUI.BLANCO : EstiloUI.TEXTO_SUAVE, 1);

            // Nivel actual / max
            String nivelStr = "NIVEL " + nivel + "/" + maxNivel;
            int colorNivel = maxeado ? EstiloUI.VERDE : (seleccionado ? EstiloUI.ACENTO : EstiloUI.TEXTO_APAGADO);
            EstiloUI.textoDerecha(rs, nivelStr, itemX + itemW - 14, itemY + 6, colorNivel, 1);

            // Descripción
            String desc = ProgresionSistema.DESC_TALENTOS[i];
            if (nivel > 0) {
                desc += " (ACTUAL: " + getBonusDescripcion(i, nivel) + ")";
            }
            EstiloUI.texto(rs, desc, itemX + 14, itemY + 20, EstiloUI.TEXTO_SUAVE, 1);

            // Coste o MAX
            String costeStr;
            int colorCoste;
            if (maxeado) {
                costeStr = "NIVEL MAXIMO ALCANZADO";
                colorCoste = EstiloUI.VERDE;
            } else {
                costeStr = "COSTE: " + coste + " MONEDAS";
                colorCoste = (jugador.getMonedas() >= coste) ? EstiloUI.ORO : EstiloUI.TEXTO_APAGADO;
            }
            EstiloUI.texto(rs, costeStr, itemX + 14, itemY + 34, colorCoste, 1);

            // Barra de progreso
            int barX = itemX + 14;
            int barY = itemY + 50;
            int barW = itemW - 28;
            EstiloUI.barra(rs, barX, barY, barW, 6, (double) nivel / maxNivel,
                EstiloUI.ACENTO, EstiloUI.ACENTO_OSCURO, 0xFF0A0A14, EstiloUI.BORDE_SUAVE);
        }

        // Instrucciones
        EstiloUI.textoCentradoSinSombra(rs,
            "ARRIBA/ABAJO: SELECCIONAR   ENTER: SUBIR NIVEL   L/ESC: CERRAR",
            w / 2, panelY + panelH - 22, EstiloUI.TEXTO_APAGADO, 1);
    }

    private String getBonusDescripcion(int index, int nivel) {
        switch (index) {
            case 0: return "+" + nivel + " VIDA/SEG";
            case 1: return (nivel * 5) + "% CRIT, " + (nivel * 0.25) + "X MULT";
            case 2: return "-" + (nivel * 12) + " FRAMES DASH, +" + (int)(nivel * 10) + "% DIST";
            case 3: return "+" + (nivel * 10) + "% MONEDAS/XP";
            case 4: return "-" + (nivel * 5) + "% DAÑO, +" + nivel + " ARMADURA";
            default: return "";
        }
    }
}
