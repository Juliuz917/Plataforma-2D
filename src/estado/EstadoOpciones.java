package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.FuenteBitmap;
import graficos.RenderState;
import control.Teclado;

public class EstadoOpciones extends EstadoJuego {
    private int tickTitulo = 0;
    private float brillo = 0.0f;
    private boolean brilloSubiendo = true;
    private FuenteBitmap fuente;

    public EstadoOpciones(Juego juego, Teclado teclado, Pantalla pantalla) {
        super(juego, teclado, pantalla);
        this.fuente = new FuenteBitmap(pantalla);
    }

    @Override
    public void actualizar() {
        tickTitulo++;

        // Animación de brillo pulsante para el título
        if (brilloSubiendo) {
            brillo += 0.03f;
            if (brillo >= 1.0f) {
                brillo = 1.0f;
                brilloSubiendo = false;
            }
        } else {
            brillo -= 0.03f;
            if (brillo <= 0.4f) {
                brillo = 0.4f;
                brilloSubiendo = true;
            }
        }

        if (teclado.escapePresionado) {
            juego.cambiarEstado(new EstadoMenu(juego, teclado, pantalla));
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // Fondo azul oscuro degradado
        int pulso = (int) (brillo * 20);
        int rArriba = Math.min(0xff, 0x0a + pulso / 5);
        int gArriba = Math.min(0xff, 0x0a + pulso / 4);
        int bArriba = Math.min(0xff, 0x2e + pulso / 3);
        int colorArriba = 0xFF000000 | (rArriba << 16) | (gArriba << 8) | bArriba;
        int rAbajo = Math.min(0xff, rArriba + 0x10);
        int gAbajo = Math.min(0xff, gArriba + 0x20);
        int bAbajo = Math.min(0xff, bArriba + 0x30);
        int colorAbajo = 0xFF000000 | (rAbajo << 16) | (gAbajo << 8) | bAbajo;
        
        rs.gradientes.add(new RenderState.GradienteSnapshot(0, 0, w, h, colorArriba, colorAbajo));

        // Opciones no necesita iluminación dinámica ni post-proceso pesado
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // Título con brillo pulsante
        int pulsoTitulo = (int) (brillo * 40);
        int azulTitulo = Math.min(0xff, 0x44 + pulsoTitulo);
        int colorTitulo = 0xFF000000 | (azulTitulo << 8) | 0xff;
        int colorSombra = 0xFF002244;

        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("OPCIONES", w / 2 - 48, h / 3, colorSombra, 2, true)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("OPCIONES", w / 2 - 50, h / 3 - 2, colorTitulo, 2, true)
            .build());

        // Línea decorativa
        int lineaY = h / 3 + 20;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(w / 2 - 60, lineaY, 120, 1, 0xFF00ffff, 0xFF00ffff)
            .build());

        // Información de controles
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ESC: Volver al Menu", w / 2 - 62, h / 2, 0xFFFFFFFF, 1, true)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("(Configuracion por agregar)", w / 2 - 67, h / 2 + 30, 0xFF888888, 1, true)
            .build());

        // Instrucciones
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ESC: Volver", w / 2 - 42, h - 50, 0xFF888888, 1, true)
            .build());
    }
}