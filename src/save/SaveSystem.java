package save;

import entidades.Jugador;
import Juego.Juego;

import java.io.*;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * Sistema de guardado y carga de progreso del jugador.
 * Almacena: monedas, nivel, experiencia, vida máxima, ataque, velocidad,
 * cooldown reducido, y niveles de mejoras de tienda.
 * Archivo: savegame.properties en el directorio de usuario.
 */
public class SaveSystem {

    private static final String ARCHIVO = System.getProperty("user.home") + File.separator + ".dungeonsraids_save.properties";

    // Claves de propiedades
    private static final String KEY_MONEDAS = "monedas";
    private static final String KEY_NIVEL = "nivel";
    private static final String KEY_EXPERIENCIA = "experiencia";
    private static final String KEY_VIDA_MAXIMA = "vidaMaxima";
    private static final String KEY_ATAQUE = "ataque";
    private static final String KEY_VELOCIDAD = "velocidad";
    private static final String KEY_COOLDOWN_REDUCCION = "cooldownReduccion";
    private static final String KEY_MEJORA_VIDA = "mejoraVida";
    private static final String KEY_MEJORA_ATAQUE = "mejoraAtaque";
    private static final String KEY_MEJORA_VELOCIDAD = "mejoraVelocidad";
    private static final String KEY_MEJORA_COOLDOWN = "mejoraCooldown";
    private static final String KEY_MODO_VENTANA = "modoVentana";

    /**
     * Guarda el progreso actual del jugador y mejoras de tienda.
     */
    public static synchronized void guardar(Jugador jugador, int[] nivelesMejoras) {
        Properties props = new Properties();
        props.setProperty(KEY_MONEDAS, String.valueOf(jugador.getMonedas()));
        props.setProperty(KEY_NIVEL, String.valueOf(jugador.getNivel()));
        props.setProperty(KEY_EXPERIENCIA, String.valueOf(jugador.getExperiencia()));
        props.setProperty(KEY_VIDA_MAXIMA, String.valueOf(jugador.getVidaMaxima()));
        props.setProperty(KEY_ATAQUE, String.valueOf(jugador.getAtaque()));
        props.setProperty(KEY_VELOCIDAD, String.format(java.util.Locale.ROOT, "%.3f", jugador.getVelocidad()));
        props.setProperty(KEY_COOLDOWN_REDUCCION, String.valueOf(jugador.getCooldownReduccion()));
        if (nivelesMejoras != null) {
            props.setProperty(KEY_MEJORA_VIDA, String.valueOf(nivelesMejoras[0]));
            props.setProperty(KEY_MEJORA_ATAQUE, String.valueOf(nivelesMejoras[1]));
            props.setProperty(KEY_MEJORA_VELOCIDAD, String.valueOf(nivelesMejoras[2]));
            props.setProperty(KEY_MEJORA_COOLDOWN, String.valueOf(nivelesMejoras[3]));
        }
        // Persistir modo de ventana
        props.setProperty(KEY_MODO_VENTANA, String.valueOf(Juego.obtenerModoVentana()));

        File destino = new File(ARCHIVO);
        File temporal = new File(ARCHIVO + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(temporal)) {
            props.store(fos, "Dungeons & Raids - Savegame");
            fos.flush();
            fos.getFD().sync();
        } catch (IOException e) {
            System.err.println("No se pudo guardar la partida temporal: " + e.getMessage());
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
                // Algunos sistemas de archivos no admiten movimientos atómicos.
                Files.move(rutaTemporal, rutaDestino, StandardCopyOption.REPLACE_EXISTING);
            }
            System.out.println("Partida guardada en: " + ARCHIVO);
        } catch (IOException e) {
            System.err.println("No se pudo finalizar la partida guardada: " + e.getMessage());
            try {
                Files.deleteIfExists(rutaTemporal);
            } catch (IOException limpieza) {
                e.addSuppressed(limpieza);
            }
        }
    }

    /**
     * Carga el progreso guardado y lo aplica al jugador.
     * Devuelve true si se cargó correctamente, false si no hay archivo guardado.
     */
    public static synchronized boolean cargar(Jugador jugador, int[] nivelesMejoras) {
        File archivo = new File(ARCHIVO);
        if (!archivo.exists()) {
            System.out.println("No hay archivo de guardado. Iniciando partida nueva.");
            return false;
        }

        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(ARCHIVO)) {
            props.load(fis);
        } catch (IOException e) {
            System.err.println("No se pudo leer el archivo de guardado: " + e.getMessage());
            return false;
        }

        try {
            int monedas = Integer.parseInt(props.getProperty(KEY_MONEDAS, "0"));
            int nivel = Integer.parseInt(props.getProperty(KEY_NIVEL, "1"));
            int experiencia = Integer.parseInt(props.getProperty(KEY_EXPERIENCIA, "0"));
            int vidaMaxima = Integer.parseInt(props.getProperty(KEY_VIDA_MAXIMA, "100"));
            int ataque = Integer.parseInt(props.getProperty(KEY_ATAQUE, "10"));
            double velocidad = Double.parseDouble(props.getProperty(KEY_VELOCIDAD, "2.2"));
            int cooldownReduccion = Integer.parseInt(props.getProperty(KEY_COOLDOWN_REDUCCION, "0"));
            int[] mejorasCargadas = null;
            if (nivelesMejoras != null) {
                mejorasCargadas = new int[] {
                    Integer.parseInt(props.getProperty(KEY_MEJORA_VIDA, "0")),
                    Integer.parseInt(props.getProperty(KEY_MEJORA_ATAQUE, "0")),
                    Integer.parseInt(props.getProperty(KEY_MEJORA_VELOCIDAD, "0")),
                    Integer.parseInt(props.getProperty(KEY_MEJORA_COOLDOWN, "0"))
                };
            }
            int modoVentanaCargado = Integer.parseInt(props.getProperty(KEY_MODO_VENTANA, "0"));
            if (modoVentanaCargado >= 0 && modoVentanaCargado <= 1) {
                Juego.establecerModoVentana(modoVentanaCargado);
            }
            if (!Double.isFinite(velocidad) || velocidad <= 0.0) {
                throw new NumberFormatException("velocidad fuera de rango");
            }
            if (monedas < 0 || nivel < 1 || experiencia < 0 || vidaMaxima < 1
                    || ataque < 1 || cooldownReduccion < 0) {
                throw new NumberFormatException("estadísticas fuera de rango");
            }
            if (mejorasCargadas != null) {
                for (int mejora : mejorasCargadas) {
                    if (mejora < 0) throw new NumberFormatException("nivel de mejora negativo");
                }
            }

            // Solo mutar el jugador si todos los campos pudieron parsearse correctamente.
            jugador.setMonedas(monedas);
            jugador.setNivel(nivel);
            jugador.setExperiencia(experiencia);
            jugador.setVidaMaxima(vidaMaxima);
            jugador.setAtaque(ataque);
            jugador.setVelocidad(velocidad);
            jugador.setCooldownReduccion(cooldownReduccion);

            // Aplicar las mejoras junto con el resto del progreso ya validado.
            if (nivelesMejoras != null) {
                System.arraycopy(mejorasCargadas, 0, nivelesMejoras, 0,
                    Math.min(mejorasCargadas.length, nivelesMejoras.length));
            }

            System.out.println("Partida cargada: nivel=" + nivel + ", monedas=" + monedas + ", vidaMax=" + vidaMaxima);
            return true;
        } catch (NumberFormatException e) {
            System.err.println("Archivo de guardado corrupto: " + e.getMessage());
            return false;
        }
    }

    /**
     * Verifica si existe un archivo de guardado.
     */
    public static synchronized boolean existeGuardado() {
        return new File(ARCHIVO).exists();
    }

    /**
     * Elimina el archivo de guardado (nueva partida).
     */
    public static synchronized void borrarGuardado() {
        try {
            if (Files.deleteIfExists(new File(ARCHIVO).toPath())) {
                System.out.println("Guardado eliminado.");
            }
        } catch (IOException e) {
            System.err.println("No se pudo eliminar el guardado: " + e.getMessage());
        }
    }
}
