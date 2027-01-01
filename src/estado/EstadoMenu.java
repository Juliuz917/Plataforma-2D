package estado;

import Juego.Juego;
import graficos.Pantalla;
import graficos.FuenteBitmap;
import graficos.RenderState;
import control.Teclado;
import audio.AudioManager;

public class EstadoMenu extends EstadoJuego {
    private int opcionSeleccionada = 0;
    private String[] opciones = {"Jugar", "Opciones", "Salir"};
    private int tickTitulo = 0;
    private float brilloTitulo = 0.0f;
    private boolean brilloSubiendo = true;
    private FuenteBitmap fuente;

    public EstadoMenu(Juego juego, Teclado teclado, Pantalla pantalla) {
        super(juego, teclado, pantalla);
        this.fuente = new FuenteBitmap(pantalla);
    }

    @Override
    public void actualizar() {
        tickTitulo++;

        // Animación de brillo del título (pulsante)
        if (brilloSubiendo) {
            brilloTitulo += 0.03f;
            if (brilloTitulo >= 1.0f) {
                brilloTitulo = 1.0f;
                brilloSubiendo = false;
            }
        } else {
            brilloTitulo -= 0.03f;
            if (brilloTitulo <= 0.3f) {
                brilloTitulo = 0.3f;
                brilloSubiendo = true;
            }
        }

        boolean navegarArriba = teclado.arribaPresionado || teclado.wPresionado;
        boolean navegarAbajo = teclado.abajoPresionado || teclado.sPresionado;
        if (navegarArriba && !navegarAbajo) {
            opcionSeleccionada = (opcionSeleccionada + opciones.length - 1) % opciones.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        } else if (navegarAbajo && !navegarArriba) {
            opcionSeleccionada = (opcionSeleccionada + 1) % opciones.length;
            Juego.getAudio().reproducir(AudioManager.SFX_MENU);
        }
        if (teclado.enterPresionado) {
            switch (opcionSeleccionada) {
                case 0: juego.cambiarEstado(new EstadoJugando(juego, teclado, pantalla)); break;
                case 1: juego.cambiarEstado(new EstadoOpciones(juego, teclado, pantalla)); break;
                case 2: System.exit(0); break;
            }
            Juego.getAudio().reproducir(AudioManager.SFX_COMPRA);
        }
    }

    @Override
    public void construirRenderState(RenderState rs) {
        int w = obtenerAnchoPantalla();
        int h = obtenerAltoPantalla();

        // Fondo degradado animado (azul oscuro profundo)
        int pulso = (int) (brilloTitulo * 20);
        int rBase = Math.min(0xff, 0x0a + pulso / 3);
        int gBase = Math.min(0xff, 0x0a + pulso / 2);
        int bBase = Math.min(0xff, 0x2e + pulso);
        int colorArriba = 0xFF000000 | (rBase << 16) | (gBase << 8) | bBase;
        int rAbajo = Math.min(0xff, rBase + 0x10);
        int gAbajo = Math.min(0xff, gBase + 0x20);
        int bAbajo = Math.min(0xff, bBase + 0x30);
        int colorAbajo = 0xFF000000 | (rAbajo << 16) | (gAbajo << 8) | bAbajo;
        
        rs.gradientes.add(new RenderState.GradienteSnapshot(0, 0, w, h, colorArriba, colorAbajo));

        // El menú no necesita iluminación dinámica ni post-proceso pesado
        rs.usarIluminacion = false;
        rs.usarPostProceso = false;

        // Título con efecto de brillo pulsante
        int colorTitulo = 0xFFFFD700;
        int colorSombra = 0xFF1A1200;

        int tituloY = Math.max(70, h / 4);
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("DUNGEONS & RAIDS", w / 2, tituloY, colorSombra, 3, true)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("DUNGEONS & RAIDS", w / 2 - 2, tituloY - 2, colorTitulo, 3, true)
            .build());

        int lineaY = tituloY + 32;
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .rect(w / 2 - 150, lineaY, 300, 2, 0xFFD700, 0xFFD700)
            .build());

        int menuY = h / 2 - 35;
        for (int i = 0; i < opciones.length; i++) {
            int color = (i == opcionSeleccionada) ? 0xFF00FF00 : 0xFFFFFFFF;
            String texto = (i == opcionSeleccionada) ? ">> " + opciones[i].toUpperCase() + " <<" : opciones[i].toUpperCase();
            rs.ui.add(new RenderState.UISnapshot.Builder()
                .texto(texto, w / 2, menuY + i * 42, color, 2, true)
                .build());
        }

        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ARRIBA / ABAJO: Navegar", w / 2, h - 90, 0xFFBBBBBB, 1, true)
            .build());
        rs.ui.add(new RenderState.UISnapshot.Builder()
            .texto("ENTER: Seleccionar", w / 2, h - 58, 0xFFBBBBBB, 1, true)
            .build());

    }
}