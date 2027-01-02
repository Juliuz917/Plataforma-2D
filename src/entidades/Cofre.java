package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import audio.AudioManager;
import Juego.Juego;
import java.awt.image.BufferedImage;

/**
 * Cofre: objeto interactivo que al abrirse suelta monedas y/o orbes de XP.
 * Sprite cambia de cerrado a abierto al interactuar.
 */
public class Cofre extends ObjetoInteractivo {

    private int monedas;
    private int xp;

    public Cofre(double x, double y, Sprite sprite, int monedas, int xp) {
        super(x, y, sprite, Tipo.COFRE);
        this.monedas = monedas;
        this.xp = xp;
        this.textoInteraccion = "Cofre - Presiona E para abrir";
        this.solido = false;
    }

    @Override
    public void actualizar() {
        // El cofre no tiene lógica de actualización periódica
    }

    @Override
    public boolean interactuar() {
        if (interactuado) return false;
        boolean abierto = super.interactuar();
        if (abierto) {
            // NUEVO: Efecto visual de cofre abierto (usa emisor del jugador)
            if (nivelRef != null && nivelRef.getJugador() != null && nivelRef.getJugador().getEmisorParticulas() != null) {
                nivelRef.getJugador().getEmisorParticulas().emitirCofreAbierto((float)x, (float)y);
            }
            // Reproducir sonido de cofre abriéndose
            Juego.getAudio().reproducir(AudioManager.SFX_MONEDA);
            // Soltar monedas y XP en la posición del cofre
            if (nivelRef != null && nivelRef.getJugador() != null) {
                Jugador jugador = nivelRef.getJugador();
                for (int i = 0; i < monedas; i++) {
                    Moneda m = new Moneda(x + (Math.random() * 20 - 10), y + (Math.random() * 20 - 10), jugador);
                    nivelRef.agregarEntidad(m);
                }
                OrbeXP orbe = new OrbeXP(x, y, xp, jugador);
                nivelRef.agregarEntidad(orbe);
            }
            System.out.println("¡Cofre abierto! +" + monedas + " monedas, +" + xp + " XP");
        }
        return abierto;
    }

    @Override
    protected void actualizarSpritePorEstado() {
        // El sprite cambiará según cofre abierto/cerrado (se gestiona en Sprite.java)
    }

    public int getMonedas() { return monedas; }
    public int getXp() { return xp; }
}
