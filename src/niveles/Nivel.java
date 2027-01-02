package niveles;

import entidades.Entidad;
import entidades.Enemigo;
import entidades.EmisorParticulas;
import entidades.Jugador;
import entidades.Moneda;
import entidades.OrbeXP;
import entidades.Proyectil;
import entidades.PowerUp;
import entidades.Cofre;
import entidades.Puerta;
import entidades.Interruptor;
import entidades.ObjetoInteractivo;
import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import graficos.HojaSprites;
import graficos.Luz;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import progresion.ProgresionSistema;

public class Nivel {
    public static final int LADO_TILE = 32;

    // Tipos de tiles
    public static final int TILE_VACIO = 0;
    public static final int TILE_CESPED = 1;
    public static final int TILE_AGUA = 2;
    public static final int TILE_PIEDRA = 3;
    public static final int TILE_ARBOL = 4;
    public static final int TILE_MURO = 5;
    public static final int TILE_LAVA = 6;
    public static final int TILE_ARBUSTO = 7; // Decorativo, no sólido
    public static final int TILE_ARENA = 8;   // Desierto - solo visual
    public static final int TILE_LAVA_DAÑO = 9; // Lava que daña al jugador
    public static final int TILE_HIELO = 10;  // Hielo - resbaladizo
    public static final int TILE_BOSQUE = 11; // Suelo de bosque - solo visual
    public static final int TILE_PANTANO = 12; // Pantano - movimiento lento
    public static final int TILE_CRISTAL = 13; // Cristal - brilla, daño leve
    public static final int TILE_NIEBLA = 14;  // Niebla - visual
    
    // === NUEVOS TILES PARA BIOMA ===
    public static final int TILE_CORRUPTO = 15;   // Tierra corrupta - daño veneno
    public static final int TILE_SAGRADO = 16;    // Suelo sagrado - cura
    public static final int TILE_CUEVA = 17;      // Cueva profunda - oscuridad
    public static final int TILE_JARDIN = 18;     // Jardín encantado - flores

    private int ancho, alto;
    private int[] tiles;
    private List<Entidad> entidades;
    private List<Enemigo> enemigos;
    private List<Proyectil> proyectiles;
    private Jugador jugador;
    private List<ObjetoInteractivo> objetosInteractivos;
    private Random random;

    // Emisor de partículas para enemigos
    private EmisorParticulas emisorParticulas;

    // Contador de oleadas
    private int oleadaActual = 1;
    private int enemigosMaximosOleada = 5;
    private int tickSpawn = 0;
    private final int TICKS_ENTRE_SPAWN = 120; // 2 segundos a 60 FPS (base)
    private int ticksEntreSpawnEfectivo = TICKS_ENTRE_SPAWN; // se reduce con la oleada
    private boolean oleadaActiva = false;
    private boolean jefeGeneradoOleada = false;
    // Gap/respiro entre oleadas (diseño: el espacio entre oleadas no es tiempo muerto)
    private int tickGapEntreOleadas = 0;
    private final int TICKS_GAP_ENTRE_OLEADAS = 180; // 3 segundos de respiro
    // Enemigos eliminados en la oleada actual (para kill streak y estadísticas)
    private int enemigosEliminadosOleada = 0;

    // Spawn de power-ups (aparecen aleatoriamente)
    private int tickSpawnPowerUp = 0;
    private final int TICKS_ENTRE_SPAWN_POWER_UP = 1800; // 30 segundos
    private final int MAX_POWER_UPS = 2;

    // Arbustos decorativos (posiciones en píxeles del mundo)
    private List<int[]> arbustos;
    private int[] arbolVariantesMap; // Variante de árbol por tile (0-3)

    // Biomas (regiones rectangulares del mapa con diferentes tipos de suelo)
    private List<int[]> biomas; // [x, y, w, h, tipoBioma] en tiles
    public static final int BIOMA_CESPED = 0;
    public static final int BIOMA_ARENA = 1;
    public static final int BIOMA_LAVA = 2;
    public static final int BIOMA_HIELO = 3;
    public static final int BIOMA_BOSQUE = 4;
    public static final int BIOMA_PANTANO = 5;  // Agua estancada, movimiento lento
    public static final int BIOMA_CRISTAL = 6;  // Suelo brillante, púrpura
    public static final int BIOMA_NIEBLA = 7;   // Niebla, reduce visibilidad
    
    // === NUEVOS BIOMA ===
    public static final int BIOMA_CORRUPTO = 8;   // Tierra corrupta, daño por veneno, enemigos élite
    public static final int BIOMA_SAGRADO = 9;    // Valle sagrado, cura al jugador, menos enemigos
    public static final int BIOMA_CUEVA = 10;     // Cuevas profundas, oscuridad, enemigos sombríos
    public static final int BIOMA_JARDIN = 11;    // Jardín encantado, flores, XP extra

    // Antorchas de iluminación dinámica (posición en píxeles del mundo)
    private List<int[]> antorchas;

    // Sprites para tiles
    private Sprite spriteCesped;
    private Sprite spriteAgua;
    private Sprite spritePiedra;
    private Sprite spriteArbolTronco; // Solo tronco para tile base
    private Sprite[] spriteArbolTroncoVariantes; // Troncos por variante
    private Sprite spriteArbol; // Árbol completo (compatibilidad)
    private Sprite[] spriteArbolVariantes; // Copas completas por variante
    private Sprite spriteArbusto; // Decorativo
    private Sprite[] spriteArbustoVariantes;
    private Sprite spriteMuro;
    private Sprite spriteLava;
    
    // === NUEVOS SPRITES PARA BIOMA ===
    private Sprite spriteCorrupto;
    private Sprite spriteSagrado;
    private Sprite spriteCueva;
    private Sprite spriteJardin;

    public Nivel(int ancho, int alto, Jugador jugador) {
        this.ancho = ancho;
        this.alto = alto;
        this.jugador = jugador;
        this.tiles = new int[ancho * alto];
        this.entidades = new ArrayList<>();
        this.enemigos = new ArrayList<>();
        this.proyectiles = new ArrayList<>();
        this.arbustos = new ArrayList<>();
        this.biomas = new ArrayList<>();
        this.antorchas = new ArrayList<>();
        this.objetosInteractivos = new ArrayList<>();
        this.random = new Random();

        cargarSprites();
        generarNivel();
        generarBiomas();
        iniciarOleada(1);
        generarObjetosInteractivos();
    }

    public void setEmisorParticulas(EmisorParticulas emisor) {
        this.emisorParticulas = emisor;
    }

    private void cargarSprites() {
        spriteCesped = Sprite.cespedProgramatico;
        spriteAgua = Sprite.agua;
        spritePiedra = Sprite.piedra;
        spriteArbolTronco = Sprite.arbolTronco; // Solo tronco para tile base
        spriteArbolTroncoVariantes = Sprite.arbolTroncoVariantes; // Troncos por variante
        spriteArbol = Sprite.arbol; // Árbol completo (para compatibilidad)
        spriteArbolVariantes = Sprite.arbolVariantes; // Copas completas por variante
        spriteArbusto = Sprite.arbusto;
        spriteArbustoVariantes = Sprite.arbustoVariantes;
        spriteMuro = Sprite.muro;
        spriteLava = Sprite.lavaTile != null ? Sprite.lavaTile : Sprite.agua;
        
        // === NUEVOS SPRITES PARA BIOMA ===
        spriteCorrupto = Sprite.corruptoSuelo != null ? Sprite.corruptoSuelo : Sprite.pantanoSuelo;
        spriteSagrado = Sprite.sagradoSuelo != null ? Sprite.sagradoSuelo : Sprite.bosqueSuelo;
        spriteCueva = Sprite.cuevaSuelo != null ? Sprite.cuevaSuelo : Sprite.nieblaSuelo;
        spriteJardin = Sprite.jardinSuelo != null ? Sprite.jardinSuelo : Sprite.bosqueSuelo;
    }

    /**
     * Genera el nivel usando hash determinista para césped variado
     * y colocación controlada de obstáculos.
     */
    private void generarNivel() {
        // 1. Rellenar todo con césped base (variedad determinista por hash)
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                tiles[x + y * ancho] = TILE_CESPED;
            }
        }

        // 2. Agua (lagos deterministas basados en posición)
        int numLagos = 12;
        for (int i = 0; i < numLagos; i++) {
            int cx = (int) Math.floorMod((long) i * 73856093, ancho);
            int cy = (int) Math.floorMod(((long) i * 19349663) >> 8, alto);
            int radio = 2 + (i % 3);
            for (int y = -radio; y <= radio; y++) {
                for (int x = -radio; x <= radio; x++) {
                    int tx = cx + x;
                    int ty = cy + y;
                    if (tx >= 0 && tx < ancho && ty >= 0 && ty < alto) {
                        if (x * x + y * y <= radio * radio && (x + y * 37) % 5 != 0) {
                            tiles[tx + ty * ancho] = TILE_AGUA;
                        }
                    }
                }
            }
        }

        // 3. Piedras dispersas determinísticamente
        for (int i = 0; i < 40; i++) {
            int x = (int) Math.floorMod((long) i * 93856091, ancho);
            int y = (int) Math.floorMod(((long) i * 59349661) >> 6, alto);
            if (tiles[x + y * ancho] == TILE_CESPED) {
                tiles[x + y * ancho] = TILE_PIEDRA;
            }
        }

        // 4. Árboles en grupos determinísticos con variantes
        // Usamos un array paralelo para guardar la variante de cada árbol
        arbolVariantesMap = new int[ancho * alto]; // 0=roble, 1=pino, 2=seco, 3=otoñal
        for (int i = 0; i < 25; i++) {
            int x = (int) Math.floorMod((long) i * 63856089, ancho);
            int y = (int) Math.floorMod(((long) i * 49349659) >> 5, alto);
            if (tiles[x + y * ancho] == TILE_CESPED) {
                tiles[x + y * ancho] = TILE_ARBOL;
                int variante = i % spriteArbolVariantes.length;
                arbolVariantesMap[x + y * ancho] = variante;
                if (x + 1 < ancho && tiles[x + 1 + y * ancho] == TILE_CESPED && i % 3 == 0) {
                    tiles[x + 1 + y * ancho] = TILE_ARBOL;
                    arbolVariantesMap[x + 1 + y * ancho] = (i + 1) % spriteArbolVariantes.length;
                }
            }
        }

        // 5. Bordes con muros
        for (int x = 0; x < ancho; x++) {
            tiles[x] = TILE_MURO;
            tiles[x + (alto - 1) * ancho] = TILE_MURO;
        }
        for (int y = 0; y < alto; y++) {
            tiles[y * ancho] = TILE_MURO;
            tiles[(ancho - 1) + y * ancho] = TILE_MURO;
        }

        // 6. Área segura grande en centro (radio 8 tiles)
        int cx = ancho / 2;
        int cy = alto / 2;
        int radioSeguro = 8;
        for (int y = -radioSeguro; y <= radioSeguro; y++) {
            for (int x = -radioSeguro; x <= radioSeguro; x++) {
                if (x * x + y * y <= radioSeguro * radioSeguro) {
                    int tx = cx + x;
                    int ty = cy + y;
                    if (tx >= 0 && tx < ancho && ty >= 0 && ty < alto) {
                        tiles[tx + ty * ancho] = TILE_CESPED;
                    }
                }
            }
        }

        // 7. Caminos desde el área segura hacia los bordes
        int caminoAncho = 2;
        for (int x = cx - radioSeguro - caminoAncho; x <= cx + radioSeguro + caminoAncho; x++) {
            if (x >= 0 && x < ancho && cy - radioSeguro - 1 >= 0) {
                tiles[x + (cy - radioSeguro - 1) * ancho] = TILE_CESPED;
            }
            if (x >= 0 && x < ancho && cy + radioSeguro + 1 < alto) {
                tiles[x + (cy + radioSeguro + 1) * ancho] = TILE_CESPED;
            }
        }
        for (int y = cy - radioSeguro; y <= cy + radioSeguro; y++) {
            if (y >= 0 && y < alto && cx - radioSeguro - 1 >= 0) {
                tiles[(cx - radioSeguro - 1) + y * ancho] = TILE_CESPED;
            }
            if (y >= 0 && y < alto && cx + radioSeguro + 1 < ancho) {
                tiles[(cx + radioSeguro + 1) + y * ancho] = TILE_CESPED;
            }
        }

        // 8. Arbustos decorativos con variantes
        // Formato: [x_px, y_px, variante] donde variante 0=verde, 1=florido, 2=seco, 3=bayas
        for (int i = 0; i < 45; i++) {
            int tx = (int) Math.floorMod((long) i * 43856097, ancho);
            int ty = (int) Math.floorMod(((long) i * 31349671) >> 7, alto);
            // Solo en césped, no en agua/piedra/árbol/muro, y no demasiado cerca del centro
            if (tiles[tx + ty * ancho] == TILE_CESPED) {
                int dx = tx - cx;
                int dy = ty - cy;
                if (dx * dx + dy * dy > 36) { // Fuera del área segura central
                    int variante = i % 4;
                    arbustos.add(new int[]{tx * LADO_TILE, ty * LADO_TILE, variante});
                }
            }
        }

        // 9. Antorchas de iluminación dinámica (colocadas en muros y esquinas del mapa)
        for (int i = 0; i < 12; i++) {
            int tx = (int) Math.floorMod((long) i * 93856091, ancho);
            int ty = (int) Math.floorMod(((long) i * 59349661) >> 6, alto);
            // Colocar antorchas en muros del borde o en posiciones estratégicas
            boolean enMuro = tiles[tx + ty * ancho] == TILE_MURO;
            boolean enEsquina = (tx < 5 || tx >= ancho - 5 || ty < 5 || ty >= alto - 5);
            boolean lejosCentro = Math.abs(tx - cx) > 10 || Math.abs(ty - cy) > 10;
            if ((enMuro || enEsquina) && lejosCentro) {
                antorchas.add(new int[]{tx * LADO_TILE + 16, ty * LADO_TILE + 16});
            }
        }
        // Si no se generaron suficientes antorchas, agregar algunas en el borde del mapa
        while (antorchas.size() < 6) {
            int lado = random.nextInt(4);
            int tx, ty;
            if (lado == 0) { tx = 2; ty = random.nextInt(alto); }
            else if (lado == 1) { tx = ancho - 3; ty = random.nextInt(alto); }
            else if (lado == 2) { tx = random.nextInt(ancho); ty = 2; }
            else { tx = random.nextInt(ancho); ty = alto - 3; }
            antorchas.add(new int[]{tx * LADO_TILE + 16, ty * LADO_TILE + 16});
        }
    }

    /**
     * Genera regiones de bioma en el mapa (desierto, lava, hielo, bosque).
     * Cada bioma es un área rectangular donde los tiles cambian de tipo.
     * El área segura central no se ve afectada.
     */
    private void generarBiomas() {
        int cx = ancho / 2;
        int cy = alto / 2;
        int radioSeguro = 10;

        // Bioma 1: Desierto (arena) - área grande en la parte inferior derecha
        aplicarBioma(cx + 12, cy + 12, 20, 15, BIOMA_ARENA, cx, cy, radioSeguro);

        // Bioma 2: Lava - área pequeña en la parte superior izquierda
        aplicarBioma(cx - 18, cy - 18, 8, 6, BIOMA_LAVA, cx, cy, radioSeguro);

        // Bioma 3: Hielo - área pequeña en la parte superior derecha
        aplicarBioma(cx + 12, cy - 18, 8, 6, BIOMA_HIELO, cx, cy, radioSeguro);

        // Bioma 4: Bosque - área grande en la parte inferior izquierda
        aplicarBioma(cx - 18, cy + 12, 20, 15, BIOMA_BOSQUE, cx, cy, radioSeguro);

        // Bioma 5: Pantano - área media en la parte superior central
        aplicarBioma(cx - 10, cy - 12, 12, 10, BIOMA_PANTANO, cx, cy, radioSeguro);

        // Bioma 6: Cristal - área pequeña en la parte inferior central
        aplicarBioma(cx - 6, cy + 18, 10, 8, BIOMA_CRISTAL, cx, cy, radioSeguro);

        // Bioma 7: Niebla - área mediana en la parte central derecha
        aplicarBioma(cx + 10, cy - 6, 10, 12, BIOMA_NIEBLA, cx, cy, radioSeguro);

        // === NUEVOS BIOMA ===
        // Bioma 8: Tierra Corrupta (púrpura) - esquina superior derecha lejana
        aplicarBioma(cx + 20, cy - 20, 12, 12, BIOMA_CORRUPTO, cx, cy, radioSeguro);

        // Bioma 9: Valle Sagrado (dorado/curativo) - esquina inferior izquierda lejana
        aplicarBioma(cx - 22, cy + 20, 12, 10, BIOMA_SAGRADO, cx, cy, radioSeguro);

        // Bioma 10: Cuevas Profundas (gris oscuro) - centro-izquierda
        aplicarBioma(cx - 20, cy, 8, 12, BIOMA_CUEVA, cx, cy, radioSeguro);

        // Bioma 11: Jardín Encantado (flores/brillo) - centro-derecha
        aplicarBioma(cx + 18, cy + 2, 10, 8, BIOMA_JARDIN, cx, cy, radioSeguro);
    }

    /**
     * Aplica un tipo de bioma a una región rectangular, evitando el área segura central.
     */
    private void aplicarBioma(int startX, int startY, int w, int h, int tipoBioma, int cx, int cy, int radioSeguro) {
        for (int y = startY; y < startY + h; y++) {
            for (int x = startX; x < startX + w; x++) {
                if (x < 0 || x >= ancho || y < 0 || y >= alto) continue;
                // No afectar el área segura central
                int dx = x - cx;
                int dy = y - cy;
                if (dx * dx + dy * dy <= radioSeguro * radioSeguro) continue;

                int tileActual = tiles[x + y * ancho];
                // No reemplazar muros ni agua con biomas
                if (tileActual == TILE_MURO || tileActual == TILE_AGUA) continue;

                switch (tipoBioma) {
                    case BIOMA_ARENA:
                        tiles[x + y * ancho] = TILE_ARENA;
                        break;
                    case BIOMA_LAVA:
                        tiles[x + y * ancho] = TILE_LAVA_DAÑO;
                        break;
                    case BIOMA_HIELO:
                        tiles[x + y * ancho] = TILE_HIELO;
                        break;
                    case BIOMA_BOSQUE:
                        tiles[x + y * ancho] = TILE_BOSQUE;
                        break;
                    case BIOMA_PANTANO:
                        tiles[x + y * ancho] = TILE_PANTANO;
                        break;
                    case BIOMA_CRISTAL:
                        tiles[x + y * ancho] = TILE_CRISTAL;
                        break;
                    case BIOMA_NIEBLA:
                        tiles[x + y * ancho] = TILE_NIEBLA;
                        break;
                    // === NUEVOS BIOMA ===
                    case BIOMA_CORRUPTO:
                        tiles[x + y * ancho] = TILE_CORRUPTO;
                        break;
                    case BIOMA_SAGRADO:
                        tiles[x + y * ancho] = TILE_SAGRADO;
                        break;
                    case BIOMA_CUEVA:
                        tiles[x + y * ancho] = TILE_CUEVA;
                        break;
                    case BIOMA_JARDIN:
                        tiles[x + y * ancho] = TILE_JARDIN;
                        break;
                }
            }
        }
        // Registrar el bioma para renderizado
        biomas.add(new int[]{startX, startY, w, h, tipoBioma});
    }

    /**
     * Inicia una nueva oleada de enemigos.
     */
    public void iniciarOleada(int numeroOleada) {
        this.oleadaActual = numeroOleada;
        // Curva de dificultad: escala salud, daño, spawn rate y enemy mix juntos
        // (no solo salud, que es el error más común en rampas de dificultad)
        if (numeroOleada % 5 == 0) {
            this.enemigosMaximosOleada = 2 + numeroOleada; // Jefe + algunos séquitos
            System.out.println("=== OLEADA " + oleadaActual + " - ¡JEFE A LA VISTA! ===");
        } else {
            // Crecimiento más agresivo en oleadas altas
            this.enemigosMaximosOleada = 4 + numeroOleada * 3 + Math.max(0, (numeroOleada - 5) * 2);
            System.out.println("=== OLEADA " + oleadaActual + " INICIADA ===");
        }
        this.tickSpawn = 0;
        this.jefeGeneradoOleada = false;
        this.oleadaActiva = true;
        this.enemigosEliminadosOleada = 0; // Reset contador de la oleada

        // Spawn más rápido en oleadas posteriores (mínimo 30 ticks = 0.5s)
        int spawnReduccion = Math.min(numeroOleada * 8, 90);
        this.ticksEntreSpawnEfectivo = Math.max(30, TICKS_ENTRE_SPAWN - spawnReduccion);
    }

    /**
     * Actualiza el nivel: entidades, colisiones, spawn de oleadas.
     */
    private int tickDañoLava = 0;
    private static final int INTERVALO_DAÑO_LAVA = 30; // 0.5 s a 60 FPS

    public void actualizar() {
        // --- Spawn de enemigos por oleada ---
        if (oleadaActiva && enemigos.size() < enemigosMaximosOleada) {
            tickSpawn++;
            if (tickSpawn >= ticksEntreSpawnEfectivo) {
                tickSpawn = 0;
                spawnEnemigoOleada();
                if (enemigos.size() >= enemigosMaximosOleada) {
                    ProgresionSistema.alCompletarOleada(oleadaActual);
                    oleadaActiva = false;
                    // Iniciar gap/respiro antes de la siguiente oleada
                    tickGapEntreOleadas = TICKS_GAP_ENTRE_OLEADAS;
                    System.out.println("Oleada " + oleadaActual + " completa. Respiro antes de la siguiente.");
                }
            }
        }

        // Gap/respiro entre oleadas: no spawnear durante este tiempo
        if (tickGapEntreOleadas > 0) {
            tickGapEntreOleadas--;
            if (tickGapEntreOleadas == 0 && enemigos.isEmpty()) {
                iniciarOleada(oleadaActual + 1);
            }
        }

        // Si no hay enemigos, no hay oleada activa y no hay gap, iniciar siguiente
        if (!oleadaActiva && enemigos.isEmpty() && tickGapEntreOleadas == 0) {
            iniciarOleada(oleadaActual + 1);
        }

        // --- Spawn de power-ups aleatorios ---
        tickSpawnPowerUp++;
        if (tickSpawnPowerUp >= TICKS_ENTRE_SPAWN_POWER_UP) {
            tickSpawnPowerUp = 0;
            int powerUpsActivos = 0;
            for (Entidad e : entidades) {
                if (e instanceof PowerUp) powerUpsActivos++;
            }
            if (powerUpsActivos < MAX_POWER_UPS) {
                spawnPowerUp();
            }
        }

        // --- Actualizar entidades ---
        for (int i = entidades.size() - 1; i >= 0; i--) {
            Entidad e = entidades.get(i);
            if (e.estaEliminado()) {
                entidades.remove(i);
                if (e instanceof Enemigo) {
                    Enemigo enemigo = (Enemigo) e;
                    enemigos.remove(enemigo);
                    enemigosEliminadosOleada++; // Contador para kill streak
                    // Progresión: enemigo eliminado
                    ProgresionSistema.sumarEnemigoEliminado();
                    ProgresionSistema.progresarMision(0, 1); // Tipo 0 = eliminar enemigos
                    // Progresión por tipo específico
                    if (enemigo.getTipo() == Enemigo.TipoEnemigo.EXPLOSIVO) {
                        ProgresionSistema.progresarMision(0, 1); // Cuenta para misión de explosivos
                    } else if (enemigo.getTipo() == Enemigo.TipoEnemigo.ESPECTRO) {
                        ProgresionSistema.progresarMision(0, 1); // Cuenta para misión de espectros
                    } else if (enemigo.getTipo() == Enemigo.TipoEnemigo.SILVANO) {
                        ProgresionSistema.progresarMision(0, 1); // Cuenta para misión de silvanos
                    }
                    // Soltar moneda al derrotar enemigo (más probabilidad para jefe)
                    boolean esJefe = enemigo.esJefe();
                    boolean esDorado = enemigo.getTipo() == Enemigo.TipoEnemigo.SLIME_DORADO;
                    soltarMoneda(enemigo.getX(), enemigo.getY(), esJefe, esDorado);
                    // Orbe de vida ocasional para jefe
                    if (esJefe && random.nextDouble() < 0.7) {
                        soltarVidaOrb(enemigo.getX(), enemigo.getY());
                    }
                }
            } else if (e instanceof Proyectil) {
                // Los proyectiles se actualizan y colisionan en su propio bucle abajo.
                // No actualizarlos aquí: también se guardan en entidades para renderizar.
                continue;
            } else {
                e.actualizar();

                // Decrementar cooldown de disparo para arqueros
                if (e instanceof Enemigo) {
                    ((Enemigo) e).decrementarCooldownDisparo();
                }

                // ESPECTRO no colisiona con tiles (atraviesa paredes)
                if (!(e instanceof Enemigo && (((Enemigo) e).atraviesaParedes() || ((Enemigo) e).puedeVolar()))) {
                    resolverColisionTiles(e);
                }

                // Si es arquero, disparar proyectil ocasionalmente
                if (e instanceof Enemigo && ((Enemigo) e).getTipo() == Enemigo.TipoEnemigo.ARQUERO) {
                    dispararProyectilArquero((Enemigo) e);
                }
            }
        }

        // --- Actualizar proyectiles y manejar colisión con jugador ---
        for (int i = proyectiles.size() - 1; i >= 0; i--) {
            Proyectil p = proyectiles.get(i);
            if (p.estaEliminado()) {
                proyectiles.remove(i);
                entidades.remove(p);
                continue;
            }
            p.actualizar();
            if (p.estaEliminado() || colisionaTileSolido(p)) {
                p.eliminar();
                proyectiles.remove(i);
                entidades.remove(p);
            } else if (p.colisiona(jugador)) {
                // Un proyectil desaparece al impactar incluso si el jugador está invulnerable.
                if (!jugador.estaInvencible()) {
                    jugador.recibirDanio(p.getDaño());
                    if (emisorParticulas != null) {
                        emisorParticulas.emitirImpacto((float) p.getX(), (float) p.getY(), 4);
                    }
                }
                p.eliminar();
                proyectiles.remove(i);
                entidades.remove(p);
            }
        }

        // --- Colisión jugador-tiles ---
        resolverColisionTiles(jugador);

        // --- Daño por lava al jugador (intervalado, no por fotograma) ---
        tickDañoLava++;
        int tileX = jugador.getTileX();
        int tileY = jugador.getTileY();
        if (getTile(tileX, tileY) == TILE_LAVA_DAÑO) {
            if (tickDañoLava >= INTERVALO_DAÑO_LAVA && !jugador.estaInvencible()) {
                tickDañoLava = 0;
                jugador.recibirDanio(2);
                if (emisorParticulas != null) {
                    emisorParticulas.emitirImpacto((float) jugador.getX(), (float) jugador.getY(), 3);
                }
            }
        } else {
            tickDañoLava = 0;
        }
    }

    private void spawnEnemigoOleada() {
        // Spawn placement estratégico: donde aparecen los enemigos decide más de la
        // dificultad que sus estadísticas. Evitar zonas predecibles y spawn kills.
        int intentos = 0;
        int x = 0, y = 0;
        boolean encontrado = false;
        double jugadorTx = jugador.getX() / LADO_TILE;
        double jugadorTy = jugador.getY() / LADO_TILE;
        // Zona segura mínima: no spawnear demasiado cerca del jugador
        double distanciaMinima = 6.0 + oleadaActual * 0.5; // crece con la oleada
        // Distancia máxima de spawn: más lejos en oleadas altas (menos predecible)
        double distanciaMaxima = 14.0 + oleadaActual * 0.5;
        while (intentos < 100 && !encontrado) {
            double angulo = random.nextDouble() * Math.PI * 2;
            double distancia = distanciaMinima + random.nextDouble() * (distanciaMaxima - distanciaMinima);
            int tx = (int) Math.round(jugadorTx + Math.cos(angulo) * distancia);
            int ty = (int) Math.round(jugadorTy + Math.sin(angulo) * distancia);
            // Envolver dentro del mapa manteniendo un margen de 2 tiles
            int rangoX = Math.max(1, ancho - 4);
            int rangoY = Math.max(1, alto - 4);
            tx = Math.floorMod(tx - 2, rangoX) + 2;
            ty = Math.floorMod(ty - 2, rangoY) + 2;
            x = tx;
            y = ty;
            intentos++;
            if (esTransitable(x, y) && distanciaAlJugador(x, y) >= distanciaMinima) {
                encontrado = true;
            }
        }
        if (!encontrado) {
            // Fallback: cualquier punto transitable suficientemente lejos del jugador
            do {
                x = random.nextInt(ancho - 4) + 2;
                y = random.nextInt(alto - 4) + 2;
                intentos++;
                if (intentos > 300) return;
            } while (!esTransitable(x, y) || distanciaAlJugador(x, y) < distanciaMinima);
        }

        // Cada oleada de jefe genera un solo jefe; el resto son enemigos de apoyo.
        Enemigo.TipoEnemigo tipo;
        if (oleadaActual % 5 == 0 && !jefeGeneradoOleada) {
            tipo = Enemigo.TipoEnemigo.JEFE;
            jefeGeneradoOleada = true;
        } else {
            tipo = elegirTipoEnemigoOleada();
        }

        Sprite spriteEnemigo;
        switch (tipo) {
            case VENENOSO: spriteEnemigo = Sprite.enemigoVenenoso; break;
            case EXPLOSIVO: spriteEnemigo = Sprite.enemigoExplosivo; break;
            case ESPECTRO: spriteEnemigo = Sprite.enemigoEspectro; break;
            case SILVANO: spriteEnemigo = Sprite.enemigoSilvano; break;
            case SLIME_ROJO: spriteEnemigo = Sprite.enemigoRojo; break;
            case SLIME_NEGRO: spriteEnemigo = Sprite.enemigo; break;
            case SLIME_AZUL: spriteEnemigo = Sprite.enemigoRapido; break;
            case SLIME_GRIS: spriteEnemigo = Sprite.enemigoTanque; break;
            case JEFE: spriteEnemigo = Sprite.jefe; break;
            case SLIME_DORADO: spriteEnemigo = Sprite.enemigoDorado; break;
            case BERSERKER: spriteEnemigo = Sprite.enemigoBerserker; break;
            case INVOCADOR: spriteEnemigo = Sprite.enemigoInvocador; break;
            case TANQUE_PESADO: spriteEnemigo = Sprite.enemigoTanquePesado; break;
            case ESQUELETO: spriteEnemigo = Sprite.enemigoEsqueleto; break;
            case ZOMBIE: spriteEnemigo = Sprite.enemigoZombie; break;
            case MURCIELAGO: spriteEnemigo = Sprite.enemigoMurcielago; break;
            case ARQUERO: spriteEnemigo = Sprite.enemigoRapido; break; // Usar sprite de rápido para arquero por ahora
            case SLIME_VERDE: default: spriteEnemigo = Sprite.enemigo; break;
        }

        Enemigo enemigo = new Enemigo(
            x * LADO_TILE, y * LADO_TILE,
            spriteEnemigo, tipo, jugador, this
        );
        if (emisorParticulas != null) {
            enemigo.setEmisorParticulas(emisorParticulas);
        }
        enemigos.add(enemigo);
        entidades.add(enemigo);
    }

    private Enemigo.TipoEnemigo elegirTipoEnemigoOleada() {
        double tirada = random.nextDouble();
        if (oleadaActual >= 15) {
            // Oleadas muy altas: enemigos élite y nuevos tipos
            if (tirada < 0.02) return Enemigo.TipoEnemigo.GOLEM_PIEDRA;
            if (tirada < 0.04) return Enemigo.TipoEnemigo.NIGROMANTE;
            if (tirada < 0.06) return Enemigo.TipoEnemigo.ELEMENTAL_FUEGO;
            if (tirada < 0.08) return Enemigo.TipoEnemigo.ELEMENTAL_HIELO;
            if (tirada < 0.10) return Enemigo.TipoEnemigo.MIMIC;
            if (tirada < 0.12) return Enemigo.TipoEnemigo.CABALLERO_CAIDO;
            if (tirada < 0.14) return Enemigo.TipoEnemigo.ALMA_PENADA;
            if (tirada < 0.16) return Enemigo.TipoEnemigo.CENTINELA;
            if (tirada < 0.20) return Enemigo.TipoEnemigo.MURCIELAGO;
            if (tirada < 0.24) return Enemigo.TipoEnemigo.ESQUELETO;
            if (tirada < 0.28) return Enemigo.TipoEnemigo.ZOMBIE;
            if (tirada < 0.32) return Enemigo.TipoEnemigo.VENENOSO;
            if (tirada < 0.36) return Enemigo.TipoEnemigo.EXPLOSIVO;
            if (tirada < 0.40) return Enemigo.TipoEnemigo.ESPECTRO;
            if (tirada < 0.44) return Enemigo.TipoEnemigo.SILVANO;
            if (tirada < 0.48) return Enemigo.TipoEnemigo.SLIME_DORADO;
            if (tirada < 0.52) return Enemigo.TipoEnemigo.SLIME_GRIS;
            if (tirada < 0.56) return Enemigo.TipoEnemigo.ARQUERO;
            if (tirada < 0.60) return Enemigo.TipoEnemigo.BERSERKER;
            if (tirada < 0.64) return Enemigo.TipoEnemigo.INVOCADOR;
            if (tirada < 0.68) return Enemigo.TipoEnemigo.TANQUE_PESADO;
            if (tirada < 0.76) return Enemigo.TipoEnemigo.SLIME_NEGRO;
            if (tirada < 0.84) return Enemigo.TipoEnemigo.SLIME_AZUL;
            if (tirada < 0.92) return Enemigo.TipoEnemigo.SLIME_ROJO;
            return Enemigo.TipoEnemigo.SLIME_VERDE;
        }
        if (oleadaActual >= 10) {
            if (tirada < 0.03) return Enemigo.TipoEnemigo.MURCIELAGO;
            if (tirada < 0.06) return Enemigo.TipoEnemigo.ESQUELETO;
            if (tirada < 0.09) return Enemigo.TipoEnemigo.ZOMBIE;
            if (tirada < 0.12) return Enemigo.TipoEnemigo.VENENOSO;
            if (tirada < 0.15) return Enemigo.TipoEnemigo.EXPLOSIVO;
            if (tirada < 0.18) return Enemigo.TipoEnemigo.ESPECTRO;
            if (tirada < 0.21) return Enemigo.TipoEnemigo.SILVANO;
            if (tirada < 0.24) return Enemigo.TipoEnemigo.SLIME_DORADO;
            if (tirada < 0.27) return Enemigo.TipoEnemigo.SLIME_GRIS;
            if (tirada < 0.30) return Enemigo.TipoEnemigo.ARQUERO;
            if (tirada < 0.33) return Enemigo.TipoEnemigo.BERSERKER;
            if (tirada < 0.36) return Enemigo.TipoEnemigo.INVOCADOR;
            if (tirada < 0.39) return Enemigo.TipoEnemigo.TANQUE_PESADO;
            if (tirada < 0.42) return Enemigo.TipoEnemigo.ELEMENTAL_FUEGO;
            if (tirada < 0.45) return Enemigo.TipoEnemigo.ELEMENTAL_HIELO;
            if (tirada < 0.48) return Enemigo.TipoEnemigo.MIMIC;
            if (tirada < 0.51) return Enemigo.TipoEnemigo.CABALLERO_CAIDO;
            if (tirada < 0.54) return Enemigo.TipoEnemigo.ALMA_PENADA;
            if (tirada < 0.57) return Enemigo.TipoEnemigo.CENTINELA;
            if (tirada < 0.60) return Enemigo.TipoEnemigo.GOLEM_PIEDRA;
            if (tirada < 0.66) return Enemigo.TipoEnemigo.NIGROMANTE;
            if (tirada < 0.74) return Enemigo.TipoEnemigo.SLIME_NEGRO;
            if (tirada < 0.84) return Enemigo.TipoEnemigo.SLIME_AZUL;
            if (tirada < 0.94) return Enemigo.TipoEnemigo.SLIME_ROJO;
            return Enemigo.TipoEnemigo.SLIME_VERDE;
        }
        if (oleadaActual >= 8) {
            if (tirada < 0.04) return Enemigo.TipoEnemigo.MURCIELAGO;
            if (tirada < 0.08) return Enemigo.TipoEnemigo.ESQUELETO;
            if (tirada < 0.12) return Enemigo.TipoEnemigo.ZOMBIE;
            if (tirada < 0.15) return Enemigo.TipoEnemigo.SLIME_DORADO;
            if (tirada < 0.18) return Enemigo.TipoEnemigo.SLIME_GRIS;
            if (tirada < 0.21) return Enemigo.TipoEnemigo.ARQUERO;
            if (tirada < 0.24) return Enemigo.TipoEnemigo.BERSERKER;
            if (tirada < 0.27) return Enemigo.TipoEnemigo.INVOCADOR;
            if (tirada < 0.30) return Enemigo.TipoEnemigo.TANQUE_PESADO;
            if (tirada < 0.33) return Enemigo.TipoEnemigo.ELEMENTAL_FUEGO;
            if (tirada < 0.36) return Enemigo.TipoEnemigo.ELEMENTAL_HIELO;
            if (tirada < 0.46) return Enemigo.TipoEnemigo.SLIME_NEGRO;
            if (tirada < 0.60) return Enemigo.TipoEnemigo.SLIME_AZUL;
            if (tirada < 0.84) return Enemigo.TipoEnemigo.SLIME_ROJO;
            return Enemigo.TipoEnemigo.SLIME_VERDE;
        }
        if (oleadaActual >= 6) {
            if (tirada < 0.06) return Enemigo.TipoEnemigo.MURCIELAGO; // Murciélago: volador, rápido
            if (tirada < 0.10) return Enemigo.TipoEnemigo.SLIME_GRIS;
            if (tirada < 0.14) return Enemigo.TipoEnemigo.ARQUERO;
            if (tirada < 0.18) return Enemigo.TipoEnemigo.BERSERKER;
            if (tirada < 0.22) return Enemigo.TipoEnemigo.INVOCADOR;
            if (tirada < 0.26) return Enemigo.TipoEnemigo.TANQUE_PESADO;
            if (tirada < 0.42) return Enemigo.TipoEnemigo.SLIME_NEGRO;
            if (tirada < 0.60) return Enemigo.TipoEnemigo.SLIME_AZUL;
            if (tirada < 0.85) return Enemigo.TipoEnemigo.SLIME_ROJO;
            return Enemigo.TipoEnemigo.SLIME_VERDE;
        }
        if (oleadaActual >= 5) {
            if (tirada < 0.08) return Enemigo.TipoEnemigo.SLIME_GRIS; // Tanque, mucha vida
            if (tirada < 0.12) return Enemigo.TipoEnemigo.ESQUELETO; // Esqueleto: ataque a distancia
            if (tirada < 0.16) return Enemigo.TipoEnemigo.ZOMBIE;
            if (tirada < 0.20) return Enemigo.TipoEnemigo.MIMIC;
            if (tirada < 0.24) return Enemigo.TipoEnemigo.ARQUERO;
            if (tirada < 0.40) return Enemigo.TipoEnemigo.SLIME_AZUL;
            if (tirada < 0.70) return Enemigo.TipoEnemigo.SLIME_ROJO;
            return Enemigo.TipoEnemigo.SLIME_VERDE;
        }
        if (oleadaActual >= 4) {
            if (tirada < 0.10) return Enemigo.TipoEnemigo.ZOMBIE; // Zombie lento y resistente
            if (tirada < 0.14) return Enemigo.TipoEnemigo.MIMIC;
            if (tirada < 0.18) return Enemigo.TipoEnemigo.CABALLERO_CAIDO;
            if (tirada < 0.22) return Enemigo.TipoEnemigo.ARQUERO;
            if (tirada < 0.25) return Enemigo.TipoEnemigo.SLIME_AZUL;
            if (tirada < 0.60) return Enemigo.TipoEnemigo.SLIME_ROJO;
            return Enemigo.TipoEnemigo.SLIME_VERDE;
        }
        if (oleadaActual >= 3 && tirada < 0.40) return Enemigo.TipoEnemigo.SLIME_ROJO;
        return Enemigo.TipoEnemigo.SLIME_VERDE;
    }

    /**
     * Suelta una moneda en la posición dada.
     * @param esDorado si es slime dorado (da 10-15 monedas)
     * @param esJefe si es jefe (da 5 monedas)
     */
    private void soltarMoneda(double x, double y, boolean esJefe, boolean esDorado) {
        int cantidad;
        if (esDorado) {
            cantidad = 10 + random.nextInt(6); // 10-15 monedas
        } else if (esJefe) {
            cantidad = 5;
        } else {
            cantidad = 1;
        }
        for (int i = 0; i < cantidad; i++) {
            double offsetX = (random.nextDouble() - 0.5) * 20;
            double offsetY = (random.nextDouble() - 0.5) * 20;
            Moneda moneda = new Moneda(x + offsetX, y + offsetY, jugador);
            entidades.add(moneda);
        }
    }

    /**
     * Suelta un orbe de vida en la posición dada.
     */
    private void soltarVidaOrb(double x, double y) {
        OrbeXP vidaOrb = new OrbeXP(x, y, 0, jugador);
        vidaOrb.setTipoVida(true);
        entidades.add(vidaOrb);
    }

    /**
     * Hace que un enemigo arquero dispare un proyectil hacia el jugador.
     */
    private void dispararProyectilArquero(Enemigo arquero) {
        // Cooldown de disparo: 1.5 segundos entre disparos
        if (arquero.getTickCooldownDisparo() > 0) return;

        double dx = jugador.getX() + jugador.getAncho() / 2.0 - (arquero.getX() + arquero.getAncho() / 2.0);
        double dy = jugador.getY() + jugador.getAlto() / 2.0 - (arquero.getY() + arquero.getAlto() / 2.0);
        double dist = Math.sqrt(dx * dx + dy * dy);

        if (dist > 0 && dist < 300) { // Rango de detección del arquero
            dx = (dx / dist);
            dy = (dy / dist);
            Proyectil flecha = new Proyectil(
                arquero.getX() + arquero.getAncho() / 2.0,
                arquero.getY() + arquero.getAlto() / 2.0,
                dx, dy, // Dirección normalizada
                4.0,  // Velocidad
                8,    // Daño
                Sprite.flechaProyectil
            );
            proyectiles.add(flecha);
            entidades.add(flecha);
            arquero.resetearCooldownDisparo();
        }
    }

    /**
     * Spawnea un power-up aleatorio en una posición transitable del nivel.
     */
    private void spawnPowerUp() {
        int intentos = 0;
        int x, y;
        do {
            x = random.nextInt(ancho - 4) + 2;
            y = random.nextInt(alto - 4) + 2;
            intentos++;
            if (intentos > 100) return;
        } while (!esTransitable(x, y) || distanciaAlJugador(x, y) < 10);

        // Elegir tipo de power-up aleatorio
        PowerUp.TipoPowerUp[] tipos = PowerUp.TipoPowerUp.values();
        PowerUp.TipoPowerUp tipo = tipos[random.nextInt(tipos.length)];

        PowerUp powerUp = new PowerUp(
            x * LADO_TILE, y * LADO_TILE,
            tipo, jugador
        );
        entidades.add(powerUp);
        System.out.println("Power-up spawneado: " + tipo.nombre);
    }

    private double distanciaAlJugador(int tx, int ty) {
        double dx = tx - jugador.getX() / LADO_TILE;
        double dy = ty - jugador.getY() / LADO_TILE;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private boolean colisionaTileSolido(Entidad e) {
        int minTileX = (int) Math.floor(e.getX() / LADO_TILE);
        int minTileY = (int) Math.floor(e.getY() / LADO_TILE);
        int maxTileX = (int) Math.floor((e.getX() + e.getAncho() - 1) / LADO_TILE);
        int maxTileY = (int) Math.floor((e.getY() + e.getAlto() - 1) / LADO_TILE);

        for (int ty = minTileY; ty <= maxTileY; ty++) {
            for (int tx = minTileX; tx <= maxTileX; tx++) {
                if (!esTransitable(tx, ty)) return true;
            }
        }
        return false;
    }

    private void resolverColisionTiles(Entidad e) {
        int tileX = e.getTileX();
        int tileY = e.getTileY();

        for (int ty = tileY - 1; ty <= tileY + 1; ty++) {
            for (int tx = tileX - 1; tx <= tileX + 1; tx++) {
                if (tx >= 0 && tx < ancho && ty >= 0 && ty < alto) {
                    int tile = tiles[tx + ty * ancho];
                    if (esSolido(tile)) {
                        double tilePx = tx * LADO_TILE;
                        double tilePy = ty * LADO_TILE;

                        if (e.getX() < tilePx + LADO_TILE &&
                            e.getX() + e.getAncho() > tilePx &&
                            e.getY() < tilePy + LADO_TILE &&
                            e.getY() + e.getAlto() > tilePy) {

                            double overlapX = Math.min(e.getX() + e.getAncho() - tilePx, tilePx + LADO_TILE - e.getX());
                            double overlapY = Math.min(e.getY() + e.getAlto() - tilePy, tilePy + LADO_TILE - e.getY());

                            if (overlapX < overlapY) {
                                if (e.getX() < tilePx) e.setX(tilePx - e.getAncho());
                                else e.setX(tilePx + LADO_TILE);
                            } else {
                                if (e.getY() < tilePy) e.setY(tilePy - e.getAlto());
                                else e.setY(tilePy + LADO_TILE);
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Renderiza las copas de los árboles (parte transparente superior) sobre las entidades
     * para evitar clipping visual donde el jugador aparece detrás de la copa del árbol.
     * Solo dibuja la parte superior del árbol (copa) que tiene alpha.
     * Usa la variante de árbol correspondiente (roble, pino, seco, otoñal).
     */
    private void renderizarCopasArboles(Pantalla pantalla) {
        int camX = pantalla.obtenerCompensacionX();
        int camY = pantalla.obtenerCompensacionY();

        int xInicio = camX / LADO_TILE - 1;
        int yInicio = camY / LADO_TILE - 1;
        int xFin = xInicio + pantalla.obtenerAncho() / LADO_TILE + 3;
        int yFin = yInicio + pantalla.obtenerAlto() / LADO_TILE + 3;

        xInicio = Math.max(0, xInicio);
        yInicio = Math.max(0, yInicio);
        xFin = Math.min(ancho, xFin);
        yFin = Math.min(alto, yFin);

        for (int y = yInicio; y < yFin; y++) {
            for (int x = xInicio; x < xFin; x++) {
                int tile = tiles[x + y * ancho];
                if (tile == TILE_ARBOL) {
                    int varianteIdx = arbolVariantesMap[x + y * ancho];
                    Sprite arbolSprite = (varianteIdx >= 0 && varianteIdx < spriteArbolVariantes.length)
                        ? spriteArbolVariantes[varianteIdx] : spriteArbol;
                    int dx = x * LADO_TILE - camX;
                    int dy = y * LADO_TILE - camY;
                    // Dibujar solo la copa (parte superior ~22px) con alpha
                    BufferedImage img = arbolSprite.getImagen();
                    if (img != null) {
                        int copaAlto = 22;
                        int sourceY = 0;
                        int sourceHeight = copaAlto;
                        int destY = dy;
                        int destHeight = copaAlto;

                        // Culling
                        if (dx + 32 < 0 || dx >= pantalla.obtenerAncho() ||
                            dy + destHeight < 0 || dy >= pantalla.obtenerAlto()) continue;

                        // Usar método público de Pantalla para drawImage con source rect
                        pantalla.dibujarImagenConSourceRect(img, dx, destY, 32, destHeight,
                            0, sourceY, 32, sourceHeight);
                    }
                }
            }
        }
    }

    public boolean esTransitable(int tileX, int tileY) {
        if (tileX < 0 || tileX >= ancho || tileY < 0 || tileY >= alto) return false;
        int tile = tiles[tileX + tileY * ancho];
        return !esSolido(tile);
    }

    public boolean esSolido(int tile) {
        return tile == TILE_AGUA || tile == TILE_PIEDRA || tile == TILE_ARBOL || tile == TILE_MURO || tile == TILE_LAVA || tile == TILE_LAVA_DAÑO;
        // TILE_ARBUSTO no es sólido: se puede caminar sobre él
        // TILE_ARENA y TILE_HIELO y TILE_BOSQUE no son sólidos: solo visuales
    }
    
    /** Verifica si un tile en coordenadas de mundo (píxeles) es sólido. */
    public boolean esTileSolido(int tileX, int tileY) {
        if (tileX < 0 || tileX >= ancho || tileY < 0 || tileY >= alto) return true; // Fuera = muro
        return esSolido(tiles[tileX + tileY * ancho]);
    }

    public void renderizar(graficos.Pantalla pantalla) {
        // Registrar antorchas como luces dinámicas (se re-registran cada frame
        // porque el light map se regenera y limpia las luces previas)
        pantalla.getIluminacion().limpiarLuces();
        for (int[] antorcha : antorchas) {
            pantalla.getIluminacion().addLuzPuntual(
                antorcha[0], antorcha[1],
                100f,           // Radio de la luz en píxeles
                0.8f,           // Intensidad
                0xFFFFD700      // Color dorado/ámbar de antorcha
            );
        }

        // Renderizar tiles visibles con compensación de cámara y caché
        int camX = pantalla.obtenerCompensacionX();
        int camY = pantalla.obtenerCompensacionY();

        int xInicio = camX / LADO_TILE - 1;
        int yInicio = camY / LADO_TILE - 1;
        int xFin = xInicio + pantalla.obtenerAncho() / LADO_TILE + 3;
        int yFin = yInicio + pantalla.obtenerAlto() / LADO_TILE + 3;

        xInicio = Math.max(0, xInicio);
        yInicio = Math.max(0, yInicio);
        xFin = Math.min(ancho, xFin);
        yFin = Math.min(alto, yFin);

        for (int y = yInicio; y < yFin; y++) {
            for (int x = xInicio; x < xFin; x++) {
                int tile = tiles[x + y * ancho];
                Sprite sprite = obtenerSpriteTile(tile, x, y);
                if (sprite != null) {
                    pantalla.dibujarTileConCache(sprite, x * LADO_TILE, y * LADO_TILE);
                }
            }
        }

        // Renderizar arbustos decorativos sobre el césped (segundo pase, tras los tiles)
        for (int[] arbusto : arbustos) {
            int ax = arbusto[0];
            int ay = arbusto[1];
            int variante = (arbusto.length > 2) ? arbusto[2] : 0;
            Sprite arbustoSprite = (variante >= 0 && variante < spriteArbustoVariantes.length)
                ? spriteArbustoVariantes[variante] : spriteArbusto;
            // Culling con compensación de cámara (camX/camY ya definidos arriba)
            int dx = ax - camX;
            int dy = ay - camY;
            if (dx + arbustoSprite.lado < 0 || dx >= pantalla.obtenerAncho() ||
                dy + arbustoSprite.lado < 0 || dy >= pantalla.obtenerAlto()) continue;
            pantalla.dibujarSpriteConAlpha(ax, ay, arbustoSprite, 1.0f, false);
        }

        // Renderizar entidades (partículas, enemigos, orbes, etc.)
        for (Entidad e : entidades) {
            e.renderizar(pantalla);
        }

        // Renderizar copas de árboles (transparentes) sobre las entidades para evitar clipping visual
        renderizarCopasArboles(pantalla);

        // Renderizar jugador al final (encima de todo)
        jugador.renderizar(pantalla);
    }

    private Sprite obtenerSpriteTile(int tile, int tx, int ty) {
        switch (tile) {
            case TILE_CESPED: return obtenerSpriteCesped(tx, ty);
            case TILE_AGUA: return spriteAgua;
            case TILE_PIEDRA: return spritePiedra;
            case TILE_ARBOL: return spriteArbolTronco; // Solo tronco en tile base
            case TILE_MURO: return spriteMuro;
            case TILE_LAVA: return spriteLava;
            case TILE_LAVA_DAÑO: return Sprite.lavaTile != null ? Sprite.lavaTile : spriteLava;
            case TILE_ARENA: return Sprite.arena;
            case TILE_HIELO: return Sprite.hieloTile;
            case TILE_BOSQUE: return Sprite.bosqueSuelo;
            case TILE_PANTANO: return Sprite.pantanoSuelo != null ? Sprite.pantanoSuelo : obtenerSpriteCesped(tx, ty);
            case TILE_CRISTAL: return Sprite.cristalSuelo != null ? Sprite.cristalSuelo : obtenerSpriteCesped(tx, ty);
            case TILE_NIEBLA: return Sprite.nieblaSuelo != null ? Sprite.nieblaSuelo : obtenerSpriteCesped(tx, ty);
            case TILE_ARBUSTO: return spriteArbusto;
            // === NUEVOS BIOMA ===
            case TILE_CORRUPTO: return spriteCorrupto;
            case TILE_SAGRADO: return spriteSagrado;
            case TILE_CUEVA: return spriteCueva;
            case TILE_JARDIN: return spriteJardin;
            default: return obtenerSpriteCesped(tx, ty);
        }
    }

    private int obtenerIndiceCesped(int tx, int ty) {
        Sprite[] variantes = Sprite.cespedVariantes;
        if (variantes == null || variantes.length == 0) return 0;
        int hash = tx * 0x45D9F3B ^ ty * 0x119DE1F3;
        hash ^= hash >>> 16;
        return hash & (variantes.length - 1);
    }

    private Sprite obtenerSpriteCesped(int tx, int ty) {
        Sprite[] variantes = Sprite.cespedVariantes;
        if (variantes == null || variantes.length == 0) return spriteCesped;
        return variantes[obtenerIndiceCesped(tx, ty)];
    }

    // Getters
    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
    public int getTile(int x, int y) {
        if (x >= 0 && x < ancho && y >= 0 && y < alto) return tiles[x + y * ancho];
        return TILE_MURO;
    }

    /**
     * Devuelve el tipo de bioma en las coordenadas dadas (en píxeles).
     * Si no hay bioma, devuelve BIOMA_CESPED.
     */
    public int getBiomaEn(int px, int py) {
        int tx = px / LADO_TILE;
        int ty = py / LADO_TILE;
        for (int[] bioma : biomas) {
            int bx = bioma[0], by = bioma[1], bw = bioma[2], bh = bioma[3], tipo = bioma[4];
            if (tx >= bx && tx < bx + bw && ty >= by && ty < by + bh) {
                return tipo;
            }
        }
        return BIOMA_CESPED;
    }
    public List<Enemigo> getEnemigos() { return enemigos; }
    public List<Entidad> getEntidades() { return entidades; }
    public List<ObjetoInteractivo> getObjetosInteractivos() { return objetosInteractivos; }
    public Jugador getJugador() { return jugador; }

    public int getOleadaActual() { return oleadaActual; }
    public int getEnemigosMaximosOleada() { return enemigosMaximosOleada; }
    public int getEnemigosEliminadosOleada() { return enemigosEliminadosOleada; }
    public boolean isOleadaActiva() { return oleadaActiva; }
    
    public List<int[]> getAntorchas() { return antorchas; }

    // Añadir entidad dinámicamente (orbes XP, partículas, etc.)
    public void agregarEntidad(Entidad e) {
        entidades.add(e);
    }

    /**
     * Añade un objeto interactivo (cofre, puerta, interruptor) al nivel.
     */
    public void agregarObjetoInteractivo(ObjetoInteractivo o) {
        o.setNivelRef(this);
        objetosInteractivos.add(o);
        entidades.add(o);
    }

    /**
     * Genera objetos interactivos distribuidos por el mapa (evitando el área segura central).
     */
    private void generarObjetosInteractivos() {
        int cx = ancho / 2;
        int cy = alto / 2;
        int radioSeguro = 6; // tiles alrededor del centro donde no se generan objetos

        // Cofres: 2-4
        int numCofres = 2 + random.nextInt(3);
        for (int i = 0; i < numCofres; i++) {
            ObjetoInteractivo cofre = generarObjetoEnPosicionValida(TipoObjeto.COFRE, cx, cy, radioSeguro);
            if (cofre != null) agregarObjetoInteractivo(cofre);
        }

        // Puertas: 1-2
        int numPuertas = 1 + random.nextInt(2);
        for (int i = 0; i < numPuertas; i++) {
            ObjetoInteractivo puerta = generarObjetoEnPosicionValida(TipoObjeto.PUERTA, cx, cy, radioSeguro);
            if (puerta != null) agregarObjetoInteractivo(puerta);
        }

        // Interruptores: 1-2
        int numInterruptores = 1 + random.nextInt(2);
        for (int i = 0; i < numInterruptores; i++) {
            ObjetoInteractivo interruptor = generarObjetoEnPosicionValida(TipoObjeto.INTERRUPTOR, cx, cy, radioSeguro);
            if (interruptor != null) agregarObjetoInteractivo(interruptor);
        }

        System.out.println("Objetos interactivos generados: " + objetosInteractivos.size() + " (cofres, puertas, interruptores)");
    }

    private enum TipoObjeto { COFRE, PUERTA, INTERRUPTOR }

    private ObjetoInteractivo generarObjetoEnPosicionValida(TipoObjeto tipoObj, int cx, int cy, int radioSeguro) {
        int intentos = 0;
        while (intentos < 50) {
            int tx = random.nextInt(ancho - 4) + 2;
            int ty = random.nextInt(alto - 4) + 2;
            // Evitar área segura central
            if (Math.abs(tx - cx) < radioSeguro && Math.abs(ty - cy) < radioSeguro) {
                intentos++;
                continue;
            }
            if (esTransitable(tx, ty)) {
                double px = tx * LADO_TILE;
                double py = ty * LADO_TILE;
                switch (tipoObj) {
                    case COFRE:
                        return new Cofre(px, py, Sprite.cofre, 3 + random.nextInt(5), 20 + random.nextInt(30));
                    case PUERTA:
                        return new Puerta(px, py, Sprite.puerta, true);
                    case INTERRUPTOR:
                        return new Interruptor(px, py, Sprite.interruptor);
                }
            }
            intentos++;
        }
        return null;
    }

    /**
     * Añade un proyectil (disparo de arquero o jefe) al nivel.
     */
    public void agregarProyectil(Proyectil p) {
        proyectiles.add(p);
        entidades.add(p);
    }

    /**
     * Añade un enemigo secuaz (invocado por el jefe en fase 3) al nivel.
     */
    public void agregarEnemigoSecuaz(Enemigo e) {
        enemigos.add(e);
        entidades.add(e);
    }

    /**
     * Construye el RenderState para el hilo de renderizado.
     * Poblado con tiles visibles y entidades (sin jugador).
     */
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        // Renderizar tiles visibles con compensación de cámara y caché
        int camX = pantalla.obtenerCompensacionX();
        int camY = pantalla.obtenerCompensacionY();

        int xInicio = camX / LADO_TILE - 1;
        int yInicio = camY / LADO_TILE - 1;
        int xFin = xInicio + pantalla.obtenerAncho() / LADO_TILE + 3;
        int yFin = yInicio + pantalla.obtenerAlto() / LADO_TILE + 3;

        xInicio = Math.max(0, xInicio);
        yInicio = Math.max(0, yInicio);
        xFin = Math.min(ancho, xFin);
        yFin = Math.min(alto, yFin);

        for (int y = yInicio; y < yFin; y++) {
            for (int x = xInicio; x < xFin; x++) {
                int tile = tiles[x + y * ancho];
                Sprite sprite = obtenerSpriteTile(tile, x, y);
                if (sprite != null) {
                    // Posición en mundo (la cámara se aplicará en render thread)
                    int mundoX = x * LADO_TILE;
                    int mundoY = y * LADO_TILE;
                    BufferedImage cached;
                    int sourceX = 0;
                    int sourceWidth;
                    int sourceHeight;

                    // Las variantes comparten una sola textura GPU para minimizar cambios de estado.
                    if (tile == TILE_CESPED && Sprite.cespedAtlas != null) {
                        cached = Sprite.cespedAtlas;
                        sourceX = obtenerIndiceCesped(x, y) * LADO_TILE;
                        sourceWidth = LADO_TILE;
                        sourceHeight = LADO_TILE;
                    } else {
                        cached = pantalla.obtenerTileCache(sprite);
                        sourceWidth = sprite.lado;
                        sourceHeight = sprite.lado;
                    }

                    if (cached != null) {
                        rs.tiles.add(new RenderState.TileSnapshot(
                            mundoX, mundoY, cached, sourceX, 0, sourceWidth, sourceHeight));
                    }
                }
            }
        }

        // Renderizar arbustos decorativos sobre el césped (segundo pase, tras los tiles)
        for (int[] arbusto : arbustos) {
            int ax = arbusto[0];
            int ay = arbusto[1];
            int variante = (arbusto.length > 2) ? arbusto[2] : 0;
            Sprite arbustoSprite = (variante >= 0 && variante < spriteArbustoVariantes.length)
                ? spriteArbustoVariantes[variante] : spriteArbusto;
            BufferedImage cached = pantalla.obtenerTileCache(arbustoSprite);
            if (cached != null) {
                rs.entidades.add(new RenderState.EntitySnapshot(
                    ax, ay, arbustoSprite.lado, arbustoSprite.lado, cached, 1.0f, false
                ));
            }
        }

        // Renderizar copas de árboles (transparentes) sobre los tiles pero bajo entidades
        // Esto evita el doble renderizado y bugs visuales
        // Reutilizar variables de cámara ya definidas arriba (camX, camY, xInicio, yInicio, xFin, yFin)
        for (int y = yInicio; y < yFin; y++) {
            for (int x = xInicio; x < xFin; x++) {
                int tile = tiles[x + y * ancho];
                if (tile == TILE_ARBOL) {
                    int varianteIdx = arbolVariantesMap[x + y * ancho];
                    Sprite arbolSprite = (varianteIdx >= 0 && varianteIdx < spriteArbolVariantes.length)
                        ? spriteArbolVariantes[varianteIdx] : spriteArbol;
                    int dx = x * LADO_TILE;
                    int dy = y * LADO_TILE;
                    // Dibujar solo la copa (parte superior ~22px) con alpha
                    BufferedImage img = arbolSprite.getImagen();
                    if (img != null) {
                        int copaAlto = 22;
                        int sourceY = 0;
                        int sourceHeight = copaAlto;
                        int destY = dy;
                        int destHeight = copaAlto;

                        // Culling con cámara (ya tenemos camX, camY)
                        int screenX = dx - camX;
                        int screenY = dy - camY;
                        if (screenX + 32 < 0 || screenX >= pantalla.obtenerAncho() ||
                            screenY + destHeight < 0 || screenY >= pantalla.obtenerAlto()) continue;

                        rs.entidades.add(new RenderState.EntitySnapshot(
                            dx, destY, 32, destHeight, img, 1.0f, false
                        ));
                    }
                }
            }
        }

        // Renderizar entidades (partículas, enemigos, orbes, etc.) - MUNDO
        for (Entidad e : entidades) {
            e.construirRenderState(rs, pantalla);
        }
    }
}
