package graficos;

import java.awt.*;
import java.awt.image.BufferStrategy;
import java.awt.RenderingHints;
import java.awt.BufferCapabilities;
import java.awt.ImageCapabilities;
import java.util.ArrayDeque;
import java.util.concurrent.locks.LockSupport;

/**
 * Hilo dedicado de renderizado con triple buffering de estados inmutables durante el render.
 * El hilo de actualización construye y publica snapshots completos; el hilo de render
 * consume el último snapshot publicado y devuelve al pool el buffer anterior.
 */
public final class RenderThread implements Runnable {
    
    private static final long NS_POR_SEGUNDO = 1_000_000_000L;
    private static final long NS_POR_TICK = NS_POR_SEGUNDO / 60;
    private volatile long nsPorFrame;
    private final boolean interpolar;
    private volatile boolean vsyncActivo = true;
    
    private final Juego.Juego juego;
    private final Pantalla pantalla;
    private final Canvas canvas;
    
    // Pool de tres RenderState: actual, libre y, como máximo, uno listo
    private final ArrayDeque<RenderState> buffersLibres = new ArrayDeque<>();
    private final ArrayDeque<RenderState> buffersListos = new ArrayDeque<>();
    private final Object bufferLock = new Object();
    private final Object bufferStrategyLock = new Object();
    private volatile RenderState currentState = new RenderState();
    private RenderState stateEnConstruccion;
    private volatile int fps;
    // Interpolación de render entre ticks (solo en pantallas > 65 Hz)
    private final RenderState estadoAnterior = new RenderState();
    private boolean hayEstadoAnterior = false;
    private long nanoEstadoActual = 0L;
    
    
    // Control de hilos
    private volatile boolean corriendo = false;
    private Thread renderThread;
    
    // Timing FPS
    private long frameCount = 0;
    private long ultimoContadorFPS = 0;
    
    public RenderThread(Juego.Juego juego, Pantalla pantalla, Canvas canvas) {
        this.juego = juego;
        this.pantalla = pantalla;
        this.canvas = canvas;
        buffersLibres.addLast(new RenderState());
        buffersLibres.addLast(new RenderState());

        // Detectar frecuencia de la pantalla: si es > 65 Hz, renderizar a esa
        // frecuencia e interpolar posiciones entre los ticks de simulación (60 Hz).
        int hz = 60;
        try {
            double refresco = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDisplayMode().getRefreshRate();
            if (refresco >= 50.0 && refresco <= 260.0) {
                hz = (int) Math.round(refresco);
            }
        } catch (Exception e) {
            hz = 60;
        }
        if (hz < 60) hz = 60;
        this.interpolar = hz > 65;
        this.nsPorFrame = NS_POR_SEGUNDO / (this.interpolar ? hz : 60);
    }

    /** Activa/desactiva VSync recreando BufferStrategy con las capacidades apropiadas. */
    public void setVSync(boolean activar) {
        this.vsyncActivo = activar;
        if (canvas.isDisplayable()) {
            synchronized (bufferStrategyLock) {
                BufferStrategy anterior = canvas.getBufferStrategy();
                if (anterior != null) anterior.dispose();
                try {
                    if (activar) {
                        // BufferCapabilities con VSync (page flipping)
                        BufferCapabilities caps = new BufferCapabilities(
                            new ImageCapabilities(true),  // acelerado
                            new ImageCapabilities(true),
                            BufferCapabilities.FlipContents.BACKGROUND
                        );
                        canvas.createBufferStrategy(2, caps);
                    } else {
                        canvas.createBufferStrategy(3); // triple buffer sin VSync forzado
                    }
                } catch (AWTException e) {
                    // Fallback si no soporta las capacidades
                    canvas.createBufferStrategy(3);
                }
            }
        }
    }
    
    public void iniciar() {
        if (corriendo) return;
        corriendo = true;
        renderThread = new Thread(this, "Render Thread");
        renderThread.setDaemon(true);
        renderThread.start();
    }
    
    public void detener() {
        corriendo = false;
        synchronized (bufferLock) {
            bufferLock.notifyAll();
        }
        if (renderThread != null) {
            try {
                renderThread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Actualiza el límite de FPS (0=60,1=120,2=144,3=sin límite). */
    public void setLimiteFPS(int modo) {
        long nuevoNs;
        switch (modo) {
            case 0: nuevoNs = NS_POR_SEGUNDO / 60; break;
            case 1: nuevoNs = NS_POR_SEGUNDO / 120; break;
            case 2: nuevoNs = NS_POR_SEGUNDO / 144; break;
            case 3: nuevoNs = 1; break; // sin límite, render tan rápido como pueda
            default: nuevoNs = NS_POR_SEGUNDO / 60;
        }
        this.nsPorFrame = nuevoNs;
    }
    
    /** Obtiene un buffer que no está siendo leído por el hilo de render. */
    public RenderState obtenerNextState() {
        synchronized (bufferLock) {
            while (stateEnConstruccion == null && buffersLibres.isEmpty() && corriendo) {
                try {
                    bufferLock.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return new RenderState();
                }
            }
            if (stateEnConstruccion == null) {
                stateEnConstruccion = buffersLibres.pollFirst();
                if (stateEnConstruccion == null) {
                    // Solo puede ocurrir durante el cierre del motor.
                    return new RenderState();
                }
            }
            return stateEnConstruccion;
        }
    }

    /** Publica el último estado completo; si hay uno pendiente, lo descarta de forma segura. */
    public void publicarEstado() {
        synchronized (bufferLock) {
            if (stateEnConstruccion == null) return;
            if (!buffersListos.isEmpty()) {
                buffersLibres.addLast(buffersListos.removeFirst());
            }
            buffersListos.addLast(stateEnConstruccion);
            stateEnConstruccion = null;
            bufferLock.notifyAll();
        }
    }

    private void activarEstadoPublicado() {
        synchronized (bufferLock) {
            if (!buffersListos.isEmpty()) {
                RenderState anterior = currentState;
                currentState = buffersListos.removeLast();
                // estadoAnterior queda copiado antes de devolver el buffer al pool.
                if (interpolar && anterior != null) {
                    estadoAnterior.copiarDesde(anterior);
                    hayEstadoAnterior = true;
                    nanoEstadoActual = System.nanoTime();
                }
                if (anterior != null) buffersLibres.addLast(anterior);
                bufferLock.notifyAll();
            }
        }
    }

    public RenderState obtenerCurrentState() { return currentState; }
    public int obtenerFPS() { return fps; }

    /** Ejecuta una transición del peer mientras el render está pausado. */
    public void ejecutarCambioPantalla(Runnable cambio) {
        synchronized (bufferStrategyLock) {
            cambio.run();
        }
    }

    /** Recrea los buffers tras cambiar de ventana/fullscreen sin competir con el render. */
    public void recrearBufferStrategy() {
        synchronized (bufferStrategyLock) {
            BufferStrategy anterior = canvas.getBufferStrategy();
            if (anterior != null) anterior.dispose();
            if (canvas.isDisplayable()) canvas.createBufferStrategy(3);
        }
    }
    
    @Override
    public void run() {
        System.out.println("RenderThread: Iniciado");
        ultimoContadorFPS = System.nanoTime();
        long siguienteFrame = System.nanoTime();
        
        while (corriendo) {
            // Solo activar estados completos publicados por el hilo de actualización.
            activarEstadoPublicado();

            // Validar VolatileImage (actualiza shake interno de Pantalla)
            pantalla.actualizarFrame();
            
            // Una transición AWT puede invalidar brevemente el peer; no matar el hilo de render.
            try {
                renderizarFrame();
            } catch (IllegalStateException e) {
                System.err.println("RenderThread: peer temporalmente no disponible; se reintentará: " + e.getMessage());
                LockSupport.parkNanos(10_000_000L);
            }
            
            frameCount++;
            
            // Contador FPS cada segundo
            long ahora = System.nanoTime();
            if (ahora - ultimoContadorFPS >= NS_POR_SEGUNDO) {
                fps = (int) frameCount;
                frameCount = 0;
                ultimoContadorFPS = ahora;
            }

            // Limitar al ritmo de la pantalla evita un bucle de render sin límite.
            siguienteFrame += nsPorFrame;
            long espera = siguienteFrame - System.nanoTime();
            if (espera > 0) {
                LockSupport.parkNanos(espera);
            } else if (espera < -nsPorFrame * 4) {
                // Recuperar el reloj tras un bloqueo largo en lugar de acumular atraso.
                siguienteFrame = System.nanoTime();
            }
        }
        
        System.out.println("RenderThread: Detenido");
    }
    
    private void renderizarFrame() {
        synchronized (bufferStrategyLock) {
            renderizarFrameSincronizado();
        }
    }

    private void renderizarFrameSincronizado() {
        BufferStrategy bs = canvas.getBufferStrategy();
        if (bs == null) {
            System.err.println("RenderThread: BufferStrategy es null, intentando crear...");
            try {
                canvas.createBufferStrategy(3);
                System.err.println("RenderThread: BufferStrategy creado exitosamente");
                bs = canvas.getBufferStrategy();
                if (bs == null) {
                    System.err.println("RenderThread: No se pudo obtener BufferStrategy tras crearlo");
                    return;
                }
            } catch (Exception e) {
                System.err.println("No se pudo crear BufferStrategy: " + e.getMessage());
                e.printStackTrace();
                return;
            }
        }

        int w = canvas.getWidth();
        int h = canvas.getHeight();
        if (w <= 0 || h <= 0) {
            System.err.println("RenderThread: canvas tiene tamaño inválido, esperando...");
            return; // Canvas aún no tiene tamaño, esperar
        }

        // El hilo de render es el único que cambia currentState; este buffer
        // permanece reservado hasta que termine este frame.
        RenderState estadoParaRenderizar = currentState;
        do {
            do {
                pantalla.validarBufferFinal();
                Graphics2D g = null;
                try {
                    g = (Graphics2D) bs.getDrawGraphics();

                    // Interpolación de calidad al escalar el buffer interno.
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                    if (interpolar && hayEstadoAnterior) {
                        long dt = System.nanoTime() - nanoEstadoActual;
                        float alpha = Math.max(0f, Math.min(1f, (float) dt / NS_POR_TICK));
                        pantalla.renderizarRenderState(estadoParaRenderizar, estadoAnterior, alpha);
                    } else {
                        pantalla.renderizarRenderState(estadoParaRenderizar);
                    }
                    Image bufferFinal = pantalla.obtenerBufferFinal();
                    if (bufferFinal != null) {
                        int sw = pantalla.obtenerAncho();
                        int sh = pantalla.obtenerAlto();
                        g.drawImage(bufferFinal, 0, 0, w, h, 0, 0, sw, sh, null);
                    }
                } finally {
                    if (g != null) g.dispose();
                }
            } while (bs.contentsRestored() || pantalla.contenidoBufferFinalPerdido());

            bs.show();
        } while (bs.contentsLost());
    }
}
