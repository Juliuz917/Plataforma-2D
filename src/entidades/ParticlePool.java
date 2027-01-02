package entidades;

import graficos.Pantalla;
import graficos.Sprite;

/**
 * Pool de partículas reutilizables para evitar allocations continuas.
 * Las partículas se marcan como "activas" o "inactivas" y se reutilizan
 * cuando se necesitan nuevas.
 */
public class ParticlePool {

    private final Particula[] pool;
    private final int maxParticulas;
    private int activoCount = 0;

    public ParticlePool(int maxParticulas, Sprite spriteParticula) {
        this.maxParticulas = maxParticulas;
        this.pool = new Particula[maxParticulas];
        for (int i = 0; i < maxParticulas; i++) {
            pool[i] = new Particula(0, 0, 0xFFFFFF);
            pool[i].activa = false;
        }
    }

    /**
     * Activa una partícula inactiva con los parámetros dados.
     * Devuelve true si se pudo activar, false si el pool está lleno.
     */
    public boolean activar(float x, float y, float vx, float vy, float vida, float tamano) {
        for (int i = 0; i < maxParticulas; i++) {
            if (!pool[i].activa) {
                pool[i].reiniciar(x, y, vx, vy, vida, tamano);
                pool[i].activa = true;
                activoCount++;
                return true;
            }
        }
        return false; // Pool lleno
    }

    /**
     * Activa una partícula inactiva con sprite personalizado (partículas avanzadas).
     */
    public boolean activarConSprite(float x, float y, float vx, float vy, float vida, float tamano, graficos.Sprite sp) {
        for (int i = 0; i < maxParticulas; i++) {
            if (!pool[i].activa) {
                pool[i].reiniciarConSprite(x, y, vx, vy, vida, tamano, sp);
                pool[i].activa = true;
                activoCount++;
                return true;
            }
        }
        return false; // Pool lleno
    }

    /** Actualiza todas las partículas activas. Devuelve las que murieron. */
    public int actualizar() {
        int muertas = 0;
        for (int i = 0; i < maxParticulas; i++) {
            if (pool[i].activa) {
                pool[i].actualizar();
                if (!pool[i].activa) {
                    muertas++;
                    activoCount--;
                }
            }
        }
        return muertas;
    }

    /** Renderiza todas las partículas activas. */
    public void renderizar(Pantalla pantalla) {
        for (int i = 0; i < maxParticulas; i++) {
            if (pool[i].activa) {
                pool[i].renderizar(pantalla);
            }
        }
    }

    /** Devuelve un array con las partículas actualmente activas (para RenderState). */
    public Particula[] getParticulasActivas() {
        Particula[] activas = new Particula[activoCount];
        int idx = 0;
        for (int i = 0; i < maxParticulas; i++) {
            if (pool[i].activa) {
                activas[idx++] = pool[i];
            }
        }
        return activas;
    }

    /** Devuelve la cantidad de partículas actualmente activas. */
    public int getActivoCount() { return activoCount; }

    /** Limpia todas las partículas (marca todas como inactivas). */
    public void limpiar() {
        for (int i = 0; i < maxParticulas; i++) {
            pool[i].activa = false;
        }
        activoCount = 0;
    }
}
