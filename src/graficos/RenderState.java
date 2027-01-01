package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot inmutable del estado del juego para renderizado thread-safe.
 * El hilo de actualización escribe en un RenderState "next",
 * el hilo de renderizado lee del RenderState "current".
 * Se intercambian atómicamente (double buffering).
 */
public final class RenderState {

    // --- Configuración de cámara ---
    public int camX = 0;
    public int camY = 0;
    
    // --- Entidades a renderizar (copias ligeras, inmutables) ---
    public static final class EntitySnapshot {
        public final int x, y;
        public final int w, h;
        public final BufferedImage imagen;
        public final float alpha;
        public final boolean fijo; // true = UI/HUD, false = mundo (afectado por cámara/shake)
        
        public EntitySnapshot(int x, int y, int w, int h, BufferedImage imagen, float alpha, boolean fijo) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.imagen = imagen;
            this.alpha = alpha;
            this.fijo = fijo;
        }
    }
    
    public List<EntitySnapshot> entidades = new ArrayList<>();
    public List<EntitySnapshot> entidadesFijas = new ArrayList<>(); // UI, HUD, partículas fijas
    
    // --- Tiles visibles (para batch rendering) ---
    public static final class TileSnapshot {
        public final int x, y; // Posición en mundo
        public final int sourceX, sourceY, width, height;
        public final BufferedImage imagen;
        
        public TileSnapshot(int x, int y, BufferedImage imagen) {
            this(x, y, imagen, 0, 0,
                imagen == null ? 0 : imagen.getWidth(),
                imagen == null ? 0 : imagen.getHeight());
        }

        public TileSnapshot(int x, int y, BufferedImage imagen, int sourceX, int sourceY, int width, int height) {
            this.x = x;
            this.y = y;
            this.imagen = imagen;
            this.sourceX = sourceX;
            this.sourceY = sourceY;
            this.width = width;
            this.height = height;
        }
    }
    
    public List<TileSnapshot> tiles = new ArrayList<>();
    
    // --- Efectos de pantalla ---
    public float shakeOffsetX = 0f;
    public float shakeOffsetY = 0f;
    public int camaraX = 0;
    public int camaraY = 0;
    public float fadeAlpha = 0f;
    /** Alpha (1→0) del snapshot del estado anterior para el crossfade de transición. */
    public float snapshotAlpha = 0f;
    /** Dirección en la que se desliza el snapshot saliente durante el crossfade. */
    public int snapshotDirX = 0;
    public int snapshotDirY = 0;
    public int flashRojoIntensidad = 0;
    public int overlayColor = 0;
    public float overlayAlpha = 0f;
    
    // --- HUD / UI elementos (rectángulos, texto, paneles) ---
    public static final class UISnapshot {
        public final int x, y, w, h;
        public final int colorFondo;
        public final int colorBorde;
        public final String texto;
        public final int textoX, textoY;
        public final int textoColor;
        public final float escala;
        public final boolean centrado;
        
        private UISnapshot(Builder b) {
            this.x = b.x;
            this.y = b.y;
            this.w = b.w;
            this.h = b.h;
            this.colorFondo = b.colorFondo;
            this.colorBorde = b.colorBorde;
            this.texto = b.texto;
            this.textoX = b.textoX;
            this.textoY = b.textoY;
            this.textoColor = b.textoColor;
            this.escala = b.escala;
            this.centrado = b.centrado;
        }
        
        public static class Builder {
            int x, y, w, h;
            int colorFondo = 0;
            int colorBorde = 0;
            String texto = "";
            int textoX = 0, textoY = 0;
            int textoColor = 0xFFFFFFFF;
            float escala = 1f;
            boolean centrado = false;
            
            public Builder rect(int x, int y, int w, int h, int colorFondo, int colorBorde) {
                this.x = x; this.y = y; this.w = w; this.h = h;
                this.colorFondo = colorFondo; this.colorBorde = colorBorde;
                return this;
            }
            
            public Builder texto(String texto, int x, int y, int color, float escala, boolean centrado) {
                this.texto = texto; this.textoX = x; this.textoY = y;
                this.textoColor = color; this.escala = escala; this.centrado = centrado;
                return this;
            }
            
            public UISnapshot build() { return new UISnapshot(this); }
        }
    }
    
    public List<UISnapshot> ui = new ArrayList<>();
    
    // --- Rectángulos degradados (fondos de menús, etc.) ---
    public static final class GradienteSnapshot {
        public final int x, y, w, h;
        public final int colorArriba, colorAbajo;
        
        public GradienteSnapshot(int x, int y, int w, int h, int colorArriba, int colorAbajo) {
            this.x = x; this.y = y; this.w = w; this.h = h;
            this.colorArriba = colorArriba; this.colorAbajo = colorAbajo;
        }
    }
    
    public List<GradienteSnapshot> gradientes = new ArrayList<>();
    
    // --- Sombras ---
    public static final class SombraSnapshot {
        public final int x, y, w, h;
        public final int color;
        public final float alpha;
        
        public SombraSnapshot(int x, int y, int w, int h, int color, float alpha) {
            this.x = x; this.y = y; this.w = w; this.h = h;
            this.color = color; this.alpha = alpha;
        }
    }
    
    public List<SombraSnapshot> sombras = new ArrayList<>();
    
    // --- Ondas expansivas / anillos de impacto (coordenadas de pantalla) ---
    public static final class CirculoSnapshot {
        public final int x, y, radio, grosor, color;
        public CirculoSnapshot(int x, int y, int radio, int grosor, int color) {
            this.x = x; this.y = y; this.radio = radio; this.grosor = grosor; this.color = color;
        }
    }
    
    public List<CirculoSnapshot> circulos = new ArrayList<>();
    
    // === Métodos de conveniencia para UI (botones táctiles, etc.) ===
    
    /** Añade un rectángulo UI (fondo + borde) al estado de render. */
    public void uiRect(int x, int y, int w, int h, int colorFondo, int colorBorde, int grosorBorde) {
        ui.add(new UISnapshot.Builder()
            .rect(x, y, w, h, colorFondo, colorBorde)
            .build());
    }
    
    /** Añade texto UI al estado de render. */
    public void uiTexto(String texto, int x, int y, int color, float escala, boolean centrado) {
        ui.add(new UISnapshot.Builder()
            .texto(texto, x, y, color, escala, centrado)
            .build());
    }
    
    // --- Contadores para debug ---
    public int aps = 0;
    public int fps = 0;
    
    // --- Flags de efectos de pantalla ---
    // Por defecto desactivados para evitar oscurecimiento innecesario en menús.
    // Se activan explícitamente en EstadoJugando.
    public boolean usarIluminacion = false;
    public boolean usarPostProceso = false;
    
    /**
     * Limpia el estado para reutilizar el objeto (evita allocations).
     * Reutiliza las listas existentes (clear en lugar de new) para reducir presión del GC.
     */
    public void limpiar() {
        entidades.clear();
        entidadesFijas.clear();
        tiles.clear();
        ui.clear();
        gradientes.clear();
        sombras.clear();
        circulos.clear();
        shakeOffsetX = 0f;
        shakeOffsetY = 0f;
        camaraX = 0;
        camaraY = 0;
        fadeAlpha = 0f;
        snapshotAlpha = 0f;
        snapshotDirX = 0;
        snapshotDirY = 0;
        flashRojoIntensidad = 0;
        overlayColor = 0;
        overlayAlpha = 0f;
        // Flags de efectos (coincide con defaults: false para evitar efectos no deseados en menús)
        usarIluminacion = false;
        usarPostProceso = false;
    }
    
    /**
     * Copia superficial desde otro RenderState (para swap atómico).
     */
    public void copiarDesde(RenderState otro) {
        limpiar();
        
        // Entidades
        entidades.addAll(otro.entidades);
        entidadesFijas.addAll(otro.entidadesFijas);
        
        // Tiles
        tiles.addAll(otro.tiles);
        
        // Efectos
        shakeOffsetX = otro.shakeOffsetX;
        shakeOffsetY = otro.shakeOffsetY;
        camaraX = otro.camaraX;
        camaraY = otro.camaraY;
        fadeAlpha = otro.fadeAlpha;
        snapshotAlpha = otro.snapshotAlpha;
        snapshotDirX = otro.snapshotDirX;
        snapshotDirY = otro.snapshotDirY;
        flashRojoIntensidad = otro.flashRojoIntensidad;
        overlayColor = otro.overlayColor;
        overlayAlpha = otro.overlayAlpha;
        
        // UI
        ui.addAll(otro.ui);
        gradientes.addAll(otro.gradientes);
        sombras.addAll(otro.sombras);
        circulos.addAll(otro.circulos);
        
        // Debug
        aps = otro.aps;
        fps = otro.fps;
        
        // Flags de efectos
        usarIluminacion = otro.usarIluminacion;
        usarPostProceso = otro.usarPostProceso;
    }
}