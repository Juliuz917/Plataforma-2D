package estado;

import Juego.Juego;
import entidades.Jugador;
import entidades.Enemigo;
import entidades.EmisorParticulas;
import entidades.OrbeXP;
import graficos.Pantalla;
import graficos.Sprite;
import graficos.FuenteBitmap;
import graficos.RenderState;
import control.Teclado;
import niveles.Nivel;
import audio.AudioManager;
import progresion.ProgresionSistema;
import java.awt.event.KeyEvent;
import java.util.Random;

public class EstadoJugando extends EstadoJuego {
    private Nivel nivel;
    private Jugador jugador;
    private int flashDanio = 0; // Frames de flash rojo al recibir daño
    private int vidaPrevia = 100;
    private FuenteBitmap fuente;
    private EmisorParticulas emisorParticulas; // Sistema de partículas con pool
    // Cámara con suavizado (lerp)
    private double camXSuave = 0;
    private double camYSuave = 0;
    private static final double CAMARA_SUAVIZADO = 0.12; // 0.08-0.15 = suave, 1.0 = directo

    public EstadoJugando(Juego juego, Teclado teclado, Pantalla pantalla) {
        super(juego, teclado, pantalla);
        this.fuente = new FuenteBitmap(pantalla);
        
        // Crear emisor de partículas con pool (máximo 500 partículas simultáneas)
        this.emisorParticulas = new EmisorParticulas(500, Sprite.particula);
        
        jugador = new Jugador(400, 300, Sprite.jugador, teclado);
        jugador.setEmisorParticulas(emisorParticulas);
        nivel = new Nivel(64, 64, jugador);
        nivel.setEmisorParticulas(emisorParticulas);
        jugador.setNivel(nivel);
        jugador.setX(nivel.getAncho() * Nivel.LADO_TILE / 2.0);
        jugador.setY(nivel.getAlto() * Nivel.LADO_TILE / 2.0);
        vidaPrevia = jugador.getVida();
        
        // Aplicar talentos permanentes al jugador
        ProgresionSistema.aplicarTalentosAJugador(jugador);
        
        // Inicializar cámara centrada en jugador
        camXSuave = jugador.getX() - obtenerAnchoPantalla() / 2.0;
        camYSuave = jugador.getY() - obtenerAltoPantalla() / 2.0;
        
        // Inicializar misión si no hay
        ProgresionSistema.obtenerMisionActual();
    }

    @Override
    public void actualizar() {
        if (teclado.escapePresionado) {
            juego.cambiarEstado(new EstadoPausa(juego, teclado, pantalla, this));
        }

        // Abrir tienda con tecla T (mantener progreso del nivel)
        if (teclado.tPresionado) {
            juego.cambiarEstado(new EstadoTienda(juego, teclado, pantalla, jugador, this));
        }

        // Abrir menú de talentos con tecla L
        if (teclado.estaPresionado(KeyEvent.VK_L)) {
            juego.cambiarEstado(new EstadoTalentos(juego, teclado, pantalla, jugador, this));
        }

        // Actualizar jugador (movimiento, ataque, animación)
        // Nota: pantalla.actualizarFrame() se llama desde RenderThread, no aquí
        jugador.actualizar();

        // Actualizar nivel (entidades, colisiones, oleadas)
        nivel.actualizar();

        // Actualizar emisor de partículas
        emisorParticulas.actualizar();

        // Cámara con suavizado (lerp) centrada en el jugador
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();
        
        double camXObjetivo = jugador.getX() - w / 2.0;
        double camYObjetivo = jugador.getY() - h / 2.0;

        int maxCamX = nivel.getAncho() * Nivel.LADO_TILE - w;
        int maxCamY = nivel.getAlto() * Nivel.LADO_TILE - h;

        camXObjetivo = Math.max(0, Math.min(camXObjetivo, maxCamX));
        camYObjetivo = Math.max(0, Math.min(camYObjetivo, maxCamY));

        // Interpolación lineal para movimiento suave de cámara
        // Usar double para precisión, solo castear a int al aplicar
        camXSuave += (camXObjetivo - camXSuave) * CAMARA_SUAVIZADO;
        camYSuave += (camYObjetivo - camYSuave) * CAMARA_SUAVIZADO;

        pantalla.establecerCompensacion((int) Math.round(camXSuave), (int) Math.round(camYSuave));

        // Flash de daño (pantalla se enrojece brevemente)
        if (flashDanio > 0) {
            flashDanio--;
        }

        // Detectar daño recibido para flash visual y screen shake
        if (jugador.getVida() < vidaPrevia) {
            activarFlashDanio();
            // Shake: 10 frames, intensidad 5.0 (física de resorte)
            pantalla.activarShake(10, 5.0f);
            Juego.getAudio().reproducir(AudioManager.SFX_DAÑO_JUGADOR);
        }
        vidaPrevia = jugador.getVida();

        // Actualizar progresión: oleada máxima
        ProgresionSistema.actualizarOleadaMaxima(nivel.getOleadaActual());

        // Verificar si se completó la misión
        if (ProgresionSistema.misionEstaCompletada()) {
            ProgresionSistema.Mision m = ProgresionSistema.obtenerMisionActual();
            jugador.agregarMoneda(m.recompensaMonedas);
            jugador.addExperiencia(m.recompensaXP);
            ProgresionSistema.nuevaMisionOleada();
        }

        // Verificar logros
        ProgresionSistema.verificarLogros();

        if (jugador.getVida() <= 0) {
            juego.cambiarEstado(new EstadoGameOver(juego, teclado, pantalla));
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        // Activar efectos de pantalla solo en el juego (no en menús)
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // 1. Nivel: tiles + entidades (mundo, afectado por cámara/shake)
        nivel.construirRenderState(rs, pantalla);

        // 2. Jugador (renderizado encima de todo, mundo)
        if (jugador != null) {
            jugador.construirRenderState(rs, pantalla);
        }

        // 3. Partículas del pool (mundo, afectado por cámara/shake)
        emisorParticulas.construirRenderState(rs, pantalla);

        // 4. Efectos de pantalla (flash daño)
        if (flashDanio > 0) {
            rs.flashRojoIntensidad = flashDanio * 40;
        }

        // 5. HUD (UI fija, no afectada por cámara)
        dibujarHUD(rs);

        // 6. Fade overlay (transiciones)
        float fade = Juego.getFadeTransicion();
        if (fade > 0.0f) {
            rs.fadeAlpha = fade;
        }
    }

    /**
     * Notifica que el jugador recibió daño para activar el flash visual.
     */
    public void activarFlashDanio() {
        flashDanio = 8; // ~0.13 segundos de flash
    }

    // ==================== HUD (puebla RenderState) ====================

    private void dibujarHUD(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // === PANEL SUPERIOR IZQUIERDO: VIDA ===
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(8, 8, 240, 52, 0xFF1a1a1a, 0xFF555555)
            .build());

        // Barra de vida con borde y degradado
        int vidaAncho = 200;
        int vidaAlto = 14;
        int vidaX = 20;
        int vidaY = 24;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(vidaX - 2, vidaY - 2, vidaAncho + 4, vidaAlto + 4, 0xFF000000, 0xFF222222)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(vidaX, vidaY, vidaAncho, vidaAlto, 0xFF222222, 0xFF444444)
            .build());
        int vidaLleno = (int) (vidaAncho * ((double) jugador.getVida() / jugador.getVidaMaxima()));
        if (vidaLleno > 0) {
            int colorVida = jugador.estaInvencible() ? 0xFFffaaaa : 0xFF00ff00;
            int colorVidaOscuro = jugador.estaInvencible() ? 0xFFff4444 : 0xFF008800;
            rs.gradientes.add(new RenderState.GradienteSnapshot(
                vidaX, vidaY, vidaLleno, vidaAlto, colorVida, colorVidaOscuro));
        }
        // Texto VIDA (con sombra para mejor legibilidad)
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("VIDA", 21, 15, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("VIDA", 20, 14, 0xFFFFFFFF, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto(jugador.getVida() + " / " + jugador.getVidaMaxima(), 20, 42, 0xFF00ff00, 1, false)
            .build());

        // === PANEL SUPERIOR DERECHO: OLEADA, ENEMIGOS Y MONEDAS ===
        int panelRightX = w - 200;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(panelRightX, 8, 192, 52, 0xFF1a1a1a, 0xFF555555)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("OLEADA: " + nivel.getOleadaActual(), panelRightX + 11, 15, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("OLEADA: " + nivel.getOleadaActual(), panelRightX + 10, 14, 0xFFFFD700, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ENEMIGOS: " + nivel.getEnemigos().size(), panelRightX + 11, 29, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ENEMIGOS: " + nivel.getEnemigos().size(), panelRightX + 10, 28, 0xFFff4444, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("MONEDAS: " + jugador.getMonedas(), panelRightX + 11, 43, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("MONEDAS: " + jugador.getMonedas(), panelRightX + 10, 42, 0xFFFFD700, 1, false)
            .build());

        // === PANEL INFERIOR IZQUIERDO: NIVEL Y XP ===
        int panelBottomY = h - 60;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(8, panelBottomY, 260, 52, 0xFF1a1a1a, 0xFF555555)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("NIVEL: " + jugador.getNivel(), 21, panelBottomY + 13, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("NIVEL: " + jugador.getNivel(), 20, panelBottomY + 12, 0xFFFFFFFF, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("XP: " + jugador.getExperiencia() + " / " + jugador.getExpParaSiguienteNivel(), 21, panelBottomY + 29, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("XP: " + jugador.getExperiencia() + " / " + jugador.getExpParaSiguienteNivel(), 20, panelBottomY + 28, 0xFF00ffff, 1, false)
            .build());

        // Barra de XP con degradado cyan
        int xpAncho = 200;
        int xpAlto = 8;
        int xpX = 20;
        int xpY = panelBottomY + 40;
        double xpProgreso = (double) jugador.getExperiencia() / jugador.getExpParaSiguienteNivel();
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(xpX - 1, xpY - 1, xpAncho + 2, xpAlto + 2, 0xFF000000, 0xFF222222)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(xpX, xpY, xpAncho, xpAlto, 0xFF222222, 0xFF444444)
            .build());
        int xpLleno = (int) (xpAncho * xpProgreso);
        if (xpLleno > 0) {
            rs.gradientes.add(new RenderState.GradienteSnapshot(
                xpX, xpY, xpLleno, xpAlto, 0xFF00ffff, 0xFF0088aa));
        }

        // === PANEL INFERIOR DERECHO: CONTROLES ===
        int panelControlesX = w - 260;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(panelControlesX, panelBottomY, 252, 52, 0xFF1a1a1a, 0xFF555555)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("WASD: Moverse", panelControlesX + 11, panelBottomY + 13, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("WASD: Moverse", panelControlesX + 10, panelBottomY + 12, 0xFFcccccc, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("J/Z: Atacar", panelControlesX + 11, panelBottomY + 25, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("J/Z: Atacar", panelControlesX + 10, panelBottomY + 24, 0xFFcccccc, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("SHIFT: Dash", panelControlesX + 11, panelBottomY + 37, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("SHIFT: Dash", panelControlesX + 10, panelBottomY + 36, 0xFFcccccc, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ESC: Pausa", panelControlesX + 11, panelBottomY + 49, 0xFF000000, 1, false)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ESC: Pausa", panelControlesX + 10, panelBottomY + 48, 0xFFcccccc, 1, false)
            .build());

        // === INDICADOR DE ATAQUE CENTRADO ===
        if (jugador.getTickAtaque() > 0) {
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto("¡ATAQUE!", w / 2 - 35, 28, 0xFFFF0000, 2, true)
                .build());
        }

        // === INDICADOR DE DASH (cooldown) ===
        int tickDash = jugador.getTickDash();
        if (tickDash > 0) {
            int progresoDash = 100 - (tickDash * 100 / jugador.getCooldownDash());
            int barraDashX = w / 2 - 50;
            int barraDashY = 56;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(barraDashX - 2, barraDashY - 2, 104, 10, 0xFF000000, 0xFF000000)
                .build());
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(barraDashX, barraDashY, 100, 6, 0xFF222222, 0xFF222222)
                .build());
            int dashLleno = (int) (100 * progresoDash / 100.0);
            if (dashLleno > 0) {
                rs.gradientes.add(new RenderState.GradienteSnapshot(
                    barraDashX, barraDashY, dashLleno, 6, 0xFF00ffff, 0xFF0088aa));
            }
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto("DASH", barraDashX, barraDashY - 10, 0xFF00ffff, 1, false)
                .build());
        }

        // === BARRA DE CARGA DE ATAQUE ===
        int tickCarga = jugador.getTickCarga();
        if (tickCarga > 0) {
            int progresoCarga = tickCarga * 100 / jugador.getTicksCargaMax();
            int barraCargaX = w / 2 - 60;
            int barraCargaY = 80;
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(barraCargaX - 2, barraCargaY - 2, 124, 12, 0xFF000000, 0xFF000000)
                .build());
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .rect(barraCargaX, barraCargaY, 120, 8, 0xFF222222, 0xFF222222)
                .build());
            int cargaLleno = (int) (120 * progresoCarga / 100.0);
            if (cargaLleno > 0) {
                int colorCarga = jugador.estaAtaqueCargado() ? 0xFF00ffff : 0xFFFFFF;
                int colorOscuro = jugador.estaAtaqueCargado() ? 0xFF0088aa : 0xFF444444;
                rs.gradientes.add(new RenderState.GradienteSnapshot(
                    barraCargaX, barraCargaY, cargaLleno, 8, colorCarga, colorOscuro));
            }
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto("CARGA: " + progresoCarga + "%", barraCargaX, barraCargaY - 10, 0xFFFFFFFF, 1, false)
                .build());
        }

        // === AVISO DE JEFE ===
        for (Enemigo enemigo : nivel.getEnemigos()) {
            if (enemigo.esJefe()) {
                rs.ui.add(new RenderState.UISnapshot.Builder()
                    .texto("¡JEFE DETECTADO!", w / 2 - 60, 40, 0xFFFF0000, 2, true)
                    .build());
                break;
            }
        }

        // === CONTADOR DE FPS/APS ===
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("FPS:" + Juego.fps + " APS:" + Juego.aps, w - 100, 8, 0xFFFF0000, 1, false)
            .build());
    }
}