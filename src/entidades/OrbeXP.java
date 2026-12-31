package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import java.awt.image.BufferedImage;

public class OrbeXP extends Entidad {
    private int valorXP;
    private double velocidadAtraccion = 3.0;
    private double radioAtraccion = 100;
    private Jugador jugador;
    private int vida = 300; // 5 segundos a 60 FPS
    private boolean esVida = false; // Orbe de curación en lugar de XP
    
    public OrbeXP(double x, double y, int valorXP, Jugador jugador) {
        super(x, y, Sprite.xpOrb);
        this.valorXP = valorXP;
        this.jugador = jugador;
        if (esVida) {
            this.sprite = Sprite.vidaOrb;
            this.ancho = Sprite.vidaOrb.lado;
            this.alto = Sprite.vidaOrb.lado;
        }
    }
    
    public void setTipoVida(boolean esVida) {
        this.esVida = esVida;
        if (esVida) {
            this.sprite = Sprite.vidaOrb;
            this.ancho = Sprite.vidaOrb.lado;
            this.alto = Sprite.vidaOrb.lado;
        }
    }
    
    @Override
    public void actualizar() {
        if (jugador == null || jugador.estaEliminado()) {
            vida--;
            if (vida <= 0) eliminado = true;
            return;
        }
        
        // Atraer hacia el jugador si está cerca
        double dx = jugador.getX() + jugador.getAncho() / 2.0 - (x + ancho / 2.0);
        double dy = jugador.getY() + jugador.getAlto() / 2.0 - (y + alto / 2.0);
        double dist = Math.sqrt(dx * dx + dy * dy);
        
        if (dist < radioAtraccion && dist > 0) {
            dx = (dx / dist) * velocidadAtraccion;
            dy = (dy / dist) * velocidadAtraccion;
            x += dx;
            y += dy;
        }
        
        // Recoger si toca al jugador
        if (colisiona(jugador)) {
            if (esVida) {
                jugador.curar(25); // Curar 25 de vida
                jugador.getEmisorParticulas().emitirCuración((float)(x + ancho/2), (float)(y + alto/2), 10);
            } else {
                jugador.ganarExperiencia(valorXP);
            }
            eliminado = true;
        }
        
        vida--;
        if (vida <= 0) eliminado = true;
    }
    
    public int getValorXP() { return valorXP; }
    public boolean esVida() { return esVida; }

    @Override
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
}