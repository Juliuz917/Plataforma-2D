package graficos;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;


public class HojaSprites {
    private final int ancho;
    private final int alto;
    public final int [] pixeles;
    
    //Coleccion de hojas de sprites
    public static HojaSprites mine = new HojaSprites("/recursos/mine.png",320,320);    
    //fin de la coleccion
    
    //constructor de la hoja de sprites
    public HojaSprites(final String ruta, final int ancho, final int alto){
        this.ancho = ancho;
        this.alto = alto;
        
        pixeles = new int [ancho * alto];
        
        BufferedImage imagen;
        try{
            var url = HojaSprites.class.getResource(ruta);
            if (url == null) {
                System.err.println("HojaSprites: No se encontro el recurso '" + ruta + "'. Usando color de error (magenta).");
                // Llenar con color de error (magenta)
                for (int i = 0; i < pixeles.length; i++) {
                    pixeles[i] = 0xFFFF00FF;
                }
                return;
            }
            
            imagen = ImageIO.read(url);
            if (imagen == null) {
                System.err.println("HojaSprites: No se pudo leer la imagen '" + ruta + "'. Usando color de error (magenta).");
                for (int i = 0; i < pixeles.length; i++) {
                    pixeles[i] = 0xFFFF00FF;
                }
                return;
            }
            imagen.getRGB(0, 0, ancho, alto, pixeles, 0, ancho);

        }catch(IOException e){
            e.printStackTrace();
            for (int i = 0; i < pixeles.length; i++) {
                pixeles[i] = 0xFFFF00FF;
            }
        }
    }
    public int obtenAncho(){
            return ancho;
    }
    
    public int obtenAlto(){
            return alto;
    }    
}

