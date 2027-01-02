package progresion;

import java.io.*;
import java.util.*;

/**
 * Sistema central de progresión: misiones, logros y talentos permanentes.
 * Persiste entre partidas (igual que mejoras de tienda).
 */
public class ProgresionSistema {

    // Archivo de guardado de progresión
    private static final String ARCHIVO = System.getProperty("user.home") + File.separator + ".dungeonsraids_progresion.properties";

    // Claves de propiedades
    private static final String KEY_TALENTOS = "talentos";
    private static final String KEY_LOGROS_DESBLOQUEADOS = "logrosDesbloqueados";
    private static final String KEY_MISION_ACTUAL = "misionActual";
    private static final String KEY_MISION_PROGRESO = "misionProgreso";
    private static final String KEY_MISION_COMPLETADA = "misionCompletada";
    private static final String KEY_OLEADA_MAXIMA = "oleadaMaxima";
    private static final String KEY_ENEMIGOS_ELIMINADOS_TOTAL = "enemigosEliminadosTotal";
    private static final String KEY_DAÑO_INFLIGIDO_TOTAL = "dañoInfligidoTotal";
    private static final String KEY_DAÑO_RECIBIDO_TOTAL = "dañoRecibidoTotal";
    private static final String KEY_MONEDAS_GANADAS_TOTAL = "monedasGanadasTotal";
    private static final String KEY_XP_GANADA_TOTAL = "xpGanadaTotal";
    private static final String KEY_CRITICOS_TOTAL = "criticosTotales";
    private static final String KEY_JEFES_ELIMINADOS_TOTAL = "jefesEliminadosTotal";

    // Talentos permanentes (índice = nivel del talento, 0 = no desbloqueado)
    // 0: Regeneración de vida, 1: Crítico mejorado, 2: Dash mejorado, 3: Aura de oro, 4: Resistencia elemental
    // 5: Reflejos Felinos, 6: Golpe Demoledor, 7: Vida Extra
    // 8: Sangre Fría, 9: Vampiro, 10: Caminante, 11: Sexta Sensación
    // 12: Furia Berserker, 13: Eco del Vacío, 14: Bendición Divina, 15: Avatar del Caos
    private static int[] talentos = new int[16];

    // Logros desbloqueados (bitmask)
    private static int logrosDesbloqueados = 0;

    // Misión actual
    private static int misionActual = -1;
    private static int misionProgreso = 0;
    private static boolean misionCompletada = false;

    // Estadísticas globales
    private static int oleadaMaxima = 0;
    private static long enemigosEliminadosTotal = 0;
    private static long dañoInfligidoTotal = 0;
    private static long dañoRecibidoTotal = 0;
    private static long monedasGanadasTotal = 0;
    private static long xpGanadaTotal = 0;
    private static long criticosTotales = 0;
    private static long jefesEliminadosTotal = 0;
    // Daño recibido durante la oleada actual (para misión "Sin Rasguños" y logro "Invencible")
    private static boolean recibioDanoEnOleada = false;

    // Definición de talentos (EXPANDIDOS A 16 TALENTOS)
    public static final String[] NOMBRES_TALENTOS = {
        // Tier 1: Supervivencia (1-4)
        "Regeneración Vital",      // +1 vida/seg (máx 5)
        "Ojo Crítico",             // +5% prob crítico, +0.25x mult (máx 5)
        "Maestro del Dash",        // -0.2s cooldown, +0.5x distancia (máx 5)
        "Aura de la Riqueza",      // +10% monedas, +5% orbes XP (máx 5)
        
        // Tier 2: Defensa (5-8)
        "Piel Endurecida",         // -5% daño recibido, +1 armadura (máx 5)
        "Reflejos Felinos",        // +5% velocidad de movimiento (máx 5)
        "Golpe Demoledor",         // +10% daño de ataque (máx 5)
        "Vida Extra",               // +20 vida máxima (máx 5)
        
        // Tier 3: Utilidad (9-12)
        "Sangre Fría",             // +3s invencibilidad tras recibir daño (máx 5)
        "Vampiro",                 // 5% robo de vida en ataques (máx 5)
        "Caminante",               // Inmune a terreno dañino (lava/hielo/veneno) (máx 1)
        "Sexta Sensación",         // Detecta enemigos/cofres en rango 200px (máx 5)
        
        // Tier 4: Maestría (13-16)
        "Furia Berserker",         // +15% daño por cada 20% vida faltante (máx 5)
        "Eco del Vacío",           // Ataques atraviesan enemigos (máx 5)
        "Bendición Divina",        // +50% curación recibida, revive 1 vez/partida (máx 3)
        "Avatar del Caos"          // Desbloquea forma caos: stats x2 por 10s al morir (máx 1)
    };

    public static final String[] DESC_TALENTOS = {
        // Tier 1
        "Regeneras vida lentamente fuera de combate.",
        "Aumentas probabilidad y daño de golpes críticos.",
        "Reduces cooldown y aumentas distancia del dash.",
        "Ganas más monedas y orbes de experiencia de los enemigos.",
        
        // Tier 2
        "Reduces daño recibido y ganas armadura base.",
        "Te mueves más rápido en combate y fuera de él.",
        "Aumentas el daño de todos tus ataques.",
        "Aumenta tu vida máxima permanente.",
        
        // Tier 3
        "Ganas invencibilidad extra al recibir daño.",
        "Curar una parte del daño que infliges.",
        "Ignoras daño de lava, hielo y veneno.",
        "Ves enemigos y cofres cercanos en el mapa.",
        
        // Tier 4
        "Más daño cuanto menos vida tienes.",
        "Tus ataques atraviesan a múltiples enemigos.",
        "Curación potenciada + auto-revive 1 vez.",
        "Al morir: 10s de poder supremo (stats x2)."
    };

    public static final int[] COSTES_TALENTOS_BASE = { 
        10, 15, 15, 20,    // Tier 1
        25, 15, 20, 25,    // Tier 2
        40, 50, 75, 60,    // Tier 3
        100, 125, 150, 200 // Tier 4 (muy caros, para late game)
    };
    public static final int MAX_NIVEL_TALENTO = 5;
    public static final int MAX_NIVEL_TALENTO_ESPECIAL = 3; // Para Bendición Divina (máx 3)
    public static final int MAX_NIVEL_TALENTO_UNICO = 1;    // Para Caminante y Avatar (máx 1)

    // Definición de logros (EXPANDIDOS A 32)
    public enum Logro {
        // Combate (0-7)
        PRIMERA_SANGRE(0, "Primera Sangre", "Elimina a tu primer enemigo", 1),
        CAZADOR_NOVATO(1, "Cazador Novato", "Elimina 50 enemigos", 50),
        CAZADOR_VETERANO(2, "Cazador Veterano", "Elimina 500 enemigos", 500),
        CAZADOR_LEYENDA(3, "Cazador de Leyenda", "Elimina 5000 enemigos", 5000),
        EXTERMINADOR(4, "Exterminador", "Elimina 50000 enemigos", 50000),
        MAESTRO_CRITICO(5, "Ojo de Halcón", "Realiza 500 golpes críticos", 500),
        DEVASTADOR(6, "Devastador", "Inflige 1,000,000 de daño total", 1000000),
        MATATODO(7, "Matatodo", "Elimina 100 enemigos en una oleada", 100),

        // Supervivencia (8-15)
        SOBREVIVIENTE(8, "Superviviente", "Alcanza la oleada 10", 10),
        VETERANO_DE_GUERRA(9, "Veterano de Guerra", "Alcanza la oleada 25", 25),
        MAESTRO_DEL_TIEMPO(10, "Maestro del Tiempo", "Alcanza la oleada 50", 50),
        INMORTAL(11, "Inmortal", "Alcanza la oleada 100", 100),
        INVENCIBLE_5(12, "Piel de Acero", "Completa la oleada 5 sin recibir daño", 5),
        INVENCIBLE_10(13, "Fantasma", "Completa la oleada 10 sin recibir daño", 10),
        INVENCIBLE_25(14, "Intocable", "Completa la oleada 25 sin recibir daño", 25),
        INVENCIBLE_50(15, "Dios", "Completa la oleada 50 sin recibir daño", 50),

        // Economía (16-20)
        RECOLECTOR(16, "Recolector", "Acumula 1000 monedas en total", 1000),
        MILLONARIO(17, "Millonario", "Acumula 10000 monedas en total", 10000),
        TESORERO(18, "Tesorero", "Acumula 100000 monedas en total", 100000),
        GASTADOR(19, "Gastador", "Gasta 5000 monedas en tienda/talentos", 5000),
        INVERSIONISTA(20, "Inversionista", "Alcanza nivel 5 en 4 talentos", 4),

        // Jefes (21-24)
        MATAR_JEFE(21, "Jefe Caído", "Derrota a tu primer jefe", 1),
        MATAR_10_JEFES(22, "Cazador de Jefes", "Derrota 10 jefes", 10),
        MATAR_50_JEFES(23, "Destronador", "Derrota 50 jefes", 50),
        ASESINO_JEFES(24, "Asesino de Dioses", "Derrota 5 jefes sin recibir daño", 5),

        // Especiales (25-31)
        VELOCISTA(25, "Velocista", "Alcanza oleada 20 en menos de 10 min", 20),
        PERFECCIONISTA(26, "Perfeccionista", "Completa 10 misiones seguidas", 10),
        COLECCIONISTA(27, "Coleccionista", "Desbloquea todos los talentos", 16),
        MAESTRO_DASH(28, "Maestro del Dash", "Usa dash 500 veces", 500),
        BERSERKER(29, "Berserker", "Alcanza oleada 20 con menos de 20% vida", 20),
        ARQUITECTO(30, "Arquitecto", "Abre 100 cofres", 100),
        LEYENDA_VIVA(31, "Leyenda Viva", "Consigue todos los logros", 31);

        public final int bit;
        public final String nombre;
        public final String descripcion;
        public final int objetivo;

        Logro(int bit, String nombre, String descripcion, int objetivo) {
            this.bit = bit;
            this.nombre = nombre;
            this.descripcion = descripcion;
            this.objetivo = objetivo;
        }

        public boolean estaDesbloqueado() {
            return (logrosDesbloqueados & (1 << bit)) != 0;
        }

        public static void desbloquear(Logro logro) {
            logrosDesbloqueados |= (1 << logro.bit);
        }
    }

    // Definición de misiones (rotan cada oleada)
    public static class Mision {
        public final int id;
        public final String nombre;
        public final String descripcion;
        public final int tipo; // 0=eliminar tipo, 1=alcanzar oleada, 2=sin daño, 3=recolectar, 4=críticos
        public final int objetivo;
        public final int recompensaMonedas;
        public final int recompensaXP;

        public Mision(int id, String nombre, String descripcion, int tipo, int objetivo, int monedas, int xp) {
            this.id = id;
            this.nombre = nombre;
            this.descripcion = descripcion;
            this.tipo = tipo;
            this.objetivo = objetivo;
            this.recompensaMonedas = monedas;
            this.recompensaXP = xp;
        }
    }

    private static final Mision[] MISIONES = {
        // Tier 1: Principiante (oleadas 1-5)
        new Mision(0, "Limpieza", "Elimina 10 slimes verdes", 0, 10, 25, 50),
        new Mision(1, "Cazador de Rojos", "Elimina 5 slimes rojos", 0, 5, 30, 60),
        new Mision(2, "Sin Rasguños", "Completa la oleada sin recibir daño", 2, 1, 50, 100),
        new Mision(3, "Recolector", "Recoge 20 monedas en una oleada", 3, 20, 40, 80),
        new Mision(4, "Ojo Clínico", "Realiza 3 golpes críticos", 4, 3, 35, 70),
        
        // Tier 2: Intermedio (oleadas 6-10)
        new Mision(5, "Especialista", "Elimina 3 enemigos explosivos", 0, 3, 45, 90),
        new Mision(6, "Fantasma", "Elimina 2 espectros", 0, 2, 50, 100),
        new Mision(7, "Guardián del Bosque", "Elimina 5 silvanos", 0, 5, 40, 80),
        new Mision(8, "Maestro de Oleadas", "Alcanza la oleada 15", 1, 15, 100, 200),
        new Mision(9, "Destructor", "Inflige 5000 de daño en una oleada", 5, 5000, 75, 150),
        new Mision(10, "Cazador Dorado", "Elimina 1 slime dorado", 0, 1, 60, 120),
        new Mision(11, "Mimo", "Abre 3 cofres en una oleada", 6, 3, 55, 110),
        new Mision(12, "Sin Miedo", "Completa 3 oleadas seguidas sin curarte", 7, 3, 70, 140),
        
        // Tier 3: Avanzado (oleadas 10-20)
        new Mision(13, "Exterminador", "Elimina 20 enemigos en una oleada", 0, 20, 80, 160),
        new Mision(14, "Golpe Perfecto", "Realiza 5 golpes críticos en una oleada", 4, 5, 90, 180),
        new Mision(15, "Archimago", "Elimina 3 elementales de fuego/hielo", 0, 3, 100, 200),
        new Mision(16, "Señor de la Guerra", "Alcanza la oleada 25", 1, 25, 150, 300),
        new Mision(17, "Riqueza", "Acumula 500 monedas en una oleada", 3, 500, 120, 240),
        new Mision(18, "Pacifista", "Completa una oleada solo con dash/ataque giratorio", 8, 1, 100, 200),
        
        // Tier 4: Experto (oleadas 20+)
        new Mision(19, "Leyenda", "Alcanza la oleada 50", 1, 50, 300, 500),
        new Mision(20, "Apocalipsis", "Inflige 25000 de daño en una oleada", 5, 25000, 200, 400),
        new Mision(21, "Coleccionista", "Consigue todos los talentos Tier 1", 9, 4, 200, 400),
        new Mision(22, "Maestro de Todo", "Llega a oleada 30 con todos los talentos Tier 2", 9, 8, 250, 500),
        new Mision(23, "Dios de la Muerte", "Elimina 100 enemigos en una oleada", 0, 100, 500, 1000),
    };

    // Guardado diferido: evita escribir/fsync en disco en medio del combate.
    // Los cambios se agrupan y se vuelcan ~400 ms después; al cerrar la JVM se
    // fuerza el volcado de cualquier cambio pendiente.
    private static boolean guardadoPendiente = false;
    private static boolean flushProgramado = false;
    private static final java.util.concurrent.ScheduledExecutorService PROGRAMADOR =
        java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "GuardadoProgresion");
            t.setDaemon(true);
            return t;
        });

    // Inicialización: cargar al inicio
    static {
        cargar();
        Runtime.getRuntime().addShutdownHook(new Thread(ProgresionSistema::volcar, "VolcadoProgresion"));
    }

    // ==================== MISIONES ====================

    /** Obtiene la misión actual (o asigna una nueva aleatoria si no hay). */
    public static Mision obtenerMisionActual() {
        if (misionActual < 0 || misionActual >= MISIONES.length) {
            misionActual = new Random().nextInt(MISIONES.length);
            misionProgreso = 0;
            misionCompletada = false;
        }
        return MISIONES[misionActual];
    }

    /** Reinicia la misión para la siguiente oleada. */
    public static void nuevaMisionOleada() {
        Mision actual = obtenerMisionActual();
        // 50% chance de mantener, 50% de cambiar
        if (new Random().nextBoolean()) {
            int nueva;
            do {
                nueva = new Random().nextInt(MISIONES.length);
            } while (nueva == misionActual);
            misionActual = nueva;
        }
        misionProgreso = 0;
        misionCompletada = false;
        guardar();
    }

    /** Avanza progreso de la misión actual según tipo. */
    public static void progresarMision(int tipo, int cantidad) {
        if (misionCompletada || misionActual < 0) return;
        Mision m = MISIONES[misionActual];
        if (m.tipo == tipo) {
            misionProgreso += cantidad;
            if (misionProgreso >= m.objetivo) {
                completarMision();
            }
            guardar();
        }
    }

    /** Marca misión como completada y otorga recompensa. */
    public static void completarMision() {
        if (misionCompletada) return;
        Mision m = MISIONES[misionActual];
        misionCompletada = true;
        // Recompensas se aplican externamente (en EstadoJugando)
        System.out.println("¡Misión completada: " + m.nombre + "! +" + m.recompensaMonedas + " monedas, +" + m.recompensaXP + " XP");
        guardar();
    }

    public static boolean misionEstaCompletada() { return misionCompletada; }
    public static int getMisionProgreso() { return misionProgreso; }
    public static int getMisionObjetivo() { return MISIONES[misionActual].objetivo; }

    // ==================== LOGROS ====================

    public static void verificarLogros() {
        // Eliminar enemigos
        if (enemigosEliminadosTotal >= Logro.CAZADOR_NOVATO.objetivo) Logro.desbloquear(Logro.CAZADOR_NOVATO);
        if (enemigosEliminadosTotal >= Logro.CAZADOR_VETERANO.objetivo) Logro.desbloquear(Logro.CAZADOR_VETERANO);
        if (enemigosEliminadosTotal >= Logro.CAZADOR_LEYENDA.objetivo) Logro.desbloquear(Logro.CAZADOR_LEYENDA);

        // Oleadas
        if (oleadaMaxima >= Logro.SOBREVIVIENTE.objetivo) Logro.desbloquear(Logro.SOBREVIVIENTE);
        if (oleadaMaxima >= Logro.VETERANO_DE_GUERRA.objetivo) Logro.desbloquear(Logro.VETERANO_DE_GUERRA);
        if (oleadaMaxima >= Logro.MAESTRO_DEL_TIEMPO.objetivo) Logro.desbloquear(Logro.MAESTRO_DEL_TIEMPO);

        // Monedas
        if (monedasGanadasTotal >= Logro.RECOLECTOR.objetivo) Logro.desbloquear(Logro.RECOLECTOR);
        if (monedasGanadasTotal >= Logro.MILLONARIO.objetivo) Logro.desbloquear(Logro.MILLONARIO);

        // Jefes
        if (jefesEliminadosTotal >= Logro.MATAR_JEFE.objetivo) Logro.desbloquear(Logro.MATAR_JEFE);
        if (jefesEliminadosTotal >= Logro.MATAR_10_JEFES.objetivo) Logro.desbloquear(Logro.MATAR_10_JEFES);

        // Sobrevivencia sin daño
        if (oleadaMaxima >= Logro.INVENCIBLE_25.objetivo) {
            // SIN_RAYO_25 se verifica específicamente en alCompletarOleada (requiere oleada 25 sin daño)
        }

        guardar();
    }

    public static void sumarJefeEliminado() {
        jefesEliminadosTotal++;
        verificarLogros();
    }

    public static void sumarEnemigoEliminado() {
        enemigosEliminadosTotal++;
        // Primera sangre se desbloquea al primer enemigo
        if (enemigosEliminadosTotal == 1) Logro.desbloquear(Logro.PRIMERA_SANGRE);
    }

    public static void sumarDañoInfligido(int cantidad) {
        dañoInfligidoTotal += cantidad;
        // Verificar logro Destructor (5000 daño en una oleada se verifica en Nivel)
    }

    public static void sumarDañoRecibido(int cantidad) {
        dañoRecibidoTotal += cantidad;
        // TANK achievement removed, using MAESTRO_CRITICO instead
        if (dañoRecibidoTotal >= Logro.MAESTRO_CRITICO.objetivo) Logro.desbloquear(Logro.MAESTRO_CRITICO);
    }

    public static void sumarMonedas(int cantidad) {
        monedasGanadasTotal += cantidad;
        verificarLogros();
    }

    public static void sumarXP(int cantidad) {
        xpGanadaTotal += cantidad;
    }

    public static void actualizarOleadaMaxima(int oleada) {
        if (oleada > oleadaMaxima) {
            oleadaMaxima = oleada;
            verificarLogros();
        }
    }

    public static void registrarCritico() {
        // Se llama desde Jugador al hacer crítico
        criticosTotales++;
        if (criticosTotales >= Logro.MAESTRO_CRITICO.objetivo) Logro.desbloquear(Logro.MAESTRO_CRITICO);
        // ASESINO_SILENCIOSO merged into MAESTRO_CRITICO
        if (criticosTotales >= Logro.MAESTRO_CRITICO.objetivo * 20) Logro.desbloquear(Logro.MAESTRO_CRITICO);
        progresarMision(4, 1); // Tipo 4 = golpes críticos
        guardar();
    }

    public static long getCriticosTotales() { return criticosTotales; }
    public static long getJefesEliminadosTotal() { return jefesEliminadosTotal; }
    public static long getEnemigosEliminadosTotal() { return enemigosEliminadosTotal; }
    public static long getDañoInfligidoTotal() { return dañoInfligidoTotal; }

    /** Registra daño recibido por el jugador en la oleada actual. */
    public static void registrarDanoRecibidoEnOleada(int cantidad) {
        if (cantidad <= 0) return;
        recibioDanoEnOleada = true;
        sumarDañoRecibido(cantidad);
        guardar();
    }

    /** Limpia la marca de daño recibido (inicio de partida). */
    public static void reiniciarDanoOleada() {
        recibioDanoEnOleada = false;
    }

    /**
     * Se llama al completar una oleada: progresa la misión de oleada, la de
     * "sin rasguños" si no hubo daño y desbloquea el logro Invencible al superar
     * la oleada 5 sin daño.
     */
    public static void alCompletarOleada(int oleada) {
        progresarMision(1, 1); // Tipo 1 = alcanzar oleada
        if (!recibioDanoEnOleada) {
            progresarMision(2, 1); // Tipo 2 = sin recibir daño
            if (oleada >= Logro.INVENCIBLE_5.objetivo) {
                Logro.desbloquear(Logro.INVENCIBLE_5);
            }
            if (oleada >= Logro.INVENCIBLE_10.objetivo) {
                Logro.desbloquear(Logro.INVENCIBLE_10);
            }
            if (oleada >= Logro.INVENCIBLE_25.objetivo) {
                Logro.desbloquear(Logro.INVENCIBLE_25);
            }
            if (oleada >= Logro.INVENCIBLE_50.objetivo) {
                Logro.desbloquear(Logro.INVENCIBLE_50);
            }
        }
        recibioDanoEnOleada = false;
        guardar();
    }

    // ==================== TALENTOS ====================

    /** Obtiene el nivel actual de un talento (0-5). */
    public static int getNivelTalento(int index) {
        if (index >= 0 && index < talentos.length) return talentos[index];
        return 0;
    }

    /** Sube un nivel de talento si hay puntos suficientes. Devuelve true si subió. */
    public static boolean subirTalento(int index, int puntosDisponibles) {
        if (index < 0 || index >= talentos.length) return false;
        if (talentos[index] >= MAX_NIVEL_TALENTO) return false;
        int coste = COSTES_TALENTOS_BASE[index] * (talentos[index] + 1);
        if (puntosDisponibles < coste) return false;
        talentos[index]++;
        guardar();
        return true;
    }

    /** Obtiene el coste para subir un talento. */
    public static int getCosteTalento(int index) {
        if (index < 0 || index >= talentos.length) return Integer.MAX_VALUE;
        if (talentos[index] >= MAX_NIVEL_TALENTO) return 0;
        return COSTES_TALENTOS_BASE[index] * (talentos[index] + 1);
    }

    /** Aplica efectos de talentos al jugador al iniciar/spawnear. */
    public static void aplicarTalentosAJugador(entidades.Jugador jugador) {
        // Talento 0: Regeneración (se maneja en Jugador.actualizar)
        // Talento 1: Crítico
        if (talentos[1] > 0) {
            double bonusProb = talentos[1] * 0.05; // +5% por nivel
            int bonusMult = talentos[1] / 2; // +0.25x por 2 niveles (aprox)
            jugador.setBonusCritico(bonusProb, bonusMult);
        }
        // Talento 2: Dash
        if (talentos[2] > 0) {
            int reduccionCooldown = talentos[2] * 12; // -12 frames (0.2s) por nivel
            double bonusDistancia = talentos[2] * 0.1; // +10% distancia
            jugador.setBonusDash(reduccionCooldown, bonusDistancia);
        }
        // Talento 3: Aura de oro (se aplica en Nivel al dropear)
        // Talento 4: Resistencia
        if (talentos[4] > 0) {
            double reduccionDaño = talentos[4] * 0.05; // -5% por nivel
            int armadura = talentos[4]; // +1 armadura por nivel
            jugador.setResistencia(reduccionDaño, armadura);
        }
        // Talento 5: Reflejos Felinos - velocidad de movimiento
        if (talentos[5] > 0) {
            jugador.setBonusVelocidad(talentos[5] * 0.1); // +0.1 por nivel (10% al nivel 5)
        }
        // Talento 6: Golpe Demoledor - daño de ataque
        if (talentos[6] > 0) {
            jugador.setBonoDaño(talentos[6] * 2); // +2 daño por nivel (10 al nivel 5)
        }
        // Talento 7: Vida Extra - vida máxima
        if (talentos[7] > 0) {
            jugador.setVidaExtra(talentos[7] * 20); // +20 vida por nivel (100 al nivel 5)
        }
        
        // === NUEVOS TALENTOS (Tier 3-4) ===
        // Talento 8: Sangre Fría - Invencibilidad extra al recibir daño
        if (talentos[8] > 0) {
            jugador.setSangreFriaNivel(talentos[8]);
        }
        // Talento 9: Vampiro - Robo de vida
        if (talentos[9] > 0) {
            jugador.setVampiroNivel(talentos[9]);
        }
        // Talento 10: Caminante - Inmune a terreno dañino
        if (talentos[10] > 0) {
            jugador.setCaminanteNivel(talentos[10]);
        }
        // Talento 11: Sexta Sensación - Detección
        if (talentos[11] > 0) {
            jugador.setSextaSensacionNivel(talentos[11]);
        }
        // Talento 12: Furia Berserker - Más daño con poca vida
        if (talentos[12] > 0) {
            jugador.setFuriaBerserkerNivel(talentos[12]);
        }
        // Talento 13: Eco del Vacío - Ataques atraviesan
        if (talentos[13] > 0) {
            jugador.setEcoVacioNivel(talentos[13]);
        }
        // Talento 14: Bendición Divina - Curación + Auto-revive (máx 3)
        if (talentos[14] > 0) {
            jugador.setBendicionDivinaNivel(talentos[14]);
        }
        // Talento 15: Avatar del Caos - Forma caos al morir (máx 1)
        if (talentos[15] > 0) {
            jugador.setAvatarCaosNivel(talentos[15]);
        }
    }

    public static int[] getTalentos() { return Arrays.copyOf(talentos, talentos.length); }
    public static int getLogrosDesbloqueados() { return logrosDesbloqueados; }

    // ==================== PERSISTENCIA ====================

    /**
     * Marca la progresión como modificada y programa un guardado diferido.
     * Múltiples llamadas seguidas (combate, recompensas, oleadas) se agrupan en
     * una sola escritura en disco, evitando fsync en el hilo de actualización.
     */
    public static synchronized void guardar() {
        guardadoPendiente = true;
        if (flushProgramado) return;
        flushProgramado = true;
        try {
            PROGRAMADOR.schedule(() -> {
                synchronized (ProgresionSistema.class) {
                    flushProgramado = false;
                    if (guardadoPendiente) {
                        escribirAhora();
                    }
                }
            }, 400, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            flushProgramado = false;
            escribirAhora();
        }
    }

    /** Fuerza el guardado inmediato si hay cambios pendientes (cierre, momentos críticos). */
    public static synchronized void volcar() {
        if (guardadoPendiente) {
            escribirAhora();
        }
    }

    private static void escribirAhora() {
        Properties props = new Properties();
        // Talentos como string "0,1,0,2,0"
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < talentos.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(talentos[i]);
        }
        props.setProperty(KEY_TALENTOS, sb.toString());
        props.setProperty(KEY_LOGROS_DESBLOQUEADOS, String.valueOf(logrosDesbloqueados));
        props.setProperty(KEY_MISION_ACTUAL, String.valueOf(misionActual));
        props.setProperty(KEY_MISION_PROGRESO, String.valueOf(misionProgreso));
        props.setProperty(KEY_MISION_COMPLETADA, String.valueOf(misionCompletada));
        props.setProperty(KEY_OLEADA_MAXIMA, String.valueOf(oleadaMaxima));
        props.setProperty(KEY_ENEMIGOS_ELIMINADOS_TOTAL, String.valueOf(enemigosEliminadosTotal));
        props.setProperty(KEY_DAÑO_INFLIGIDO_TOTAL, String.valueOf(dañoInfligidoTotal));
        props.setProperty(KEY_DAÑO_RECIBIDO_TOTAL, String.valueOf(dañoRecibidoTotal));
        props.setProperty(KEY_MONEDAS_GANADAS_TOTAL, String.valueOf(monedasGanadasTotal));
        props.setProperty(KEY_XP_GANADA_TOTAL, String.valueOf(xpGanadaTotal));
        props.setProperty(KEY_CRITICOS_TOTAL, String.valueOf(criticosTotales));
        props.setProperty(KEY_JEFES_ELIMINADOS_TOTAL, String.valueOf(jefesEliminadosTotal));

        File destino = new File(ARCHIVO);
        File temporal = new File(ARCHIVO + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(temporal)) {
            props.store(fos, "Dungeons & Raids - Progresión");
            fos.flush();
            fos.getFD().sync();
        } catch (IOException e) {
            System.err.println("No se pudo guardar progresión temporal: " + e.getMessage());
            temporal.delete();
            return;
        }
        try {
            java.nio.file.Files.move(temporal.toPath(), destino.toPath(),
                java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            guardadoPendiente = false;
        } catch (IOException e) {
            System.err.println("No se pudo finalizar guardado de progresión: " + e.getMessage());
            temporal.delete();
        }
    }

    public static synchronized void cargar() {
        File archivo = new File(ARCHIVO);
        if (!archivo.exists()) {
            System.out.println("No hay archivo de progresión. Iniciando nuevo.");
            return;
        }
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(ARCHIVO)) {
            props.load(fis);
        } catch (IOException e) {
            System.err.println("No se pudo leer progresión: " + e.getMessage());
            return;
        }
        try {
            // Talentos
            String talentosStr = props.getProperty(KEY_TALENTOS, "0,0,0,0,0,0,0,0");
            String[] partes = talentosStr.split(",");
            for (int i = 0; i < Math.min(partes.length, talentos.length); i++) {
                talentos[i] = Math.max(0, Math.min(MAX_NIVEL_TALENTO, Integer.parseInt(partes[i])));
            }
            logrosDesbloqueados = Integer.parseInt(props.getProperty(KEY_LOGROS_DESBLOQUEADOS, "0"));
            misionActual = Integer.parseInt(props.getProperty(KEY_MISION_ACTUAL, "-1"));
            misionProgreso = Integer.parseInt(props.getProperty(KEY_MISION_PROGRESO, "0"));
            misionCompletada = Boolean.parseBoolean(props.getProperty(KEY_MISION_COMPLETADA, "false"));
            oleadaMaxima = Integer.parseInt(props.getProperty(KEY_OLEADA_MAXIMA, "0"));
            enemigosEliminadosTotal = Long.parseLong(props.getProperty(KEY_ENEMIGOS_ELIMINADOS_TOTAL, "0"));
            dañoInfligidoTotal = Long.parseLong(props.getProperty(KEY_DAÑO_INFLIGIDO_TOTAL, "0"));
            dañoRecibidoTotal = Long.parseLong(props.getProperty(KEY_DAÑO_RECIBIDO_TOTAL, "0"));
            monedasGanadasTotal = Long.parseLong(props.getProperty(KEY_MONEDAS_GANADAS_TOTAL, "0"));
            xpGanadaTotal = Long.parseLong(props.getProperty(KEY_XP_GANADA_TOTAL, "0"));
            criticosTotales = Long.parseLong(props.getProperty(KEY_CRITICOS_TOTAL, "0"));
            jefesEliminadosTotal = Long.parseLong(props.getProperty(KEY_JEFES_ELIMINADOS_TOTAL, "0"));
            System.out.println("Progresión cargada: talentos=" + Arrays.toString(talentos) + ", oleadaMax=" + oleadaMaxima);
        } catch (NumberFormatException e) {
            System.err.println("Archivo de progresión corrupto: " + e.getMessage());
        }
    }

    public static void reiniciar() {
        Arrays.fill(talentos, 0);
        logrosDesbloqueados = 0;
        misionActual = -1;
        misionProgreso = 0;
        misionCompletada = false;
        oleadaMaxima = 0;
        enemigosEliminadosTotal = 0;
        dañoInfligidoTotal = 0;
        dañoRecibidoTotal = 0;
        monedasGanadasTotal = 0;
        xpGanadaTotal = 0;
        criticosTotales = 0;
        jefesEliminadosTotal = 0;
        recibioDanoEnOleada = false;
        guardar();
    }
}
