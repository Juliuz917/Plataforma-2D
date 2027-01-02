package estado;

import Juego.Juego;
import entidades.Jugador;
import entidades.Enemigo;
import entidades.EmisorParticulas;
import entidades.OrbeXP;
import entidades.ObjetoInteractivo;
import graficos.Pantalla;
import graficos.Sprite;
import graficos.FuenteBitmap;
import graficos.EstiloUI;
import graficos.RenderState;
import graficos.NumerosDanio;
import graficos.OndasImpacto;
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
    private int ticksJugados = 0;
    private int tickAnimHud = 0;
    private int tickAnuncioOleada = 0; // Frames que se muestra el anuncio de nueva oleada
    private int oleadaPrevia = 1; // Para detectar cambio de oleada y mostrar anuncio
    private int faseJefePrevia = 0; // Para detectar cambio de fase del jefe
    private int tickAnuncioFaseJefe = 0; // Frames que se muestra el anuncio de nueva fase
    private int killStreak = 0; // Racha de enemigos eliminados sin recibir daño
    private int enemigosEliminadosPrevio = 0; // Para detectar nuevos asesinatos
    private long tickSobrevivencia = 0; // Ticks totales sobrevividos (temporizador)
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
        oleadaPrevia = nivel.getOleadaActual();
        
        // Aplicar talentos permanentes al jugador
        ProgresionSistema.aplicarTalentosAJugador(jugador);
        // Anuncio inicial de oleada
        tickAnuncioOleada = 120; // 2 segundos
        
        // Inicializar cámara centrada en jugador
        camXSuave = jugador.getX() - obtenerAnchoPantalla() / 2.0;
        camYSuave = jugador.getY() - obtenerAltoPantalla() / 2.0;
        
        // Inicializar misión si no hay
        ProgresionSistema.obtenerMisionActual();
        // Nueva partida: el daño recibido en la oleada arranca limpio
        ProgresionSistema.reiniciarDanoOleada();
    }

    @Override
    public void actualizar() {
        ticksJugados++;
        tickAnimHud++;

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

        // Interactuar con objetos cercanos (cofre, puerta, interruptor) con tecla E
        if (teclado.estaPresionado(KeyEvent.VK_E)) {
            for (ObjetoInteractivo obj : nivel.getObjetosInteractivos()) {
                if (!obj.estaInteractuado() && obj.colisiona(jugador)) {
                    obj.interactuar();
                    break;
                }
            }
        }

        // El jugador lee el teclado internamente en su actualizar() (movimiento, ataque, dash, giratorio).
        // No se necesitan setters de entrada desde el estado.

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

        // Partículas de clima según el biome del jugador (lluvia, nieve, polvo, luciérnagas)
        int biome = nivel.getBiomaEn((int) jugador.getX(), (int) jugador.getY());
        int camX = (int) camXSuave;
        int camY = (int) camYSuave;
        switch (biome) {
            case Nivel.BIOMA_PANTANO:
                emisorParticulas.emitirLluvia(camX, camY, w, h, 4);
                break;
            case Nivel.BIOMA_CRISTAL:
            case Nivel.BIOMA_NIEBLA:
                emisorParticulas.emitirNieve(camX, camY, w, h, 3);
                break;
            case Nivel.BIOMA_ARENA:
                emisorParticulas.emitirPolvo(camX, camY, w, h, 3);
                break;
            case Nivel.BIOMA_BOSQUE:
                emisorParticulas.emitirLuciérnagas(camX, camY, w, h, 2);
                break;
        }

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
            // Chromatic aberration + flash rojo para daño recibido
            pantalla.getPostProceso().triggerChromaticAberration(0.6f);
            pantalla.getPostProceso().triggerFlash(0.5f, new java.awt.Color(255, 80, 80, 255));
            Juego.getAudio().reproducir(AudioManager.SFX_DAÑO_JUGADOR);
        }
        vidaPrevia = jugador.getVida();

        // Temporizador de supervivencia (se incrementa cada tick)
        tickSobrevivencia++;

        // Detectar cambio de oleada para anuncio visual (game feel: aviso de nueva oleada)
        int oleadaActual = nivel.getOleadaActual();
        if (oleadaActual != oleadaPrevia) {
            tickAnuncioOleada = 180; // 3 segundos de anuncio
            Juego.getAudio().reproducir(AudioManager.SFX_SUBIDA_NIVEL);
            // Flash dorado + chromatic aberration para nueva oleada
            pantalla.getPostProceso().triggerFlash(0.4f, new java.awt.Color(255, 215, 0, 255));
            pantalla.getPostProceso().triggerChromaticAberration(0.3f);
        }
        oleadaPrevia = oleadaActual;

        // Decrementar temporizador de anuncio de oleada
        if (tickAnuncioOleada > 0) {
            tickAnuncioOleada--;
        }

        // Detectar cambio de fase del jefe para anuncio visual
        for (Enemigo enemigo : nivel.getEnemigos()) {
            if (enemigo.esJefe()) {
                int faseActual = enemigo.getFaseActual();
                if (faseActual != faseJefePrevia && faseActual > 0) {
                    tickAnuncioFaseJefe = 180; // 3 segundos de anuncio
                    Juego.getAudio().reproducir(AudioManager.SFX_SUBIDA_NIVEL);
                    // Flash intenso + chromatic aberration para cambio de fase de jefe
                    pantalla.getPostProceso().triggerFlash(0.8f, new java.awt.Color(255, 50, 50, 255));
                    pantalla.getPostProceso().triggerChromaticAberration(0.8f);
                    pantalla.activarShake(20, 8.0f);
                }
                faseJefePrevia = faseActual;
                break;
            }
        }

        // Decrementar temporizador de anuncio de fase del jefe
        if (tickAnuncioFaseJefe > 0) {
            tickAnuncioFaseJefe--;
        }

        // Reset kill streak si el jugador recibió daño
        if (jugador.getVida() < vidaPrevia) {
            killStreak = 0;
        }
        vidaPrevia = jugador.getVida();

        // Detectar nuevos enemigos eliminados para kill streak
        int enemigosEliminados = nivel.getEnemigosEliminadosOleada();
        if (enemigosEliminados > enemigosEliminadosPrevio) {
            killStreak += (enemigosEliminados - enemigosEliminadosPrevio);
            enemigosEliminadosPrevio = enemigosEliminados;
        }

        // Actualizar progresión: oleada máxima
        ProgresionSistema.actualizarOleadaMaxima(oleadaActual);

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
            juego.cambiarEstado(new EstadoGameOver(juego, teclado, pantalla,
                nivel.getOleadaActual(), jugador.getNivel(), jugador.getMonedas()));
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        // Activar efectos de pantalla solo en el juego (no en menús)
        rs.usarIluminacion = true;
        rs.usarPostProceso = true;

        // Limpiar luces acumuladas del frame anterior ANTES de añadir nuevas
        // IMPORTANTE: Solo limpiar UNA vez por frame aquí (no en Nivel.renderizar legacy)
        if (pantalla != null) {
            pantalla.getIluminacion().limpiarLuces();
        }

        // Luz del jugador (sigue al jugador) - color blanco cálido, no cian
        // Evitar acumulación: SOLO una luz del jugador por frame
        if (jugador != null && pantalla != null) {
            pantalla.getIluminacion().addLuzPuntual(
                (float) jugador.getX() + jugador.getAncho() / 2.0f,
                (float) jugador.getY() + jugador.getAlto() / 2.0f,
                120f,   // Radio aumentado para mejor visibilidad
                0.35f,  // Intensidad más sutil
                0xFFF8E0 // Blanco cálido/ámbar suave (NO cian)
            );
        }

        // Luces de antorchas del nivel (se añaden después de la luz del jugador)
        if (nivel != null && pantalla != null) {
            for (int[] antorcha : nivel.getAntorchas()) {
                pantalla.getIluminacion().addLuzPuntual(
                    antorcha[0], antorcha[1],
                    100f, 0.5f, 0xFFFFD700 // Dorado/ámbar suave
                );
            }
        }

        // Vignette dinámica según vida del jugador (más oscura con poca vida)
        if (jugador != null && pantalla != null) {
            float vidaNorm = (float) jugador.getVida() / Math.max(1, jugador.getVidaMaxima());
            pantalla.setVidaJugador(vidaNorm);
        }

        // Scanline retro sutil para textura de pantalla
        if (pantalla != null) {
            pantalla.getPostProceso().setScanlineIntensidad(0.08f);
        }

        // 1. Nivel: tiles + entidades (mundo, afectado por cámara/shake)
        nivel.construirRenderState(rs, pantalla);

        // 2. Jugador (renderizado encima de todo, mundo)
        if (jugador != null) {
            jugador.construirRenderState(rs, pantalla);
        }

        // 3. Partículas del pool (mundo, afectado por cámara/shake)
        emisorParticulas.construirRenderState(rs, pantalla);

        // 3b. Números de daño/curación flotantes (espacio de mundo convertido a pantalla)
        NumerosDanio.construirRenderState(rs, pantalla);

        // 3c. Ondas expansivas de impacto / muerte / fase de jefe
        OndasImpacto.construirRenderState(rs, pantalla);

        // 4. Efectos de pantalla (flash daño)
        if (flashDanio > 0) {
            rs.flashRojoIntensidad = flashDanio * 40;
        }

        // 5. HUD (UI fija, no afectada por cámara)
        dibujarHUD(rs);

        // (El fade/crossfade de transiciones lo aplica Juego.actualizar() globalmente)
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
        float pulso = EstiloUI.pulso(tickAnimHud, 0.08f);

        // ==================== PANEL SUPERIOR IZQUIERDO: VIDA ====================
        EstiloUI.panelAcento(rs, 8, 8, 248, 58, EstiloUI.PANEL, EstiloUI.BORDE, 0xFF2EDB6A);
        EstiloUI.textoSombra(rs, "VIDA", 22, 16, EstiloUI.BLANCO, 1);
        int vidaMax = Math.max(1, jugador.getVidaMaxima());
        int vidaActual = Math.max(0, jugador.getVida());
        double proporcionVida = (double) vidaActual / vidaMax;
        int colorVidaTexto = proporcionVida > 0.5 ? EstiloUI.VERDE : (proporcionVida > 0.25 ? EstiloUI.ORO : EstiloUI.ROJO);
        EstiloUI.textoDerecha(rs, vidaActual + " / " + vidaMax, 242, 16, colorVidaTexto, 1);
        int colorBarraA = jugador.estaInvencible() ? 0xFFFFB0B0 : (proporcionVida > 0.25 ? 0xFF5CFF7A : 0xFFFF5566);
        int colorBarraB = jugador.estaInvencible() ? 0xFFFF4444 : (proporcionVida > 0.25 ? 0xFF10902C : 0xFF9A1E28);
        EstiloUI.barra(rs, 20, 34, 224, 14, proporcionVida, colorBarraA, colorBarraB, 0xFF10101C, 0xFF2A2A40);

        // ==================== PANEL SUPERIOR DERECHO: OLEADA / ENEMIGOS / MONEDAS ====================
        int panelDerX = w - 216;
        EstiloUI.panelAcento(rs, panelDerX, 8, 208, 58, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ACENTO);
        int oleada = nivel.getOleadaActual();
        int enemigos = nivel.getEnemigos().size();
        EstiloUI.textoSombra(rs, "OLEADA: " + oleada, panelDerX + 14, 16, EstiloUI.ORO, 1);
        EstiloUI.textoDerecha(rs, "ENEMIGOS: " + enemigos, panelDerX + 198, 16, 0xFFFF6B78, 1);
        EstiloUI.textoSombra(rs, "MONEDAS: " + jugador.getMonedas(), panelDerX + 14, 34, EstiloUI.ORO, 1);
        EstiloUI.textoDerecha(rs, "FPS: " + Juego.fps, panelDerX + 198, 34, EstiloUI.TEXTO_APAGADO, 1);
        // Kill streak y tiempo de supervivencia
        int segundos = (int) (tickSobrevivencia / 60);
        int rachaColor = killStreak > 5 ? EstiloUI.ACENTO : EstiloUI.TEXTO_SUAVE;
        EstiloUI.textoSombra(rs, "RACHA: " + killStreak, panelDerX + 14, 52, rachaColor, 1);
        EstiloUI.textoDerecha(rs, "TIEMPO: " + segundos + "s", panelDerX + 198, 52, EstiloUI.TEXTO_APAGADO, 1);

        // ==================== PANEL INFERIOR IZQUIERDO: NIVEL Y XP ====================
        int panelInfY = h - 70;
        EstiloUI.panelAcento(rs, 8, panelInfY, 268, 62, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ACENTO);
        EstiloUI.textoSombra(rs, "NIVEL " + jugador.getNivel(), 22, panelInfY + 12, EstiloUI.BLANCO, 1);
        int expMax = Math.max(1, jugador.getExpParaSiguienteNivel());
        int expActual = Math.max(0, jugador.getExperiencia());
        EstiloUI.textoDerecha(rs, "XP: " + expActual + " / " + expMax, 262, panelInfY + 12, EstiloUI.ACENTO, 1);
        double progresoXP = (double) expActual / expMax;
        if (progresoXP > 1.0) progresoXP = 1.0;
        EstiloUI.barra(rs, 20, panelInfY + 34, 244, 10, progresoXP,
            EstiloUI.ACENTO, EstiloUI.ACENTO_OSCURO, 0xFF10101C, 0xFF2A2A40);

        // ==================== PANEL SUPERIOR CENTRO: CONSEJOS / TIPS ====================
        int tipsX = w / 2 - 220;
        int tipsY = 8;
        EstiloUI.panelAcento(rs, tipsX, tipsY, 440, 22, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ORO);
        int tipIdx = (tickAnimHud / 300) % 8;
        String[] tips = {
            "CONSEJO: Mantén J para ataque cargado (más daño + onda)",
            "CONSEJO: Dash (Shift) da invencibilidad breve + atraviesa enemigos",
            "CONSEJO: X = ataque giratorio (área 360°) - ideal para grupos",
            "CONSEJO: E abre cofres / T tienda / L talentos / ESC pausa",
            "CONSEJO: Críticos (15% base) hacen 2x daño + hit-stop",
            "CONSEJO: Orbes XP (amarillos) y vida (verdes) - recógelos!",
            "CONSEJO: Enemigos élite (dorados) dan más XP y monedas",
            "CONSEJO: Talentos permanentes (L) mejoran stats para siempre"
        };
        EstiloUI.textoCentrado(rs, tips[tipIdx], w / 2, tipsY + 5, EstiloUI.ORO, 1);

        // ==================== PANEL INFERIOR DERECHO: CONTROLES (compacto) ====================
        int panelCtlX = w - 276;
        EstiloUI.panelAcento(rs, panelCtlX, panelInfY, 268, 60, EstiloUI.PANEL, EstiloUI.BORDE, 0xFF6A6A92);
        EstiloUI.texto(rs, "WASD: MOVER  J: ATACAR  X: GIRATORIO", panelCtlX + 14, panelInfY + 11, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.texto(rs, "SHIFT: DASH  E: INTERACT  T: TIENDA  L: TALENTOS", panelCtlX + 14, panelInfY + 25, EstiloUI.TEXTO_SUAVE, 1);
        EstiloUI.texto(rs, "ESC: PAUSA  F11: PANTALLA COMPLETA", panelCtlX + 14, panelInfY + 39, EstiloUI.TEXTO_SUAVE, 1);

        // ==================== POWER-UPS ACTIVOS (derecha, sobre panel controles) ====================
        int puX = panelCtlX;
        int puY = panelInfY - 48;
        int puIdx = 0;
        if (jugador.tienePowerUpVelocidad()) {
            EstiloUI.panelAcento(rs, puX, puY - puIdx * 16, 268, 14, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ACENTO);
            EstiloUI.texto(rs, "⚡ VELOCIDAD: " + (jugador.getTickPowerUpVelocidad() / 60) + "s", puX + 14, puY - puIdx * 16 + 3, EstiloUI.ACENTO, 1);
            puIdx++;
        }
        if (jugador.tienePowerUpDaño()) {
            EstiloUI.panelAcento(rs, puX, puY - puIdx * 16, 268, 14, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ROJO);
            EstiloUI.texto(rs, "💥 DAÑO x1.5: " + (jugador.getTickPowerUpDaño() / 60) + "s", puX + 14, puY - puIdx * 16 + 3, EstiloUI.ROJO, 1);
            puIdx++;
        }
        if (jugador.tienePowerUpAtaqueRapido()) {
            EstiloUI.panelAcento(rs, puX, puY - puIdx * 16, 268, 14, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ORO);
            EstiloUI.texto(rs, "⚔ ATAQUE RÁPIDO: " + (jugador.getTickPowerUpAtaqueRapido() / 60) + "s", puX + 14, puY - puIdx * 16 + 3, EstiloUI.ORO, 1);
            puIdx++;
        }

        // ==================== TALENTOS PERMANENTES ACTIVOS (izquierda, sobre panel XP) ====================
        int talentX = 8;
        int talentY = panelInfY - 18;
        int talentIdx = 0;
        // Talento 1: Crítico Letal
        if (jugador.getProbabilidadCritico() > 0.15) {
            EstiloUI.panelAcento(rs, talentX, talentY - talentIdx * 14, 268, 12, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ORO);
            EstiloUI.texto(rs, "★ CRÍTICO +" + (int)((jugador.getProbabilidadCritico() - 0.15) * 100) + "%", talentX + 12, talentY - talentIdx * 14 + 2, EstiloUI.ORO, 1);
            talentIdx++;
        }
        // Talento 2: Golpe Demoledor
        if (jugador.getBonoDaño() > 0) {
            EstiloUI.panelAcento(rs, talentX, talentY - talentIdx * 14, 268, 12, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ROJO);
            EstiloUI.texto(rs, "★ DAÑO +" + (int)jugador.getBonoDaño(), talentX + 12, talentY - talentIdx * 14 + 2, EstiloUI.ROJO, 1);
            talentIdx++;
        }
        // Talento 3: Reflejos Felinos (velocidad)
        if (jugador.getVelocidadEfectiva() > jugador.getVelocidad()) {
            EstiloUI.panelAcento(rs, talentX, talentY - talentIdx * 14, 268, 12, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.ACENTO);
            EstiloUI.texto(rs, "★ VELOCIDAD +" + String.format("%.1f", jugador.getVelocidadEfectiva() - jugador.getVelocidad()), talentX + 12, talentY - talentIdx * 14 + 2, EstiloUI.ACENTO, 1);
            talentIdx++;
        }
        // Talento 4: Vida Extra
        if (jugador.getVidaExtra() > 0) {
            EstiloUI.panelAcento(rs, talentX, talentY - talentIdx * 14, 268, 12, EstiloUI.PANEL, EstiloUI.BORDE, EstiloUI.VERDE);
            EstiloUI.texto(rs, "★ VIDA +" + jugador.getVidaExtra(), talentX + 12, talentY - talentIdx * 14 + 2, EstiloUI.VERDE, 1);
            talentIdx++;
        }
        // Talento 5: Dash mejorado
        int baseDashCD = 90;
        int effectiveDashCD = jugador.getCooldownDashEfectivo();
        if (effectiveDashCD < baseDashCD) {
            EstiloUI.panelAcento(rs, talentX, talentY - talentIdx * 14, 268, 12, EstiloUI.PANEL, EstiloUI.BORDE, 0xFF6A6A92);
            EstiloUI.texto(rs, "★ DASH -" + (baseDashCD - effectiveDashCD) + " CD", talentX + 12, talentY - talentIdx * 14 + 2, 0xFF6A6A92, 1);
            talentIdx++;
        }
        // Talento 6: Resistencia
        if (jugador.getReduccionDañoTalento() > 0 || jugador.getArmaduraTalento() > 0) {
            EstiloUI.panelAcento(rs, talentX, talentY - talentIdx * 14, 268, 12, EstiloUI.PANEL, EstiloUI.BORDE, 0xFF8888FF);
            EstiloUI.texto(rs, "★ RESIST. " + (int)(jugador.getReduccionDañoTalento() * 100) + "% / ARM " + jugador.getArmaduraTalento(), talentX + 12, talentY - talentIdx * 14 + 2, 0xFF8888FF, 1);
            talentIdx++;
        }

        // ==================== INDICADORES CENTRALES ====================
        int centroX = w / 2;

        // Ataque
        if (jugador.getTickAtaque() > 0) {
            EstiloUI.textoCentrado(rs, "¡ATAQUE!", centroX, 22, EstiloUI.mezclar(EstiloUI.ORO, 0xFFFFFFFF, pulso), 2);
        }

        // Barra de carga de ataque
        int tickCarga = jugador.getTickCarga();
        if (tickCarga > 0) {
            int progresoCarga = tickCarga * 100 / Math.max(1, jugador.getTicksCargaMax());
            if (progresoCarga > 100) progresoCarga = 100;
            boolean cargado = jugador.estaAtaqueCargado();
            int colorCarga = cargado ? EstiloUI.ACENTO : EstiloUI.ORO;
            int colorCargaOscuro = cargado ? EstiloUI.ACENTO_OSCURO : EstiloUI.ORO_OSCURO;
            EstiloUI.textoCentrado(rs, "CARGA: " + progresoCarga + "%", centroX, 46, cargado ? EstiloUI.ACENTO : EstiloUI.BLANCO, 1);
            EstiloUI.barra(rs, centroX - 80, 60, 160, 8, progresoCarga / 100.0,
                colorCarga, colorCargaOscuro, 0xFF10101C, 0xFF2A2A40);
        }

        // Barra de dash (cooldown)
        int tickDash = jugador.getTickDash();
        if (tickDash > 0) {
            int cooldown = Math.max(1, jugador.getCooldownDash());
            int progresoDash = 100 - (tickDash * 100 / cooldown);
            if (progresoDash < 0) progresoDash = 0;
            if (progresoDash > 100) progresoDash = 100;
            EstiloUI.textoCentrado(rs, "DASH", centroX, 78, EstiloUI.ACENTO, 1);
            EstiloUI.barra(rs, centroX - 60, 92, 120, 6, progresoDash / 100.0,
                EstiloUI.ACENTO, EstiloUI.ACENTO_OSCURO, 0xFF10101C, 0xFF2A2A40);
        }

        // Aviso de jefe + barra de vida
        for (Enemigo enemigo : nivel.getEnemigos()) {
            if (enemigo.esJefe()) {
                int colorJefe = EstiloUI.mezclar(0xFFFF3344, 0xFFFFAA55, pulso);
                EstiloUI.textoCentrado(rs, "¡JEFE DETECTADO!", centroX, 108, colorJefe, 2);

                // Barra de vida del jefe CON INDICADOR DE FASE
                int vidaJefe = Math.max(0, enemigo.getVida());
                int vidaMaxJefe = Math.max(1, enemigo.getVidaMaxima());
                double vidaJefePct = (double) vidaJefe / vidaMaxJefe;
                
                // Color de barra según fase
                int bossBarA, bossBarB;
                switch (enemigo.getFaseActual()) {
                    case 2: // Fase 2: Naranja/Fuego
                        bossBarA = 0xFFFF8800; bossBarB = 0xFFCC4400; break;
                    case 3: // Fase 3: Rojo/Sangre
                        bossBarA = 0xFFFF0000; bossBarB = 0xFF880000; break;
                    default: // Fase 1: Morado
                        bossBarA = EstiloUI.ROJO; bossBarB = EstiloUI.ROJO_OSCURO; break;
                }
                
                EstiloUI.barra(rs, centroX - 150, 128, 300, 12, vidaJefePct,
                    bossBarA, bossBarB, 0xFF10101C, 0xFF2A2A40);
                
                // Indicador de fase visual (iconos)
                String faseIcon = switch (enemigo.getFaseActual()) {
                    case 2 -> " 🔥 "; case 3 -> " 💀 "; default -> "";
                };
                EstiloUI.textoCentrado(rs, enemigo.getNombreTipo() + faseIcon + "  " + vidaJefe + " / " + vidaMaxJefe, centroX, 148, EstiloUI.BLANCO, 1);

                // Anuncio de fase del jefe (deslizamiento con ease-out)
                if (tickAnuncioFaseJefe > 0) {
                    float progresoAnuncio = 1f - (tickAnuncioFaseJefe / 180f);
                    float slideY = EstiloUI.deslizEntrada(tickAnuncioFaseJefe, 20, 60);
                    int colorFase = EstiloUI.mezclar(0xFFFF0000, 0xFFFFFFFF, pulso);
                    EstiloUI.textoCentrado(rs, "FASE " + enemigo.getFaseActual(), centroX, 160 + (int)slideY, colorFase, 2);
                    String textoFase = switch (enemigo.getFaseActual()) {
                        case 1 -> "¡EL JEFE DESPIERTA!";
                        case 2 -> "¡EL JEFE SE ENFURECE! 🔥";
                        case 3 -> "¡FASE CRÍTICA! 💀";
                        default -> "";
                    };
                    if (!textoFase.isEmpty()) {
                        EstiloUI.textoCentradoSinSombra(rs, textoFase, centroX, 180 + (int)slideY, EstiloUI.TEXTO_SUAVE, 1);
                    }
                }
                break;
            }
        }

        // Anuncio de nueva oleada (deslizamiento con ease-out, game feel)
        if (tickAnuncioOleada > 0) {
            float progresoAnuncio = 1f - (tickAnuncioOleada / 180f);
            float slideY = EstiloUI.deslizEntrada(tickAnuncioOleada, 20, 60);
            int colorOleada = EstiloUI.mezclar(0xFFFFAA55, 0xFFFFFFFF, pulso);
            EstiloUI.textoCentrado(rs, "OLEADA " + nivel.getOleadaActual(), centroX, 130 + (int)slideY, colorOleada, 2);
            EstiloUI.textoCentradoSinSombra(rs, "¡SALVA LA OLEADA!", centroX, 150 + (int)slideY, EstiloUI.TEXTO_SUAVE, 1);
        }
    }
}
