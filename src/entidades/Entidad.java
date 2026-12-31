package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import java.awt.image.BufferedImage;

public abstract class Entidad {
    protected double x, y;
    protected int ancho, alto;
    protected Sprite sprite;
    protected boolean eliminado = false;
    
    public Entidad(double x, double y, Sprite sprite) {
        this.x = x;
        this.y = y;
        this.sprite = sprite;
        if (sprite != null) {
            this.ancho = sprite.lado;
            this.alto = sprite.lado;
        }
    }
    
    public abstract void actualizar();
    
    /**
     * Nuevo método para arquitectura render thread.
     * Pobla el RenderState con esta entidad.
     */
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        if (sprite != null) {
            BufferedImage img = sprite.getImagen();
            if (img != null) {
                rs.entidades.add(new RenderState.EntitySnapshot(
                    (int)x, (int)y, ancho, alto, img, 1.0f, false
                ));
            }
        }
    }
    
    @Deprecated
    public void renderizar(Pantalla pantalla) {
        if (sprite != null) {
            pantalla.dibujarSpriteConAlpha((int)x, (int)y, sprite, 1.0f, false);
        }
    }
    
    // Getters
    public double getX() { return x; }
    public double getY() { return y; }
    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
    public Sprite getSprite() { return sprite; }
    public boolean estaEliminado() { return eliminado; }
    
    // Setters
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setSprite(Sprite sprite) { this.sprite = sprite; }
    public void eliminar() { this.eliminado = true; }
    
    // Colisión simple AABB
    public boolean colisiona(Entidad otra) {
        return x < otra.x + otra.ancho &&
               x + ancho > otra.x &&
               y < otra.y + otra.alto &&
               y + alto > otra.y;
    }
    
    // Obtener rectángulo de colisión (para tiles)
    public int getTileX() { return (int)(x / graficos.Pantalla.LADO_SPRITE); }
    public int getTileY() { return (int)(y / graficos.Pantalla.LADO_SPRITE); }
}