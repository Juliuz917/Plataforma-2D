package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import Juego.Juego;
import java.awt.image.BufferedImage;

/**
 * Emisor de partículas que usa un ParticlePool para evitar allocations.
 * Genera efectos de impacto, muerte, curación, subida de nivel, etc.
 * Respeta la calidad de partículas configurada en opciones (BAJA/MEDIA/ALTA).
 */
public class EmisorParticulas {

    private final ParticlePool pool;

    public EmisorParticulas(int maxParticulas, Sprite spriteParticula) {
        this.pool = new ParticlePool(maxParticulas, spriteParticula);
    }

    /** Multiplicador de cantidad según calidad: BAJA=0.3, MEDIA=0.6, ALTA=1.0 */
    private float obtenerMultiplicadorCalidad() {
        int calidad = Juego.getCalidadParticulas(); // 0=baja, 1=media, 2=alta
        return switch (calidad) {
            case 0 -> 0.3f;
            case 1 -> 0.6f;
            default -> 1.0f;
        };
    }

    /** Aplica el multiplicador de calidad a una cantidad base. */
    private int ajustarCantidad(int base) {
        return Math.max(1, Math.round(base * obtenerMultiplicadorCalidad()));
    }

    /** Efecto de impacto de ataque (partículas blancas pequeñas, rápido) */
    public void emitirImpacto(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 2.0f + (float) (Math.random() * 3.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad);
            float vida = 10 + (float) (Math.random() * 10);
            float tamano = 3 + (float) (Math.random() * 3);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    /** Efecto de daño al jugador (partículas rojas, más lentas) */
    public void emitirDañoJugador(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 1.0f + (float) (Math.random() * 2.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad);
            float vida = 15 + (float) (Math.random() * 15);
            float tamano = 4 + (float) (Math.random() * 4);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    /** Efecto de muerte de enemigo (partículas verdes/rojas, explosión) */
    public void emitirMuerteEnemigo(float x, float y, int tipoEnemigo, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 3.0f + (float) (Math.random() * 4.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad);
            float vida = 20 + (float) (Math.random() * 20);
            float tamano = 5 + (float) (Math.random() * 5);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    /** Efecto de curación (partículas verdes, suben suavemente) */
    public void emitirCuración(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 0.5f + (float) (Math.random() * 1.5f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad - 1.0f); // Suben
            float vida = 25 + (float) (Math.random() * 15);
            float tamano = 4 + (float) (Math.random() * 4);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    /** Efecto de moneda recogida (partículas doradas pequeñas, suben suavemente) */
    public void emitirMoneda(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 1.0f + (float) (Math.random() * 2.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad - 0.5f); // Suben suavemente
            float vida = 20 + (float) (Math.random() * 10);
            float tamano = 3 + (float) (Math.random() * 3);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    /** Efecto de subida de nivel (partículas doradas, explosión grande) */
    public void emitirSubidaNivel(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 4.0f + (float) (Math.random() * 5.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad);
            float vida = 30 + (float) (Math.random() * 20);
            float tamano = 6 + (float) (Math.random() * 6);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    /**
     * Chispas direccionales de impacto: salen en un cono en la dirección del
     * golpe (dirX, dirY), con algunas partículas despedidas hacia atrás.
     */
    public void emitirChispas(float x, float y, double dirX, double dirY, int cantidad, boolean critico) {
        cantidad = ajustarCantidad(cantidad);
        double base = (dirX == 0 && dirY == 0)
            ? Math.random() * Math.PI * 2
            : Math.atan2(dirY, dirX);
        float multVel = critico ? 1.35f : 1f;
        for (int i = 0; i < cantidad; i++) {
            double angulo;
            if (Math.random() < 0.18) {
                angulo = base + Math.PI + (Math.random() - 0.5) * 1.0; // rebote hacia atrás
            } else {
                angulo = base + (Math.random() - 0.5) * 1.8; // cono frontal ~±52°
            }
            float velocidad = (3.5f + (float)(Math.random() * 4.0f)) * multVel;
            float vx = (float)(Math.cos(angulo) * velocidad);
            float vy = (float)(Math.sin(angulo) * velocidad);
            float vida = 8 + (float)(Math.random() * 8);
            float tamano = 2 + (float)(Math.random() * 3);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    /** Explosión radial de partículas (cambio de fase de jefe, onda expansiva). */
    public void emitirOndaParticulas(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = (Math.PI * 2.0 * i) / Math.max(1, cantidad) + Math.random() * 0.3;
            float velocidad = 4.0f + (float)(Math.random() * 5.0f);
            float vx = (float)(Math.cos(angulo) * velocidad);
            float vy = (float)(Math.sin(angulo) * velocidad);
            float vida = 18 + (float)(Math.random() * 12);
            float tamano = 3 + (float)(Math.random() * 3);
            pool.activar(x, y, vx, vy, vida, tamano);
        }
    }

    // ==================== PARTÍCULAS DE CLIMA / ENTORNO (avanzadas) ====================

    /** Lluvia: partículas que caen hacia abajo rápido en un área rectangular. */
    public void emitirLluvia(float x, float y, float w, float h, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            float px = x + (float)(Math.random() * w);
            float py = y + (float)(Math.random() * h);
            float vx = (float)(Math.random() * 1.0 - 0.5); // ligera deriva lateral
            float vy = 3.0f + (float)(Math.random() * 3.0f); // caen rápido hacia abajo
            float vida = 15 + (float)(Math.random() * 10);
            float tamano = 1 + (float)(Math.random() * 2);
            pool.activar(px, py, vx, vy, vida, tamano);
        }
    }

    /** Nieve: partículas que caen lento con oscilación lateral. */
    public void emitirNieve(float x, float y, float w, float h, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            float px = x + (float)(Math.random() * w);
            float py = y + (float)(Math.random() * h);
            float vx = (float)(Math.sin(Math.random() * Math.PI * 2) * 0.5); // oscilación
            float vy = 0.5f + (float)(Math.random() * 1.0f); // caen lento
            float vida = 40 + (float)(Math.random() * 30); // duran más
            float tamano = 2 + (float)(Math.random() * 2);
            pool.activar(px, py, vx, vy, vida, tamano);
        }
    }

    /** Polvo: partículas que flotan aleatoriamente (desierto, cuevas). */
    public void emitirPolvo(float x, float y, float w, float h, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            float px = x + (float)(Math.random() * w);
            float py = y + (float)(Math.random() * h);
            float vx = (float)(Math.random() * 2.0 - 1.0); // deriva lateral
            float vy = (float)(Math.random() * 2.0 - 1.0); // deriva vertical
            float vida = 30 + (float)(Math.random() * 30);
            float tamano = 1 + (float)(Math.random() * 2);
            pool.activar(px, py, vx, vy, vida, tamano);
        }
    }

    /** Luciérnagas: partículas que se mueven lentamente con brillo (bosque, noche). */
    public void emitirLuciérnagas(float x, float y, float w, float h, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            float px = x + (float)(Math.random() * w);
            float py = y + (float)(Math.random() * h);
            float vx = (float)(Math.random() * 1.0 - 0.5);
            float vy = (float)(Math.random() * 1.0 - 0.5);
            float vida = 60 + (float)(Math.random() * 60); // duran mucho
            float tamano = 2 + (float)(Math.random() * 2);
            pool.activar(px, py, vx, vy, vida, tamano);
        }
    }

    /** Actualiza todas las partículas activas. */
    public void actualizar() {
        pool.actualizar();
    }

    /**
     * Pone en el RenderState todas las partículas activas del pool.
     * Llamar desde el hilo de update al construir el RenderState.
     * Cada partícula usa su propio sprite (por defecto o personalizado para partículas avanzadas).
     */
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        Particula[] activas = pool.getParticulasActivas();
        for (Particula p : activas) {
            p.construirRenderState(rs, pantalla);
        }
    }

    // ===== NUEVAS PARTÍCULAS AVANZADAS =====

    /** Partículas de fuego (naranja-rojo brillante) para jefe y lava. */
    public void emitirFuego(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 3.0f + (float) (Math.random() * 4.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad - 1.0f); // Suben ligeramente
            float vida = 20 + (float) (Math.random() * 15);
            float tamano = 4 + (float) (Math.random() * 4);
            pool.activarConSprite(x, y, vx, vy, vida, tamano, Sprite.particulaFuego);
        }
    }

    /** Partículas de humo (gris difuso) para explosiones y muerte. */
    public void emitirHumo(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 1.0f + (float) (Math.random() * 2.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad - 0.5f); // Suben lentamente
            float vida = 30 + (float) (Math.random() * 20);
            float tamano = 6 + (float) (Math.random() * 6);
            pool.activarConSprite(x, y, vx, vy, vida, tamano, Sprite.particulaHumo);
        }
    }

    /** Partículas de magia (púrpura brillante) para ataques cargados y jefe. */
    public void emitirMagia(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 2.0f + (float) (Math.random() * 3.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad);
            float vida = 25 + (float) (Math.random() * 15);
            float tamano = 5 + (float) (Math.random() * 5);
            pool.activarConSprite(x, y, vx, vy, vida, tamano, Sprite.particulaMagia);
        }
    }

    /** Partículas de sangre (rojo oscuro) para daño y muerte violenta. */
    public void emitirSangre(float x, float y, int cantidad) {
        cantidad = ajustarCantidad(cantidad);
        for (int i = 0; i < cantidad; i++) {
            double angulo = Math.random() * Math.PI * 2;
            float velocidad = 2.0f + (float) (Math.random() * 3.0f);
            float vx = (float) (Math.cos(angulo) * velocidad);
            float vy = (float) (Math.sin(angulo) * velocidad);
            float vida = 15 + (float) (Math.random() * 10);
            float tamano = 3 + (float) (Math.random() * 3);
            pool.activarConSprite(x, y, vx, vy, vida, tamano, Sprite.particulaSangre);
        }
    }

    // ==================== NUEVOS EFECTOS SCREEN JUICE ====================

    /**
     * Explosión de crítico: partículas doradas + chispas + ondas expansivas.
     * Efecto visual "pesado" para confirmar crítico.
     */
    public void emitirCritico(float x, float y, double dirX, double dirY) {
        int base = ajustarCantidad(25);
        double baseAng = (dirX == 0 && dirY == 0) ? Math.random() * Math.PI * 2 : Math.atan2(dirY, dirX);
        
        // 1. Anillo dorado expansivo
        for (int i = 0; i < base / 2; i++) {
            double ang = (Math.PI * 2 * i) / (base / 2);
            float vel = 5f + (float)(Math.random() * 3f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 20, 6, Sprite.particulaDorada);
        }
        // 2. Chispas direccionales intensas
        for (int i = 0; i < base; i++) {
            double ang = baseAng + (Math.random() - 0.5) * 2.0;
            float vel = 6f + (float)(Math.random() * 5f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 15, 4, Sprite.particulaMagia);
        }
        // 3. Partículas de "impacto pesado" (blancas brillantes)
        for (int i = 0; i < base / 2; i++) {
            double ang = Math.random() * Math.PI * 2;
            float vel = 4f + (float)(Math.random() * 3f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 18, 5, Sprite.particula);
        }
    }

    /**
     * Confirmación de muerte (kill confirm): explosión satisfactoria.
     * Partículas del color del enemigo + XP dorado.
     */
    public void emitirKillConfirm(float x, float y, int colorEnemigo, boolean esJefe) {
        int mult = esJefe ? 3 : 1;
        int base = ajustarCantidad(20 * mult);
        
        // 1. Explosión del color del enemigo
        for (int i = 0; i < base; i++) {
            double ang = (Math.PI * 2 * i) / base + (Math.random() - 0.5) * 0.3;
            float vel = 3f + (float)(Math.random() * 4f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 25, 5, Sprite.particula);
            // Usar color personalizado si es posible (requiere modificación del pool)
        }
        
        // 2. Orbes de XP dorados saliendo
        int xpCount = ajustarCantidad(esJefe ? 12 : 6);
        for (int i = 0; i < xpCount; i++) {
            double ang = (Math.PI * 2 * i) / xpCount;
            float vel = 2f + (float)(Math.random() * 2f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel) - 1f; // Suben
            pool.activarConSprite(x, y, vx, vy, 40, 4, Sprite.particulaDorada);
        }
        
        // 3. Si es jefe, onda expansiva masiva + screen shake ya manejado en Enemigo
        if (esJefe) {
            emitirOndaParticulas(x, y, ajustarCantidad(30));
            emitirFuego(x, y, ajustarCantidad(15));
        }
    }

    /**
     * Efecto de PARRY / BLOQUEO PERFECTO: destello blanco/azul + chispas.
     */
    public void emitirParry(float x, float y, double dirX, double dirY) {
        int base = ajustarCantidad(15);
        double baseAng = (dirX == 0 && dirY == 0) ? Math.random() * Math.PI * 2 : Math.atan2(dirY, dirX);
        
        // Destello blanco central
        for (int i = 0; i < 5; i++) {
            pool.activarConSprite(x, y, 0, 0, 10, 8 + i * 2, Sprite.particula);
        }
        // Chispas azules/blancas en cono inverso (rebote)
        for (int i = 0; i < base; i++) {
            double ang = baseAng + Math.PI + (Math.random() - 0.5) * 1.5;
            float vel = 5f + (float)(Math.random() * 4f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 12, 3, Sprite.particulaMagia);
        }
    }

    /**
     * Efecto de DASH a través de enemigo: estela de cortes.
     */
    public void emitirDashThrough(float x, float y, double dirX, double dirY) {
        int base = ajustarCantidad(12);
        double baseAng = Math.atan2(dirY, dirX);
        
        // Cortes en el camino (líneas perpendiculares al movimiento)
        for (int i = 0; i < base; i++) {
            double ang = baseAng + Math.PI / 2 + (Math.random() - 0.5) * 0.5;
            float vel = 2f + (float)(Math.random() * 2f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 8, 2, Sprite.particulaMagia);
        }
        // Partículas de "aire cortado" (blancas/azules)
        for (int i = 0; i < base / 2; i++) {
            double ang = baseAng + (Math.random() - 0.5) * 0.8;
            float vel = 1f + (float)(Math.random() * 1.5f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 15, 3, Sprite.particula);
        }
    }

    /**
     * Efecto de SUBIDA DE NIVEL ÉPICA: columna de luz + anillos + partículas.
     */
    public void emitirSubidaNivelEpica(float x, float y) {
        int base = ajustarCantidad(30);
        
        // 1. Columna vertical de luz dorada
        for (int i = 0; i < 8; i++) {
            float vy = -6f - i * 0.5f;
            pool.activarConSprite(x, y, (float)(Math.random()-0.5)*1.5f, vy, 40, 6, Sprite.particulaDorada);
        }
        // 2. Anillos expansivos horizontales
        for (int ring = 0; ring < 4; ring++) {
            int ringCount = ajustarCantidad(8 + ring * 4);
            for (int i = 0; i < ringCount; i++) {
                double ang = (Math.PI * 2 * i) / ringCount;
                float vel = 3f + ring * 1.5f;
                float vx = (float)(Math.cos(ang) * vel);
                float vy = (float)(Math.sin(ang) * vel);
                pool.activarConSprite(x, y, vx, vy, 30, 5, Sprite.particulaDorada);
            }
        }
        // 3. Estrellas/brillos mágicos alrededor
        for (int i = 0; i < base; i++) {
            double ang = Math.random() * Math.PI * 2;
            float vel = 1f + (float)(Math.random() * 2f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 50, 4, Sprite.particulaMagia);
        }
    }

    /**
     * Efecto de COFRE ABIERTO: oro + objetos saliendo.
     */
    public void emitirCofreAbierto(float x, float y) {
        int base = ajustarCantidad(20);
        
        // Monedas saliendo (arco hacia arriba)
        for (int i = 0; i < base / 2; i++) {
            double ang = -Math.PI / 2 + (Math.random() - 0.5) * 1.0;
            float vel = 3f + (float)(Math.random() * 3f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 35, 4, Sprite.particulaDorada);
        }
        // Destello mágico
        for (int i = 0; i < base / 2; i++) {
            double ang = Math.random() * Math.PI * 2;
            float vel = 2f + (float)(Math.random() * 2f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 25, 5, Sprite.particulaMagia);
        }
    }

    /**
     * Efecto de TIENDA / COMPRA: brillo satisfactorio.
     */
    public void emitirCompra(float x, float y) {
        int base = ajustarCantidad(15);
        
        // Anillo verde/azul expansivo
        for (int i = 0; i < base; i++) {
            double ang = (Math.PI * 2 * i) / base;
            float vel = 4f + (float)(Math.random() * 2f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = (float)(Math.sin(ang) * vel);
            pool.activarConSprite(x, y, vx, vy, 20, 4, Sprite.particulaVerde);
        }
        // Partículas de "confirmación" (checkmark visual implícito)
        for (int i = 0; i < 5; i++) {
            pool.activarConSprite(x, y, (float)(Math.random()-0.5)*2f, (float)(Math.random()-0.5)*2f - 1f, 30, 6, Sprite.particula);
        }
    }

    /**
     * Efecto de TALENTO APRENDIDO: columna de runas + brillo.
     */
    public void emitirTalentoAprendido(float x, float y, int color) {
        int base = ajustarCantidad(20);
        
        // Runas subiendo (cuadrados giratorios simulados)
        for (int i = 0; i < base; i++) {
            double ang = Math.random() * Math.PI * 2;
            float vel = 0.5f + (float)(Math.random() * 1.5f);
            float vx = (float)(Math.cos(ang) * vel);
            float vy = -2f - (float)(Math.random() * 2f); // Suben
            pool.activarConSprite(x, y, vx, vy, 45, 5, Sprite.particulaMagia);
        }
        // Brillo central pulsante
        for (int i = 0; i < 3; i++) {
            pool.activarConSprite(x, y, 0, 0, 60, 12 + i * 4, Sprite.particulaDorada);
        }
    }

    /** Renderiza todas las partículas activas (método legacy, no usado con RenderThread). */
    public void renderizar(Pantalla pantalla) {
        pool.renderizar(pantalla);
    }

    /** Devuelve la cantidad de partículas activas (para debug). */
    public int getActivoCount() { return pool.getActivoCount(); }

    /** Limpia todas las partículas. */
    public void limpiar() { pool.limpiar(); }
}
