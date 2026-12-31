package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.FuenteBitmap;
import graficos.RenderState;
import control.Teclado;

public class EstadoGameOver extends EstadoJuego {
    private int opcionSeleccionada = 0;
    private String[] opciones = {"Reintentar", "Menu Principal", "Salir"};
    private int tickTitulo = 0;
    private float brillo = 0.0f;
    private boolean brilloSubiendo = true;
    private FuenteBitmap fuente;

    public EstadoGameOver(Juego juego, Teclado teclado, Pantalla pantalla) {
        super(juego, teclado, pantalla);
        this.fuente = new FuenteBitmap(pantalla);
    }

    @Override
    public void actualizar() {
        tickTitulo++;

        // Animación de brillo pulsante para el texto GAME OVER
        if (brilloSubiendo) {
            brillo += 0.04f;
            if (brillo >= 1.0f) {
                brillo = 1.0f;
                brilloSubiendo = false;
            }
        } else {
            brillo -= 0.04f;
            if (brillo <= 0.4f) {
                brillo = 0.4f;
                brilloSubiendo = true;
            }
        }

        if (teclado.arribaPresionado) {
            opcionSeleccionada = (opcionSeleccionada - 1 + opciones.length) % opciones.length;
        }
        if (teclado.abajoPresionado) {
            opcionSeleccionada = (opcionSeleccionada + 1) % opciones.length;
        }
        if (teclado.enterPresionado) {
            switch (opcionSeleccionada) {
                case 0: juego.cambiarEstado(new EstadoJugando(juego, teclado, pantalla)); break;
                case 1: juego.cambiarEstado(new EstadoMenu(juego, teclado, pantalla)); break;
                case 2: System.exit(0); break;
            }
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // Fondo rojo oscuro degradado
        int pulso = (int) (brillo * 20);
        int rArriba = Math.min(0xff, 0x2a + pulso);
        int gArriba = Math.min(0xff, pulso / 3);
        int bArriba = Math.min(0xff, pulso / 5);
        int colorArriba = 0xFF000000 | (rArriba << 16) | (gArriba << 8) | bArriba;
        int rAbajo = Math.min(0xff, rArriba + 0x20);
        int gAbajo = Math.min(0xff, gArriba + 0x10);
        int bAbajo = Math.min(0xff, bArriba + 0x08);
        int colorAbajo = 0xFF000000 | (rAbajo << 16) | (gAbajo << 8) | bAbajo;
        
        rs.gradientes.add(new RenderState.GradienteSnapshot(0, 0, w, h, colorArriba, colorAbajo));

        // GameOver no necesita iluminación dinámica ni post-proceso pesado
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // Título GAME OVER con brillo pulsante
        int pulsoTitulo = (int) (brillo * 60);
        int rojoTitulo = Math.min(0xff, 0xff - pulsoTitulo / 2);
        int colorTitulo = 0xFF000000 | (rojoTitulo << 16);
        int colorSombra = 0xFF440000;

        // Sombra
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("GAME OVER", w / 2 - 60, h / 3, colorSombra, 2, true)
            .build());
        // Texto principal
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("GAME OVER", w / 2 - 62, h / 3 - 2, colorTitulo, 2, true)
            .build());

        // Línea decorativa
        int lineaY = h / 3 + 25;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(w / 2 - 70, lineaY, 140, 1, 0xFF0000, 0xFF0000)
            .build());

        // Opciones
        for (int i = 0; i < opciones.length; i++) {
            int color = (i == opcionSeleccionada) ? 0xFFff6666 : 0xFFFFFFFF;
            String prefijo = (i == opcionSeleccionada) ? ">> " : "   ";
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(prefijo + opciones[i], w / 2 - 47, h / 2 + i * 35, color, 1, true)
                .build());
        }

        // Instrucciones
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ARRIBA/ABAJO: Navegar  |  ENTER: Seleccionar", w / 2 - 130, h - 60, 0xFF888888, 1, true)
            .build());
    }
}