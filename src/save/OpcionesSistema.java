package save;

import audio.AudioManager;
import Juego.Juego;

import java.io.*;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * Persistencia de las preferencias del sistema (sonido, volumen y modo de ventana).
 * Archivo: ~/.dungeonsraids_opciones.properties con escritura atómica.
 */
public class OpcionesSistema {

    private static final String ARCHIVO = System.getProperty("user.home") + File.separator + ".dungeonsraids_opciones.properties";

    private static final String KEY_SONIDO = "sonido";
    private static final String KEY_VOLUMEN = "volumen";
    private static final String KEY_MODO_VENTANA = "modoVentana";

    /**
     * Carga las preferencias guardadas y las aplica al AudioManager y al modo de ventana.
     * Si el archivo no existe o está corrupto, mantiene los valores por defecto.
     */
    public static synchronized void cargar(AudioManager audio) {
        File archivo = new File(ARCHIVO);
        if (!archivo.exists()) {
            return;
        }
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(archivo)) {
            props.load(fis);
        } catch (IOException e) {
            System.err.println("OpcionesSistema: no se pudo leer " + ARCHIVO + ": " + e.getMessage());
            return;
        }
        try {
            if (audio != null) {
                String sonido = props.getProperty(KEY_SONIDO);
                if (sonido != null) {
                    audio.setHabilitado(Boolean.parseBoolean(sonido.trim()));
                }
                String volumen = props.getProperty(KEY_VOLUMEN);
                if (volumen != null) {
                    float v = Float.parseFloat(volumen.trim());
                    if (Float.isFinite(v)) {
                        audio.setVolumenMaestro(Math.max(0f, Math.min(1f, v)));
                    }
                }
            }
            String modo = props.getProperty(KEY_MODO_VENTANA);
            if (modo != null) {
                int m = Integer.parseInt(modo.trim());
                Juego.establecerModoVentana(m);
            }
        } catch (NumberFormatException e) {
            System.err.println("OpcionesSistema: valores inválidos, usando valores por defecto: " + e.getMessage());
        }
    }

    /**
     * Guarda las preferencias actuales de forma atómica.
     */
    public static synchronized void guardar(AudioManager audio) {
        Properties props = new Properties();
        if (audio != null) {
            props.setProperty(KEY_SONIDO, String.valueOf(audio.isHabilitado()));
            props.setProperty(KEY_VOLUMEN, String.format(java.util.Locale.ROOT, "%.3f", audio.getVolumenMaestro()));
        }
        props.setProperty(KEY_MODO_VENTANA, String.valueOf(Juego.obtenerModoVentana()));

        File destino = new File(ARCHIVO);
        File temporal = new File(ARCHIVO + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(temporal)) {
            props.store(fos, "Dungeons & Raids - Opciones");
            fos.flush();
            fos.getFD().sync();
        } catch (IOException e) {
            System.err.println("OpcionesSistema: no se pudo guardar temporal: " + e.getMessage());
            temporal.delete();
            return;
        }

        Path rutaTemporal = temporal.toPath();
        Path rutaDestino = destino.toPath();
        try {
            try {
                Files.move(rutaTemporal, rutaDestino,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(rutaTemporal, rutaDestino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("OpcionesSistema: no se pudo finalizar guardado: " + e.getMessage());
            try {
                Files.deleteIfExists(rutaTemporal);
            } catch (IOException limpieza) {
                e.addSuppressed(limpieza);
            }
        }
    }
}
