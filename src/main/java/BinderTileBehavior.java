import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.*;
import java.util.Objects;
import java.util.LinkedHashMap;
import java.util.Map;

/** Click and image-loading behavior for the static, editable IntelliJ binder tile forms. */
public final class BinderTileBehavior {
    private static final String CLICK_LISTENER_KEY = "serato.click.listener";
    private static final String COVER_SOURCE_KEY = "serato.cover.original";
    private static final String COVER_LABEL_KEY = "serato.cover.label";
    private static final String COVER_WIDTH_KEY = "serato.cover.width";
    // Decode the four common cover artworks once instead of rereading the same
    // PNG from disk every time search text changes or a binder is added.
    private static final Map<String, BufferedImage> COVER_IMAGES =
            new LinkedHashMap<String, BufferedImage>(8, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> entry) {
            return size() > 8;
        }
    };
    private BinderTileBehavior() { }

    /** Existing legacy signature preserved for compatibility with old UI callers. */
    public static void bind(JPanel panel, JLabel title, JLabel count,
                            JLabel seller, JLabel openLabel, Binder binder, User owner,
                            int cardCount, boolean sellerMode, Runnable open) {
        require(panel,title,count,seller,openLabel,binder,open);
        title.setText(binder.getName());
        count.setText(cardCount + (owner == null ? " reference card(s)" :
                (sellerMode ? " card(s)" : " public card(s)")));
        seller.setText(owner == null ? "" : owner.getDisplayName());
        panel.setToolTipText(binder.getDescription());
        installClick(panel,open);
    }

    /** Loaded cover image is a value in the form-bound JLabel; sizes/colors/layout stay in .form. */
    public static void bindImageTile(JPanel panel, JLabel cover,
                                     JLabel title, JLabel seller, JLabel count,
                                     Binder binder, User owner, int cardCount,
                                     boolean sellerMode, String imagePath, Runnable open) {
        require(panel,cover,title,seller,count,binder,open);
        title.setText(binder.getName());
        // The catalog never claims a seller. Seller cards always show their actual owner.
        seller.setText(owner == null ? "" : owner.getDisplayName());
        count.setText(cardCount + (owner == null ? " reference card(s)" :
                (sellerMode ? " card(s)" : " public card(s)")));
        panel.setToolTipText(binder.getDescription());
        panel.getAccessibleContext().setAccessibleName("Open binder " + binder.getName());
        cover.setText("Cover unavailable");
        panel.putClientProperty(COVER_LABEL_KEY, cover);
        try {
            BufferedImage source=loadImage(imagePath);
            cover.putClientProperty(COVER_SOURCE_KEY, source);
            resizeImageTile(panel, 264);
            cover.setText("");
        } catch(IOException ex) {
            cover.setToolTipText("Cover image missing: " + imagePath);
        }
        installClick(panel,open);
    }

    /** Runtime sizing is behavior: appearance, fonts, spacing and artwork stay in .form. */
    public static void resizeImageTile(JPanel tile, int tileWidth) {
        Object object=tile.getClientProperty(COVER_LABEL_KEY);
        if(!(object instanceof JLabel cover)) return;
        int width=Math.max(190, tileWidth-14); // the .form defines a 7px horizontal margin
        Object last=cover.getClientProperty(COVER_WIDTH_KEY);
        if(last instanceof Integer old && old==width) return;
        Object original=cover.getClientProperty(COVER_SOURCE_KEY);
        if(!(original instanceof BufferedImage source)) return;
        int height=Math.max(1, (int)Math.round((double)width*source.getHeight()/source.getWidth()));
        BufferedImage canvas=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=canvas.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(source,0,0,width,height,null);
        } finally { g.dispose(); }
        cover.setIcon(new ImageIcon(canvas));
        cover.setPreferredSize(new Dimension(width,height));
        cover.putClientProperty(COVER_WIDTH_KEY,width);
        tile.setPreferredSize(new Dimension(tileWidth, BinderRowSizing.tileHeight(tileWidth)));
    }

    private static synchronized BufferedImage loadImage(String path) throws IOException {
        BufferedImage cached = COVER_IMAGES.get(path);
        if (cached != null) return cached;
        URL url=BinderTileBehavior.class.getResource(path);
        BufferedImage result=url==null?null:ImageIO.read(url);
        if (result!=null) { COVER_IMAGES.put(path, result); return result; }
        // Local IntelliJ projects can run without copying non-Java resources to output.
        String subpath=path.startsWith("/")?path.substring(1):path;
        for(Path root : new Path[] {Path.of("src", "main", "resources"), Path.of("src"), Path.of("SeratoImpact","src")}) {
            Path file=root.resolve(subpath);
            if(Files.isRegularFile(file)){
                result=ImageIO.read(file.toFile());
                if(result!=null) { COVER_IMAGES.put(path, result); return result; }
            }
        }
        throw new IOException("No readable asset: " + path);
    }

    private static void require(JPanel panel, JLabel a,JLabel b,JLabel c,JLabel d,
                                Binder binder, Runnable open){
        if(panel==null||a==null||b==null||c==null||d==null)
            throw new IllegalStateException("Binder tile .form has missing bindings. Rebuild using IntelliJ GUI Designer.");
        Objects.requireNonNull(binder,"binder");
        Objects.requireNonNull(open,"open");
    }

    private static void installClick(JPanel panel,Runnable open){
        MouseAdapter listener=new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){
                if(SwingUtilities.isLeftMouseButton(e)) open.run();
            }
        };
        installRecursively(panel,listener);
        panel.setFocusable(true);
        panel.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER,0),"open");
        panel.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE,0),"open");
        panel.getActionMap().put("open",new AbstractAction(){
            @Override public void actionPerformed(ActionEvent e){open.run();}
        });
    }
    private static void installRecursively(Component c,MouseAdapter listener){
        if(c instanceof JComponent j){
            Object old=j.getClientProperty(CLICK_LISTENER_KEY);
            if(old instanceof MouseListener m) j.removeMouseListener(m);
            j.addMouseListener(listener);
            j.putClientProperty(CLICK_LISTENER_KEY,listener);
        }
        if(c instanceof Container container) for(Component child:container.getComponents())
            installRecursively(child,listener);
    }
}
