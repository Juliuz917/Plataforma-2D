package graficos;

import java.awt.*;
import java.awt.image.BufferStrategy;
import java.awt.RenderingHints;

/**
 * Hilo dedicado de renderizado con double-buffering atómico.
 * Posee dos RenderState: currentState (solo lectura para render)
 * y nextState (escritura para el hilo de update).
 * El swap se hace mediante intercambio de referencias volatile.
 */
public final class RenderThread implements Runnable {
    
    private static final long NS_POR_SEGUNDO = 1_000_000_000L;
    
    private final Juego.Juego juego;
    private final Pantalla pantalla;
    private final Canvas canvas;
    
    // Double-buffered render states
    private final RenderState bufferA = new RenderState();
    private final RenderState bufferB = new RenderState();
    
    // currentState: solo lectura para el hilo de render (volatile)
    // nextState: escritura para el hilo de update (volatile)
    private volatile RenderState currentState = bufferA;
    private volatile RenderState nextState = bufferB;
    
    // Lock para sincronizar el swap atómico con la lectura del render thread
    private final Object swapLock = new Object();
    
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
        if (renderThread != null) {
            try {
                renderThread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    /**
     * Swap atómico: intercambia currentState y nextState.
     * Llamado desde el hilo de update después de llenar nextState.
     * NOTA: No se limpia nextState aquí porque el hilo de update llama
     * limpiar() al inicio de construirRenderState() antes de rellenarlo.
     * Limpiar aquí causaría CME porque nextState podría ser el viejo
     * currentState que el hilo de render aún está leyendo.
     */
    public void publicarEstado() {
        // El swap ahora se hace en run() al inicio de cada frame del render thread.
        // Este método se mantiene por compatibilidad pero no hace nada.
        // El hilo de update solo llena nextState; el render thread hace el swap.
    }
    
    public RenderState obtenerNextState() { return nextState; }
    public RenderState obtenerCurrentState() { return currentState; }
    
    @Override
    public void run() {
        System.out.println("RenderThread: Iniciado");
        ultimoContadorFPS = System.nanoTime();
        
        while (corriendo) {
            // Swap atómico al inicio de cada frame del render thread.
            // Esto garantiza que nextState (que el hilo de update llenó) se convierte
            // en currentState para este frame, y el viejo currentState se convierte
            // en nextState para que el hilo de update lo llene en el siguiente ciclo.
            // Como el swap ocurre al inicio del frame de render, antes de leer currentState,
            // no hay riesgo de CME: el hilo de update nunca toca currentState directamente.
            synchronized (swapLock) {
                RenderState temp = currentState;
                currentState = nextState;
                nextState = temp;
            }
            
            // Validar VolatileImage (actualiza shake interno de Pantalla)
            pantalla.actualizarFrame();
            
            // Renderizar frame actual (solo lectura de currentState)
            renderizarFrame();
            
            frameCount++;
            
            // Contador FPS cada segundo
            long ahora = System.nanoTime();
            if (ahora - ultimoContadorFPS >= NS_POR_SEGUNDO) {
                currentState.fps = (int) frameCount;
                frameCount = 0;
                ultimoContadorFPS = ahora;
            }
        }
        
        System.out.println("RenderThread: Detenido");
    }
    
    private void renderizarFrame() {
        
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

        // Obtener referencia estable de currentState bajo lock (evita CME con swap)
        RenderState estadoParaRenderizar;
        synchronized (swapLock) {
            estadoParaRenderizar = currentState;
        }
        Graphics2D g = null;
        try {
            g = (Graphics2D) bs.getDrawGraphics();

            // Habilitar interpolación bilinear para upscale suave
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            // Renderizar el RenderState actual sobre el buffer de Pantalla (resolución interna fija)
            pantalla.renderizarRenderState(estadoParaRenderizar);

            // Obtener buffer final renderizado y blit a pantalla con escalado
            Image bufferFinal = pantalla.obtenerBufferFinal();
            if (bufferFinal != null) {
                int sw = pantalla.obtenerAncho();
                int sh = pantalla.obtenerAlto();
                g.drawImage(bufferFinal, 0, 0, w, h, 0, 0, sw, sh, null);
            } else {
                System.err.println("RenderThread: bufferFinal es NULL!");
            }

        } finally {
            if (g != null) g.dispose();
        }

        bs.show();
    }
}