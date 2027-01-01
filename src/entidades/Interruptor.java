package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import audio.AudioManager;
import Juego.Juego;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Interruptor: objeto interactivo que al activarse puede abrir puertas cercanas
 * o activar mecánicas del nivel. Se mantiene activado (toggle).
 */
public class Interruptor extends ObjetoInteractivo {

    private boolean activado = false;
    private int radioEfecto = 120; // píxeles a los que afecta

    public Interruptor(double x, double y, Sprite sprite) {
        super(x, y, sprite, Tipo.INTERRUPTOR);
        this.textoInteraccion = "Interruptor - Presiona E para activar";
        this.solido = false;
    }

    @Override
    public void actualizar() {
        // El interruptor no tiene lógica de actualización periódica
    }

    @Override
    public boolean interactuar() {
        if (interactuado) return false;
        boolean activadoAhora = super.interactuar();
        if (activadoAhora) {
            activado = true;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
            System.out.println("Interruptor activado");
            // Abrir puertas cercanas
            if (nivelRef != null) {
                List<Entidad> entidades = nivelRef.getEntidades();
                if (entidades != null) {
                    for (Entidad e : entidades) {
                        if (e instanceof Puerta) {
                            Puerta p = (Puerta) e;
                            double dx = p.getX() - x;
                            double dy = p.getY() - y;
                            double dist = Math.sqrt(dx * dx + dy * dy);
                            if (dist < radioEfecto && !p.estaAbierta()) {
                                p.interactuar();
                            }
                        }
                    }
                }
            }
        }
        return activadoAhora;
    }

    @Override
    protected void actualizarSpritePorEstado() {
        // Cambiar sprite a interruptor activado (se gestiona en Sprite.java)
    }

    public boolean estaActivado() { return activado; }
}
