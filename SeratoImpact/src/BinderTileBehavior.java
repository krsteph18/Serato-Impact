import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.net.URL;

public final class BinderTileBehavior {

    private static final String CLICK_INSTALLED_KEY =
            "seratoImpactBinderClickInstalled";

    private BinderTileBehavior() {
    }


    // ==========================================
    // ORIGINAL TILE BEHAVIOR
    // For any older tile forms still using labels
    // ==========================================

    public static void bind(
            JPanel panel,
            JLabel title,
            JLabel count,
            JLabel seller,
            JLabel openLabel,
            Binder binder,
            User owner,
            int cardCount,
            boolean sellerMode,
            Runnable open
    ) {
        if (panel == null || title == null || seller == null) {
            throw new IllegalStateException(
                    "Binder tile .form was not initialized. " +
                            "Check the field bindings in IntelliJ GUI Designer."
            );
        }
        if (binder == null) {
            throw new IllegalArgumentException("Binder cannot be null.");
        }

        title.setText(binder.getName());
        seller.setText(owner == null ? "Unknown seller" : owner.getDisplayName());

        // Hide the old card-count and OPEN BINDER labels.
        if (count != null) {
            count.setVisible(false);
        }
        if (openLabel != null) {
            openLabel.setVisible(false);
        }

        panel.setToolTipText(binder.getDescription());
        panel.getAccessibleContext().setAccessibleName(
                "Open binder " + binder.getName()
        );

        installClickBehavior(panel, open);
    }


    // ==========================================
    // FIXED-SIZE IMAGE TILE BEHAVIOR
    // Cover is always 310 x 465 pixels.
    // No viewport/window resizing is performed.
    // ==========================================

    public static void bindImageTile(
            JPanel panel,
            JLabel cover,
            JLabel title,
            JLabel seller,
            Binder binder,
            User owner,
            String imagePath,
            Runnable open
    ) {
        if (panel == null || cover == null || title == null || seller == null) {
            throw new IllegalStateException(
                    "Binder tile .form was not initialized. " +
                            "Check tilePanel, lblBinderCover, lblBinderName, and lblSellerName."
            );
        }
        if (binder == null) {
            throw new IllegalArgumentException("Binder cannot be null.");
        }
        if (open == null) {
            throw new IllegalArgumentException("Binder open action cannot be null.");
        }

        title.setText(binder.getName());
        seller.setText(owner == null ? "Unknown seller" : owner.getDisplayName());

        final int coverWidth = 250;
        final int coverHeight = 379;
        final int tileHeight = 440;

        URL imageURL = BinderTileBehavior.class.getResource(imagePath);
        System.out.println(
                "Loading binder image: " + imagePath +
                        " | Found: " + (imageURL != null)
        );

        try {
            if (imageURL == null) {
                throw new IllegalArgumentException("Image not found: " + imagePath);
            }

            // Load the original image synchronously.
            BufferedImage original = ImageIO.read(imageURL);
            if (original == null) {
                throw new IllegalArgumentException(
                        "Unsupported or invalid image: " + imagePath
                );
            }

            System.out.println(
                    "Image dimensions: " + original.getWidth() +
                            " x " + original.getHeight()
            );

            // Fit the image inside the fixed cover area without distorting it.
            double scale = Math.min(
                    (double) coverWidth / original.getWidth(),
                    (double) coverHeight / original.getHeight()
            );

            int scaledWidth = Math.max(
                    1, (int) Math.round(original.getWidth() * scale)
            );
            int scaledHeight = Math.max(
                    1, (int) Math.round(original.getHeight() * scale)
            );

            // Fixed-size transparent canvas keeps every cover the same size.
            BufferedImage canvas = new BufferedImage(
                    coverWidth,
                    coverHeight,
                    BufferedImage.TYPE_INT_ARGB
            );

            Graphics2D g = canvas.createGraphics();
            try {
                g.setRenderingHint(
                        RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC
                );
                g.setRenderingHint(
                        RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY
                );
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                g.drawImage(
                        original,
                        (coverWidth - scaledWidth) / 2,
                        (coverHeight - scaledHeight) / 2,
                        scaledWidth,
                        scaledHeight,
                        null
                );
            } finally {
                g.dispose();
            }

            cover.setIcon(new ImageIcon(canvas));
            cover.setText("");

            System.out.println("SUCCESS: Fixed-size binder image rendered: " + imagePath);

        } catch (Exception ex) {
            cover.setIcon(null);
            cover.setText("Image unavailable");
            System.err.println("ERROR loading binder image: " + imagePath);
            ex.printStackTrace();
        }

        // Arrange the cover, binder name, and seller name vertically.
        panel.removeAll();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        // Binder tile background
        panel.setBackground(new Color(0x4B1532));
        panel.setOpaque(true);

// Keep image background transparent
        cover.setOpaque(false);

// Binder name color
        title.setForeground(new Color(0xF7EAF2));

// Seller name color
        seller.setForeground(new Color(0xCDA8BC));
        Dimension coverSize = new Dimension(coverWidth, coverHeight);
        cover.setPreferredSize(coverSize);
        cover.setMinimumSize(coverSize);
        cover.setMaximumSize(coverSize);
        cover.setAlignmentX(Component.CENTER_ALIGNMENT);
        cover.setHorizontalAlignment(SwingConstants.CENTER);
        cover.setVerticalAlignment(SwingConstants.CENTER);

        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        seller.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(cover);
        panel.add(Box.createVerticalStrut(10));
        panel.add(title);
        panel.add(Box.createVerticalStrut(4));
        panel.add(seller);

        Dimension tileSize = new Dimension(coverWidth, tileHeight);
        panel.setPreferredSize(tileSize);
        panel.setMinimumSize(tileSize);
        panel.setMaximumSize(tileSize);

        panel.setToolTipText(binder.getDescription());
        panel.getAccessibleContext().setAccessibleName(
                "Open binder " + binder.getName()
        );

        installClickBehavior(panel, open);

        panel.revalidate();
        panel.repaint();
    }


    // ==========================================
    // CLICK AND KEYBOARD BEHAVIOR
    // ==========================================

    private static void installClickBehavior(JPanel panel, Runnable open) {
        if (panel == null || open == null) {
            throw new IllegalArgumentException(
                    "Binder panel and open action cannot be null."
            );
        }

        MouseAdapter clickListener = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    panel.requestFocusInWindow();
                    open.run();
                }
            }
        };

        addClickListenerRecursively(panel, clickListener);

        panel.setFocusable(true);
        panel.getInputMap(JComponent.WHEN_FOCUSED).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
                "openBinder"
        );
        panel.getInputMap(JComponent.WHEN_FOCUSED).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0),
                "openBinder"
        );
        panel.getActionMap().put("openBinder", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                open.run();
            }
        });
    }


    // ==========================================
    // RECURSIVE CLICK LISTENER
    // ==========================================

    private static void addClickListenerRecursively(
            Component component,
            MouseAdapter listener
    ) {
        if (component instanceof JComponent) {
            JComponent swingComponent = (JComponent) component;
            Object previous = swingComponent.getClientProperty(CLICK_INSTALLED_KEY);

            if (previous instanceof MouseListener) {
                swingComponent.removeMouseListener((MouseListener) previous);
            }

            swingComponent.addMouseListener(listener);
            swingComponent.putClientProperty(CLICK_INSTALLED_KEY, listener);
        } else {
            component.addMouseListener(listener);
        }

        component.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                addClickListenerRecursively(child, listener);
            }
        }
    }
}
