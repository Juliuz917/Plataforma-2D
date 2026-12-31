package control;

import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.KeyEventDispatcher;

public class Teclado implements KeyEventDispatcher {
    
    private final static int NUMERO_TECLAS = 256;
    private final boolean[] teclas = new boolean[NUMERO_TECLAS];
    private final boolean[] teclasPrevias = new boolean[NUMERO_TECLAS];
    
    // Controles del juego - estado actual (mantenido)
    public boolean arriba;
    public boolean abajo;
    public boolean izquierda;
    public boolean derecha;
    public boolean escape;
    public boolean enter;
    public boolean espacio;
    public boolean shift;
    public boolean ataque; // Tecla J o Z
    public boolean ataqueGiratorio; // Tecla X - ataque en área circular
    
    // Controles del juego - edge detection (presionado este frame)
    public boolean arribaPresionado;
    public boolean abajoPresionado;
    public boolean izquierdaPresionada;
    public boolean derechaPresionada;
    public boolean escapePresionado;
    public boolean enterPresionado;
    public boolean espacioPresionado;
    public boolean shiftPresionado;
    public boolean ataquePresionado;
    public boolean ataqueGiratorioPresionado;
    public boolean wPresionado;
    public boolean sPresionado;
    public boolean tPresionado;
    
        // Singleton para que el dispatcher y la instancia usada por el juego sean la misma
    private static Teclado instancia;

    public static Teclado getInstancia() {
        if (instancia == null) {
            instancia = new Teclado();
            KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .addKeyEventDispatcher(instancia);
        }
        return instancia;
    }

    private Teclado() {
        // Constructor privado: solo se crea a través de getInstancia()
    }
    
    // Actualizar estado de controles (llamar cada frame)
    public void actualizar() {
        // Copiar estado previo ANTES de actualizar
        System.arraycopy(teclas, 0, teclasPrevias, 0, NUMERO_TECLAS);
        
        // Mapeo WASD / Flechas - estado actual
        boolean nuevaArriba = teclas[KeyEvent.VK_W] || teclas[KeyEvent.VK_UP];
        boolean nuevaAbajo = teclas[KeyEvent.VK_S] || teclas[KeyEvent.VK_DOWN];
        boolean nuevaIzquierda = teclas[KeyEvent.VK_A] || teclas[KeyEvent.VK_LEFT];
        boolean nuevaDerecha = teclas[KeyEvent.VK_D] || teclas[KeyEvent.VK_RIGHT];
        boolean nuevaEscape = teclas[KeyEvent.VK_ESCAPE];
        boolean nuevaEnter = teclas[KeyEvent.VK_ENTER];
        boolean nuevaEspacio = teclas[KeyEvent.VK_SPACE];
        boolean nuevaShift = teclas[KeyEvent.VK_SHIFT];
        boolean nuevaAtaque = teclas[KeyEvent.VK_J] || teclas[KeyEvent.VK_Z];
        boolean nuevaAtaqueGiratorio = teclas[KeyEvent.VK_X];
        
        // Edge detection: detectar si se acaba de presionar (era false, ahora true)
        arribaPresionado = nuevaArriba && !arriba;
        abajoPresionado = nuevaAbajo && !abajo;
        izquierdaPresionada = nuevaIzquierda && !izquierda;
        derechaPresionada = nuevaDerecha && !derecha;
        escapePresionado = nuevaEscape && !escape;
        enterPresionado = nuevaEnter && !enter;
        espacioPresionado = nuevaEspacio && !espacio;
        shiftPresionado = nuevaShift && !shift;
        ataquePresionado = nuevaAtaque && !ataque;
        ataqueGiratorioPresionado = nuevaAtaqueGiratorio && !ataqueGiratorio;
        wPresionado = teclas[KeyEvent.VK_W] && !teclasPrevias[KeyEvent.VK_W];
        sPresionado = teclas[KeyEvent.VK_S] && !teclasPrevias[KeyEvent.VK_S];
        tPresionado = teclas[KeyEvent.VK_T] && !teclasPrevias[KeyEvent.VK_T];
        
        // Actualizar estado actual
        arriba = nuevaArriba;
        abajo = nuevaAbajo;
        izquierda = nuevaIzquierda;
        derecha = nuevaDerecha;
        escape = nuevaEscape;
        enter = nuevaEnter;
        espacio = nuevaEspacio;
        shift = nuevaShift;
        ataque = nuevaAtaque;
        ataqueGiratorio = nuevaAtaqueGiratorio;
    }
    
    // Verificar si una tecla se acaba de presionar (edge detection)
    public boolean estaPresionado(int keyCode) {
        return teclas[keyCode] && !teclasPrevias[keyCode];
    }
    
    // Verificar si una tecla se acaba de soltar
    public boolean estaSoltada(int keyCode) {
        return !teclas[keyCode] && teclasPrevias[keyCode];
    }
    
    // Verificar si una tecla está siendo mantenida
    public boolean estaMantenida(int keyCode) {
        return teclas[keyCode];
    }
    
    // KeyEventDispatcher - intercepta teclas GLOBALMENTE (sin importar foco)
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= 0 && code < NUMERO_TECLAS) {
            if (e.getID() == KeyEvent.KEY_PRESSED) {
                teclas[code] = true;
            } else if (e.getID() == KeyEvent.KEY_RELEASED) {
                teclas[code] = false;
            }
        }
        return false; // false = permitir que el evento continúe su curso normal
    }
}
