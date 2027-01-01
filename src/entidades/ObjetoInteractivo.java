package entidades;

import graficos.Pantalla;
import graficos.RenderState;
import graficos.Sprite;
import niveles.Nivel;
import java.awt.image.BufferedImage;

/**
 * Objetos interactivos del mapa: cofres (dan botín al abrir), puertas (bloquean paso hasta abrirse)
 * e interruptores (activan/desactivan puertas o mecánicas).
 *
 * Se renderizan como entidades normales pero tienen estado de interacción y pueden cambiar
 * su apariencia (cofre cerrado/abierto, puerta abierta/cerrada).
 */
public abstract class ObjetoInteractivo extends Entidad {

    public enum Tipo {
        COFRE, PUERTA, INTERRUPTOR
    }

    protected Tipo tipo;
    protected boolean interactuado = false; // cofre abierto, puerta abierta, interruptor activado
    protected boolean solido = true; // puertas bloquean, cofres/interruptores no
    protected String textoInteraccion = "Presiona E para interactuar";
    protected Nivel nivelRef;

    public ObjetoInteractivo(double x, double y, Sprite sprite, Tipo tipo) {
        super(x, y, sprite);
        this.tipo = tipo;
        this.solido = (tipo == Tipo.PUERTA);
    }

    public void setNivelRef(Nivel nivelRef) { this.nivelRef = nivelRef; }
    public Nivel getNivelRef() { return nivelRef; }

    public Tipo getTipo() { return tipo; }
    public boolean estaInteractuado() { return interactuado; }
    public boolean esSolido() { return solido; }
    public String getTextoInteraccion() { return textoInteraccion; }

    /** Abre/activa el objeto. Devuelve true si cambió de estado. */
    public boolean interactuar() {
        if (interactuado) return false;
        interactuado = true;
        actualizarSpritePorEstado();
        return true;
    }

    /** Actualiza el sprite según si está abierto/activado o no. Subclases pueden sobrescribir. */
    protected void actualizarSpritePorEstado() {}

    @Override
    public void construirRenderState(RenderState rs, Pantalla pantalla) {
        BufferedImage img = obtenerImagenActual();
        if (img != null) {
            rs.entidades.add(new RenderState.EntitySnapshot(
                (int) x, (int) y, ancho, alto, img, 1.0f, false
            ));
        }
    }

    protected BufferedImage obtenerImagenActual() {
        return sprite != null ? sprite.getImagen() : null;
    }
}
