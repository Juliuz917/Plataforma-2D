package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import java.awt.image.BufferedImage;

public class Particula extends Entidad {
    public double velocidadX, velocidadY;
    public boolean activa = false; // Para pool: indica si la partícula está en uso
    private int vida;
    private int vidaMaxima; // Ya no es final para permitir reiniciar()
    private final int colorBase; // RGB sin alpha
    // Sprite personalizado para partículas avanzadas (fuego, humo, magia, sangre).
    // Si es null, se usa el sprite por defecto (Sprite.particula).
    public Sprite spritePersonalizado = null;

    public Particula(double x, double y, int color) {
        super(x, y, Sprite.particula);
        this.ancho = Sprite.particula.lado;
        this.alto = Sprite.particula.lado;
        this.vida = 30;
        this.vidaMaxima = 30;
        this.colorBase = color & 0xFFFFFF; // Solo RGB

        // Velocidad aleatoria en todas direcciones
        double angulo = Math.random() * Math.PI * 2;
        double velocidad = 1.5 + Math.random() * 2.5;
        this.velocidadX = Math.cos(angulo) * velocidad;
        this.velocidadY = Math.sin(angulo) * velocidad;
        this.activa = true;
    }

    /**
     * Reactiva una partícula inactiva con nuevos parámetros (para pool).
     */
    public void reiniciar(float x, float y, float vx, float vy, float vida, float tamano) {
        this.x = x;
        this.y = y;
        this.velocidadX = vx;
        this.velocidadY = vy;
        this.vida = (int) vida;
        this.vidaMaxima = this.vida;
        this.ancho = (int) tamano;
        this.alto = (int) tamano;
        this.activa = true;
        this.eliminado = false;
        this.spritePersonalizado = null; // Reset: usar sprite por defecto
    }

    /**
     * Reactiva una partícula con sprite personalizado (para partículas avanzadas: fuego, humo, magia, sangre).
     */
    public void reiniciarConSprite(float x, float y, float vx, float vy, float vida, float tamano, Sprite sp) {
        reiniciar(x, y, vx, vy, vida, tamano);
        this.spritePersonalizado = sp;
    }

    @Override
    public void actualizar() {
        if (!activa) return;

        x += velocidadX;
        y += velocidadY;
        vida--;

        // Fricción
        velocidadX *= 0.93;
        velocidadY *= 0.93;

        // Gravedad ligera para algunas partículas (caen ligeramente)
        if (spritePersonalizado != null) {
            // Partículas de fuego/humo/magia/sangre tienen gravedad sutil
            if (spritePersonalizado == Sprite.particulaFuego) {
                velocidadY -= 0.05f; // Fuego sube
            } else if (spritePersonalizado == Sprite.particulaHumo) {
                velocidadY -= 0.03f; // Humo sube lento
            } else if (spritePersonalizado == Sprite.particulaSangre) {
                velocidadY += 0.08f; // Sangre cae rápido
            } else if (spritePersonalizado == Sprite.particulaMagia) {
                // Magia flota, ligera oscilación
                velocidadX += (Math.random() - 0.5) * 0.05;
                velocidadY += (Math.random() - 0.5) * 0.05;
            }
        }

        if (vida <= 0) {
            activa = false;
            eliminado = true;
        }
    }

    @Override
    public void renderizar(Pantalla pantalla) {
        if (!activa) return;
        // Usar sprite compartido con alpha basado en vida
        float alphaVida = (float) vida / vidaMaxima;
        pantalla.dibujarSpriteConAlpha((int) x, (int) y, sprite, alphaVida, false);
    }

    public int getVida() { return vida; }
    public int getVidaMaxima() { return vidaMaxima; }

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        if (!activa) return;
        // Usar sprite personalizado si existe (partículas avanzadas: fuego, humo, magia, sangre)
        Sprite spriteAUsar = spritePersonalizado != null ? spritePersonalizado : sprite;
        if (spriteAUsar == null) return;
        BufferedImage img = spriteAUsar.getImagen();
        if (img != null) {
            float alphaVida = (float) vida / vidaMaxima;
            rs.entidades.add(new RenderState.EntitySnapshot(
                (int)x, (int)y, ancho, alto, img, alphaVida, false
            ));
        }
    }
}