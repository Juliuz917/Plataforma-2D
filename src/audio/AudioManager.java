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
    public static final String SFX_MUSICA_FONDO = "musica_fondo"; // Música de fondo del menú y juego

    private volatile boolean habilitado = true;
    private volatile float volumenMaestro = 0.7f;

    // Cache de datos de audio generados (byte[] por ID de sonido)
    private final Map<String, byte[]> cacheDatos = new HashMap<>();

    // Pool de Clips disponibles y en uso (para SFX)
    private final Queue<Clip> poolDisponibles = new ArrayDeque<>();
    private final Map<Clip, String> clipsEnUso = new HashMap<>();

    // Clip dedicado para música de fondo (bucle infinito)
    private Clip clipMusica = null;
    private boolean musicaActiva = false;

    // Formato y disponibilidad de audio, detectada una sola vez al arrancar.
    private final AudioFormat formato;
    private final boolean audioDisponible;

    public AudioManager() {
        this.formato = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        boolean disponible;
        try {
            disponible = AudioSystem.isLineSupported(new DataLine.Info(Clip.class, formato));
        } catch (Exception e) {
            disponible = false;
            System.err.println("AudioManager: dispositivo de audio no disponible: " + e.getMessage());
        }
        this.audioDisponible = disponible;
        // Precargar sonidos una vez; el gameplay no vuelve a consultar proveedores de audio.
        precargarTodosLosSonidos();
    }

    /**
     * Precarga los datos de audio sintético para todos los sonidos definidos.
     * Se hace una sola vez al inicializar; las reproducciones posteriores usan el caché.
     */
    private void precargarTodosLosSonidos() {
        String[] ids = {
            SFX_DISPARO, SFX_GOLPE, SFX_MONEDA, SFX_SUBIDA_NIVEL, SFX_DASH,
            SFX_CURA, SFX_JEFE, SFX_MENU, SFX_COMPRA, SFX_DAÑO_JUGADOR,
            SFX_MUSICA_FONDO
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
        boolean antes = this.habilitado;
        this.habilitado = habilitado;
        if (!habilitado) {
            detenerTodos();
        } else if (!antes && habilitado) {
            // Si se acaba de activar, reiniciar música
            iniciarMusica();
        }
    }

    public boolean isHabilitado() { return habilitado; }

    public void setVolumenMaestro(float volumen) {
        this.volumenMaestro = Math.max(0f, Math.min(1f, volumen));
        // Aplicar volumen inmediatamente a la música si está sonando
        aplicarVolumenAMusica();
    }

    public float getVolumenMaestro() {
        return volumenMaestro;
    }

    /**
     * Aplica el volumen maestro actual al clip de música si está reproduciéndose.
     */
    private void aplicarVolumenAMusica() {
        if (clipMusica != null && clipMusica.isOpen()) {
            try {
                FloatControl gain = (FloatControl) clipMusica.getControl(FloatControl.Type.MASTER_GAIN);
                float db = volumenMaestro > 0f ? (float) (Math.log10(volumenMaestro) * 20.0) : -80.0f;
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    /**
     * Reproduce un efecto de sonido (no bloqueante).
     * Si el sonido ya está sonando, se reinicia desde el principio en un Clip distinto del pool.
     */
    public synchronized void reproducir(String id) {
        if (!habilitado || !audioDisponible) return;
        byte[] datos = cacheDatos.get(id);
        if (datos == null) return;

        Clip clip = null;
        try {
            clip = obtenerClipDelPool();
            if (clip == null) return; // Pool agotado

            // Los clips cerrados al devolverlos al pool se pueden reabrir sin acumular listeners.
            if (clip.isOpen()) clip.close();
            clip.open(formato, datos, 0, datos.length);

            // Aplicar volumen maestro si el proveedor de audio ofrece el control.
            try {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float db = volumenMaestro > 0f ? (float) (Math.log10(volumenMaestro) * 20.0) : -80.0f;
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
            } catch (IllegalArgumentException controlNoDisponible) {
                // Algunos dispositivos no implementan MASTER_GAIN; reproducir al volumen del sistema.
            }

            clipsEnUso.put(clip, id);
            clip.start();
        } catch (Exception e) {
            // Si la apertura o el inicio falla, devolver una sola vez el clip cerrado al pool.
            if (clip != null) {
                clipsEnUso.remove(clip);
                try {
                    if (clip.isOpen()) clip.close();
                } catch (Exception ignored) {}
                if (!poolDisponibles.contains(clip)) poolDisponibles.offer(clip);
            }
            System.err.println("AudioManager: error reproduciendo '" + id + "': " + e.getMessage());
        }
    }

    /**
     * Inicia la música de fondo en bucle infinito.
     * Si ya está sonando, no hace nada.
     */
    public synchronized void iniciarMusica() {
        if (!habilitado || !audioDisponible || musicaActiva) return;
        try {
            byte[] datos = cacheDatos.get(SFX_MUSICA_FONDO);
            if (datos == null) return;

            clipMusica = (Clip) AudioSystem.getLine(new DataLine.Info(Clip.class, formato));
            clipMusica.open(formato, datos, 0, datos.length);

            // Aplicar volumen maestro
            try {
                FloatControl gain = (FloatControl) clipMusica.getControl(FloatControl.Type.MASTER_GAIN);
                float db = volumenMaestro > 0f ? (float) (Math.log10(volumenMaestro) * 20.0) : -80.0f;
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
            } catch (IllegalArgumentException ignored) {}

            clipMusica.loop(Clip.LOOP_CONTINUOUSLY);
            clipMusica.start();
            musicaActiva = true;
        } catch (Exception e) {
            System.err.println("AudioManager: error iniciando música: " + e.getMessage());
            if (clipMusica != null) {
                try { clipMusica.close(); } catch (Exception ignored) {}
                clipMusica = null;
            }
        }
    }

    /**
     * Detiene la música de fondo si está sonando.
     */
    public synchronized void detenerMusica() {
        if (clipMusica != null) {
            try {
                clipMusica.stop();
                clipMusica.close();
            } catch (Exception ignored) {}
            clipMusica = null;
        }
        musicaActiva = false;
    }

    /**
     * Activa o desactiva la música de fondo.
     */
    public void setMusicaActiva(boolean activa) {
        if (activa && !musicaActiva) {
            iniciarMusica();
        } else if (!activa && musicaActiva) {
            detenerMusica();
        }
    }

    public boolean isMusicaActiva() { return musicaActiva; }

    /**
     * Detiene todos los sonidos en reproducción y devuelve sus Clips al pool.
     */
    public synchronized void detenerTodos() {
        // Desasociar primero para que eventos STOP tardíos no vuelvan a llenar el pool.
        ArrayDeque<Clip> activos = new ArrayDeque<>(clipsEnUso.keySet());
        ArrayDeque<Clip> disponibles = new ArrayDeque<>(poolDisponibles);
        clipsEnUso.clear();
        poolDisponibles.clear();
        activos.addAll(disponibles);

        for (Clip clip : activos) {
            try {
                clip.stop();
                clip.close();
            } catch (Exception ignored) {}
        }
    }

    /**
     * Obtiene un Clip del pool disponible, o crea uno nuevo si el pool no está lleno.
     */
    private synchronized Clip obtenerClipDelPool() {
        Clip clip = poolDisponibles.poll();
        if (clip != null) return clip;

        if (clipsEnUso.size() + poolDisponibles.size() < MAX_CLIPS_POOL) {
            try {
                clip = (Clip) AudioSystem.getLine(new DataLine.Info(Clip.class, formato));
                final Clip clipPool = clip;
                // Un único listener por instancia, no uno nuevo en cada reproducción.
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        devolverClipAlPool(clipPool);
                    }
                });
                return clip;
            } catch (LineUnavailableException e) {
                return null;
            }
        }
        return null; // Pool agotado
    }

    /**
     * Devuelve un Clip al pool tras terminar su reproducción.
     */
    private synchronized void devolverClipAlPool(Clip clip) {
        // Ignorar STOP tardíos, duplicados o de clips ya retirados por detenerTodos().
        if (!clipsEnUso.containsKey(clip) || clip.isRunning()) return;
        clipsEnUso.remove(clip);
        try {
            clip.flush();
        } catch (Exception ignored) {}
        if (!poolDisponibles.contains(clip)) poolDisponibles.offer(clip);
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
            case SFX_MUSICA_FONDO: frecuenciaBase = 220.0; duracionMs = 8000; decay = 0.9995; break; // Música larga y melódica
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

        if (id.equals(SFX_MUSICA_FONDO)) {
            // --- Música de fondo: melodía simple con arpegio y bajo ---
            // Progresión de acordes: Am - F - C - G (ciclo de 4 acordes, 2 segundos cada uno)
            double[] acordes = { 220.0, 174.6, 130.8, 98.0 }; // A3, F3, C3, G2 (bajo)
            double[] notasMelodia = { 440.0, 392.0, 349.2, 329.6, 392.0, 440.0, 493.9, 440.0 }; // Melodía en La menor
            int duracionAcorde = samples / 4; // 4 acordes en el loop
            int pasoMelodia = samples / notasMelodia.length;

            double faseBajo = 0.0;
            double faseMelodia = 0.0;
            double pasoBajo = 2.0 * Math.PI * 110.0 / SAMPLE_RATE; // A2 para bajo
            double amplitudBajo = 0.15;
            double amplitudMelodia = 0.2;

            for (int i = 0; i < samples; i++) {
                // Determinar acorde actual (ciclo de 4)
                int indiceAcorde = (i / duracionAcorde) % 4;
                double frecuenciaAcorde = acordes[indiceAcorde];
                double pasoAcorde = 2.0 * Math.PI * frecuenciaAcorde / SAMPLE_RATE;

                // Bajo: fundamental del acorde actual
                double muestraBajo = Math.sin(faseBajo) * amplitudBajo;
                faseBajo += pasoAcorde * 0.5; // Bajo toca a media velocidad (octava abajo)

                // Melodía: avanza una nota cada pasoMelodia
                int indiceNota = (i / pasoMelodia) % notasMelodia.length;
                double frecuenciaNota = notasMelodia[indiceNota];
                double pasoNota = 2.0 * Math.PI * frecuenciaNota / SAMPLE_RATE;
                double muestraMelodia = Math.sin(faseMelodia) * amplitudMelodia;
                faseMelodia += pasoNota;

                // Acorde: terceras y quintas sobre el bajo
                double muestraAcorde = (
                    Math.sin(faseBajo * 1.0) * 0.1 +
                    Math.sin(faseBajo * 1.25) * 0.08 + // tercera mayor
                    Math.sin(faseBajo * 1.5) * 0.06    // quinta justa
                );

                // Mezcla: bajo + acorde + melodía
                double muestra = muestraBajo + muestraAcorde + muestraMelodia;

                // Envolvente suave (fade in/out para evitar clics en el loop)
                double envolvente = 1.0;
                if (i < 100) envolvente = i / 100.0;          // Fade in
                if (i > samples - 100) envolvente = (samples - i) / 100.0; // Fade out

                muestra *= envolvente * 0.5; // Volumen general de la música

                short sample16 = (short) (muestra * 32767);
                datos[i * 2] = (byte) (sample16 & 0xFF);
                datos[i * 2 + 1] = (byte) ((sample16 >> 8) & 0xFF);
            }
        } else {
            // --- SFX normales (sonidos cortos de efecto) ---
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
        }
        return datos;
    }
}
