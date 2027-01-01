package audio;

import javax.sound.sampled.*;
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Gestor de audio para efectos de sonido (SFX).
 * Genera sonidos sintéticos (sin archivos externos) usando sintetizadores de Java.
 * Los sonidos se cachean y se pueden reproducir concurrentemente mediante un pool de Clips.
 * <p>
 * Mejoras respecto a la versión anterior:
 * <ul>
 *   <li>Cache de byte[] generados: no se regenera el audio sintético en cada reproducción.</li>
 *   <li>Pool de Clips reutilizables: no se crea ni destruye un Clip por cada sonido.</li>
 *   <li>Los Clips no se cierran inmediatamente; se devuelven al pool al terminar.</li>
 *   <li>Control de volumen maestro con validación de rango.</li>
 *   <li>Método para detener todos los sonidos y desactivar audio globalmente.</li>
 *   <li>Todas las excepciones se capturan silenciosamente (audio no crítico).</li>
 * </ul>
 */
public class AudioManager {

    private static final int SAMPLE_RATE = 44100;
    private static final int BUFFER_SIZE = 4096;
    private static final int MAX_CLIPS_POOL = 16; // Clips concurrentes máximos

    // Sonidos disponibles
    public static final String SFX_DISPARO = "disparo";
    public static final String SFX_GOLPE = "golpe";
    public static final String SFX_MONEDA = "moneda";
    public static final String SFX_SUBIDA_NIVEL = "subida_nivel";
    public static final String SFX_DASH = "dash";
    public static final String SFX_CURA = "cura";
    public static final String SFX_JEFE = "jefe";
    public static final String SFX_MENU = "menu";
    public static final String SFX_COMPRA = "compra";
    public static final String SFX_DAÑO_JUGADOR = "daño_jugador";

    private boolean habilitado = true;
    private float volumenMaestro = 0.7f;

    // Cache de datos de audio generados (byte[] por ID de sonido)
    private final Map<String, byte[]> cacheDatos = new HashMap<>();

    // Pool de Clips disponibles y en uso
    private final Queue<Clip> poolDisponibles = new ArrayDeque<>();
    private final Map<Clip, String> clipsEnUso = new HashMap<>();

    // Formato de audio compartido
    private final AudioFormat formato;

    public AudioManager() {
        this.formato = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        // Precargar datos de audio para todos los sonidos (bajo demanda, caché)
        precargarTodosLosSonidos();
    }

    /**
     * Precarga los datos de audio sintético para todos los sonidos definidos.
     * Se hace una sola vez al inicializar; las reproducciones posteriores usan el caché.
     */
    private void precargarTodosLosSonidos() {
        String[] ids = {
            SFX_DISPARO, SFX_GOLPE, SFX_MONEDA, SFX_SUBIDA_NIVEL, SFX_DASH,
            SFX_CURA, SFX_JEFE, SFX_MENU, SFX_COMPRA, SFX_DAÑO_JUGADOR
        };
        for (String id : ids) {
            try {
                cacheDatos.put(id, generarDatosSonido(id));
            } catch (Exception e) {
                // Si falla la generación, se omitirá ese sonido; audio no crítico
                System.err.println("AudioManager: no se pudo precargar '" + id + "': " + e.getMessage());
            }
        }
    }

    public void setHabilitado(boolean habilitado) {
        this.habilitado = habilitado;
        if (!habilitado) {
            detenerTodos();
        }
    }

    public boolean isHabilitado() { return habilitado; }

    public void setVolumenMaestro(float volumen) {
        this.volumenMaestro = Math.max(0f, Math.min(1f, volumen));
    }

    /**
     * Reproduce un efecto de sonido (no bloqueante).
     * Si el sonido ya está sonando, se reinicia desde el principio en un Clip distinto del pool.
     */
    public void reproducir(String id) {
        if (!habilitado) return;
        byte[] datos = cacheDatos.get(id);
        if (datos == null) return;

        try {
            if (!AudioSystem.isLineSupported(new DataLine.Info(Clip.class, formato))) return;

            Clip clip = obtenerClipDelPool();
            if (clip == null) return; // Pool agotado

            // Si el clip ya está abierto, cerrarlo antes de reabrirlo (evita "Clip is already open")
            if (clip.isOpen()) {
                clip.close();
            }
            clip.open(formato, datos, 0, datos.length);

            // Aplicar volumen maestro (en decibelios)
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            if (volumenMaestro > 0f) {
                float db = (float) (Math.log10(volumenMaestro) * 20.0);
                gain.setValue(Math.min(0f, db));
            } else {
                gain.setValue(-80.0f); // silencio
            }

            // Listener para devolver el clip al pool cuando termine
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    devolverClipAlPool(clip);
                }
            });

            clipsEnUso.put(clip, id);
            clip.start();
        } catch (Exception e) {
            // Fallback silencioso: audio no crítico
            System.err.println("AudioManager: error reproduciendo '" + id + "': " + e.getMessage());
        }
    }

    /**
     * Detiene todos los sonidos en reproducción y devuelve sus Clips al pool.
     */
    public void detenerTodos() {
        for (Clip clip : new ArrayDeque<>(clipsEnUso.keySet())) {
            try {
                clip.stop();
                clip.close();
            } catch (Exception ignored) {}
        }
        clipsEnUso.clear();
        poolDisponibles.clear();
    }

    /**
     * Obtiene un Clip del pool disponible, o crea uno nuevo si el pool no está lleno.
     */
    private Clip obtenerClipDelPool() {
        Clip clip = poolDisponibles.poll();
        if (clip != null) return clip;

        if (clipsEnUso.size() + poolDisponibles.size() < MAX_CLIPS_POOL) {
            try {
                return (Clip) AudioSystem.getLine(new DataLine.Info(Clip.class, formato));
            } catch (LineUnavailableException e) {
                return null;
            }
        }
        return null; // Pool agotado
    }

    /**
     * Devuelve un Clip al pool tras terminar su reproducción.
     */
    private void devolverClipAlPool(Clip clip) {
        clipsEnUso.remove(clip);
        try {
            clip.stop();
            clip.flush(); // Usar flush en lugar de close para permitir reutilización del clip
        } catch (Exception ignored) {}
        poolDisponibles.offer(clip);
    }

    /**
     * Genera datos de audio sintético para un tipo de sonido dado.
     * Usa dos osciladores (fundamental + octava) para un timbre más rico,
     * envolvente de decaimiento exponencial y ruido opcional para sonidos de impacto.
     */
    private byte[] generarDatosSonido(String id) {
        int duracionMs = 300;
        double frecuenciaBase = 440.0;
        double decay = 0.995;

        switch (id) {
            case SFX_DISPARO:    frecuenciaBase = 800.0;  duracionMs = 120; decay = 0.98;  break;
            case SFX_GOLPE:      frecuenciaBase = 150.0;  duracionMs = 250; decay = 0.99;  break;
            case SFX_MONEDA:     frecuenciaBase = 1200.0; duracionMs = 180; decay = 0.97;  break;
            case SFX_SUBIDA_NIVEL: frecuenciaBase = 900.0; duracionMs = 400; decay = 0.96; break;
            case SFX_DASH:       frecuenciaBase = 400.0;  duracionMs = 100; decay = 0.95;  break;
            case SFX_CURA:       frecuenciaBase = 600.0;  duracionMs = 300; decay = 0.98;  break;
            case SFX_JEFE:       frecuenciaBase = 110.0;  duracionMs = 500; decay = 0.995; break;
            case SFX_MENU:       frecuenciaBase = 700.0;  duracionMs = 100; decay = 0.99;  break;
            case SFX_COMPRA:     frecuenciaBase = 1000.0; duracionMs = 150; decay = 0.97;  break;
            case SFX_DAÑO_JUGADOR: frecuenciaBase = 100.0; duracionMs = 400; decay = 0.99; break;
        }

        int samples = (int) (SAMPLE_RATE * duracionMs / 1000.0);
        byte[] datos = new byte[samples * 2]; // 16-bit mono = 2 bytes por sample

        double fase = 0.0;
        double paso = 2.0 * Math.PI * frecuenciaBase / SAMPLE_RATE;
        double amplitud = 0.3;

        for (int i = 0; i < samples; i++) {
            // Mezcla de dos osciladores para timbre más rico
            double muestra = Math.sin(fase) * 0.6 + Math.sin(fase * 2) * 0.4;
            // Envolvente de decaimiento exponencial
            muestra *= amplitud;
            amplitud *= decay;

            // Añadir un poco de ruido para textura (sonidos de impacto/daño)
            if (id.equals(SFX_GOLPE) || id.equals(SFX_DAÑO_JUGADOR)) {
                muestra += (Math.random() - 0.5) * 0.1 * amplitud;
            }

            short sample16 = (short) (muestra * 32767);
            // Little-endian 16-bit mono
            datos[i * 2] = (byte) (sample16 & 0xFF);
            datos[i * 2 + 1] = (byte) ((sample16 >> 8) & 0xFF);

            fase += paso;
        }
        return datos;
    }
}
