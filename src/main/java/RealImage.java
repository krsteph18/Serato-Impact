import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.File;
import javax.imageio.ImageIO;

public final class RealImage implements ImageSource {

    private final String path;
    private BufferedImage image;

    public RealImage(String path) {
        this.path = path;
    }

    @Override public BufferedImage getFullImage() throws IOException {

        if (image == null) {
            System.out.println("Loading full-resolution image...");
            image = ImageIO.read(SharedBinderData.resolveImage(path).toFile());
        }

        if (image == null) throw new IOException("Unable to read image: " + path);
        return image;
    }
    public BufferedImage getImage() throws IOException { return getFullImage(); }
}