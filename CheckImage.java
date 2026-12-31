import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class CheckImage {
    public static void main(String[] args) {
        try {
            File f = new File("src/recursos/mine.png");
            BufferedImage img = ImageIO.read(f);
            System.out.println("Ancho: " + img.getWidth());
            System.out.println("Alto: " + img.getHeight());
            System.out.println("Tipo: " + img.getType());
            
            // Mostrar algunos píxeles de la primera fila
            for (int x = 0; x < Math.min(10, img.getWidth()); x++) {
                int rgb = img.getRGB(x, 0);
                System.out.printf("Pixel (%d,0): #%06X%n", x, rgb & 0xFFFFFF);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}