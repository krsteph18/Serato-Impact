import java.awt.image.BufferedImage;
import java.io.IOException;

public interface ImageSource {
    BufferedImage getFullImage() throws IOException;
}
