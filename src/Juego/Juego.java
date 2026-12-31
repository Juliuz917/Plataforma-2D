package Juego;

import audio.AudioManager;
import control.Teclado;
import estado.EstadoJuego;
import estado.EstadoMenu;
import estado.EstadoOpciones;
import entidades.Jugador;
import graficos.Pantalla;
import graficos.RenderState;
import graficos.RenderThread;
import save.SaveSystem;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.image.BufferStrategy;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JFrame;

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
    private static final float FADE_VELOCIDAD = 0.05f;

    // Icono de la App
    private static final ImageIcon icono = cargarIcono();

    // Pantalla completa
    private static boolean pantallaCompleta = false;
    private static Dimension tamañoVentana;
    private static boolean enPantallaCompleta = false;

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

        pantalla = new Pantalla(ANCHO, ALTO);

        teclado = Teclado.getInstancia();
        audio = new AudioManager();
        requestFocusInWindow();

        ventana = new JFrame(NOMBRE);
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setResizable(false);
        if (icono != null) {
            ventana.setIconImage(icono.getImage());
        }
        ventana.setLayout(new BorderLayout());
        ventana.add(this, BorderLayout.CENTER);
        ventana.pack();
        tamañoVentana = ventana.getSize();
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);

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
        Juego juego = new Juego();
        juego.iniciar();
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
    }

    /**
     * Alterna entre ventana y pantalla completa.
     */
    public static void alternarPantallaCompleta() {
        if (ventana == null) return;

        GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice dispositivo = env.getDefaultScreenDevice();

        if (!enPantallaCompleta) {
            tamañoVentana = ventana.getSize();
            ventana.dispose();
            ventana.setUndecorated(true);
            dispositivo.setFullScreenWindow(ventana);
            ventana.validate();
            enPantallaCompleta = true;
        } else {
            dispositivo.setFullScreenWindow(null);
            ventana.setUndecorated(false);
            ventana.setResizable(false);
            ventana.setSize(tamañoVentana);
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
            enPantallaCompleta = false;
        }
        // Recrear BufferStrategy en el canvas
        Juego juego = (Juego) ventana.getContentPane().getComponent(0);
        BufferStrategy bs = juego.getBufferStrategy();
        if (bs != null) {
            bs.dispose();
        }
        juego.createBufferStrategy(3);
    }

    public static void alternarPantallaCompleta(int tecla) {
        if (tecla == KeyEvent.VK_F11) {
            alternarPantallaCompleta();
        }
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
                estadoActual = estadoPendiente;
                estadoPendiente = null;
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
            estadoActual.actualizar();
        }

        // Construir RenderState para este frame en el buffer del render thread
        RenderState rs = renderThread.obtenerNextState();
        rs.limpiar();

        if (estadoActual == null) {
            renderThread.publicarEstado();
            return;
        }

        estadoActual.construirRenderState(rs);

        // 2. Aplicar efectos globales (fade, shake, flash)
        if (fadeTransicion > 0.0f) {
            rs.fadeAlpha = fadeTransicion;
        }
        
        // Shake desde Pantalla (actualizado en render thread, pero leemos aquí para consistencia)
        rs.shakeOffsetX = pantalla.obtenerShakeX();
        rs.shakeOffsetY = pantalla.obtenerShakeY();

        // Contadores debug
        rs.aps = aps;
        rs.fps = renderThread.obtenerCurrentState().fps; // FPS del hilo de render

        // Publicar al hilo de renderizado (el swap se hace en RenderThread.run() al inicio de cada frame)
        // renderThread.publicarEstado(); // Ya no necesario: swap se hace en el hilo de render

        aps++;
    }

    /**
     * Hilo principal: solo actualización a 60 APS fijo.
     * El renderizado corre en RenderThread separado.
     */
    @Override
    public void run() {
        System.out.println("=== GAME LOOP INICIADO (Update Thread) ===");
        final int NS_POR_SEGUNDO = 1_000_000_000;
        final byte APS_OBJETIVO = 60;
        final double NS_POR_ACTUALIZACION = NS_POR_SEGUNDO / APS_OBJETIVO;

        long referenciaActualizacion = System.nanoTime();
        long referenciaContador = System.nanoTime();

        double delta = 0;

        // BUCLE DE ACTUALIZACIÓN (60 Hz fijo)
        while (enFuncionamiento) {
            try {
                final long inicioBucle = System.nanoTime();

                long tiempoTranscurrido = inicioBucle - referenciaActualizacion;
                referenciaActualizacion = inicioBucle;

                delta += tiempoTranscurrido / NS_POR_ACTUALIZACION;

                while (delta >= 1) {
                    actualizar();
                    delta--;
                }

                // Contador APS/FPS para título de ventana
                if (System.nanoTime() - referenciaContador > NS_POR_SEGUNDO) {
                    ventana.setTitle(NOMBRE + " ||| APS: <" + aps + "> || FPS: <" + renderThread.obtenerCurrentState().fps + ">");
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