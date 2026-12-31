import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class CheckImage2 {
    public static void main(String[] args) {
        try {
            File f = new File("src/recursos/mine.png");
            BufferedImage img = ImageIO.read(f);
            System.out.println("Ancho: " + img.getWidth() + ", Alto: " + img.getHeight());
            
            // Muestrear cada 32 píxeles (cada tile)
            for (int tileY = 0; tileY < 10; tileY++) {
                for (int tileX = 0; tileX < 10; tileX++) {
                    int px = tileX * 32 + 16; // centro del tile
                    int py = tileY * 32 + 16;
                    if (px < img.getWidth() && py < img.getHeight()) {
                        int rgb = img.getRGB(px, py);
                        System.out.printf("Tile (%d,%d) centro: #%06X%n", tileX, tileY, rgb & 0xFFFFFF);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}