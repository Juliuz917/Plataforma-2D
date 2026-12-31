package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.RenderState;
import control.Teclado;

public abstract class EstadoJuego {
    protected Juego juego;
    protected Teclado teclado;
    protected Pantalla pantalla;
    
    public EstadoJuego(Juego juego, Teclado teclado, Pantalla pantalla) {
        this.juego = juego;
        this.teclado = teclado;
        this.pantalla = pantalla;
    }
    
    public abstract void actualizar();
    
    /**
     * Nuevo método: construye el RenderState para el hilo de renderizado.
     * Implementar en subclases en lugar de renderizar().
     */
    public abstract void construirRenderState(RenderState rs);
    
    /**
     * @deprecated Usar construirRenderState(RenderState).
     * Mantenido para compatibilidad temporal.
     */
    @Deprecated
    public void renderizar() {
        // No-op: el renderizado ahora se hace vía construirRenderState
    }
    
    public void entrar() {}
    public void salir() {}
    
    protected int obtenerAnchoPantalla() { return pantalla.obtenerAncho(); }
    protected int obtenerAltoPantalla() { return pantalla.obtenerAlto(); }
}