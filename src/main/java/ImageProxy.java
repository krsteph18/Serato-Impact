
import javax.swing.ImageIcon;
import java.awt.image.BufferedImage;
import java.io.IOException;

public final class ImageProxy implements ImageSource {

    private final String path;
    private final int thumbnailWidth;
    private final int thumbnailHeight;

    private ImageIcon thumbnail;
    private RealImage realImage;

    public ImageProxy(
            String path,
            int thumbnailWidth,
            int thumbnailHeight
    ) {
        this.path = path;
        this.thumbnailWidth = thumbnailWidth;
        this.thumbnailHeight = thumbnailHeight;
    }

    public ImageIcon getThumbnail() {

        if (thumbnail == null) {
            thumbnail = CardImage.load(path, thumbnailWidth, thumbnailHeight);
        }

        return thumbnail;
    }

    @Override public BufferedImage getFullImage() throws IOException {

        if (realImage == null) {
            realImage = new RealImage(path);
        }

        return realImage.getImage();
    }
}
