import java.awt.image.BufferedImage;
import java.io.IOException;
/** Subject of the virtual proxy pattern. */
public interface ImageSource {
    BufferedImage getFullImage() throws IOException;
}
