package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import java.awt.image.BufferedImage;

/**
 * Emisor de partículas que usa un ParticlePool para evitar allocations.
 * Genera efectos de impacto, muerte, curación, subida de nivel, etc.
 */
public class EmisorParticulas {

    private final ParticlePool pool;

    public EmisorParticulas(int maxParticulas, Sprite spriteParticula) {
        this.pool = new ParticlePool(maxParticulas, spriteParticula);
    }

    /** Efecto de impacto de ataque (partículas blancas pequeñas, rápido) */
    public void emitirImpacto(float x, float y, int cantidad) {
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

    /** Actualiza todas las partículas activas. */
    public void actualizar() {
        pool.actualizar();
    }

    /**
     * Pone en el RenderState todas las partículas activas del pool.
     * Llamar desde el hilo de update al construir el RenderState.
     */
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        Particula[] activas = pool.getParticulasActivas();
        Sprite spriteParticula = Sprite.particula;
        if (spriteParticula == null) return;
        BufferedImage img = spriteParticula.getImagen();
        if (img == null) return;
        for (Particula p : activas) {
            float alphaVida = (float) p.getVida() / Math.max(1, p.getVidaMaxima());
            rs.entidades.add(new RenderState.EntitySnapshot(
                (int) p.x, (int) p.y, p.ancho, p.alto, img, alphaVida, false
            ));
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
