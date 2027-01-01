package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import audio.AudioManager;
import Juego.Juego;
import java.awt.image.BufferedImage;

/**
 * Puerta: objeto sólido que bloquea el paso hasta que se abre (por interruptor o llave).
 * Al abrirse, deja de ser sólido y cambia de sprite.
 */
public class Puerta extends ObjetoInteractivo {

    private boolean abiertaPorDefecto = false;

    public Puerta(double x, double y, Sprite sprite, boolean cerradaInicialmente) {
        super(x, y, sprite, Tipo.PUERTA);
        this.interactuado = !cerradaInicialmente; // si no está cerrada inicialmente, ya está "abierta"
        this.abiertaPorDefecto = !cerradaInicialmente;
        this.textoInteraccion = "Puerta - Presiona E para abrir";
        this.solido = cerradaInicialmente;
    }

    @Override
    public void actualizar() {
        // La puerta no tiene lógica de actualización periódica
    }

    @Override
    public boolean interactuar() {
        if (interactuado) return false;
        boolean abierta = super.interactuar();
        if (abierta) {
            solido = false;
            Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
            System.out.println("Puerta abierta");
        }
        return abierta;
    }

    @Override
    protected void actualizarSpritePorEstado() {
        // Cambiar sprite a puerta abierta (se gestiona en Sprite.java)
    }

    public boolean estaAbierta() { return interactuado; }
}
