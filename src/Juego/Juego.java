package Juego;

import audio.AudioManager;
import control.Teclado;
import estado.EstadoJuego;
import estado.EstadoMenu;
import estado.EstadoOpciones;
import entidades.Jugador;
import graficos.NumerosDanio;
import graficos.OndasImpacto;
import graficos.Pantalla;
import graficos.RenderState;
import graficos.RenderThread;
import save.OpcionesSistema;
import save.SaveSystem;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferStrategy;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Clase principal del juego Dungeons & Raids.
 * Arquitectura: Hilo de actualización (60 APS fixed timestep) + Hilo de renderizado (máx FPS, VSync).
 * Double-buffered RenderState para thread-safety.
 */
public class Juego extends Canvas implements Runnable {

    private static final long serialVersionUID = 1L;

    private static final int ANCHO = 800;
    private static final int ALTO = 600;

    private static volatile boolean enFuncionamiento = false;

    private static final String NOMBRE = "Dungeons & Raids";

    public static int aps = 0;
    public static int fps = 0;

    private static JFrame ventana;
    private static Thread updateThread;
    private static Teclado teclado;
    private static Pantalla pantalla;
    // Dirección del deslizamiento del crossfade entre estados (-1,0,1)
    private static int transicionDirX = 0;
    private static int transicionDirY = 0;
    private static RenderThread renderThread;
    private static AudioManager audio;

    // Niveles de mejoras de tienda (persistentes entre partidas)
    private static int[] nivelesMejoras = new int[4]; // [vida, ataque, velocidad, cooldown]

    // Estado actual del juego (solo accesible desde hilo de actualización)
    private static EstadoJuego estadoActual;

    // Transiciones de fade entre estados
    private static EstadoJuego estadoPendiente = null;
    private static float fadeTransicion = 0.0f;
    private static boolean enTransicion = false;
    private static final float FADE_VELOCIDAD = 0.08f;

    // Hit-stop: micro-pausa de la simulación en impactos fuertes.
    // El render, el shake y la UI siguen vivos (patrón game-feel: congelar
    // solo la simulación unos pocos ticks para dar peso al golpe).
    private static int hitStopTicks = 0;
    private static final int HIT_STOP_MAX = 8;

    // Icono de la App
    private static final ImageIcon icono = cargarIcono();

    // Modos de ventana: 0=ventana, 1=borderless fullscreen, 2=exclusivo (poco fiable)
    private static int modoVentana = 0;
    private static Rectangle boundsVentana = null;
    private static volatile boolean enPantallaCompleta = false;
    private static boolean cambioPantallaEnCurso = false;
    private static int calidadParticulas = 2; // 0=baja,1=media,2=alta
    private static boolean postProceso = true;
    private static int limiteFPS = 0; // 0=60,1=120,2=144,3=sin límite
    private static boolean vsync = true;

    private static ImageIcon cargarIcono() {
        try {
            var url = Juego.class.getResource("/Juego/ico.png");
            if (url == null) {
                System.err.println("Recurso no encontrado en classpath");
                return null;
            }
            return new ImageIcon(url);
        } catch (Exception e) {
            System.err.println("No se pudo cargar el icono: " + e.getMessage());
            return null;
        }
    }

    public Juego() {
        setPreferredSize(new Dimension(ANCHO, ALTO));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);

        pantalla = new Pantalla(ANCHO, ALTO);

        teclado = Teclado.getInstancia();
        addFocusListener(teclado);
        audio = new AudioManager();
        // Cargar preferencias persistentes (sonido, volumen y modo de ventana) antes de crear la ventana
        OpcionesSistema.cargar(audio);
        // Iniciar música de fondo (bucle infinito, respetará configuración de audio)
        audio.iniciarMusica();

        ventana = new JFrame(NOMBRE);
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setResizable(true); // Redimensionable en modo ventana
        if (icono != null) {
            ventana.setIconImage(icono.getImage());
        }
        ventana.setLayout(new BorderLayout());
        ventana.add(this, BorderLayout.CENTER);
        // pack() ajusta el marco de la ventana para que el area de juego mida exactamente
        // ANCHO x ALTO (sin escalado borroso); setSize incluiría los bordes en el area.
        ventana.pack();
        ventana.setLocationRelativeTo(null);

        // Aplicar modo de ventana guardado (después de crear la ventana, antes de mostrarla)
        if (modoVentana == 1) {
            GraphicsDevice dispositivo = ventana.getGraphicsConfiguration().getDevice();
            ventana.dispose();
            ventana.setUndecorated(true);
            ventana.setResizable(false);
            ventana.setBounds(dispositivo.getDefaultConfiguration().getBounds());
            enPantallaCompleta = true;
        }
        boundsVentana = ventana.getBounds();

        ventana.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                SwingUtilities.invokeLater(Juego.this::requestFocusInWindow);
            }
        });
        ventana.setVisible(true);
        SwingUtilities.invokeLater(this::requestFocusInWindow);

        // Crear BufferStrategy en el canvas antes de iniciar el render thread
        createBufferStrategy(3);
        System.out.println("Juego: BufferStrategy creado en canvas");

        // Crear RenderThread (aún no iniciado)
        renderThread = new RenderThread(this, pantalla, this);

        // Estado inicial: Menú (sin fade al inicio)
        cambiarEstadoInmediato(new EstadoMenu(this, teclado, pantalla));

        // Pre-poblar RenderState con el contenido del menú para que el primer frame
        // del RenderThread ya tenga algo que mostrar (evita pantalla en blanco al inicio)
        RenderState rsInicial = renderThread.obtenerNextState();
        rsInicial.limpiar();
        if (estadoActual != null) {
            estadoActual.construirRenderState(rsInicial);
        }
        renderThread.publicarEstado();

        // Iniciar hilo de renderizado (ya tendrá contenido para renderizar)
        renderThread.iniciar();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Juego juego = new Juego();
            juego.iniciar();
        });
    }

    /**
     * Solicita un hit-stop: congela la simulación los próximos 'ticks' ticks
     * (1 tick = 1/60 s). Se queda el máximo solicitado si ya había uno activo.
     */
    public static void solicitarHitStop(int ticks) {
        if (ticks > hitStopTicks) {
            hitStopTicks = Math.min(ticks, HIT_STOP_MAX);
        }
    }

    /**
     * Curva de suavizado (smoothstep) para el fade de transiciones: acelera y
     * desacelera en lugar de interpolar linealmente.
     */
    public static float suavizarFade(float t) {
        if (t <= 0.0f) return 0.0f;
        if (t >= 1.0f) return 1.0f;
        return t * t * (3.0f - 2.0f * t);
    }

    /**
     * Cambia de estado con transición de fade.
     * Primero hace fade out del estado actual, luego cambia al nuevo y hace fade in.
     */
    public static void cambiarEstado(EstadoJuego nuevoEstado) {
        if (enTransicion) {
            estadoPendiente = nuevoEstado;
            return;
        }
        estadoPendiente = nuevoEstado;
        enTransicion = true;
        fadeTransicion = 0.0f;
    }

    /**
     * Cambia de estado inmediatamente (sin fade). Usado para transiciones internas.
     */
    public static void cambiarEstadoInmediato(EstadoJuego nuevoEstado) {
        if (estadoActual != null) {
            estadoActual.salir();
        }
        estadoActual = nuevoEstado;
        estadoActual.entrar();
        enTransicion = false;
        fadeTransicion = 0.0f;
        hitStopTicks = 0;
        NumerosDanio.limpiar();
        OndasImpacto.limpiar();
        transicionDirX = 0;
        transicionDirY = 0;
    }

    /**
     * Profundidad de navegación para orientar las transiciones: ir hacia una
     * pantalla más "profunda" desliza el snapshot saliente a la izquierda y
     * volver hacia atrás lo desliza a la derecha.
     */
    private static int profundidadEstado(EstadoJuego estado) {
        if (estado == null) return 0;
        if (estado instanceof estado.EstadoMenu || estado instanceof estado.EstadoOpciones) return 0;
        if (estado instanceof estado.EstadoJugando || estado instanceof estado.EstadoPausa) return 1;
        if (estado instanceof estado.EstadoTienda || estado instanceof estado.EstadoTalentos) return 2;
        if (estado instanceof estado.EstadoGameOver) return 3;
        return 0;
    }

    private static void calcularDireccionTransicion(EstadoJuego saliente, EstadoJuego entrante) {
        int dSal = profundidadEstado(saliente);
        int dEnt = profundidadEstado(entrante);
        if (dEnt > dSal) {
            transicionDirX = -1; transicionDirY = 0;
        } else if (dEnt < dSal) {
            transicionDirX = 1; transicionDirY = 0;
        } else {
            transicionDirX = 0; transicionDirY = 0;
        }
    }

    /**
     * Cicla entre los modos de ventana: ventana redimensionable → borderless fullscreen → ventana.
     */
    public static void alternarPantallaCompleta() {
        if (ventana == null) return;
        SwingUtilities.invokeLater(Juego::ciclarModoVentanaEnEDT);
    }

    private static void ciclarModoVentanaEnEDT() {
        if (!SwingUtilities.isEventDispatchThread() || ventana == null || cambioPantallaEnCurso) return;
        cambioPantallaEnCurso = true;
        Juego juego = (Juego) ventana.getContentPane().getComponent(0);
        GraphicsDevice dispositivo = ventana.getGraphicsConfiguration().getDevice();

        try {
            renderThread.ejecutarCambioPantalla(() -> {
                try {
                    switch (modoVentana) {
                        case 0 -> {
                            // Ventana → Borderless fullscreen
                            boundsVentana = ventana.getBounds();
                            ventana.dispose();
                            ventana.setUndecorated(true);
                            ventana.setResizable(false);
                            ventana.setBounds(dispositivo.getDefaultConfiguration().getBounds());
                            ventana.setVisible(true);
                            ventana.validate();
                            modoVentana = 1;
                            enPantallaCompleta = true;
                        }
                        case 1 -> {
                            // Borderless fullscreen → Ventana redimensionable
                            if (dispositivo.getFullScreenWindow() == ventana) {
                                dispositivo.setFullScreenWindow(null);
                            }
                            ventana.dispose();
                            ventana.setUndecorated(false);
                            ventana.setResizable(true); // Permitir redimensionar
                            if (boundsVentana != null) {
                                ventana.setBounds(boundsVentana);
                            } else {
                                ventana.pack();
                                ventana.setLocationRelativeTo(null);
                            }
                            ventana.setVisible(true);
                            ventana.validate();
                            modoVentana = 0;
                            enPantallaCompleta = false;
                        }
                    }

                    renderThread.recrearBufferStrategy();
                    ventana.toFront();
                    juego.requestFocusInWindow();
                    OpcionesSistema.guardar(audio);
                } catch (RuntimeException e) {
                    System.err.println("No se pudo cambiar el modo de ventana: " + e.getMessage());
                    e.printStackTrace();
                    // Recuperación segura
                    if (dispositivo.getFullScreenWindow() == ventana) {
                        dispositivo.setFullScreenWindow(null);
                    }
                    ventana.dispose();
                    ventana.setUndecorated(false);
                    ventana.setResizable(true);
                    if (boundsVentana != null) ventana.setBounds(boundsVentana);
                    else { ventana.pack(); ventana.setLocationRelativeTo(null); }
                    ventana.setVisible(true);
                    modoVentana = 0;
                    enPantallaCompleta = false;
                    renderThread.recrearBufferStrategy();
                    juego.requestFocusInWindow();
                    OpcionesSistema.guardar(audio);
                }
            });
        } finally {
            cambioPantallaEnCurso = false;
        }
    }

    /** Alterna solo fullscreen exclusivo (llave F11), para compatibilidad. */
    public static void alternarPantallaCompleta(int tecla) {
        if (tecla == KeyEvent.VK_F11) {
            alternarPantallaCompleta();
        }
    }

    public static int obtenerModoVentana() { return modoVentana; }
    public static void establecerModoVentana(int modo) {
        if (modo >= 0 && modo <= 1) modoVentana = modo;
    }

    private synchronized void iniciar() {
        enFuncionamiento = true;
        updateThread = new Thread(this, "Game Loop (Update)");
        updateThread.start();
    }

    private synchronized void detener() {
        enFuncionamiento = false;
        if (renderThread != null) {
            renderThread.detener();
        }
        try {
            if (updateThread != null) updateThread.join();
        } catch (InterruptedException ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Hilo de ACTUALIZACIÓN: 60 APS fixed timestep.
     * Calcula lógica, física, IA, input.
     * Construye RenderState y lo publica al hilo de renderizado.
     */
    private void actualizar() {
        teclado.actualizar();

        // Permitir alternar pantalla completa con F11
        if (teclado.estaPresionado(KeyEvent.VK_F11)) {
            alternarPantallaCompleta(KeyEvent.VK_F11);
        }

        // --- Sistema de transiciones de fade ---
        if (enTransicion) {
            fadeTransicion += FADE_VELOCIDAD;
            if (fadeTransicion >= 1.0f) {
                fadeTransicion = 1.0f;
                if (estadoActual != null) {
                    estadoActual.salir();
                }
                EstadoJuego saliente = estadoActual;
                estadoActual = estadoPendiente;
                estadoPendiente = null;
                hitStopTicks = 0;
                NumerosDanio.limpiar();
                OndasImpacto.limpiar();
                calcularDireccionTransicion(saliente, estadoActual);
                // Capturar el último fotograma del estado saliente para el crossfade
                pantalla.solicitarSnapshotTransicion();
                if (estadoActual != null) {
                    estadoActual.entrar();
                }
                enTransicion = false;
            }
        } else if (fadeTransicion > 0.0f) {
            fadeTransicion -= FADE_VELOCIDAD;
            if (fadeTransicion < 0.0f) {
                fadeTransicion = 0.0f;
            }
        }

        if (estadoActual != null) {
            if (hitStopTicks > 0) {
                // Hit-stop activo: la simulación espera, el render sigue mostrando el último estado
                hitStopTicks--;
            } else {
                estadoActual.actualizar();
                NumerosDanio.actualizar();
                OndasImpacto.actualizar();
            }
        }

        // Construir RenderState para este frame en el buffer del render thread
        RenderState rs = renderThread.obtenerNextState();
        rs.limpiar();

        if (estadoActual == null) {
            renderThread.publicarEstado();
            return;
        }

        estadoActual.construirRenderState(rs);
        rs.camaraX = pantalla.obtenerCompensacionX();
        rs.camaraY = pantalla.obtenerCompensacionY();

        // 2. Aplicar efectos globales (fade, shake, flash)
        // Crossfade: durante la fase de salida la escena actual sigue visible; al
        // entrar el nuevo estado se superpone el snapshot del estado anterior con
        // alpha decreciente (1 -> 0) en lugar de fundir a negro.
        if (!enTransicion && fadeTransicion > 0.0f) {
            rs.snapshotAlpha = suavizarFade(fadeTransicion);
            rs.snapshotDirX = transicionDirX;
            rs.snapshotDirY = transicionDirY;
        }
        
        // Shake desde Pantalla (actualizado en render thread, pero leemos aquí para consistencia)
        rs.shakeOffsetX = pantalla.obtenerShakeX();
        rs.shakeOffsetY = pantalla.obtenerShakeY();

        // Contadores debug
        rs.aps = aps;
        rs.fps = renderThread.obtenerFPS();

        // Publicación explícita: render solo consume estados completos.
        renderThread.publicarEstado();

        aps++;
    }

    /**
     * Hilo principal: solo actualización a 60 APS fijo.
     * El renderizado corre en RenderThread separado.
     */
    @Override
    public void run() {
        System.out.println("=== GAME LOOP INICIADO (Update Thread) ===");
        final long NS_POR_SEGUNDO = 1_000_000_000L;
        final int APS_OBJETIVO = 60;
        final double NS_POR_ACTUALIZACION = (double) NS_POR_SEGUNDO / APS_OBJETIVO;
        final int MAX_ACTUALIZACIONES_POR_CICLO = 5;
        final long MAX_TIEMPO_RECUPERACION = (long) (NS_POR_ACTUALIZACION * MAX_ACTUALIZACIONES_POR_CICLO);

        long referenciaActualizacion = System.nanoTime();
        long referenciaContador = System.nanoTime();

        double delta = 0;

        // BUCLE DE ACTUALIZACIÓN (60 Hz fijo)
        while (enFuncionamiento) {
            try {
                final long inicioBucle = System.nanoTime();

                long tiempoTranscurrido = Math.max(0L, inicioBucle - referenciaActualizacion);
                referenciaActualizacion = inicioBucle;

                // Si Windows pausa la ventana o el hilo se retrasa, descartar el exceso
                // en vez de ejecutar cientos de ticks atrasados y congelar el juego.
                tiempoTranscurrido = Math.min(tiempoTranscurrido, MAX_TIEMPO_RECUPERACION);
                delta = Math.min(MAX_ACTUALIZACIONES_POR_CICLO,
                    delta + tiempoTranscurrido / NS_POR_ACTUALIZACION);

                int actualizaciones = 0;
                while (delta >= 1 && actualizaciones < MAX_ACTUALIZACIONES_POR_CICLO) {
                    actualizar();
                    delta--;
                    actualizaciones++;
                }
                if (actualizaciones == MAX_ACTUALIZACIONES_POR_CICLO && delta >= 1) {
                    delta = 0; // eliminar deuda de tiempo tras alcanzar el límite de recuperación
                }

                // Contador APS/FPS para título de ventana
                if (System.nanoTime() - referenciaContador > NS_POR_SEGUNDO) {
                    ventana.setTitle(NOMBRE + " ||| APS: <" + aps + "> || FPS: <" + renderThread.obtenerFPS() + ">");
                    aps = 0;
                    referenciaContador = System.nanoTime();
                }

                // Pequeño sleep para no saturar CPU si vamos muy rápido
                long tiempoFrame = System.nanoTime() - inicioBucle;
                long tiempoRestante = (long) NS_POR_ACTUALIZACION - tiempoFrame;
                if (tiempoRestante > 0) {
                    try {
                        Thread.sleep(tiempoRestante / 1_000_000, (int) (tiempoRestante % 1_000_000));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            } catch (Throwable t) {
                // Capturar cualquier excepción para evitar que el hilo de update muera silenciosamente
                System.err.println("ERROR en hilo de actualización: " + t.getMessage());
                t.printStackTrace();
                // No romper el bucle, continuar intentando
                try { Thread.sleep(100); } catch (InterruptedException ie) { break; }
            }
        }

        detener();
    }

    // ==================== GETTERS ESTÁTICOS ====================
    
    public static Pantalla getPantalla() { return pantalla; }
    public static Teclado getTeclado() { return teclado; }
    public static AudioManager getAudio() { return audio; }
    public static int getAncho() { return ANCHO; }
    public static int getAlto() { return ALTO; }
    public static boolean isPantallaCompleta() { return enPantallaCompleta; }
    public static EstadoJuego getEstadoActual() { return estadoActual; }

    // ==================== OPCIONES DE GRÁFICOS ====================
    public static int getCalidadParticulas() { return calidadParticulas; }
    public static void setCalidadParticulas(int c) { calidadParticulas = Math.max(0, Math.min(2, c)); }
    public static boolean isPostProceso() { return postProceso; }
    public static void setPostProceso(boolean p) { postProceso = p; }
    public static int getLimiteFPS() { return limiteFPS; }
    public static void setLimiteFPS(int l) { 
        limiteFPS = Math.max(0, Math.min(3, l)); 
        if (renderThread != null) {
            renderThread.setLimiteFPS(limiteFPS);
        }
    }
    public static boolean isVSync() { return vsync; }
    public static void setVSync(boolean v) { 
        vsync = v; 
        if (renderThread != null) {
            renderThread.setVSync(v);
        }
    }

    // ==================== OPCIONES DE AUDIO ====================
    public static float getVolumenMaestro() { return audio != null ? audio.getVolumenMaestro() : 0.7f; }
    public static void setVolumenMaestro(float v) { 
        v = Math.max(0f, Math.min(1f, v));
        if (audio != null) {
            audio.setVolumenMaestro(v);
        }
    }

    public static float getFadeTransicion() { return fadeTransicion; }
    public static RenderThread getRenderThread() { return renderThread; }
    public static int[] getNivelesMejoras() { return nivelesMejoras; }

    /**
     * Guarda el progreso actual del jugador y mejoras de tienda.
     */
    public static void guardarPartida(Jugador jugador) {
        SaveSystem.guardar(jugador, nivelesMejoras);
    }

    /**
     * Carga el progreso guardado si existe. Devuelve true si se cargó.
     */
    public static boolean cargarPartida(Jugador jugador) {
        return SaveSystem.cargar(jugador, nivelesMejoras);
    }

    /**
     * Verifica si existe un guardado previo.
     */
    public static boolean tieneGuardado() {
        return SaveSystem.existeGuardado();
    }
}