package graficos;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.util.Random;

public final class Sprite {
    public final int lado;
    
    private int x;
    private int y;
    
    public int[] pixeles;
    private final HojaSprites hoja;
    
    // BufferedImage cache para renderizado GPU (drawImage)
    private volatile BufferedImage imagenCache;
    
    // === TILES DEL TERRENO (usando mine.png) ===
    // Fila 0: césped variado
    public static Sprite cesped = new Sprite(32, 0, 0, HojaSprites.mine);
    public static Sprite tierra = new Sprite(32, 1, 0, HojaSprites.mine);
    public static Sprite tierra2 = new Sprite(32, 2, 0, HojaSprites.mine);
    public static Sprite tierra3 = new Sprite(32, 3, 0, HojaSprites.mine);
    public static Sprite tierra4 = new Sprite(32, 4, 0, HojaSprites.mine);
    public static Sprite tierra5 = new Sprite(32, 5, 0, HojaSprites.mine);
    public static Sprite cesped2 = new Sprite(32, 6, 0, HojaSprites.mine);
    public static Sprite cesped3 = new Sprite(32, 7, 0, HojaSprites.mine);
    public static Sprite cesped4 = new Sprite(32, 8, 0, HojaSprites.mine);
    public static Sprite cesped5 = new Sprite(32, 9, 0, HojaSprites.mine);
    
    // Fila 1: más variaciones
    public static Sprite tierra6 = new Sprite(32, 0, 1, HojaSprites.mine);
    public static Sprite tierra7 = new Sprite(32, 1, 1, HojaSprites.mine);
    public static Sprite cesped6 = new Sprite(32, 2, 1, HojaSprites.mine);
    public static Sprite cesped7 = new Sprite(32, 3, 1, HojaSprites.mine);
    public static Sprite tierra8 = new Sprite(32, 4, 1, HojaSprites.mine);
    public static Sprite tierra9 = new Sprite(32, 5, 1, HojaSprites.mine);
    public static Sprite cesped8 = new Sprite(32, 6, 1, HojaSprites.mine);
    public static Sprite tierra10 = new Sprite(32, 7, 1, HojaSprites.mine);
    public static Sprite tierra11 = new Sprite(32, 8, 1, HojaSprites.mine);
    public static Sprite cesped9 = new Sprite(32, 9, 1, HojaSprites.mine);
    
    // === SPRITES PROGRAMÁTICOS (con alpha real y gradientes) ===
    public static Sprite agua;
    public static Sprite piedra;
    public static Sprite arbol;
    public static Sprite[] arbolVariantes; // Roble, pino, seco, otoñal
    public static Sprite arbusto; // Arbusto decorativo
    public static Sprite[] arbustoVariantes; // Variedad de arbustos
    public static Sprite muro;
    public static Sprite arena;           // Tile de desierto
    public static Sprite lavaTile;        // Tile de lava (daña al jugador)
    public static Sprite hieloTile;       // Tile de hielo (resbaladizo)
    public static Sprite bosqueSuelo;     // Suelo de bosque
    public static Sprite cactus;          // Decoración de desierto
    public static Sprite pantanoSuelo;    // Suelo de pantano (verde oscuro)
    public static Sprite cristalSuelo;    // Suelo de cristal (púrpura brillante)
    public static Sprite nieblaSuelo;     // Suelo de niebla (gris azulado)
    public static Sprite cespedProgramatico;
    public static Sprite[] cespedVariantes;
    public static BufferedImage cespedAtlas;
    public static Sprite jugador;
    public static Sprite jugadorAtacando;
    public static Sprite jugadorAtacandoArriba;   // rotado 270°
    public static Sprite jugadorAtacandoAbajo;    // rotado 90°
    public static Sprite jugadorAtacandoIzquierda; // rotado 180°
    public static Sprite jugadorAtacandoDerecha;   // rotado 0° (base)
    public static Sprite enemigo;      // Slime verde
    public static Sprite enemigoRojo;  // Slime rojo
    public static Sprite enemigoRapido; // Slime azul rápido
    public static Sprite enemigoTanque; // Slime gris grueso
    public static Sprite jefe;         // Jefe final (más grande, corona)
    public static Sprite enemigoDorado; // Slime dorado raro, da muchas monedas
    public static Sprite enemigoVenenoso; // Slime venenoso (deja veneno al morir)
    public static Sprite enemigoExplosivo; // Slime explosivo (explota al morir)
    public static Sprite enemigoEspectro;  // Espectro (atraviesa paredes)
    public static Sprite enemigoSilvano;   // Silvano (se cura en césped)
    public static Sprite cofre;            // Cofre cerrado/abierto
    public static Sprite puerta;           // Puerta cerrada/abierta
    public static Sprite interruptor;      // Interruptor desactivado/activado
    public static Sprite enemigoBerserker; // Berserker (rápido, alto daño)
    public static Sprite enemigoInvocador; // Invocador (invoca séquitos)
    public static Sprite enemigoTanquePesado; // Tanque pesado (mucha vida, lento)
    public static Sprite enemigoEsqueleto;    // Esqueleto: huesos, delgado, ataque a distancia
    public static Sprite enemigoZombie;       // Zombie: piel verde, lento, mucha vida
    public static Sprite enemigoMurcielago;   // Murciélago: volador, rápido, atraviesa paredes
    public static Sprite corazon;
    public static Sprite moneda;
    public static Sprite xpOrb;
    public static Sprite vidaOrb;      // Orbe de curación (verde)
    public static Sprite ataqueSprite;
    public static Sprite ataqueCargadoSprite; // Ataque cargado más grande
    public static Sprite particula;    // Partícula blanca suave
    public static Sprite particulaRoja; // Partícula roja (daño)
    public static Sprite particulaVerde; // Partícula verde (curación)
    public static Sprite particulaDorada; // Partícula dorada (XP)
    // ===== PARTÍCULAS AVANZADAS =====
    public static Sprite particulaFuego;   // Partícula de fuego (naranja-rojo)
    public static Sprite particulaHumo;    // Partícula de humo (gris)
    public static Sprite particulaMagia;   // Partícula de magia (púrpura)
    public static Sprite particulaSangre;  // Partícula de sangre (rojo oscuro)
    public static Sprite sombraSprite; // Sombra pre-renderizada para entidades (rendimiento)
    public static Sprite estela;       // Estela de movimiento para dash/enemigo rápido
    public static Sprite flechaProyectil; // Flecha/proyectil para enemigo arquero
    public static Sprite proyectilJefe; // Orbe compacto para el jefe
    
    static {
        inicializarSpritesProgramaticos();
    }
    
    private static void inicializarSpritesProgramaticos() {
        agua = crearAgua(32);
        piedra = crearPiedraDetallada(32);
        arbol = crearArbol(32);
        arbolVariantes = new Sprite[]{
            crearArbol(32),                    // 0: Roble base
            crearPino(32),                     // 1: Pino
            crearArbolSeco(32),                // 2: Seco/muerto
            crearArbolOtonal(32),              // 3: Otoñal
            crearArbolInvernal(32),            // 4: Invernal/nevado
            crearArbolSelva(32),               // 5: Selva/tropical
            crearArbolCorrupto(32)             // 6: Corrupto/cristal
        };
        arbusto = crearArbusto(32);
        arbustoVariantes = new Sprite[]{
            crearArbusto(32),                  // 0: Arbusto verde
            crearArbustoFlorido(32),           // 1: Con flores
            crearArbustoSeco(32),              // 2: Seco
            crearArbustoBayas(32)              // 3: Con bayas
        };
        muro = crearMuro(32);
        arena = crearArena(32);
        lavaTile = crearLavaTile(32);
        hieloTile = crearHieloTile(32);
        bosqueSuelo = crearBosqueSuelo(32);
        cactus = crearCactus(32);
        pantanoSuelo = crearPantanoSuelo(32);
        cristalSuelo = crearCristalSuelo(32);
        nieblaSuelo = crearNieblaSuelo(32);
        cespedVariantes = new Sprite[8];
        for (int i = 0; i < cespedVariantes.length; i++) {
            cespedVariantes[i] = crearCesped(32, i);
        }
        cespedProgramatico = cespedVariantes[0];
        cespedAtlas = crearAtlasCesped(cespedVariantes);
        sombraSprite = crearSombra(32);
        estela = crearEstela(32, 0xFFFFEE); // Blanco cálido sutil
        jugador = crearJugador(32, false);
        jugadorAtacando = crearJugador(32, true);
        jugadorAtacandoDerecha = jugadorAtacando;
        jugadorAtacandoAbajo = rotarSprite(jugadorAtacando, 90);
        jugadorAtacandoIzquierda = rotarSprite(jugadorAtacando, 180);
        jugadorAtacandoArriba = rotarSprite(jugadorAtacando, 270);
        enemigo = crearEnemigo(32, 0x00FF00);  // Slime verde
        enemigoRojo = crearEnemigo(32, 0xFF0000); // Slime rojo
        enemigoRapido = crearEnemigoRapido(32, 0x00AAFF); // Slime azul rápido
        enemigoTanque = crearEnemigoTanque(32, 0x888888); // Slime gris grueso
        jefe = crearJefe(48, 0xAA00AA); // Jefe morado más grande
        enemigoDorado = crearEnemigoDorado(32, 0xFFD700); // Slime dorado raro
        enemigoVenenoso = crearEnemigoVenenoso(32, 0x00AA00); // Slime venenoso verde
        enemigoExplosivo = crearEnemigoExplosivo(32, 0xAA0000); // Slime explosivo rojo
        enemigoEspectro = crearEnemigoEspectro(32, 0xAA00AA); // Espectro púrpura
        enemigoSilvano = crearEnemigoSilvano(32, 0x4CAF50); // Silvano verde bosque
        cofre = crearCofre(32, 0x8B4513); // Cofre marrón cerrado
        puerta = crearPuerta(32, 0x8B4513); // Puerta de madera cerrada
        interruptor = crearInterruptor(32, 0x555555); // Interruptor gris
        enemigoBerserker = crearEnemigoBerserker(32, 0x8B0000); // Berserker rojo oscuro, rápido y peligroso
        enemigoInvocador = crearEnemigoInvocador(32, 0x4B0082); // Invocador índigo, invoca séquitos
        enemigoTanquePesado = crearEnemigoTanquePesado(32, 0x444444); // Tanque pesado gris, mucha vida lento
        enemigoEsqueleto = crearEsqueleto(32, 0xFFFFFF); // Esqueleto: huesos blancos, delgado
        enemigoZombie = crearZombie(32, 0x88AA44); // Zombie: piel verde, lento, resistente
        enemigoMurcielago = crearMurcielago(32, 0x442244); // Murciélago: volador, púrpura oscuro
        flechaProyectil = crearFlechaProyectil(8, 0xFF5500); // Flecha naranja para arquero
        proyectilJefe = crearParticula(8, 0x00DFFF); // Orbe cyan compacto, acorde con su hitbox
        corazon = crearCorazon(32);
        moneda = crearMoneda(32);
        xpOrb = crearXPOrb(32);
        vidaOrb = crearVidaOrb(32);
        ataqueSprite = crearAtaque(32);
        ataqueCargadoSprite = crearAtaqueCargado(48);
        particula = crearParticula(8, 0xFFFFFF); // Partícula blanca suave
        particulaRoja = crearParticula(8, 0xFF0000); // Partícula roja (daño)
        particulaVerde = crearParticula(8, 0x00FF00); // Partícula verde (curación)
        particulaDorada = crearParticula(8, 0xFFD700); // Partícula dorada (XP)
        // ===== PARTÍCULAS AVANZADAS =====
        particulaFuego = crearParticulaFuego(10); // Partícula de fuego (naranja-rojo, para jefe/lava)
        particulaHumo = crearParticulaHumo(12);   // Partícula de humo (gris, para explosiones/muerte)
        particulaMagia = crearParticulaMagia(8);  // Partícula de magia (púrpura, para ataques cargados)
        particulaSangre = crearParticulaSangre(8); // Partícula de sangre (rojo oscuro, para daño)
    }

    private static BufferedImage crearAtlasCesped(Sprite[] variantes) {
        if (variantes == null || variantes.length == 0) return null;
        int lado = variantes[0].lado;
        BufferedImage atlas = new BufferedImage(lado * variantes.length, lado, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = atlas.createGraphics();
        try {
            for (int i = 0; i < variantes.length; i++) {
                g.drawImage(variantes[i].getImagen(), i * lado, 0, null);
            }
        } finally {
            g.dispose();
        }
        return atlas;
    }
    
    public Sprite(final int lado, final int columna, final int fila, final HojaSprites hoja) {
        this.lado = lado;
        
        pixeles = new int[this.lado * this.lado];
        
        this.x = columna * lado;
        this.y = fila * lado;
        this.hoja = hoja;
        
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int srcX = x + this.x;
                int srcY = y + this.y;
                if (srcX < hoja.obtenAncho() && srcY < hoja.obtenAlto()) {
                    int color = hoja.pixeles[srcX + srcY * hoja.obtenAncho()];
                    // Respetar el canal alpha original de mine.png
                    // Alpha=0 = transparente, alpha>0 = usar el color tal cual
                    pixeles[x + y * lado] = color;
                } else {
                    pixeles[x + y * lado] = 0xFFFF00FF; // Magenta para debug (fuera de límites)
                }
            }
        }
    }
    
    /**
     * Obtiene la BufferedImage para renderizado GPU acelerado.
     * Crea la imagen en la primera llamada y la cachea.
     */
    public BufferedImage getImagen() {
        if (imagenCache == null) {
            synchronized (this) {
                if (imagenCache == null) {
                    imagenCache = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB_PRE);
                    imagenCache.setRGB(0, 0, lado, lado, pixeles, 0, lado);
                }
            }
        }
        return imagenCache;
    }
    
    // === FÁBRICA DE SPRITES PROGRAMÁTICOS CON ALPHA REAL ===
    
    private static int[] gradienteRadial(int lado, int colorCentro, int colorBorde) {
        int[] pix = new int[lado * lado];
        int cx = lado / 2;
        int cy = lado / 2;
        float radioMax = lado / 2.0f;
        
        int cr = (colorCentro >> 16) & 0xFF;
        int cg = (colorCentro >> 8) & 0xFF;
        int cb = colorCentro & 0xFF;
        int br = (colorBorde >> 16) & 0xFF;
        int bg = (colorBorde >> 8) & 0xFF;
        int bb = colorBorde & 0xFF;
        
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx + 0.5f;
                float dy = y - cy + 0.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / radioMax);
                // Suavizado suave en los bordes
                t = t * t * (3.0f - 2.0f * t); // smoothstep
                
                int r = (int) (cr + (br - cr) * t);
                int g = (int) (cg + (bg - cg) * t);
                int b = (int) (cb + (bb - cb) * t);
                int a = (int) (255 * (1.0f - t * 0.3f)); // Centro más opaco
                
                pix[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        return pix;
    }
    
    public static Sprite crearAgua(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Agua con gradiente y transparencia en bordes
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - lado / 2f;
                float dy = y - lado / 2f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / (lado / 2f));
                
                int r = (int) (0x00 + 0x33 * t);
                int g = (int) (0x66 + 0x33 * t);
                int b = (int) (0xCC + 0x33 * t);
                int a = (int) (255 * (1.0f - t * 0.4f));
                
                s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        // Patrón de ondas sutiles
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int idx = x + y * lado;
                int a = (s.pixeles[idx] >> 24) & 0xFF;
                if (a > 0) {
                    float wave = (float) Math.sin(x * 0.5 + y * 0.3) * 0.1f;
                    int r = Math.min(255, Math.max(0, ((s.pixeles[idx] >> 16) & 0xFF) + (int)(wave * 50)));
                    int g = Math.min(255, Math.max(0, ((s.pixeles[idx] >> 8) & 0xFF) + (int)(wave * 30)));
                    int b = Math.min(255, Math.max(0, (s.pixeles[idx] & 0xFF) + (int)(wave * 20)));
                    s.pixeles[idx] = (a << 24) | (r << 16) | (g << 8) | b;
                }
            }
        }
        return s;
    }
    
    private static Sprite crearPiedraDetallada(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Base con ruido
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int noise = ((x * 7 + y * 13) % 7) - 3;
                int brillo = Math.max(60, Math.min(200, 120 + noise * 12));
                s.pixeles[x + y * lado] = 0xFF000000 | (brillo << 16) | (brillo << 8) | brillo;
            }
        }
        // Bordes más oscuros con suavizado
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float edgeDist = Math.min(Math.min(x, lado - 1 - x), Math.min(y, lado - 1 - y));
                if (edgeDist < 3) {
                    float t = edgeDist / 3.0f;
                    int idx = x + y * lado;
                    int r = (s.pixeles[idx] >> 16) & 0xFF;
                    int g = (s.pixeles[idx] >> 8) & 0xFF;
                    int b = s.pixeles[idx] & 0xFF;
                    r = (int) (r * t + 64 * (1 - t));
                    g = (int) (g * t + 64 * (1 - t));
                    b = (int) (b * t + 64 * (1 - t));
                    s.pixeles[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        return s;
    }
    
    private static Sprite crearArbol(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Transparente base
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        Random rnd = new Random(0x9E3779B9);
        
        // ============ TRONCO DETALLADO ============
        // Tronco principal con textura de corteza
        for (int y = lado - 10; y < lado; y++) {
            for (int x = cx - 3; x <= cx + 3; x++) {
                if (x >= 0 && x < lado) {
                    float t = (y - (lado - 10)) / 10.0f;
                    int baseR = 101, baseG = 67, baseB = 33;
                    // Variación de textura de corteza
                    int noise = ((x * 7 + y * 13) & 3) - 1;
                    int r = Math.max(60, Math.min(140, baseR + noise * 15));
                    int g = Math.max(40, Math.min(90, baseG + noise * 10));
                    int b = Math.max(20, Math.min(50, baseB + noise * 8));
                    // Raíces en la base
                    if (y >= lado - 2 && Math.abs(x - cx) <= 4) {
                        r = Math.max(60, r - 20); g = Math.max(40, g - 15); b = Math.max(20, b - 10);
                    }
                    s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        
        // Detalles de corteza (líneas verticales oscuras)
        for (int y = lado - 10; y < lado - 1; y++) {
            if ((y + cx) % 3 == 0) {
                if (cx - 3 >= 0) s.pixeles[(cx - 3) + y * lado] = 0xFF5D3A1A;
                if (cx + 3 < lado) s.pixeles[(cx + 3) + y * lado] = 0xFF5D3A1A;
            }
        }
        
        // ============ COPA ORGÁNICA (ROBLE) ============
        // Múltiples capas de follaje para volumen
        int[] capasCopa = {lado - 12, lado - 8, lado - 4}; // Alturas base de cada capa
        int[] radiosCopa = {9, 7, 5};
        int[][] coloresCopa = {
            {34, 120, 34},   // Verde oscuro base
            {50, 160, 50},   // Verde medio
            {70, 200, 70}    // Verde claro (puntas)
        };
        
        for (int capa = 0; capa < 3; capa++) {
            int cy = capasCopa[capa];
            int radio = radiosCopa[capa];
            int cr = coloresCopa[capa][0], cg = coloresCopa[capa][1], cb = coloresCopa[capa][2];
            
            for (int y = -radio; y <= radio; y++) {
                int radioY = (int) (radio * Math.sqrt(1.0 - (float)(y * y) / (radio * radio)));
                for (int x = -radioY; x <= radioY; x++) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x * x + y * y) / radio;
                        // Noise orgánico para forma irregular
                        float noise = (float) (Math.sin(x * 0.8 + y * 1.2) * 0.15 + Math.sin(x * 1.5 - y * 0.7) * 0.1);
                        float edge = 1.0f - Math.min(1.0f, dist + noise);
                        if (edge > 0.15f) {
                            int r = (int) (cr * (0.7f + edge * 0.3f));
                            int g = (int) (cg * (0.7f + edge * 0.3f));
                            int b = (int) (cb * (0.7f + edge * 0.3f));
                            int a = (int) (255 * (0.85f + edge * 0.15f));
                            s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                }
            }
        }
        
        // ============ REFLEJOS / BRILLOS SUPERIORES ============
        for (int y = 3; y <= 8; y++) {
            int anchoB = 8 - y / 2;
            for (int x = -anchoB; x <= anchoB; x++) {
                int px = cx + x;
                int py = y;
                if (px >= 0 && px < lado && py < lado && s.pixeles[px + py * lado] != 0) {
                    int orig = s.pixeles[px + py * lado];
                    int r = Math.min(255, ((orig >> 16) & 0xFF) + 40);
                    int g = Math.min(255, ((orig >> 8) & 0xFF) + 50);
                    int b = Math.min(255, (orig & 0xFF) + 30);
                    s.pixeles[px + py * lado] = (orig & 0xFF000000) | (r << 16) | (g << 8) | b;
                }
            }
        }
        
        // ============ HOJAS INDIVIDUALES SOBRESALEN ============
        for (int i = 0; i < 18; i++) {
            int lx = cx + (int)(Math.sin(i * 1.7) * (8 + i % 4));
            int ly = 4 + (int)(Math.cos(i * 2.3) * (6 + i % 3));
            if (lx >= 1 && lx < lado - 1 && ly >= 1 && ly < lado - 10) {
                int idx = lx + ly * lado;
                if (s.pixeles[idx] != 0 || s.pixeles[idx + lado] != 0) {
                    int color = (i % 3 == 0) ? 0xFF4CAF50 : (i % 3 == 1 ? 0xFF66BB6A : 0xFF81C784);
                    s.pixeles[idx] = color;
                }
            }
        }
        
        return s;
    }
    
    /**
     * Crea un arbusto decorativo detallado (césped redondeado con múltiples capas de verde).
     * No es sólido: se dibuja sobre el suelo como adorno visual.
     */
    private static Sprite crearArbusto(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0; // Transparente base

        int cx = lado / 2;
        int cy = lado / 2 + 2;

        // Múltiples capas de césped redondeado para volumen
        for (int capa = 0; capa < 3; capa++) {
            int radio = 10 - capa * 2;
            int offsetY = capa * 2;
            for (int y = -radio; y <= radio; y++) {
                for (int x = -radio; x <= radio; x++) {
                    if (x * x + y * y <= radio * radio) {
                        int px = cx + x;
                        int py = cy + y - offsetY;
                        if (px >= 0 && px < lado && py >= 0 && py < lado) {
                            float dist = (float) Math.sqrt(x * x + y * y) / radio;
                            int r = (int) (60 + (capa == 0 ? 40 : capa == 1 ? 20 : 0) * (1 - dist));
                            int g = (int) (140 + (capa == 0 ? 30 : capa == 1 ? 40 : 20) * (1 - dist));
                            int b = (int) (60 + (capa == 0 ? 20 : capa == 1 ? 30 : 10) * (1 - dist));
                            int a = (int) (255 * (1.0f - dist * 0.15f));
                            s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                }
            }
        }

        // Detalles: briznas que sobresalen
        for (int i = 0; i < 12; i++) {
            int bx = (i * 13 + 5) % (lado - 4) + 2;
            int by = (i * 7 + 3) % (lado - 4) + 2;
            int bidx = bx + by * lado;
            int verde = (i % 2 == 0) ? 0xFF4CAF50 : 0xFF8BC34A;
            s.pixeles[bidx] = verde;
            if (bx + 1 < lado) s.pixeles[bidx + 1] = 0xFF2E7D32;
            if (by + 1 < lado) s.pixeles[bidx + lado] = 0xFF66BB6A;
        }

        return s;
    }

    // ==================== VARIANTES DE ÁRBOLES ====================

    private static Sprite crearPino(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        
        // ============ TRONCO PINO ============
        for (int y = lado - 8; y < lado; y++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                if (x >= 0 && x < lado) {
                    float t = (y - (lado - 8)) / 8.0f;
                    int r = (int) (80 + (50 - 80) * t);
                    int g = (int) (50 + (30 - 50) * t);
                    int b = (int) (25 + (10 - 25) * t);
                    // Textura corteza
                    if ((x + y) % 2 == 0) { r -= 10; g -= 8; b -= 5; }
                    s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        
        // ============ COPA PINO (capas triangulares apiladas) ============
        int[] niveles = {lado - 9, lado - 13, lado - 17, lado - 21, 2};
        for (int nivel = 0; nivel < niveles.length; nivel++) {
            int cy = niveles[nivel];
            int radio = 8 - nivel * 2;
            if (radio < 2) radio = 2;
            float verde = 0.4f + nivel * 0.1f;
            for (int y = -radio; y <= radio; y++) {
                int anchoY = radio - Math.abs(y);
                for (int x = -anchoY; x <= anchoY; x++) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float distCentro = Math.abs(x) / (float) Math.max(1, anchoY);
                        int r = (int) (10 + 20 * verde * (1 - distCentro));
                        int g = (int) (60 + 80 * verde * (1 - distCentro * 0.7f));
                        int b = (int) (10 + 15 * verde * (1 - distCentro));
                        int a = (int) (255 * (0.7f + (1 - distCentro) * 0.3f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        
        // Copete superior brillante
        for (int y = 2; y <= 4; y++) {
            for (int x = -2; x <= 2; x++) {
                int px = cx + x, py = y;
                if (px >= 0 && px < lado && py < lado) {
                    s.pixeles[px + py * lado] = 0xFF4CAF50;
                }
            }
        }
        
        return s;
    }

    private static Sprite crearArbolSeco(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        Random rnd = new Random(0xDEADBEEF);
        
        // ============ TRONCO MUERTO CON RAMAS ============
        for (int y = lado - 12; y < lado; y++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                if (x >= 0 && x < lado) {
                    int r = 90 + rnd.nextInt(20), g = 70 + rnd.nextInt(15), b = 50 + rnd.nextInt(10);
                    s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        
        // Ramas principales (salpican hacia los lados)
        int[][] ramas = {{-6, -2}, {6, -2}, {-5, -5}, {5, -5}, {-7, -8}, {7, -8}};
        for (int[] r : ramas) {
            int bx = cx + r[0], by = lado - 10 + r[1];
            for (int i = 0; i < 3; i++) {
                int px = bx + (rnd.nextInt(3) - 1), py = by + (rnd.nextInt(3) - 1);
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    s.pixeles[px + py * lado] = 0xFF6B5540;
                }
            }
        }
        
        // ============ POCAS HOJAS SECAS CAÉNTICAS ============
        for (int i = 0; i < 25; i++) {
            int lx = cx + (rnd.nextInt(15) - 7);
            int ly = 4 + rnd.nextInt(lado - 16);
            if (lx >= 1 && lx < lado - 1 && ly >= 1 && ly < lado - 10) {
                int color = new int[]{0xFF8B6914, 0xFFCD853F, 0xFFDEB887, 0xFFA0522D}[rnd.nextInt(4)];
                s.pixeles[lx + ly * lado] = color;
            }
        }
        
        // Hongos en el tronco
        s.pixeles[(cx - 2) + (lado - 4) * lado] = 0xFF8B4513;
        s.pixeles[(cx + 2) + (lado - 6) * lado] = 0xFFD2691E;
        
        return s;
    }

    private static Sprite crearArbolOtonal(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        Random rnd = new Random(0xF1A11977);
        
        // ============ TRONCO OTOÑAL ============
        for (int y = lado - 10; y < lado; y++) {
            for (int x = cx - 3; x <= cx + 3; x++) {
                if (x >= 0 && x < lado) {
                    float t = (y - (lado - 10)) / 10.0f;
                    int r = (int) (139 + (100 - 139) * t);
                    int g = (int) (69 + (40 - 69) * t);
                    int b = (int) (19 + (10 - 19) * t);
                    s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        
        // ============ COPA OTOÑAL MULTICOLOR ============
        int[][] coloresOtono = {
            {220, 120, 30},  // Naranja brillante
            {200, 60, 20},   // Rojo ladrillo
            {230, 180, 30},  // Amarillo dorado
            {180, 90, 20},   // Rojo oscuro
            {240, 150, 40}   // Ámbar
        };
        
        for (int y = 2; y < lado - 10; y++) {
            int radio = (lado - 12 - y) / 2 + 5;
            for (int x = cx - radio; x <= cx + radio; x++) {
                if (x >= 0 && x < lado) {
                    int dist = (x - cx) * (x - cx) + (y - (lado - 12)) * (y - (lado - 12));
                    if (dist <= radio * radio) {
                        float t = (float) Math.sqrt(dist) / radio;
                        // Patrón determinista pero variado
                        int colorIdx = (x * 7 + y * 11 + 13) % coloresOtono.length;
                        int[] c = coloresOtono[colorIdx];
                        int r = (int) (c[0] * (1.0f - t * 0.25f));
                        int g = (int) (c[1] * (1.0f - t * 0.3f));
                        int b = (int) (c[2] * (1.0f - t * 0.35f));
                        int a = (int) (255 * (1.0f - t * 0.15f));
                        s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        
        // Hojas cayendo (partículas decorativas)
        for (int i = 0; i < 12; i++) {
            int lx = cx + (int)(Math.sin(i * 1.3) * (10 + i % 5));
            int ly = (int)(Math.cos(i * 0.7) * 6 + lado - 14 - i);
            if (lx >= 1 && lx < lado - 1 && ly >= 1 && ly < lado - 1) {
                s.pixeles[lx + ly * lado] = coloresOtono[i % coloresOtono.length][0] << 16 | 
                    coloresOtono[i % coloresOtono.length][1] << 8 | 
                    coloresOtono[i % coloresOtono.length][2] | 0xFF000000;
            }
        }
        
        // Montículo de hojas en la base
        for (int x = cx - 5; x <= cx + 5; x++) {
            if (x >= 0 && x < lado) {
                int py = lado - 2;
                s.pixeles[x + py * lado] = 0xFFD2691E;
                s.pixeles[x + (py - 1) * lado] = 0xFFCD853F;
            }
        }
        
        return s;
    }

    // ==================== NUEVAS VARIANTES DE ÁRBOLES ====================

    /** Árbol invernal con nieve en las ramas */
    private static Sprite crearArbolInvernal(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        
        // Tronco oscuro
        for (int y = lado - 10; y < lado; y++) {
            for (int x = cx - 3; x <= cx + 3; x++) {
                if (x >= 0 && x < lado) {
                    s.pixeles[x + y * lado] = 0xFF3D2E25;
                }
            }
        }
        
        // Copas con nieve (3 capas)
        int[] capasCy = {lado - 12, lado - 8, lado - 4};
        int[] capasRadio = {9, 7, 5};
        int[][] capasColor = {
            {230, 240, 255},  // Base blanca azulada
            {255, 255, 255},   // Nieve pura
            {200, 220, 255}    // Hielo en puntas
        };
        
        for (int capa = 0; capa < 3; capa++) {
            int cy = capasCy[capa];
            int radio = capasRadio[capa];
            int r = capasColor[capa][0], g = capasColor[capa][1], b = capasColor[capa][2];
            for (int y = -radio; y <= radio; y++) {
                int anchoY = (int) (radio * Math.sqrt(1.0 - (float)(y * y) / (radio * radio)));
                for (int x = -anchoY; x <= anchoY; x++) {
                    int px = cx + x, py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float noise = (float) (Math.sin(x * 0.9 + y * 1.1) * 0.1);
                        double dist = Math.sqrt(x * x + y * y);
                        float edge = 1.0f - Math.min(1.0f, (float)(dist / radio) + noise);
                        if (edge > 0.2f) {
                            int a = (int) (255 * (0.7f + edge * 0.3f));
                            s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                }
            }
        }
        
        // Carámbanos en las puntas
        for (int i = 0; i < 10; i++) {
            int ix = cx + (int)(Math.sin(i) * 8);
            int iy = 3 + (int)(Math.cos(i * 1.5) * 5);
            if (ix >= 0 && ix < lado && iy >= 0 && iy < lado) {
                for (int k = 0; k < 3; k++) {
                    int py = iy + k;
                    if (py >= 0 && py < lado) s.pixeles[ix + py * lado] = 0xFFA0D0FF;
                }
            }
        }
        
        // Montículo de nieve en base
        for (int x = cx - 6; x <= cx + 6; x++) {
            if (x >= 0 && x < lado) {
                s.pixeles[x + (lado - 2) * lado] = 0xFFFFFFFF;
                s.pixeles[x + (lado - 3) * lado] = 0xFFE8F0FE;
            }
        }
        return s;
    }

    /** Árbol de selva: follaje denso, verde vibrante, enredaderas */
    private static Sprite crearArbolSelva(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        Random rnd = new Random(0x1A161E);
        
        // Tronco grueso con musgo
        for (int y = lado - 12; y < lado; y++) {
            for (int x = cx - 4; x <= cx + 4; x++) {
                if (x >= 0 && x < lado) {
                    int baseR = 60, baseG = 40, baseB = 25;
                    int r = baseR + ((x + y) % 3) * 15;
                    int g = baseG + ((x * 2 + y) % 3) * 10;
                    s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | (baseB << 8);
                }
            }
        }
        
        // Musgo en tronco
        s.pixeles[(cx - 3) + (lado - 6) * lado] = 0xFF4CAF50;
        s.pixeles[(cx + 3) + (lado - 4) * lado] = 0xFF66BB6A;
        
        // Follaje denso multinivel (4 capas)
        int[] selvaCy = {lado - 14, lado - 10, lado - 6, lado - 2};
        int[] selvaRadio = {10, 8, 6, 4};
        int[][] selvaColor = {
            {20, 100, 20},
            {40, 140, 30},
            {60, 180, 40},
            {80, 220, 60}
        };
        
        for (int capa = 0; capa < 4; capa++) {
            int cy = selvaCy[capa];
            int radio = selvaRadio[capa];
            int cr = selvaColor[capa][0], cg = selvaColor[capa][1], cb = selvaColor[capa][2];
            for (int y = -radio; y <= radio; y++) {
                int anchoY = (int) (radio * Math.sqrt(1.0 - (float)(y * y) / (radio * radio))) + 1;
                for (int x = -anchoY; x <= anchoY; x++) {
                    int px = cx + x, py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float noise = (float) (Math.sin(x * 0.7 + y * 1.3) * 0.2);
                        double dist = Math.sqrt(x * x + y * y);
                        float edge = 1.0f - Math.min(1.0f, (float)(dist / radio) + noise);
                        if (edge > 0.1f) {
                            int r = (int) (cr * (0.6f + edge * 0.4f));
                            int g = (int) (cg * (0.6f + edge * 0.4f));
                            int b = (int) (cb * (0.6f + edge * 0.4f));
                            int a = (int) (255 * (0.9f + edge * 0.1f));
                            s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                }
            }
        }
        
        // Enredaderas colgando
        for (int i = 0; i < 12; i++) {
            int vx = cx + (int)(Math.sin(i * 0.8) * 11);
            int vy = lado - 16 + i;
            if (vx >= 0 && vx < lado && vy < lado) {
                s.pixeles[vx + vy * lado] = 0xFF2E7D32;
                if (vx + 1 < lado) s.pixeles[vx + 1 + vy * lado] = 0xFF4CAF50;
            }
        }
        
        // Flores tropicales brillantes
        int[] flores = {0xFFFF5252, 0xFFFFD54F, 0xFFE040FB, 0xFF40C4FF};
        for (int i = 0; i < 8; i++) {
            int fx = cx + rnd.nextInt(14) - 7;
            int fy = 4 + rnd.nextInt(lado - 18);
            if (fx >= 1 && fx < lado - 1 && fy >= 0 && fy < lado - 10) {
                s.pixeles[fx + fy * lado] = flores[rnd.nextInt(flores.length)];
            }
        }
        
        return s;
    }

    /** Árbol corrupto/cristal: para bioma cristal/pantano - tonos púrpura/verde enfermizo */
    private static Sprite crearArbolCorrupto(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        Random rnd = new Random(0xC0FFEE1);
        
        // Tronco retorcido, oscuro con vetas púrpuras
        for (int y = lado - 12; y < lado; y++) {
            for (int x = cx - 3; x <= cx + 3; x++) {
                if (x >= 0 && x < lado) {
                    int r = 40, g = 20, b = 60;
                    if ((x + y * 2) % 7 == 0) { r = 120; g = 0; b = 180; } // Veta corrupta
                    s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        
        // Copa con cristales y tonos enfermizos (3 capas)
        int[] cristalCy = {lado - 12, lado - 8, lado - 4};
        int[] cristalRadio = {8, 6, 4};
        int[][] cristalColor = {
            {80, 20, 120},   // Púrpura oscuro
            {120, 40, 180},  // Púrpura medio
            {180, 100, 220}  // Púrpura claro/cristal
        };
        
        for (int capa = 0; capa < 3; capa++) {
            int cy = cristalCy[capa];
            int radio = cristalRadio[capa];
            int cr = cristalColor[capa][0], cg = cristalColor[capa][1], cb = cristalColor[capa][2];
            // Forma más angular/cristalina (diamante)
            for (int y = -radio; y <= radio; y++) {
                for (int x = -radio; x <= radio; x++) {
                    // Forma de diamante/cristal
                    if (Math.abs(x) + Math.abs(y) <= radio + 1) {
                        int px = cx + x, py = cy + y;
                        if (px >= 0 && px < lado && py >= 0 && py < lado) {
                            float t = (Math.abs(x) + Math.abs(y)) / (float) radio;
                            int r = (int) (cr * (1.0f - t * 0.4f));
                            int g = (int) (cg * (1.0f - t * 0.5f));
                            int b = (int) (cb * (1.0f - t * 0.3f));
                            int a = (int) (255 * (0.7f + (1 - t) * 0.3f));
                            s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                }
            }
        }
        
        // Cristales sobresalientes brillantes
        for (int i = 0; i < 15; i++) {
            int cx2 = cx + (int)(Math.sin(i * 1.1) * 9);
            int cy2 = 3 + (int)(Math.cos(i * 0.6) * 8);
            if (cx2 >= 0 && cx2 < lado && cy2 >= 0 && cy2 < lado) {
                int color = (i % 3 == 0) ? 0xFFE040FB : (i % 3 == 1 ? 0xFF00E5FF : 0xFFFFFFFF);
                s.pixeles[cx2 + cy2 * lado] = color;
            }
        }
        
        // Partículas de esporas/corrupción en base
        for (int x = cx - 5; x <= cx + 5; x++) {
            if (x >= 0 && x < lado && rnd.nextBoolean()) {
                s.pixeles[x + (lado - 2) * lado] = 0xFF8000FF;
            }
        }
        
        return s;
    }

    // ==================== VARIANTES DE ARBUSTOS ====================

    private static Sprite crearArbustoFlorido(int lado) {
        Sprite s = crearArbusto(lado);
        // Añadir flores aleatorias
        Random rnd = new Random(12345);
        for (int i = 0; i < 15; i++) {
            int x = rnd.nextInt(lado - 4) + 2;
            int y = rnd.nextInt(lado - 4) + 2;
            if (s.pixeles[x + y * lado] != 0) {
                int color = (rnd.nextInt(3) == 0) ? 0xFFFF5252 : (rnd.nextInt(2) == 0 ? 0xFFFFD54F : 0xFFFFFFFF);
                s.pixeles[x + y * lado] = color;
                if (x + 1 < lado) s.pixeles[x + 1 + y * lado] = color;
            }
        }
        return s;
    }

    private static Sprite crearArbustoSeco(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        int cy = lado / 2 + 2;
        for (int capa = 0; capa < 2; capa++) {
            int radio = 9 - capa * 2;
            int offsetY = capa * 2;
            for (int y = -radio; y <= radio; y++) {
                for (int x = -radio; x <= radio; x++) {
                    if (x * x + y * y <= radio * radio) {
                        int px = cx + x;
                        int py = cy + y - offsetY;
                        if (px >= 0 && px < lado && py >= 0 && py < lado) {
                            float dist = (float) Math.sqrt(x * x + y * y) / radio;
                            int r = (int) (120 - 20 * dist);
                            int g = (int) (100 - 20 * dist);
                            int b = (int) (60 - 10 * dist);
                            int a = (int) (200 * (1.0f - dist * 0.1f));
                            s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                }
            }
        }
        return s;
    }

    private static Sprite crearArbustoBayas(int lado) {
        Sprite s = crearArbusto(lado);
        Random rnd = new Random(54321);
        for (int i = 0; i < 10; i++) {
            int x = rnd.nextInt(lado - 4) + 2;
            int y = rnd.nextInt(lado - 4) + 2;
            if (s.pixeles[x + y * lado] != 0) {
                s.pixeles[x + y * lado] = 0xFFFF1744; // Baya roja
            }
        }
        return s;
    }

    /**
     * Crea un sprite de sombra circular suave pre-renderizado.
     * Se reutiliza para todas las entidades en lugar de calcular RadialGradientPaint cada frame.
     */
    private static Sprite crearSombra(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        int cx = lado / 2;
        int cy = lado / 2;
        float radio = lado / 2f;

        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx;
                float dy = y - cy;
                float dist = (float) Math.sqrt(dx * dx + dy * dy) / radio;
                if (dist <= 1.0f) {
                    float alpha = 120 * (1.0f - dist * dist); // Caída suave
                    int a = (int) Math.max(0, Math.min(255, alpha));
                    s.pixeles[x + y * lado] = (a << 24) | 0x000000;
                }
            }
        }
        return s;
    }

    /**
     * Crea una estela de movimiento (para dash del jugador o enemigo rápido).
     * Es una línea semitransparente que se desvanece hacia los extremos.
     */
    private static Sprite crearEstela(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        int cx = lado / 2;
        int cy = lado / 2;

        int cr = (color >> 16) & 0xFF;
        int cg = (color >> 8) & 0xFF;
        int cb = color & 0xFF;

        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx;
                float dy = y - cy;
                // Solo en una franja horizontal delgada (estela horizontal)
                if (Math.abs(dy) <= 2) {
                    float distX = Math.abs(dx) / (lado / 2f);
                    if (distX <= 1.0f) {
                        // Alpha máxima en el centro, desvaneciendo hacia los extremos
                        float alpha = 150 * (1.0f - distX * distX);
                        int a = (int) Math.max(0, Math.min(255, alpha));
                        s.pixeles[x + y * lado] = (a << 24) | (cr << 16) | (cg << 8) | cb;
                    }
                }
            }
        }
        return s;
    }

    private static Sprite crearCesped(int lado, int variante) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        Random random = new Random(0x6D2B79F5L + variante * 0x9E3779B9L);
        int[] fondos = {0xFF397F38, 0xFF3B8139, 0xFF377D36, 0xFF3D823A};
        int base = fondos[variante % fondos.length];

        // Base calmada: ligeras diferencias por tile, sin ruido estridente por píxel.
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int grano = ((x / 4 * 7 + y / 4 * 11 + variante * 3) & 3) - 1;
                s.pixeles[x + y * lado] = variarVerde(base, grano);
            }
        }

        // Unos pocos parches irregulares dan textura sin convertir el suelo en un mosaico.
        for (int i = 0; i < 5; i++) {
            int cx = 3 + random.nextInt(Math.max(1, lado - 6));
            int cy = 3 + random.nextInt(Math.max(1, lado - 6));
            int rx = 2 + random.nextInt(3);
            int ry = 2 + random.nextInt(3);
            int color = variarVerde(base, (i % 2 == 0) ? -7 : 6);
            for (int y = Math.max(0, cy - ry); y <= Math.min(lado - 1, cy + ry); y++) {
                for (int x = Math.max(0, cx - rx); x <= Math.min(lado - 1, cx + rx); x++) {
                    float dx = (x - cx) / (float) rx;
                    float dy = (y - cy) / (float) ry;
                    if (dx * dx + dy * dy <= 1.0f) s.pixeles[x + y * lado] = color;
                }
            }
        }

        // Briznas escasas y de bajo contraste; evitan la apariencia de alfombra rayada.
        for (int i = 0; i < 7; i++) {
            int x = 2 + random.nextInt(Math.max(1, lado - 4));
            int y = 2 + random.nextInt(Math.max(1, lado - 4));
            int color = variarVerde(base, (i % 2 == 0) ? 12 : -12);
            s.pixeles[x + y * lado] = color;
            if ((i & 1) == 0 && x + 1 < lado) s.pixeles[x + 1 + y * lado] = color;
            else if (y + 1 < lado) s.pixeles[x + (y + 1) * lado] = color;
        }

        // Una flor diminuta aparece solo en una de las ocho variantes.
        if (variante == 6 && lado >= 12) {
            int fx = lado / 2 + 2;
            int fy = lado / 2 - 3;
            s.pixeles[fx + fy * lado] = 0xFFFFD66B;
            if (fx + 1 < lado) s.pixeles[fx + 1 + fy * lado] = 0xFFFFD66B;
        }

        return s;
    }

    private static int variarVerde(int color, int cambio) {
        int r = Math.max(0, Math.min(255, ((color >>> 16) & 0xFF) + cambio / 2));
        int g = Math.max(0, Math.min(255, ((color >>> 8) & 0xFF) + cambio));
        int b = Math.max(0, Math.min(255, (color & 0xFF) + cambio / 3));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static Sprite crearMuro(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Patrón de ladrillos con variación de color
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                boolean ladrillo = ((y / 4) % 2 == 0) == ((x / 8) % 2 == 0);
                int baseR = ladrillo ? 85 : 60;
                int baseG = ladrillo ? 85 : 60;
                int baseB = ladrillo ? 85 : 60;
                // Variación sutil por posición
                int var = ((x * 3 + y * 7) % 15) - 7;
                int r = Math.max(30, Math.min(120, baseR + var));
                int g = Math.max(30, Math.min(120, baseG + var));
                int b = Math.max(30, Math.min(120, baseB + var));
                s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        // Bordes oscuros
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float edgeDist = Math.min(Math.min(x, lado - 1 - x), Math.min(y, lado - 1 - y));
                if (edgeDist < 2) {
                    float t = edgeDist / 2.0f;
                    int idx = x + y * lado;
                    int r = (s.pixeles[idx] >> 16) & 0xFF;
                    int g = (s.pixeles[idx] >> 8) & 0xFF;
                    int b = s.pixeles[idx] & 0xFF;
                    r = (int) (r * t + 34 * (1 - t));
                    g = (int) (g * t + 34 * (1 - t));
                    b = (int) (b * t + 34 * (1 - t));
                    s.pixeles[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        return s;
    }
    
    private static Sprite crearJugador(int lado, boolean atacando) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0; // Transparente

        int cx = lado / 2;
        int cy = lado / 2;

        // ============ PIERNAS Y BOTAS ============
        // Pierna izquierda (forma de pierna con muslo más ancho)
        for (int y = 5; y <= 16; y++) {
            for (int x = -8; x <= -1; x++) {
                if (x*x + (y-10)*(y-10) <= 40) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float t = (y - 5) / 11.0f;
                        int r = (int) (40 + 20 * t);
                        int g = (int) (60 + 20 * t);
                        int b = (int) (100 + 30 * t);
                        // Contorno oscuro en bordes
                        float dist = (float) Math.sqrt(x*x + (y-10)*(y-10)) / 6.0f;
                        if (dist > 0.88f) {
                            r = Math.max(0, r - 35);
                            g = Math.max(0, g - 35);
                            b = Math.max(0, b - 35);
                        }
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Pierna derecha
        for (int y = 5; y <= 16; y++) {
            for (int x = 1; x <= 8; x++) {
                if (x*x + (y-10)*(y-10) <= 40) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float t = (y - 5) / 11.0f;
                        int r = (int) (40 + 20 * t);
                        int g = (int) (60 + 20 * t);
                        int b = (int) (100 + 30 * t);
                        float dist = (float) Math.sqrt(x*x + (y-10)*(y-10)) / 6.0f;
                        if (dist > 0.88f) {
                            r = Math.max(0, r - 35);
                            g = Math.max(0, g - 35);
                            b = Math.max(0, b - 35);
                        }
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Botas (parte inferior oscura y gruesa)
        for (int y = cy + 14; y <= cy + 17; y++) {
            for (int x = cx - 8; x <= cx + 8; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    int botaColor = (y == cy + 16 || y == cy + 17) ? 0xFF1A1A2E : 0xFF2A2A4E;
                    s.pixeles[x + y * lado] = botaColor;
                }
            }
        }
        // Detalle de suela de bota
        int suelaY = cy + 17;
        if (suelaY >= 0 && suelaY < lado) {
            for (int x = cx - 7; x <= cx + 7; x++) {
                if (x >= 0 && x < lado) s.pixeles[x + suelaY * lado] = 0xFF0F0F1E;
            }
        }

        // ============ CUERPO Y ARMADURA ============
        // Torso con armadura azul plateada y gradiente
        for (int y = -9; y <= 8; y++) {
            for (int x = -11; x <= 11; x++) {
                if (x*x + y*y <= 121) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / 11.0f;
                        int r = (int) (50 + 40 * dist);
                        int g = (int) (140 + 50 * dist);
                        int b = (int) (220 - 30 * dist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        // Contorno más definido en bordes
                        if (dist > 0.88f) {
                            r = Math.max(0, r - 55);
                            g = Math.max(0, g - 55);
                            b = Math.max(0, b - 55);
                        }
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Placa de pecho central (armadura más brillante)
        for (int y = -3; y <= 4; y++) {
            for (int x = -6; x <= 6; x++) {
                if (x*x + y*y <= 20) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF70B0FF;
                    }
                }
            }
        }
        // Gemas en el centro del pecho
        s.pixeles[cx + (cy)*lado] = 0xFFFFD700;
        s.pixeles[cx + (cy-1)*lado] = 0xFFFFD700;
        // Hombros con armadura (más anchos y definidos)
        for (int y = -8; y <= -3; y++) {
            for (int x = -12; x <= -9; x++) {
                if (x*x + y*y <= 20) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF4080D0;
                    }
                }
            }
            for (int x = 9; x <= 12; x++) {
                if (x*x + y*y <= 20) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF4080D0;
                    }
                }
            }
        }
        // Brillo en hombros (reflejo de luz superior)
        for (int y = -8; y <= -6; y++) {
            s.pixeles[(cx-10) + (cy+y)*lado] = 0xFF90D0FF;
            s.pixeles[(cx+10) + (cy+y)*lado] = 0xFF90D0FF;
        }
        // Remaches de armadura (puntos pequeños en el torso)
        s.pixeles[(cx-7) + (cy-4)*lado] = 0xFFCCCCCC;
        s.pixeles[(cx+7) + (cy-4)*lado] = 0xFFCCCCCC;
        s.pixeles[(cx-7) + (cy+2)*lado] = 0xFFCCCCCC;
        s.pixeles[(cx+7) + (cy+2)*lado] = 0xFFCCCCCC;

        // ============ BRAZOS ============
        // Brazo izquierdo (más delgado que el torso)
        for (int y = -5; y <= 5; y++) {
            for (int x = -13; x <= -10; x++) {
                if (x*x + y*y <= 20) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF6090E0;
                    }
                }
            }
        }
        // Guantelete izquierdo (mano con armadura)
        for (int y = -4; y <= 4; y++) {
            for (int x = -15; x <= -13; x++) {
                if (Math.abs(x+14) <= 1 && Math.abs(y) <= 3) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF3060C0;
                    }
                }
            }
        }
        // Brazo derecho
        for (int y = -5; y <= 5; y++) {
            for (int x = 10; x <= 13; x++) {
                if (x*x + y*y <= 20) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF6090E0;
                    }
                }
            }
        }
        // Guantelete derecho
        for (int y = -4; y <= 4; y++) {
            for (int x = 13; x <= 15; x++) {
                if (Math.abs(x-14) <= 1 && Math.abs(y) <= 3) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF3060C0;
                    }
                }
            }
        }

        // ============ CABEZA Y ROSTRO ============
        // Cara con piel clara (círculo)
        for (int y = -15; y <= -5; y++) {
            for (int x = -8; x <= 8; x++) {
                if (x*x + (y+8)*(y+8) <= 64) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + (y+8)*(y+8)) / 8.0f;
                        int r = (int) (250 - 40 * dist);
                        int g = (int) (215 - 40 * dist);
                        int b = (int) (170 - 30 * dist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Mejillas sonrojadas (personalidad)
        s.pixeles[(cx-6) + (cy-7)*lado] = 0xFFFFB0C0;
        s.pixeles[(cx+6) + (cy-7)*lado] = 0xFFFFB0C0;
        // Casco metálico (parte superior y lados)
        for (int y = -16; y <= -9; y++) {
            for (int x = -8; x <= 8; x++) {
                if (x*x + (y+9)*(y+9) <= 64) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 50) {
                            int currR = (s.pixeles[idx] >> 16) & 0xFF;
                            int currG = (s.pixeles[idx] >> 8) & 0xFF;
                            int currB = s.pixeles[idx] & 0xFF;
                            // Mezcla con azul metálico del casco
                            currR = (int) (currR * 0.25f + 60 * 0.75f);
                            currG = (int) (currG * 0.25f + 110 * 0.75f);
                            currB = (int) (currB * 0.25f + 190 * 0.75f);
                            s.pixeles[idx] = (currA << 24) | (currR << 16) | (currG << 8) | currB;
                        }
                    }
                }
            }
        }
        // Cresta en la parte superior del casco
        int crestaY1 = cy - 16;
        int crestaY2 = cy - 17;
        for (int x = cx - 3; x <= cx + 3; x++) {
            if (x >= 0 && x < lado) {
                if (crestaY1 >= 0 && crestaY1 < lado) s.pixeles[x + crestaY1 * lado] = 0xFFD4AF37; // Dorado
                if (crestaY2 >= 0 && crestaY2 < lado) s.pixeles[x + crestaY2 * lado] = 0xFFD4AF37;
            }
        }
        // Brillo en el casco (reflejo de luz superior)
        for (int y = -15; y <= -13; y++) {
            for (int x = -5; x <= 5; x++) {
                if (x*x + (y+9)*(y+9) <= 25) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFFA0D0FF;
                    }
                }
            }
        }
        // Visor del casco (área oscura donde están los ojos)
        for (int y = -11; y <= -8; y++) {
            for (int x = -7; x <= 7; x++) {
                if (x*x + (y+8)*(y+8) <= 36) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF050510;
                    }
                }
            }
        }
        // Ojos expresivos (blancos brillantes con pupilas negras - CRUCIAL para personalidad)
        s.pixeles[(cx-4) + (cy-9)*lado] = 0xFFEEEEFF; // Ojo izquierdo blanco
        s.pixeles[(cx+4) + (cy-9)*lado] = 0xFFEEEEFF; // Ojo derecho blanco
        s.pixeles[(cx-3) + (cy-9)*lado] = 0xFF111111; // Pupila izquierda
        s.pixeles[(cx+5) + (cy-9)*lado] = 0xFF111111; // Pupila derecha
        // Brillo en los ojos (reflejo de vida)
        s.pixeles[(cx-3) + (cy-10)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx+6) + (cy-10)*lado] = 0xFFFFFFFF;
        // Sonrisa segura en la cara
        s.pixeles[(cx-1) + (cy-6)*lado] = 0xFFDD8866;
        s.pixeles[(cx+1) + (cy-6)*lado] = 0xFFDD8866;

        // ============ BORDE DE SILUETA ============
        // Contorno oscuro para destacar sobre cualquier fondo
        for (int y = -12; y <= 10; y++) {
            for (int x = -12; x <= 12; x++) {
                float dist2 = x*x + y*y;
                if (dist2 >= 95 && dist2 <= 121) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 60) {
                            int currR = Math.max(0, (s.pixeles[idx] >> 16) & 0xFF - 50);
                            int currG = Math.max(0, (s.pixeles[idx] >> 8) & 0xFF - 50);
                            int currB = Math.max(0, s.pixeles[idx] & 0xFF - 50);
                            s.pixeles[idx] = (currA << 24) | (currR << 16) | (currG << 8) | currB;
                        }
                    }
                }
            }
        }

        // ============ ATAQUE (espada) ============
        if (atacando) {
            // Espada extendida hacia la derecha con gradiente metálico
            for (int y = -3; y <= 3; y++) {
                for (int x = 12; x <= 22; x++) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float t = (x - 12) / 10.0f;
                        int r = (int) (180 + 75 * t);
                        int g = (int) (180 + 75 * t);
                        int b = (int) (190 + 65 * t);
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
            // Hoja de la espada más brillante (punta)
            for (int y = -4; y <= 4; y++) {
                for (int x = 20; x <= 26; x++) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float t = (x - 20) / 6.0f;
                        int brillo = (int) (230 + 25 * (1 - t));
                        s.pixeles[px + py * lado] = 0xFF000000 | (brillo << 16) | (brillo << 8) | brillo;
                    }
                }
            }
            // Empuñadura de la espada (marrón oscuro)
            for (int y = -2; y <= 2; y++) {
                for (int x = 10; x <= 12; x++) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF4A3728;
                    }
                }
            }
            // Resplandor mágico alrededor de la espada
            for (int y = -5; y <= 5; y++) {
                for (int x = 24; x <= 28; x++) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 0) {
                            s.pixeles[idx] = 0xFF50A0FF | ((currA >> 1) << 24);
                        }
                    }
                }
            }
        }
        return s;
    }
    
    private static Sprite crearEnemigo(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2;
        // Cuerpo de slime con forma orgánica (ligeramente achatada, no perfectamente circular)
        for (int y = -15; y <= 15; y++) {
            for (int x = -15; x <= 15; x++) {
                // Forma elíptica más orgánica: más ancha que alta
                float fx = x / 15.0f;
                float fy = y / 17.0f;
                if (fx*fx + fy*fy <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(fx*fx + fy*fy);
                        // Suavizado en bordes (step function suave)
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 50);
                        int bg = Math.max(0, cg - 50);
                        int bb = Math.max(0, cb - 50);
                        
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Destellos de gelatina (reflejos de luz en el cuerpo)
        int crG = (color >> 16) & 0xFF;
        int cgG = (color >> 8) & 0xFF;
        int cbG = color & 0xFF;
        int destelloR = Math.min(255, crG + 60);
        int destelloG = Math.min(255, cgG + 60);
        int destelloB = Math.min(255, cbG + 60);
        // Destello principal (arriba izquierda)
        for (int y = -10; y <= -6; y++) {
            for (int x = -11; x <= -7; x++) {
                if (x*x + y*y <= 20) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 120) {
                            s.pixeles[idx] = (currA << 24) | (destelloR << 16) | (destelloG << 8) | destelloB;
                        }
                    }
                }
            }
        }
        // Destello secundario (abajo derecha)
        for (int y = 6; y <= 10; y++) {
            for (int x = 7; x <= 11; x++) {
                if (x*x + y*y <= 20) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 120) {
                            s.pixeles[idx] = (currA << 24) | (destelloR << 16) | (destelloG << 8) | destelloB;
                        }
                    }
                }
            }
        }
        // Ojos muy expresivos (blanco brillante con contorno definido y pupilas con reflejo)
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                if (Math.abs(dx) + Math.abs(dy) <= 2) {
                    int px = cx - 5 + dx;
                    int py = cy - 4 + dy;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFFFFFFFF;
                    }
                    px = cx + 5 + dx;
                    py = cy - 4 + dy;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFFFFFFFF;
                    }
                }
            }
        }
        // Pupilas negras con brillo (ojos de slime vivos)
        s.pixeles[(cx-4) + (cy-4)*lado] = 0xFF111111;
        s.pixeles[(cx+6) + (cy-4)*lado] = 0xFF111111;
        s.pixeles[(cx-3) + (cy-4)*lado] = 0xFFFFFFFF; // Reflejo ojo izquierdo
        s.pixeles[(cx+7) + (cy-4)*lado] = 0xFFFFFFFF; // Reflejo ojo derecho
        // Brillo adicional alrededor de los ojos (halo de vida)
        s.pixeles[(cx-6) + (cy-5)*lado] = 0xFFEEEEEE;
        s.pixeles[(cx+8) + (cy-5)*lado] = 0xFFEEEEEE;
        // Boca pequeña (sonrisa traviesa)
        for (int dx = -2; dx <= 2; dx++) {
            int bx = cx + dx;
            int by = cy + 4;
            if (bx >= 0 && bx < lado && by >= 0 && by < lado) {
                s.pixeles[bx + by*lado] = 0xFF333333;
            }
        }
        // Lengua pequeña saliendo (detalle de personalidad)
        s.pixeles[cx + (cy+5)*lado] = 0xFFFF6666;
        // Manchas en el cuerpo para más definición (textura de slime)
        int crM = (color >> 16) & 0xFF;
        int cgM = (color >> 8) & 0xFF;
        int cbM = color & 0xFF;
        int manchaR = Math.max(0, crM - 70);
        int manchaG = Math.max(0, cgM - 70);
        int manchaB = Math.max(0, cbM - 70);
        // Mancha 1 (izquierda arriba)
        for (int y = -11; y <= -7; y++) {
            for (int x = -12; x <= -8; x++) {
                if (x*x + y*y <= 30) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 100) {
                            s.pixeles[idx] = (currA << 24) | (manchaR << 16) | (manchaG << 8) | manchaB;
                        }
                    }
                }
            }
        }
        // Mancha 2 (derecha abajo)
        for (int y = 7; y <= 11; y++) {
            for (int x = 8; x <= 12; x++) {
                if (x*x + y*y <= 30) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 100) {
                            s.pixeles[idx] = (currA << 24) | (manchaR << 16) | (manchaG << 8) | manchaB;
                        }
                    }
                }
            }
        }
        // Borde exterior más oscuro y definido para destacar sobre el fondo
        for (int y = -15; y <= 15; y++) {
            for (int x = -15; x <= 15; x++) {
                float fx = x / 15.0f;
                float fy = y / 17.0f;
                float dist2 = fx*fx + fy*fy;
                if (dist2 >= 0.85f && dist2 <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 100) {
                            int currR = (s.pixeles[idx] >> 16) & 0xFF;
                            int currG = (s.pixeles[idx] >> 8) & 0xFF;
                            int currB = s.pixeles[idx] & 0xFF;
                            currR = Math.max(0, currR - 60);
                            currG = Math.max(0, currG - 60);
                            currB = Math.max(0, currB - 60);
                            s.pixeles[idx] = (currA << 24) | (currR << 16) | (currG << 8) | currB;
                        }
                    }
                }
            }
        }
        return s;
    }
    
    private static Sprite crearCorazon(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2 + 2;
        // Forma de corazón con gradiente
        for (int y = -8; y <= 8; y++) {
            for (int x = -10; x <= 10; x++) {
                double dx = x / 10.0;
                double dy = y / 8.0;
                double r = dx*dx + dy*dy - Math.abs(dx)*0.5;
                if (r < 1.0) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / 12.0f;
                        int rojo = (dist < 0.4f) ? 0xFF4444 : 0xFF0000;
                        int rr = (rojo >> 16) & 0xFF;
                        int rg = (rojo >> 8) & 0xFF;
                        int rb = rojo & 0xFF;
                        int a = (int) (255 * (1.0f - dist * 0.3f));
                        s.pixeles[px + py * lado] = (a << 24) | (rr << 16) | (rg << 8) | rb;
                    }
                }
            }
        }
        // Brillo
        s.pixeles[(cx-3) + (cy-3)*lado] = 0xFFFF6666;
        return s;
    }
    
    private static Sprite crearMoneda(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 12;
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int dorado = (dist < 0.6f) ? 0xFFF200 : 0xFFD700;
                        int r = (dorado >> 16) & 0xFF;
                        int g = (dorado >> 8) & 0xFF;
                        int b = dorado & 0xFF;
                        int a = (int) (255 * (1.0f - dist * 0.2f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Símbolo $ (gris muy oscuro, no negro puro)
        s.pixeles[cx + (cy-2)*lado] = 0xFF111111;
        s.pixeles[cx + (cy-1)*lado] = 0xFF111111;
        s.pixeles[cx + cy*lado] = 0xFF111111;
        s.pixeles[cx + (cy+1)*lado] = 0xFF111111;
        s.pixeles[cx + (cy+2)*lado] = 0xFF111111;
        return s;
    }
    
    private static Sprite crearXPOrb(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2;
        // Orbe azul brillante con halo y gradiente radial
        for (int y = -10; y <= 10; y++) {
            for (int x = -10; x <= 10; x++) {
                if (x*x + y*y <= 100) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / 10.0f;
                        int r, g, b;
                        if (dist < 0.3f) {
                            // Centro muy claro
                            r = 136; g = 204; b = 255;
                        } else if (dist < 0.7f) {
                            // Azul medio
                            r = 0; g = 136; b = 255;
                        } else {
                            // Azul oscuro borde
                            r = 0; g = 68; b = 204;
                        }
                        int a = (int) (255 * (1.0f - dist * 0.4f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Brillo central
        s.pixeles[cx + cy * lado] = 0xFFFFFFFF;
        return s;
    }
    
    private static Sprite crearAtaque(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0; // Transparente
        
        int cx = lado / 2;
        int cy = lado / 2;
        // Efecto de corte/espada (triángulo brillante con alpha degradado)
        for (int y = -8; y <= 8; y++) {
            int anchoCorte = 8 - Math.abs(y);
            for (int x = 0; x <= anchoCorte; x++) {
                int px = cx + x;
                int py = cy + y;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    float t = 1.0f - (float) x / (anchoCorte + 1);
                    int brillo = (int) (255 * t);
                    if (brillo > 0) {
                        int a = (int) (255 * t);
                        s.pixeles[px + py * lado] = (a << 24) | (brillo << 16) | (brillo << 8) | brillo;
                    }
                }
            }
        }
        return s;
    }
    
    // Partícula con gradiente radial suave (centro brillante, bordes desvanecidos)
    private static Sprite crearParticula(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2;
        float radioMax = lado / 2.0f;
        
        int cr = (color >> 16) & 0xFF;
        int cg = (color >> 8) & 0xFF;
        int cb = color & 0xFF;
        
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx + 0.5f;
                float dy = y - cy + 0.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / radioMax);
                // Suavizado exponencial para bordes muy suaves
                t = t * t * t * (t * (t * 6 - 15) + 10); // smootherstep
                
                int alpha = (int) (255 * (1.0f - t));
                if (alpha > 0) {
                    s.pixeles[x + y * lado] = (alpha << 24) | (cr << 16) | (cg << 8) | cb;
                }
            }
        }
        return s;
    }

    // ===== PARTÍCULAS AVANZADAS =====

    /** Partícula de fuego: naranja brillante, centro más intenso, usada en jefe y lava. */
    private static Sprite crearParticulaFuego(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        int cy = lado / 2;
        float radioMax = lado / 2.0f;
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx + 0.5f;
                float dy = y - cy + 0.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / radioMax);
                t = t * t * t * (t * (t * 6 - 15) + 10);
                // Fuego: centro amarillo brillante, bordes naranja-rojo oscuros
                int r, g, b, a;
                if (t < 0.3f) {
                    r = 255; g = 255; b = 150; a = 220;
                } else if (t < 0.6f) {
                    r = 255; g = 140; b = 0; a = 180;
                } else {
                    r = 200; g = 50; b = 0; a = 100;
                }
                a = (int) (a * (1.0f - t));
                if (a > 0) {
                    s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                }
            }
        }
        return s;
    }

    /** Partícula de humo: gris difuso, para explosiones y muerte. */
    private static Sprite crearParticulaHumo(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        int cy = lado / 2;
        float radioMax = lado / 2.0f;
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx + 0.5f;
                float dy = y - cy + 0.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / radioMax);
                t = t * t * t * (t * (t * 6 - 15) + 10);
                // Humo: gris oscuro con bordes muy difusos
                int gris = 120;
                int a = (int) (100 * (1.0f - t));
                if (a > 0) {
                    s.pixeles[x + y * lado] = (a << 24) | (gris << 16) | (gris << 8) | gris;
                }
            }
        }
        return s;
    }

    /** Partícula de magia: púrpura brillante, para ataques y jefe. */
    private static Sprite crearParticulaMagia(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        int cy = lado / 2;
        float radioMax = lado / 2.0f;
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx + 0.5f;
                float dy = y - cy + 0.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / radioMax);
                t = t * t * t * (t * (t * 6 - 15) + 10);
                // Magia: púrpura brillante con destello azul
                int r = 170; int g = 0; int b = 255;
                int a = (int) (160 * (1.0f - t));
                if (a > 0) {
                    s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                }
            }
        }
        return s;
    }

    /** Partícula de sangre: rojo oscuro, para daño y muerte. */
    private static Sprite crearParticulaSangre(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        int cx = lado / 2;
        int cy = lado / 2;
        float radioMax = lado / 2.0f;
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - cx + 0.5f;
                float dy = y - cy + 0.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / radioMax);
                t = t * t * t * (t * (t * 6 - 15) + 10);
                // Sangre: rojo oscuro profundo
                int r = 100; int g = 0; int b = 0;
                int a = (int) (140 * (1.0f - t));
                if (a > 0) {
                    s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                }
            }
        }
        return s;
    }

    // Mantener crearParticula(int) por compatibilidad (color blanco por defecto)
    private static Sprite crearParticula(int lado) {
        return crearParticula(lado, 0xFFFFFF);
    }

    /**
     * Crea un enemigo rápido (slime azul, más pequeño y veloz).
     */
    private static Sprite crearEnemigoRapido(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 10; // Más pequeño que el enemigo normal
        
        // Cuerpo alargado horizontal (velocidad)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio - 2; x <= radio + 2; x++) {
                if (x*x + y*y <= radio*radio + 4) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / (radio + 2.0f);
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 40);
                        int bg = Math.max(0, cg - 40);
                        int bb = Math.max(0, cb - 40);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Ojos de velocidad (blancos con pupila negra)
        s.pixeles[(cx-4) + (cy-4)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx+4) + (cy-4)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx-3) + (cy-4)*lado] = 0xFF000000;
        s.pixeles[(cx+5) + (cy-4)*lado] = 0xFF000000;
        // Rastro de velocidad (líneas detrás)
        for (int i = 0; i < 3; i++) {
            int rx = cx - 14 + i * 2;
            int ry = cy + (i % 2 == 0 ? -2 : 2);
            if (rx >= 0 && rx < lado && ry >= 0 && ry < lado) {
                s.pixeles[rx + ry * lado] = 0xFF44AAFF;
            }
        }
        return s;
    }

    /**
     * Crea un enemigo tanque (slime gris, más grande y grueso).
     */
    private static Sprite crearEnemigoTanque(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 14; // Más grande
        
        // Cuerpo muy grueso y redondo
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 30);
                        int bg = Math.max(0, cg - 30);
                        int bb = Math.max(0, cb - 30);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.05f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Armadura (líneas oscuras alrededor)
        for (int y = -radio - 1; y <= radio + 1; y++) {
            for (int x = -radio - 1; x <= radio + 1; x++) {
                if (x*x + y*y >= radio*radio + 10 && x*x + y*y <= (radio+1)*(radio+1)) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 100) {
                            int currR = (s.pixeles[idx] >> 16) & 0xFF;
                            int currG = (s.pixeles[idx] >> 8) & 0xFF;
                            int currB = s.pixeles[idx] & 0xFF;
                            currR = Math.max(0, currR - 50);
                            currG = Math.max(0, currG - 50);
                            currB = Math.max(0, currB - 50);
                            s.pixeles[idx] = (currA << 24) | (currR << 16) | (currG << 8) | currB;
                        }
                    }
                }
            }
        }
        // Ojos pequeños (tanque = menos expresivo)
        s.pixeles[(cx-3) + (cy-3)*lado] = 0xFF444444;
        s.pixeles[(cx+3) + (cy-3)*lado] = 0xFF444444;
        return s;
    }

    /**
     * Crea un jefe final (más grande, morado, con corona y ojos brillantes).
     */
    private static Sprite crearJefe(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2 + 2;
        int radio = 18; // Mucho más grande
        
        // Cuerpo principal (más grande y ovalado)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio - 2; x <= radio + 2; x++) {
                if (x*x/(radio*radio) + y*y/(radio*radio) <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / (radio + 2.0f);
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 40);
                        int bg = Math.max(0, cg - 40);
                        int bb = Math.max(0, cb - 40);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.08f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Corona detallada (puntos dorados con joyas rojas)
        for (int i = 0; i < 5; i++) {
            int cxCorona = cx - radio + i * (radio * 2 / 4);
            int cyCorona = cy - radio - 4;
            for (int dy = -4; dy <= 0; dy++) {
                for (int dx = -3; dx <= 3; dx++) {
                    int px = cxCorona + dx;
                    int py = cyCorona + dy;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        if (Math.abs(dx) + Math.abs(dy) <= 4) {
                            s.pixeles[px + py * lado] = 0xFFFFD700; // Dorado base
                        }
                        // Joyas rojas en los picos de la corona
                        if (Math.abs(dx) == 0 && dy == -4) {
                            s.pixeles[px + py * lado] = 0xFFFF0000; // Joya roja
                        }
                    }
                }
            }
        }
        // Placas de armadura en el pecho del jefe (detalle de autoridad)
        for (int y = -3; y <= 3; y++) {
            for (int x = -8; x <= 8; x++) {
                if (x*x + y*y <= 64) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        int idx = px + py * lado;
                        int currA = (s.pixeles[idx] >> 24) & 0xFF;
                        if (currA > 100) {
                            int currR = (s.pixeles[idx] >> 16) & 0xFF;
                            int currG = (s.pixeles[idx] >> 8) & 0xFF;
                            int currB = s.pixeles[idx] & 0xFF;
                            // Mezcla con color de armadura más oscuro
                            currR = (int) (currR * 0.6f + 40 * 0.4f);
                            currG = (int) (currG * 0.6f + 20 * 0.4f);
                            currB = (int) (currB * 0.6f + 60 * 0.4f);
                            s.pixeles[idx] = (currA << 24) | (currR << 16) | (currG << 8) | currB;
                        }
                    }
                }
            }
        }
        // Ojos brillantes y amenazantes (rojos con brillo intenso)
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int px = cx - 6 + dx;
                int py = cy - 6 + dy;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    s.pixeles[px + py * lado] = 0xFFFF0000;
                }
                px = cx + 6 + dx;
                py = cy - 6 + dy;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    s.pixeles[px + py * lado] = 0xFFFF0000;
                }
            }
        }
        // Brillo alrededor de los ojos (halo rojo sutil)
        s.pixeles[(cx-7) + (cy-7)*lado] = 0xFFFF4444;
        s.pixeles[(cx+7) + (cy-7)*lado] = 0xFFFF4444;
        // Boca amenazante
        for (int dx = -4; dx <= 4; dx++) {
            int bx = cx + dx;
            int by = cy + 4;
            if (bx >= 0 && bx < lado && by >= 0 && by < lado) {
                if (Math.abs(dx) <= 2) {
                    s.pixeles[bx + by*lado] = 0xFF440000;
                }
            }
        }
        // Brillo alrededor del jefe (aura sutil)
        int crJefe = (color >> 16) & 0xFF;
        int cgJefe = (color >> 8) & 0xFF;
        int cbJefe = color & 0xFF;
        for (int y = -radio - 3; y <= radio + 3; y++) {
            for (int x = -radio - 3; x <= radio + 3; x++) {
                if (x*x/(radio*radio) + y*y/(radio*radio) > 1.0f && 
                    x*x/(radio*radio) + y*y/(radio*radio) <= 1.3f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / (radio + 3.0f);
                        int a = (int) (60 * (1.0f - dist));
                        if (a > 0) {
                            int idx = px + py * lado;
                            int currA = (s.pixeles[idx] >> 24) & 0xFF;
                            if (currA < a) {
                                s.pixeles[idx] = (a << 24) | (crJefe << 16) | (cgJefe << 8) | cbJefe;
                            }
                        }
                    }
                }
            }
        }
        return s;
    }

    /**
     * Crea un orbe de vida (verde, para curación).
     */
    private static Sprite crearVidaOrb(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;
        
        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 10;
        
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        if (dist < 0.3f) {
                            // Centro muy claro
                            s.pixeles[px + py * lado] = 0xFF00FF00;
                        } else if (dist < 0.7f) {
                            // Verde medio
                            s.pixeles[px + py * lado] = 0xFF00AA00;
                        } else {
                            // Verde oscuro borde
                            s.pixeles[px + py * lado] = 0xFF005500;
                        }
                        int a = (int) (255 * (1.0f - dist * 0.3f));
                        int rgb = s.pixeles[px + py * lado] & 0xFFFFFF;
                        s.pixeles[px + py * lado] = (a << 24) | rgb;
                    }
                }
            }
        }
        // Brillo central
        s.pixeles[cx + cy * lado] = 0xFFFFFF00;
        // Cruz blanca (símbolo de vida/curación)
        for (int i = -2; i <= 2; i++) {
            if (cx + i >= 0 && cx + i < lado) s.pixeles[(cx + i) + cy * lado] = 0xFFFFFFFF;
            if (cy + i >= 0 && cy + i < lado) s.pixeles[cx + (cy + i) * lado] = 0xFFFFFFFF;
        }
        return s;
    }

    /**
     * Crea un ataque cargado (más grande y brillante que el ataque normal).
     */
    private static Sprite crearAtaqueCargado(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0; // Transparente
        
        int cx = lado / 2;
        int cy = lado / 2;
        // Cruz de energía cargada (más grande)
        for (int y = -16; y <= 16; y++) {
            int anchoCorte = 12 - Math.abs(y) / 2;
            if (anchoCorte < 1) anchoCorte = 1;
            for (int x = 0; x <= anchoCorte; x++) {
                int px = cx + x;
                int py = cy + y;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    float t = 1.0f - (float) x / (anchoCorte + 1);
                    int brillo = (int) (255 * t);
                    if (brillo > 0) {
                        int a = (int) (255 * t);
                        // Color cyan brillante para ataque cargado
                        s.pixeles[px + py * lado] = (a << 24) | ((brillo >> 1) << 16) | (brillo << 8) | brillo;
                    }
                }
            }
        }
        // Resplandor alrededor del ataque cargado (halo cyan más amplio y suave)
        for (int y = -20; y <= 20; y++) {
            for (int x = -20; x <= 20; x++) {
                if (x*x + y*y <= 400) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / 20.0f;
                        if (dist > 0.5f && dist <= 1.0f) {
                            int idx = px + py * lado;
                            int currA = (s.pixeles[idx] >> 24) & 0xFF;
                            int haloAlpha = (int) (80 * (1.0f - dist));
                            if (haloAlpha > currA) {
                                s.pixeles[idx] = (haloAlpha << 24) | (0x00 << 16) | (0xAA << 8) | 0xFF;
                            }
                        }
                    }
                }
            }
        }
        return s;
    }
    
    /**
     * Crea un slime dorado: enemigo raro que aparece ocasionalmente y da muchas monedas al morir.
     * Es más rápido que un slime normal pero tiene menos vida.
     */
    private static Sprite crearEnemigoDorado(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 11;

        // Cuerpo dorado brillante (más pequeño y rápido)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 30);
                        int bg = Math.max(0, cg - 30);
                        int bb = Math.max(0, cb - 30);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Ojos dorados brillantes con pupila negra
        s.pixeles[(cx-4) + (cy-4)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx+4) + (cy-4)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx-3) + (cy-4)*lado] = 0xFF000000;
        s.pixeles[(cx+5) + (cy-4)*lado] = 0xFF000000;
        // Brillo alrededor (aura dorada)
        for (int y = -radio - 2; y <= radio + 2; y++) {
            for (int x = -radio - 2; x <= radio + 2; x++) {
                if (x*x + y*y > radio*radio && x*x + y*y <= (radio+2)*(radio+2)) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / (radio + 2.0f);
                        int a = (int) (100 * (1.0f - dist));
                        if (a > 0) {
                            int idx = px + py * lado;
                            int currA = (s.pixeles[idx] >> 24) & 0xFF;
                            if (currA < a) {
                                s.pixeles[idx] = (a << 24) | 0xFFD700;
                            }
                        }
                    }
                }
            }
        }
        return s;
    }

    // Array de tiles de césped para variedad visual
    public static Sprite[] CESPED_VARIADO = {
        cesped, cesped2, cesped3, cesped4, cesped5,
        cesped6, cesped7, cesped8, cesped9
    };
    
    public static Sprite[] TIERRA_VARIADA = {
        tierra, tierra2, tierra3, tierra4, tierra5,
        tierra6, tierra7, tierra8, tierra9, tierra10, tierra11
    };

    /**
     * Crea una copia del sprite rotada por el ángulo dado (en grados).
     * La rotación se hace alrededor del centro del sprite.
     */
    private static Sprite rotarSprite(Sprite original, double grados) {
        BufferedImage img = original.getImagen();
        int lado = original.lado;
        double rad = Math.toRadians(grados);
        AffineTransform at = AffineTransform.getRotateInstance(rad, lado / 2.0, lado / 2.0);
        AffineTransformOp op = new AffineTransformOp(at, AffineTransformOp.TYPE_BILINEAR);
        BufferedImage rotada = op.filter(img, new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB_PRE));

        // Leer píxeles de la imagen rotada
        int[] pix = new int[lado * lado];
        rotada.getRGB(0, 0, lado, lado, pix, 0, lado);

        // Crear nuevo Sprite y copiar píxeles
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        System.arraycopy(pix, 0, s.pixeles, 0, pix.length);
        return s;
    }

    /**
     * Crea un sprite de flecha/proyectil para el enemigo arquero.
     * Una flecha pequeña puntiaguda con vena en el centro.
     */
    private static Sprite crearFlechaProyectil(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int cr = (color >> 16) & 0xFF;
        int cg = (color >> 8) & 0xFF;
        int cb = color & 0xFF;

        // Cuerpo de la flecha (triángulo apuntando a la derecha)
        for (int y = -3; y <= 3; y++) {
            int anchoPunta = 3 - Math.abs(y);
            for (int x = -3; x <= anchoPunta; x++) {
                int px = cx + x;
                int py = cy + y;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    s.pixeles[px + py * lado] = 0xFF000000 | (cr << 16) | (cg << 8) | cb;
                }
            }
        }
        // Punta de la flecha (más oscura)
        for (int y = -1; y <= 1; y++) {
            int px = cx + 3;
            int py = cy + y;
            if (px >= 0 && px < lado && py >= 0 && py < lado) {
                s.pixeles[px + py * lado] = 0xFF000000 | (Math.max(0, cr - 40) << 16) | (Math.max(0, cg - 40) << 8) | Math.max(0, cb - 40);
            }
        }
        // Pluma trasera (líneas en la cola)
        for (int y = -2; y <= 2; y++) {
            int px = cx - 3;
            int py = cy + y;
            if (px >= 0 && px < lado && py >= 0 && py < lado) {
                s.pixeles[px + py * lado] = 0xFFAAAAAA;
            }
        }

        return s;
    }

    // ========================================================================
    // NUEVOS SPRITES DE BIOMES (desierto, lava, hielo, bosque)
    // ========================================================================

    private static Sprite crearArena(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Base arena con variación de color
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int ruido = ((x * 11 + y * 17) % 13) - 6;
                int r = Math.max(180, Math.min(230, 210 + ruido));
                int g = Math.max(160, Math.min(200, 180 + ruido));
                int b = Math.max(80, Math.min(140, 110 + ruido));
                s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        // Bordes ligeramente más oscuros
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float edgeDist = Math.min(Math.min(x, lado - 1 - x), Math.min(y, lado - 1 - y));
                if (edgeDist < 2) {
                    float t = edgeDist / 2.0f;
                    int idx = x + y * lado;
                    int r = (s.pixeles[idx] >> 16) & 0xFF;
                    int g = (s.pixeles[idx] >> 8) & 0xFF;
                    int b = s.pixeles[idx] & 0xFF;
                    r = (int) (r * t + 40 * (1 - t));
                    g = (int) (g * t + 30 * (1 - t));
                    b = (int) (b * t + 10 * (1 - t));
                    s.pixeles[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        return s;
    }

    private static Sprite crearLavaTile(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Base roja/naranja de lava
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int ruido = ((x * 7 + y * 11) % 9) - 4;
                int r = Math.max(120, Math.min(220, 170 + ruido));
                int g = Math.max(0, Math.min(80, 40 + ruido / 2));
                int b = 0;
                s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        // Manchas más brillantes (lava fundida)
        for (int i = 0; i < 8; i++) {
            int mx = (i * 13 + 3) % (lado - 4) + 2;
            int my = (i * 7 + 5) % (lado - 4) + 2;
            int idx = mx + my * lado;
            s.pixeles[idx] = 0xFFFF4400;
            if (mx + 1 < lado) s.pixeles[idx + 1] = 0xFFFF6600;
            if (my + 1 < lado) s.pixeles[idx + lado] = 0xFFFF2200;
        }
        return s;
    }

    private static Sprite crearHieloTile(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Base azul claro de hielo
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int ruido = ((x * 5 + y * 9) % 7) - 3;
                int brillo = Math.max(180, Math.min(240, 220 + ruido));
                s.pixeles[x + y * lado] = 0xFF000000 | (brillo << 16) | ((brillo + 20) << 8) | Math.min(255, brillo + 40);
            }
        }
        // Grietas de hielo
        for (int i = 0; i < 6; i++) {
            int gx = (i * 11 + 1) % (lado - 2) + 1;
            int gy = (i * 7 + 3) % (lado - 2) + 1;
            if (gx >= 0 && gx < lado && gy >= 0 && gy < lado) {
                s.pixeles[gx + gy * lado] = 0xFFBBBBFF;
                if (gx + 1 < lado) s.pixeles[gx + 1 + gy * lado] = 0xFF9999EE;
            }
        }
        return s;
    }

    private static Sprite crearBosqueSuelo(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Base marrón-verdosa (hojas caídas sobre tierra)
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float n1 = (float) Math.sin(x * 0.3f + y * 0.1f) * 0.5f + 0.5f;
                float n2 = (float) Math.cos(x * 0.15f - y * 0.2f) * 0.5f + 0.5f;
                float mezcla = (n1 * 0.6f + n2 * 0.4f);
                int r = Math.max(60, Math.min(120, 90 + (int) (mezcla * 40) - 10));
                int g = Math.max(40, Math.min(90, 60 + (int) (mezcla * 30) - 5));
                int b = Math.max(10, Math.min(50, 30 + (int) (mezcla * 20) - 3));
                int ruido = ((x * 29 + y * 41) & 11) - 5;
                r = Math.max(40, Math.min(130, r + ruido));
                g = Math.max(30, Math.min(100, g + ruido));
                b = Math.max(5, Math.min(60, b + ruido / 2));
                s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        // Detalles de hojas y ramitas
        for (int i = 0; i < 15; i++) {
            int lx = (i * 23 + 7) % (lado - 4) + 2;
            int ly = (i * 19 + 11) % (lado - 4) + 2;
            int idx = lx + ly * lado;
            int hojaColor = (i % 3 == 0) ? 0xFF8D6E63 : (i % 3 == 1) ? 0xFFA1887F : 0xFF5D4037;
            s.pixeles[idx] = hojaColor;
            if (lx + 1 < lado) s.pixeles[idx + 1] = hojaColor == 0xFF5D4037 ? 0xFF3E2723 : hojaColor;
        }
        return s;
    }

    private static Sprite crearCactus(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0; // Transparente

        int cx = lado / 2;
        int cy = lado / 2 + 2;

        // Tallo principal del cactus
        for (int y = cy - 10; y <= cy + 10; y++) {
            for (int x = cx - 3; x <= cx + 3; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    float t = (y - (cy - 10)) / 20.0f;
                    int g = (int) (80 + 40 * (1 - t));
                    int r = Math.max(0, 60 - (int) (20 * t));
                    int b = Math.max(0, 40 - (int) (10 * t));
                    s.pixeles[x + y * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
        // Brazos del cactus (derecho e izquierdo)
        for (int y = cy - 6; y <= cy - 2; y++) {
            // Brazo izquierdo
            for (int x = cx - 7; x <= cx - 3; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    s.pixeles[x + y * lado] = 0xFF4CAF50;
                }
            }
            // Brazo derecho
            for (int x = cx + 3; x <= cx + 7; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    s.pixeles[x + y * lado] = 0xFF4CAF50;
                }
            }
        }
        // Espinas (puntos oscuros)
        for (int i = 0; i < 12; i++) {
            int sx = cx + (i * 5) % 7 - 3;
            int sy = cy - 8 + (i * 3) % 17;
            if (sx >= 0 && sx < lado && sy >= 0 && sy < lado) {
                s.pixeles[sx + sy * lado] = 0xFF2E7D32;
            }
        }
        return s;
    }

    // ========================================================================
    // NUEVOS SPRITES DE ENEMIGOS
    // ========================================================================

    private static Sprite crearEnemigoVenenoso(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 12;

        // Cuerpo verde venenoso
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 40);
                        int bg = Math.max(0, cg - 40);
                        int bb = Math.max(0, cb - 40);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Gotas de veneno (verdes más oscuros) goteando
        for (int i = 0; i < 5; i++) {
            int gx = cx - 4 + i * 2;
            int gy = cy + 8 + i;
            if (gx >= 0 && gx < lado && gy >= 0 && gy < lado) {
                s.pixeles[gx + gy * lado] = 0xFF006600;
                if (gy + 1 < lado) s.pixeles[gx + (gy + 1) * lado] = 0xFF004400;
            }
        }
        // Ojos venenosos (amarillos brillantes)
        s.pixeles[(cx-3) + (cy-4)*lado] = 0xFFFFFF00;
        s.pixeles[(cx+3) + (cy-4)*lado] = 0xFFFFFF00;
        s.pixeles[(cx-2) + (cy-4)*lado] = 0xFF000000;
        s.pixeles[(cx+4) + (cy-4)*lado] = 0xFF000000;
        return s;
    }

    private static Sprite crearEnemigoExplosivo(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 13;

        // Cuerpo rojo explosivo
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 30);
                        int bg = Math.max(0, cg - 30);
                        int bb = Math.max(0, cb - 30);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Mecha en la parte superior (gris oscuro)
        for (int y = cy - 12; y <= cy - 8; y++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    s.pixeles[x + y * lado] = 0xFF444444;
                }
            }
        }
        // Ojos blancos amenazantes
        s.pixeles[(cx-4) + (cy-4)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx+4) + (cy-4)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx-3) + (cy-4)*lado] = 0xFF000000;
        s.pixeles[(cx+5) + (cy-4)*lado] = 0xFF000000;
        // Boca de dinamita (línea negra)
        for (int dx = -3; dx <= 3; dx++) {
            int bx = cx + dx;
            int by = cy + 4;
            if (bx >= 0 && bx < lado && by >= 0 && by < lado) {
                s.pixeles[bx + by*lado] = 0xFF111111;
            }
        }
        return s;
    }

    private static Sprite crearEnemigoEspectro(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2 + 1;
        int radio = 11;

        // Cuerpo espectral (púrpura translúcido)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int a = (int) (180 * (1.0f - dist * 0.3f)); // Más translúcido
                        s.pixeles[px + py * lado] = (a << 24) | (cr << 16) | (cg << 8) | cb;
                    }
                }
            }
        }
        // Ojos espectrales (blancos brillantes, sin pupila)
        s.pixeles[(cx-3) + (cy-3)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx+3) + (cy-3)*lado] = 0xFFFFFFFF;
        // Aura espectral alrededor
        for (int y = -radio - 3; y <= radio + 3; y++) {
            for (int x = -radio - 3; x <= radio + 3; x++) {
                if (x*x + y*y > radio*radio && x*x + y*y <= (radio+3)*(radio+3)) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / (radio + 3.0f);
                        int a = (int) (60 * (1.0f - dist));
                        if (a > 0) {
                            int idx = px + py * lado;
                            int currA = (s.pixeles[idx] >> 24) & 0xFF;
                            if (currA < a) {
                                s.pixeles[idx] = (a << 24) | 0xAA00AA;
                            }
                        }
                    }
                }
            }
        }
        return s;
    }

    private static Sprite crearEnemigoSilvano(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 12;

        // Cuerpo verde bosque (más orgánico)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 30);
                        int bg = Math.max(0, cg - 30);
                        int bb = Math.max(0, cb - 30);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Hojas en la cabeza (detalles verdes más claros)
        for (int y = cy - 8; y <= cy - 4; y++) {
            for (int x = cx - 5; x <= cx + 5; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    float dist = (float) Math.sqrt((x-cx)*(x-cx) + (y-cy+6)*(y-cy+6));
                    if (dist <= 4) {
                        s.pixeles[x + y * lado] = 0xFF8BC34A;
                    }
                }
            }
        }
        // Ojos de bosque (amarillos oscuros)
        s.pixeles[(cx-3) + (cy-3)*lado] = 0xFFD4E157;
        s.pixeles[(cx+3) + (cy-3)*lado] = 0xFFD4E157;
        s.pixeles[(cx-2) + (cy-3)*lado] = 0xFF000000;
        s.pixeles[(cx+4) + (cy-3)*lado] = 0xFF000000;
        return s;
    }

    // === NUEVOS ENEMIGOS ===

    private static Sprite crearEnemigoBerserker(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 13;

        // Cuerpo rojo oscuro (berserker, más angular y agresivo)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 60);
                        int bg = Math.max(0, cg - 60);
                        int bb = Math.max(0, cb - 60);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Cuernos afilados (puntos negros)
        for (int y = cy - 12; y <= cy - 6; y++) {
            for (int x = cx - 4; x <= cx + 4; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    float d = (float) Math.sqrt((x-cx)*(x-cx) + (y-cy+9)*(y-cy+9));
                    if (d <= 3 && Math.abs(x-cx) >= 2) {
                        s.pixeles[x + y * lado] = 0xFF221111;
                    }
                }
            }
        }
        // Ojos rojos brillantes (pupila estrecha)
        s.pixeles[(cx-4) + (cy-2)*lado] = 0xFFFF4444;
        s.pixeles[(cx+4) + (cy-2)*lado] = 0xFFFF4444;
        s.pixeles[(cx-3) + (cy-2)*lado] = 0xFF000000;
        s.pixeles[(cx+5) + (cy-2)*lado] = 0xFF000000;
        // Boca abierta (dientes)
        for (int x = cx - 2; x <= cx + 2; x++) {
            if (x >= 0 && x < lado) s.pixeles[x + (cy+4)*lado] = 0xFFFFFFFF;
        }
        return s;
    }

    private static Sprite crearEnemigoInvocador(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 11;

        // Cuerpo índigo (invocador, más delgado y alargado)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio && Math.abs(x) < radio - 2) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 40);
                        int bg = Math.max(0, cg - 40);
                        int bb = Math.max(0, cb - 40);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.15f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Capa / túnica púrpura más oscura en la parte inferior
        for (int y = cy + 2; y <= cy + radio; y++) {
            for (int x = cx - 5; x <= cx + 5; x++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    s.pixeles[x + y * lado] = 0xFF331155;
                }
            }
        }
        // Ojos brillantes blancos (invocador místico)
        s.pixeles[(cx-3) + (cy-3)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx+3) + (cy-3)*lado] = 0xFFFFFFFF;
        s.pixeles[(cx-2) + (cy-3)*lado] = 0xFF000000;
        s.pixeles[(cx+4) + (cy-3)*lado] = 0xFF000000;
        // Marca mística en la frente
        s.pixeles[cx + (cy-6)*lado] = 0xFFFFD700;
        return s;
    }

    private static Sprite crearEnemigoTanquePesado(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 14;

        // Cuerpo gris oscuro grande y grueso (tanque pesado)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 30);
                        int bg = Math.max(0, cg - 30);
                        int bb = Math.max(0, cb - 30);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.05f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Placa de armadura en el centro (línea horizontal más oscura)
        for (int x = cx - 6; x <= cx + 6; x++) {
            if (x >= 0 && x < lado) {
                s.pixeles[x + cy*lado] = 0xFF222222;
                s.pixeles[x + (cy+1)*lado] = 0xFF222222;
            }
        }
        // Ojos pequeños y fríos (gris claro)
        s.pixeles[(cx-3) + (cy-3)*lado] = 0xFFCCCCCC;
        s.pixeles[(cx+3) + (cy-3)*lado] = 0xFFCCCCCC;
        s.pixeles[(cx-2) + (cy-3)*lado] = 0xFF000000;
        s.pixeles[(cx+4) + (cy-3)*lado] = 0xFF000000;
        // Remaches de armadura (puntos pequeños)
        s.pixeles[(cx-6) + (cy-1)*lado] = 0xFF666666;
        s.pixeles[(cx+6) + (cy-1)*lado] = 0xFF666666;
        return s;
    }

    /**
     * Crea un esqueleto: huesos blancos, delgado y angular, con ojos negros huecos.
     * Diseño: silueta delgada, costillas visibles, cráneo con ojos oscuros.
     */
    private static Sprite crearEsqueleto(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;

        // Cráneo (círculo blanco hueso)
        for (int y = -10; y <= -2; y++) {
            for (int x = -7; x <= 7; x++) {
                if (x*x + (y+6)*(y+6) <= 49) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + (y+6)*(y+6)) / 7.0f;
                        int r = (int) (240 - 20 * dist);
                        int g = (int) (240 - 20 * dist);
                        int b = (int) (230 - 20 * dist);
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Ojos negros huecos del cráneo
        s.pixeles[(cx-3) + (cy-5)*lado] = 0xFF111111;
        s.pixeles[(cx+3) + (cy-5)*lado] = 0xFF111111;
        s.pixeles[(cx-2) + (cy-5)*lado] = 0xFF000000;
        s.pixeles[(cx+4) + (cy-5)*lado] = 0xFF000000;
        // Nariz nasal (triángulo pequeño)
        s.pixeles[cx + (cy-3)*lado] = 0xFF222222;

        // Cuerpo (torso delgado, costillas)
        for (int y = -2; y <= 8; y++) {
            for (int x = -5; x <= 5; x++) {
                if (x*x + (y-2)*(y-2) <= 25) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + (y-2)*(y-2)) / 5.0f;
                        int r = (int) (220 - 30 * dist);
                        int g = (int) (220 - 30 * dist);
                        int b = (int) (210 - 30 * dist);
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Costillas (líneas verticales en el torso)
        for (int y = 0; y <= 6; y += 2) {
            s.pixeles[(cx-3) + (cy+y)*lado] = 0xFFDDDDDD;
            s.pixeles[(cx+3) + (cy+y)*lado] = 0xFFDDDDDD;
        }

        // Brazos delgados (huesos)
        for (int y = -1; y <= 5; y++) {
            for (int x = -7; x <= -5; x++) {
                if (Math.abs(x+6) <= 1 && Math.abs(y-2) <= 3) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFFEEEEEE;
                    }
                }
            }
            for (int x = 5; x <= 7; x++) {
                if (Math.abs(x-6) <= 1 && Math.abs(y-2) <= 3) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFFEEEEEE;
                    }
                }
            }
        }
        // Manos (dedos pequeños)
        s.pixeles[(cx-8) + (cy+3)*lado] = 0xFFDDDDDD;
        s.pixeles[(cx+8) + (cy+3)*lado] = 0xFFDDDDDD;

        // Piernas delgadas
        for (int y = 8; y <= 14; y++) {
            for (int x = -3; x <= -1; x++) {
                if (Math.abs(x+2) <= 1) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFFDDDDDD;
                    }
                }
            }
            for (int x = 1; x <= 3; x++) {
                if (Math.abs(x-2) <= 1) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFFDDDDDD;
                    }
                }
            }
        }
        // Pies pequeños
        for (int x = cx-4; x <= cx-2; x++) {
            if (x >= 0 && x < lado) s.pixeles[x + (cy+14)*lado] = 0xFFCCCCCC;
        }
        for (int x = cx+2; x <= cx+4; x++) {
            if (x >= 0 && x < lado) s.pixeles[x + (cy+14)*lado] = 0xFFCCCCCC;
        }

        // Espalda con columna vertebral (puntos oscuros)
        for (int y = 0; y <= 8; y++) {
            s.pixeles[cx + (cy+y)*lado] = 0xFF888888;
        }

        return s;
    }

    /**
     * Crea un zombie: piel verde/gris, heridas oscuras, aspecto putrefacto, lento.
     * Diseño: cuerpo más ancho, hombros caídos, heridas visibles.
     */
    private static Sprite crearZombie(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;

        // Cabeza (piel verde grisácea, forma ligeramente irregular)
        for (int y = -11; y <= -1; y++) {
            for (int x = -8; x <= 8; x++) {
                if (x*x/(64.0f) + (y+5)*(y+5)/(36.0f) <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x/(64.0f) + (y+5)*(y+5)/(36.0f));
                        int r = (int) (130 - 30 * dist);
                        int g = (int) (160 - 40 * dist);
                        int b = (int) (60 - 20 * dist);
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Ojos hundidos y oscuros
        s.pixeles[(cx-4) + (cy-6)*lado] = 0xFF222222;
        s.pixeles[(cx+4) + (cy-6)*lado] = 0xFF222222;
        s.pixeles[(cx-3) + (cy-6)*lado] = 0xFF000000;
        s.pixeles[(cx+5) + (cy-6)*lado] = 0xFF000000;
        // Boca abierta (herida)
        for (int dx = -3; dx <= 3; dx++) {
            int bx = cx + dx;
            int by = cy + 1;
            if (bx >= 0 && bx < lado && by >= 0 && by < lado) {
                s.pixeles[bx + by*lado] = 0xFF442222;
            }
        }

        // Cuerpo (más ancho, hombros caídos, piel putrefacta)
        for (int y = -1; y <= 9; y++) {
            for (int x = -10; x <= 10; x++) {
                if (x*x/(100.0f) + (y-3)*(y-3)/(49.0f) <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x/(100.0f) + (y-3)*(y-3)/(49.0f));
                        int r = (int) (110 - 25 * dist);
                        int g = (int) (150 - 35 * dist);
                        int b = (int) (50 - 15 * dist);
                        // Manchas de podredumbre (más oscuras)
                        if ((x + y * 7) % 11 == 0 && dist > 0.3f) {
                            r = Math.max(0, r - 50);
                            g = Math.max(0, g - 40);
                            b = Math.max(0, b - 30);
                        }
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Herida en el pecho (zona más oscura y roja)
        for (int y = 1; y <= 4; y++) {
            for (int x = -2; x <= 2; x++) {
                if (x*x + y*y <= 8) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF662222;
                    }
                }
            }
        }

        // Brazos caídos y desgarros
        for (int y = 0; y <= 6; y++) {
            for (int x = -12; x <= -9; x++) {
                if (Math.abs(x+10) <= 1) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF100;
                    }
                }
            }
            for (int x = 9; x <= 12; x++) {
                if (Math.abs(x-10) <= 1) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF100;
                    }
                }
            }
        }
        // Manos (dedos cortos y gruesos)
        s.pixeles[(cx-13) + (cy+5)*lado] = 0xFF998844;
        s.pixeles[(cx+13) + (cy+5)*lado] = 0xFF998844;

        // Piernas (más cortas y gruesas)
        for (int y = 9; y <= 15; y++) {
            for (int x = -4; x <= -2; x++) {
                if (Math.abs(x+3) <= 1) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF998844;
                    }
                }
            }
            for (int x = 2; x <= 4; x++) {
                if (Math.abs(x-3) <= 1) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF998844;
                    }
                }
            }
        }
        // Pies grandes y planos
        for (int x = cx-5; x <= cx-2; x++) {
            if (x >= 0 && x < lado) s.pixeles[x + (cy+15)*lado] = 0xFF665533;
        }
        for (int x = cx+2; x <= cx+5; x++) {
            if (x >= 0 && x < lado) s.pixeles[x + (cy+15)*lado] = 0xFF665533;
        }

        return s;
    }

    /**
     * Crea un murciélago: volador, pequeño, alas extendidas, orejas puntiagudas.
     * Diseño: cuerpo pequeño, alas grandes, color púrpura oscuro.
     */
    private static Sprite crearMurcielago(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;

        // Cuerpo pequeño y ovalado
        for (int y = -6; y <= 6; y++) {
            for (int x = -4; x <= 4; x++) {
                if (x*x/(16.0f) + y*y/(36.0f) <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x/(16.0f) + y*y/(36.0f));
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 40);
                        int bg = Math.max(0, cg - 40);
                        int bb = Math.max(0, cb - 40);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        s.pixeles[px + py * lado] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Cabeza con orejas puntiagudas
        for (int y = -10; y <= -4; y++) {
            for (int x = -5; x <= 5; x++) {
                if (x*x/(25.0f) + (y+5)*(y+5)/(16.0f) <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF221122;
                    }
                }
            }
        }
        // Orejas puntiagudas
        for (int y = -12; y <= -8; y++) {
            for (int x = -6; x <= -3; x++) {
                if (Math.abs(x+4) + Math.abs(y+9) <= 4) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF332233;
                    }
                }
            }
            for (int x = 3; x <= 6; x++) {
                if (Math.abs(x-4) + Math.abs(y+9) <= 4) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF332233;
                    }
                }
            }
        }
        // Ojos pequeños y brillantes (rojos)
        s.pixeles[(cx-2) + (cy-7)*lado] = 0xFFFF0000;
        s.pixeles[(cx+2) + (cy-7)*lado] = 0xFFFF0000;
        s.pixeles[(cx-1) + (cy-7)*lado] = 0xFFFF4444;
        s.pixeles[(cx+3) + (cy-7)*lado] = 0xFFFF4444;

        // Alas extendidas (grandes y membranosas)
        // Ala izquierda
        for (int y = -2; y <= 4; y++) {
            for (int x = -14; x <= -5; x++) {
                if (x*x/(100.0f) + (y-1)*(y-1)/(16.0f) <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF110A11;
                    }
                }
            }
        }
        // Ala derecha
        for (int y = -2; y <= 4; y++) {
            for (int x = 5; x <= 14; x++) {
                if (x*x/(100.0f) + (y-1)*(y-1)/(16.0f) <= 1.0f) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF110A11;
                    }
                }
            }
        }
        // Huesos de las alas (líneas)
        for (int i = 0; i <= 5; i++) {
            int wx = cx - 8 + i;
            int wy = cy - 1 + i;
            if (wx >= 0 && wx < lado && wy >= 0 && wy < lado) {
                s.pixeles[wx + wy*lado] = 0xFF332233;
            }
            wx = cx + 8 - i;
            wy = cy - 1 + i;
            if (wx >= 0 && wx < lado && wy >= 0 && wy < lado) {
                s.pixeles[wx + wy*lado] = 0xFF332233;
            }
        }

        // Pequeñas patas colgando
        s.pixeles[(cx-3) + (cy+6)*lado] = 0xFF221122;
        s.pixeles[(cx+3) + (cy+6)*lado] = 0xFF221122;

        return s;
    }

    private static Sprite crearPantanoSuelo(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Pantano: verde oscuro y fangoso
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - lado / 2f;
                float dy = y - lado / 2f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / (lado / 2f));
                t = t * t * (3.0f - 2.0f * t);
                int r = (int) (20 + 40 * t);
                int g = (int) (60 + 40 * t);
                int b = (int) (30 + 30 * t);
                int a = 255;
                s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        // Manchas más oscuras (barro)
        for (int i = 0; i < 8; i++) {
            int mx = (int) (Math.random() * lado);
            int my = (int) (Math.random() * lado);
            for (int y = -2; y <= 2; y++) {
                for (int x = -2; x <= 2; x++) {
                    int px = mx + x, py = my + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF102A10;
                    }
                }
            }
        }
        return s;
    }

    private static Sprite crearCristalSuelo(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        // Cristal: púrpura brillante con facetas
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                float dx = x - lado / 2f;
                float dy = y - lado / 2f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float t = Math.min(1.0f, dist / (lado / 2f));
                int r = (int) (100 + 80 * (1.0f - t));
                int g = (int) (50 + 60 * (1.0f - t));
                int b = (int) (180 + 75 * (1.0f - t));
                int a = 255;
                s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        // Líneas de faceta (cruz central)
        int cx = lado / 2;
        for (int i = 0; i < lado; i++) {
            s.pixeles[i + cx * lado] = 0xFF7040C0;
            s.pixeles[cx + i * lado] = 0xFF7040C0;
        }
        return s;
    }

    private static Sprite crearNieblaSuelo(int lado) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        int r = 140, g = 150, b = 170;
        // Niebla: gris azulado semitransparente
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int a = 220;
                s.pixeles[x + y * lado] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        // Remolinos de niebla
        for (int i = 0; i < 6; i++) {
            int mx = (int) (Math.random() * lado);
            int my = (int) (Math.random() * lado);
            for (int y = -3; y <= 3; y++) {
                for (int x = -3; x <= 3; x++) {
                    int px = mx + x, py = my + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float d = (float) Math.sqrt(x * x + y * y);
                        if (d <= 3) {
                            int na = (int) (180 * (1.0f - d / 3.0f));
                            int idx = px + py * lado;
                            int oldA = (s.pixeles[idx] >> 24) & 0xFF;
                            s.pixeles[idx] = (Math.min(255, oldA + na) << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                }
            }
        }
        return s;
    }

    // === ANIMACIONES DE SPRITE ===

    /**
     * Crea un array de sprites rotados ligeramente para simular animación de
     * movimiento (ej. slime saltando). Los grados van de -rotMax a +rotMax
     * distribuidos en nFrames.
     */
    public static Sprite[] crearFramesRotados(Sprite base, int nFrames, float rotMaxGrados) {
        Sprite[] frames = new Sprite[nFrames];
        for (int i = 0; i < nFrames; i++) {
            float angulo = -rotMaxGrados + (2f * rotMaxGrados * i / Math.max(1, nFrames - 1));
            frames[i] = rotarSprite(base, angulo);
        }
        return frames;
    }

    /**
     * Crea una Animation de slime saltando usando rotaciones suaves del sprite base.
     * @param base sprite base del slime
     * @param velocidad velocidad de animación (frames por tick, menor = más rápido)
     * @param bucle si la animación se repite
     */
    public static Animation crearAnimacionSlime(Sprite base, int velocidad, boolean bucle) {
        Sprite[] frames = crearFramesRotados(base, 4, 6f); // 4 frames, ±6 grados
        BufferedImage[] imagenes = new BufferedImage[frames.length];
        for (int i = 0; i < frames.length; i++) {
            imagenes[i] = frames[i].getImagen();
        }
        return new Animation(imagenes, velocidad, bucle);
    }

    // === SPRITES DE OBJETOS INTERACTIVOS ===

    private static Sprite crearCofre(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 13;

        // Cuerpo del cofre (marrón con bordes más oscuros)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 60);
                        int bg = Math.max(0, cg - 60);
                        int bb = Math.max(0, cb - 60);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Tapa del cofre (línea horizontal más oscura)
        for (int x = cx - 8; x <= cx + 8; x++) {
            if (x >= 0 && x < lado) {
                s.pixeles[x + (cy-4)*lado] = 0xFF5C3A21;
                s.pixeles[x + (cy-3)*lado] = 0xFF5C3A21;
            }
        }
        // Cerradura (rectángulo dorado en el centro)
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int y = cy - 2; y <= cy + 2; y++) {
                if (x >= 0 && x < lado && y >= 0 && y < lado) {
                    s.pixeles[x + y * lado] = 0xFFD4AF37;
                }
            }
        }
        // Bordes del cofre
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio && x*x + y*y > (radio-2)*(radio-2)) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        s.pixeles[px + py * lado] = 0xFF5C3A21;
                    }
                }
            }
        }
        return s;
    }

    private static Sprite crearPuerta(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 14;

        // Cuerpo de la puerta (marrón rojizo, más rectangular)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -10; x <= 10; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 40);
                        int bg = Math.max(0, cg - 40);
                        int bb = Math.max(0, cb - 40);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Bisagras (líneas verticales a los lados)
        for (int y = -radio; y <= radio; y += 4) {
            for (int dx = -2; dx <= 2; dx++) {
                int px = cx - 12 + dx;
                int py = cy + y;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    s.pixeles[px + py * lado] = 0xFF8B4513;
                }
                px = cx + 12 + dx;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    s.pixeles[px + py * lado] = 0xFF8B4513;
                }
            }
        }
        // Manilla (círculo dorado a la derecha)
        for (int y = -3; y <= 3; y++) {
            for (int x = 6; x <= 10; x++) {
                int px = cx + x;
                int py = cy + y;
                if (px >= 0 && px < lado && py >= 0 && py < lado) {
                    float d = (float) Math.sqrt((x-8)*(x-8) + y*y);
                    if (d <= 2) {
                        s.pixeles[px + py * lado] = 0xFFD4AF37;
                    }
                }
            }
        }
        return s;
    }

    private static Sprite crearInterruptor(int lado, int color) {
        Sprite s = new Sprite(lado, 0, 0, HojaSprites.mine);
        for (int i = 0; i < s.pixeles.length; i++) s.pixeles[i] = 0;

        int cx = lado / 2;
        int cy = lado / 2;
        int radio = 10;

        // Base del interruptor (círculo gris)
        for (int y = -radio; y <= radio; y++) {
            for (int x = -radio; x <= radio; x++) {
                if (x*x + y*y <= radio*radio) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= 0 && px < lado && py >= 0 && py < lado) {
                        float dist = (float) Math.sqrt(x*x + y*y) / radio;
                        int cr = (color >> 16) & 0xFF;
                        int cg = (color >> 8) & 0xFF;
                        int cb = color & 0xFF;
                        int br = Math.max(0, cr - 30);
                        int bg = Math.max(0, cg - 30);
                        int bb = Math.max(0, cb - 30);
                        float smoothDist = dist * dist * (3.0f - 2.0f * dist);
                        int r = (int) (cr + (br - cr) * smoothDist);
                        int g = (int) (cg + (bg - cg) * smoothDist);
                        int b = (int) (cb + (bb - cb) * smoothDist);
                        int a = (int) (255 * (1.0f - dist * 0.1f));
                        s.pixeles[px + py * lado] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        // Palanca (línea diagonal más clara)
        for (int i = -4; i <= 4; i++) {
            int px = cx + i;
            int py = cy - i;
            if (px >= 0 && px < lado && py >= 0 && py < lado) {
                s.pixeles[px + py * lado] = 0xFFCCCCCC;
            }
        }
        // Centro brillante
        s.pixeles[cx + cy*lado] = 0xFFFFFFFF;
        return s;
    }

}