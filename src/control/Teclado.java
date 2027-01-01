package control;

import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.KeyEventDispatcher;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.util.Arrays;

public class Teclado implements KeyEventDispatcher, FocusListener {
    
    private final static int NUMERO_TECLAS = 256;
    private final boolean[] teclas = new boolean[NUMERO_TECLAS];
    private final boolean[] teclasPrevias = new boolean[NUMERO_TECLAS];
    private final boolean[] teclasPresionadas = new boolean[NUMERO_TECLAS];
    private final boolean[] teclasSoltadas = new boolean[NUMERO_TECLAS];
    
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

    public static synchronized Teclado getInstancia() {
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
    public synchronized void actualizar() {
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
        arribaPresionado = nuevaArriba && !teclasPrevias[KeyEvent.VK_W] && !teclasPrevias[KeyEvent.VK_UP];
        abajoPresionado = nuevaAbajo && !teclasPrevias[KeyEvent.VK_S] && !teclasPrevias[KeyEvent.VK_DOWN];
        izquierdaPresionada = nuevaIzquierda && !teclasPrevias[KeyEvent.VK_A] && !teclasPrevias[KeyEvent.VK_LEFT];
        derechaPresionada = nuevaDerecha && !teclasPrevias[KeyEvent.VK_D] && !teclasPrevias[KeyEvent.VK_RIGHT];
        escapePresionado = nuevaEscape && !teclasPrevias[KeyEvent.VK_ESCAPE];
        enterPresionado = nuevaEnter && !teclasPrevias[KeyEvent.VK_ENTER];
        espacioPresionado = nuevaEspacio && !teclasPrevias[KeyEvent.VK_SPACE];
        shiftPresionado = nuevaShift && !teclasPrevias[KeyEvent.VK_SHIFT];
        ataquePresionado = nuevaAtaque && !teclasPrevias[KeyEvent.VK_J] && !teclasPrevias[KeyEvent.VK_Z];
        ataqueGiratorioPresionado = nuevaAtaqueGiratorio && !teclasPrevias[KeyEvent.VK_X];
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

        // Calcular edges con el estado del frame anterior y conservarlos
        // disponibles hasta la siguiente actualización del juego.
        for (int i = 0; i < NUMERO_TECLAS; i++) {
            teclasPresionadas[i] = teclas[i] && !teclasPrevias[i];
            teclasSoltadas[i] = !teclas[i] && teclasPrevias[i];
        }
        System.arraycopy(teclas, 0, teclasPrevias, 0, NUMERO_TECLAS);
    }
    
    // Verificar si una tecla se acaba de presionar (edge detection)
    public synchronized boolean estaPresionado(int keyCode) {
        return keyCode >= 0 && keyCode < NUMERO_TECLAS && teclasPresionadas[keyCode];
    }
    
    // Verificar si una tecla se acaba de soltar
    public synchronized boolean estaSoltada(int keyCode) {
        return keyCode >= 0 && keyCode < NUMERO_TECLAS && teclasSoltadas[keyCode];
    }
    
    // Verificar si una tecla está siendo mantenida
    public synchronized boolean estaMantenida(int keyCode) {
        return keyCode >= 0 && keyCode < NUMERO_TECLAS && teclas[keyCode];
    }
    
    // KeyEventDispatcher - intercepta teclas GLOBALMENTE (sin importar foco)
    @Override
    public synchronized boolean dispatchKeyEvent(KeyEvent e) {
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

    @Override
    public void focusGained(FocusEvent e) {
        // No es necesario tomar acción al recuperar el foco.
    }

    @Override
    public synchronized void focusLost(FocusEvent e) {
        Arrays.fill(teclas, false);
    }
}
