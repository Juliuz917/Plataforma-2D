package estado;

import Juego.Juego;
import entidades.Jugador;
import graficos.Pantalla;
import graficos.FuenteBitmap;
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
    private final FuenteBitmap fuente;
    private int opcionSeleccionada = 0;
    private int tickAnimacion = 0;

    public EstadoTalentos(Juego juego, Teclado teclado, Pantalla pantalla, Jugador jugador, EstadoJugando estadoJugando) {
        super(juego, teclado, pantalla);
        this.jugador = jugador;
        this.estadoJugando = estadoJugando;
        this.fuente = new FuenteBitmap(pantalla);
    }

    @Override
    public void actualizar() {
        tickAnimacion++;

        // Cerrar con Escape o L
        if (teclado.escapePresionado || teclado.estaPresionado(KeyEvent.VK_L)) {
            juego.cambiarEstado(estadoJugando);
            return;
        }

        // Navegación
        if (teclado.arribaPresionado) {
            opcionSeleccionada = (opcionSeleccionada - 1 + ProgresionSistema.NOMBRES_TALENTOS.length) % ProgresionSistema.NOMBRES_TALENTOS.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }
        if (teclado.abajoPresionado) {
            opcionSeleccionada = (opcionSeleccionada + 1) % ProgresionSistema.NOMBRES_TALENTOS.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }

        // Subir talento con Enter
        if (teclado.enterPresionado) {
            int coste = ProgresionSistema.getCosteTalento(opcionSeleccionada);
            int puntos = jugador.getMonedas(); // Usamos monedas como puntos de talento por ahora
            if (coste > 0 && puntos >= coste) {
                if (ProgresionSistema.subirTalento(opcionSeleccionada, puntos)) {
                    jugador.agregarMoneda(-coste);
                    // Re-aplicar talentos al jugador
                    ProgresionSistema.aplicarTalentosAJugador(jugador);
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

        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // Fondo semitransparente oscuro
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(0, 0, w, h, 0xCC000000, 0)
            .build());

        // Panel central
        int panelW = Math.min(520, w - 40);
        int panelH = h - 80;
        int panelX = (w - panelW) / 2;
        int panelY = 40;

        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(panelX, panelY, panelW, panelH, 0xFF1a1a2e, 0xFF00ffff)
            .build());

        // Título
        String titulo = "TALENTOS PERMANENTES";
        int tituloX = w / 2 - (titulo.length() * 6 * 2) / 2;
        int tituloY = panelY + 16;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(titulo, tituloX - 2, tituloY - 2, 0xFF000000, 2, true)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(titulo, tituloX, tituloY, 0xFF00ffff, 2, true)
            .build());

        // Monedas disponibles
        String monedasStr = "Monedas: " + jugador.getMonedas();
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(monedasStr, panelX + 16, panelY + 44, 0xFFFFFF00, 1, true)
            .build());

        // Instrucciones
        String instrucciones = "Arriba/Abajo: Seleccionar  |  Enter: Subir nivel  |  L/Escape: Cerrar";
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(instrucciones, panelX + 16, panelY + panelH - 24, 0xFF888888, 1, true)
            .build());

        // Lista de talentos
        int startY = panelY + 68;
        int itemH = 56;
        int[] talentos = ProgresionSistema.getTalentos();

        for (int i = 0; i < ProgresionSistema.NOMBRES_TALENTOS.length; i++) {
            int itemY = startY + i * itemH;
            if (itemY + itemH > panelY + panelH - 30) break;

            boolean seleccionado = (i == opcionSeleccionada);
            int nivel = talentos[i];
            int maxNivel = ProgresionSistema.MAX_NIVEL_TALENTO;
            int coste = ProgresionSistema.getCosteTalento(i);

            // Fondo del item
            int bgColor = seleccionado ? 0xFF2a2a4a : 0xFF1a1a2e;
            int bordeColor = seleccionado ? 0xFF00ffff : 0xFF333344;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(panelX + 8, itemY, panelW - 16, itemH - 4, bgColor, bordeColor)
                .build());

            // Nombre del talento
            String nombre = ProgresionSistema.NOMBRES_TALENTOS[i];
            int colorNombre = seleccionado ? 0xFF00ffff : 0xFFFFFFFF;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(nombre, panelX + 16, itemY + 4, colorNombre, 1, false)
                .build());

            // Nivel actual / max
            String nivelStr = "Nivel " + nivel + "/" + maxNivel;
            int colorNivel = nivel >= maxNivel ? 0xFF00ff00 : 0xFFaaaaaa;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(nivelStr, panelX + panelW - 100, itemY + 4, colorNivel, 1, false)
                .build());

            // Coste o MAX
            String costeStr;
            if (nivel >= maxNivel) {
                costeStr = "MAX";
            } else {
                costeStr = "Coste: " + coste + " monedas";
            }
            int colorCoste = (jugador.getMonedas() >= coste && nivel < maxNivel) ? 0xFFFFFF00 : 0xFF888888;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(costeStr, panelX + 16, itemY + 20, colorCoste, 1, false)
                .build());

            // Descripción
            String desc = ProgresionSistema.DESC_TALENTOS[i];
            if (nivel > 0) {
                desc += " (Actual: +" + getBonusDescripcion(i, nivel) + ")";
            }
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(desc, panelX + 16, itemY + 36, 0xFFcccccc, 1, false)
                .build());

            // Barra de progreso
            int barW = panelW - 32;
            int barX = panelX + 16;
            int barY = itemY + 48;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(barX, barY, barW, 4, 0xFF333333, 0xFF00ffff)
                .build());
            int fillW = (int) (barW * (float) nivel / maxNivel);
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(barX, barY, fillW, 4, 0xFF00aaaa, 0)
                .build());
        }
    }

    private String getBonusDescripcion(int index, int nivel) {
        switch (index) {
            case 0: return "+" + nivel + " vida/seg";
            case 1: return "+" + (nivel * 5) + "% crit, +" + (nivel * 0.25) + "x mult";
            case 2: return "-" + (nivel * 12) + " frames dash, +" + (int)(nivel * 10) + "% dist";
            case 3: return "+" + (nivel * 10) + "% monedas/XP";
            case 4: return "-" + (nivel * 5) + "% daño, +" + nivel + " armadura";
            default: return "";
        }
    }

    @Override
    public void entrar() {
        // Nada especial
    }

    @Override
    public void salir() {
        // Nada especial
    }
}
