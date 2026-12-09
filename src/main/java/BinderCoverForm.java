import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicPanelUI;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.Locale;

public final class BinderCoverForm {

    // ==================== COLOR PALETTE ====================

    private static final Color BASE = new Color(0x200D1B);
    private static final Color PLUM = new Color(0x44142C);
    private static final Color WINE = new Color(0x642444);
    private static final Color MIST = new Color(0xE4E4EC);
    private static final Color WHITE = Color.WHITE;
    private static final Color LIGHT_WINE = new Color(0xD5ABC4);
    private static final Color BORDER = new Color(0xA46B8A);

    // ==================== PAGE BACKGROUNDS ====================

    // 0.25 = 25% image opacity (75% transparent).
    private static final float BACKGROUND_OPACITY = 0.05f;

    private static final String CHARACTER_BACKGROUND = "/images/character-bg.jpg";
    private static final String EQUIPMENT_BACKGROUND = "/images/equipment-bg.jpg";
    private static final String EVENT_BACKGROUND = "/images/event-bg.jpg";
    private static final String SUPPORT_BACKGROUND = "/images/support-bg.jpg";
    private static final String OTHER_BACKGROUND = "/images/other-bg.jpg";

    private static final String[] SCENERY_BACKGROUNDS = {
            "/images/scenery1.jpg",
            "/images/scenery2.jpg",
            "/images/scenery3.jpg",
            "/images/scenery4.jpg",
            "/images/scenery5.jpg"
    };

    private BufferedImage pageBackground;

    // Share the selected wallpaper between cover and pages. A custom binder
    // keeps its random scenery until a different binder is selected.
    private static Binder backgroundBinder;
    private static boolean backgroundCatalogMode;
    private static BufferedImage sharedBackground;
    private static String sharedBackgroundPath;

    static BufferedImage backgroundFor(Binder binder, boolean catalogMode) {
        if (binder == null) return null;
        if (backgroundBinder != binder || backgroundCatalogMode != catalogMode) {
            backgroundBinder = binder;
            backgroundCatalogMode = catalogMode;
            sharedBackgroundPath = chooseBackgroundPath(binder.getName(), catalogMode);
            sharedBackground = loadPageBackground(sharedBackgroundPath);
        }
        return sharedBackground;
    }

    // ==================== SWING FORM COMPONENTS ====================

    private JPanel coverMainPanel;
    private JPanel binderCoverPanel;

    private JLabel lblCoverImage;
    private JLabel lblCoverTitle;
    private JLabel lblCollectionName;

    private JButton btnOpenBinder;
    private JButton btnBackToCollection;

    private JPanel coverToolbar;

    private JButton btnEditBinder;
    private JButton btnDeleteBinder;
    private JPanel contentPanel;
    private JPanel informationPanel;
    private JLabel lblCollectionHeading;
    private JPanel cardCountPanel;
    private JPanel pageCountPanel;
    private JPanel statisticsPanel;

    // Additional components created programmatically

    private JLabel lblSection;
    private JLabel lblMode;
    private JLabel lblCardCount;
    private JLabel lblPageCount;
    private JLabel lblSubtitle;

    private Binder binder;

    // ==================== CONSTRUCTOR ====================

    public BinderCoverForm(
            Runnable onOpen,
            Runnable onBack,
            Runnable onAdd,
            Runnable onEdit,
            Runnable onDelete
    ) {

        requireForm();
        buildLayout();

        btnOpenBinder.addActionListener(e -> onOpen.run());

        btnBackToCollection.addActionListener(e -> onBack.run());

        btnEditBinder.addActionListener(e -> onEdit.run());

        btnDeleteBinder.addActionListener(e -> onDelete.run());
    }

    // ==================== MAIN LAYOUT ====================

    private void buildLayout() {

        coverMainPanel.removeAll();

        coverMainPanel.setLayout(new BorderLayout(0, 14));
        coverMainPanel.setBackground(BASE);
        coverMainPanel.setOpaque(true);
        installPageBackground();

        coverMainPanel.setBorder(
                BorderFactory.createEmptyBorder(18, 24, 12, 24)
        );

        coverMainPanel.setPreferredSize(
                new Dimension(900, 680)
        );

        // ==================== HEADER ====================

        JPanel header = transparentPanel(
                new BorderLayout(15, 0)
        );

        JPanel heading = transparentPanel(null);

        heading.setLayout(
                new BoxLayout(heading, BoxLayout.Y_AXIS)
        );

        lblSection = label(
                "SERATO IMPACT / MY COLLECTION",
                LIGHT_WINE,
                Font.BOLD,
                12
        );

        JLabel pageTitle = label(
                "Binder Overview",
                WHITE,
                Font.BOLD,
                24
        );

        lblSubtitle = label(
                "Explore your favorite collectible cards.",
                MIST,
                Font.PLAIN,
                13
        );

        lblSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        heading.add(lblSection);
        heading.add(Box.createVerticalStrut(3));
        heading.add(pageTitle);
        heading.add(Box.createVerticalStrut(3));
        heading.add(lblSubtitle);

        // ==================== MODE INDICATOR ====================

        lblMode = label(
                "MY COLLECTION",
                LIGHT_WINE,
                Font.BOLD,
                11
        );

        lblMode.setHorizontalAlignment(
                SwingConstants.CENTER
        );

        RoundedPanel modeBadge = new RoundedPanel(
                PLUM, BORDER, 12
        );

        modeBadge.setLayout(new GridBagLayout());

        modeBadge.setBorder(
                BorderFactory.createEmptyBorder(8, 14, 8, 14)
        );

        modeBadge.add(lblMode);

        JPanel badgeWrapper = transparentPanel(
                new GridBagLayout()
        );

        badgeWrapper.add(modeBadge);

        header.add(heading, BorderLayout.CENTER);
        header.add(badgeWrapper, BorderLayout.EAST);

        JPanel headerArea = transparentPanel(
                new BorderLayout(0, 10)
        );

        headerArea.add(header, BorderLayout.CENTER);
        headerArea.add(divider(), BorderLayout.SOUTH);

        coverMainPanel.add(
                headerArea,
                BorderLayout.NORTH
        );

        // ==================== BINDER ARTWORK ====================

        binderCoverPanel.removeAll();

        binderCoverPanel.setLayout(new GridBagLayout());
        binderCoverPanel.setOpaque(false);

        // Remove the original yellow Swing Form border

        binderCoverPanel.setBorder(null);

        binderCoverPanel.setPreferredSize(null);
        binderCoverPanel.setMinimumSize(null);
        binderCoverPanel.setMaximumSize(null);

        lblCoverImage.setText("");
        lblCoverImage.setOpaque(false);
        lblCoverImage.setBorder(null);

        lblCoverImage.setPreferredSize(null);
        lblCoverImage.setMinimumSize(null);
        lblCoverImage.setMaximumSize(null);

        lblCoverImage.setHorizontalAlignment(
                SwingConstants.CENTER
        );

        lblCoverImage.setIcon(
                new BinderCoverIcon("Character Cards")
        );

        binderCoverPanel.add(lblCoverImage);

        // ==================== BINDER INFORMATION ====================

        JPanel information = transparentPanel(null);

        information.setLayout(
                new BoxLayout(information, BoxLayout.Y_AXIS)
        );

        JLabel collectionLabel = label(
                "SERATO IMPACT COLLECTION",
                LIGHT_WINE,
                Font.BOLD,
                12
        );

        collectionLabel.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        // Binder title

        lblCoverTitle.setText("Character Cards");
        lblCoverTitle.setIcon(null);
        lblCoverTitle.setOpaque(false);
        lblCoverTitle.setBorder(null);

        lblCoverTitle.setPreferredSize(null);
        lblCoverTitle.setMinimumSize(null);
        lblCoverTitle.setMaximumSize(null);

        lblCoverTitle.setForeground(WHITE);

        lblCoverTitle.setFont(
                new Font("SansSerif", Font.BOLD, 30)
        );

        lblCoverTitle.setHorizontalAlignment(
                SwingConstants.LEFT
        );

        lblCoverTitle.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        // Collection description

        lblCollectionName.setOpaque(false);
        lblCollectionName.setBorder(null);

        lblCollectionName.setPreferredSize(null);
        lblCollectionName.setMinimumSize(null);
        lblCollectionName.setMaximumSize(null);

        lblCollectionName.setForeground(MIST);

        lblCollectionName.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        lblCollectionName.setHorizontalAlignment(
                SwingConstants.LEFT
        );

        lblCollectionName.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        lblCollectionName.setText(
                "Your digital card collection."
        );

        information.add(collectionLabel);
        information.add(Box.createVerticalStrut(8));
        information.add(lblCoverTitle);
        information.add(Box.createVerticalStrut(10));
        information.add(lblCollectionName);
        information.add(Box.createVerticalStrut(18));

        // Information divider

        JPanel infoDivider = divider();

        infoDivider.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 1)
        );

        infoDivider.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        information.add(infoDivider);
        information.add(Box.createVerticalStrut(18));

        // ==================== COLLECTION STATISTICS ====================

        lblCardCount = label(
                "00",
                WHITE,
                Font.BOLD,
                24
        );

        lblPageCount = label(
                "01",
                WHITE,
                Font.BOLD,
                24
        );

        JPanel statistics = transparentPanel(
                new GridLayout(1, 2, 12, 0)
        );

        statistics.add(
                createStatCard(lblCardCount, "Total cards")
        );

        statistics.add(
                createStatCard(lblPageCount, "Total pages")
        );

        statistics.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 85)
        );

        statistics.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        information.add(statistics);
        information.add(Box.createVerticalStrut(20));

        // ==================== OPEN BINDER BUTTON ====================

        btnOpenBinder.setText("Open binder  \u2192");

        styleButton(btnOpenBinder, true);

        btnOpenBinder.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        btnOpenBinder.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 44)
        );

        information.add(btnOpenBinder);

        // ==================== MAIN BINDER SURFACE ====================

        RoundedPanel binderSurface = new RoundedPanel(
                PLUM, null, 24
        );

        binderSurface.setLayout(new GridBagLayout());

        binderSurface.setBorder(
                BorderFactory.createEmptyBorder(24, 28, 24, 28)
        );

        // Left side: Binder artwork

        GridBagConstraints artworkConstraints =
                new GridBagConstraints();

        artworkConstraints.gridx = 0;
        artworkConstraints.gridy = 0;
        artworkConstraints.weightx = 0;

        artworkConstraints.anchor =
                GridBagConstraints.CENTER;

        artworkConstraints.insets =
                new Insets(0, 0, 0, 32);

        binderSurface.add(
                binderCoverPanel,
                artworkConstraints
        );

        // Right side: Binder information

        GridBagConstraints infoConstraints =
                new GridBagConstraints();

        infoConstraints.gridx = 1;
        infoConstraints.gridy = 0;
        infoConstraints.weightx = 1.0;

        infoConstraints.fill =
                GridBagConstraints.HORIZONTAL;

        infoConstraints.anchor =
                GridBagConstraints.CENTER;

        binderSurface.add(
                information,
                infoConstraints
        );

        // Center the entire binder overview

        JPanel centerWrapper = transparentPanel(
                new GridBagLayout()
        );

        GridBagConstraints center =
                new GridBagConstraints();

        center.anchor = GridBagConstraints.CENTER;
        center.insets = new Insets(8, 0, 8, 0);

        binderSurface.setPreferredSize(
                new Dimension(760, 400)
        );

        centerWrapper.add(binderSurface, center);

        coverMainPanel.add(
                centerWrapper,
                BorderLayout.CENTER
        );

        // ==================== BOTTOM TOOLBAR ====================

        coverToolbar.removeAll();

        coverToolbar.setLayout(
                new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );

        coverToolbar.setOpaque(false);
        coverToolbar.setBorder(null);

        coverToolbar.setPreferredSize(null);
        coverToolbar.setMinimumSize(null);
        coverToolbar.setMaximumSize(null);

        btnBackToCollection.setText(
                "\u2039 Back to collection"
        );

        btnEditBinder.setText("Edit binder");
        btnDeleteBinder.setText("Delete binder");

        styleButton(btnBackToCollection, false);
        styleButton(btnEditBinder, false);
        styleButton(btnDeleteBinder, false);

        coverToolbar.add(btnDeleteBinder);
        coverToolbar.add(btnEditBinder);

        coverToolbar.setVisible(false);

        JPanel footer = transparentPanel(
                new BorderLayout(12, 0)
        );

        footer.add(
                btnBackToCollection,
                BorderLayout.WEST
        );

        footer.add(
                coverToolbar,
                BorderLayout.EAST
        );

        JPanel bottom = transparentPanel(
                new BorderLayout(0, 10)
        );

        bottom.add(divider(), BorderLayout.NORTH);
        bottom.add(footer, BorderLayout.CENTER);

        coverMainPanel.add(
                bottom,
                BorderLayout.SOUTH
        );
    }

    // ==================== SET BINDER ====================

    public void setBinder(
            Binder binder,
            User owner,
            boolean sellerMode,
            boolean catalogMode
    ) {

        this.binder = binder;

        // Use the actual catalog flag, not the name alone. A seller can
        // name a custom binder "Character Cards" and still get scenery.
        pageBackground = backgroundFor(binder, catalogMode);

        // Load the correct artwork and binder name

        lblCoverImage.setIcon(
                new BinderCoverIcon(binder.getName())
        );

        boolean canManage = sellerMode && !catalogMode;

        // ==================== UPDATE MODE ====================

        if (catalogMode) {

            lblSection.setText(
                    "SERATO IMPACT / CARD CATALOG"
            );

            lblMode.setText("REFERENCE CATALOG");

            lblSubtitle.setText(
                    "Explore the collectible card reference catalog."
            );

        } else if (sellerMode) {

            lblSection.setText(
                    "SERATO IMPACT / MY COLLECTION"
            );

            lblMode.setText("MY COLLECTION");

            lblSubtitle.setText(
                    "Manage and explore your personal collection."
            );

        } else {

            lblSection.setText(
                    "SERATO IMPACT / MARKETPLACE"
            );

            lblMode.setText("PUBLIC BINDER");

            lblSubtitle.setText(
                    "Discover cards available from this seller."
            );
        }

        // ==================== BINDER NAME ====================

        lblCoverTitle.setText(
                "<html><div style='width:320px'>"
                        + CardImage.html(binder.getName())
                        + "</div></html>"
        );

        // ==================== OWNER AND DESCRIPTION ====================

        String ownerName = catalogMode
                ? "CARD REFERENCE CATALOG"
                : owner == null
                  ? "Unknown seller"
                  : owner.getDisplayName();

        lblCollectionName.setText(
                "<html><div style='width:320px'>"
                        + "<b>"
                        + CardImage.html(ownerName)
                        + "</b>"
                        + "<br>"
                        + CardImage.html(binder.getDescription())
                        + "</div></html>"
        );

        // ==================== CARD AND PAGE COUNTS ====================

        int count = binder
                .getVisibleItems(sellerMode || catalogMode)
                .size();

        int totalPages = Math.max(
                1,
                (count + 14) / 15
        );

        lblCardCount.setText(
                String.format("%02d", count)
        );

        lblPageCount.setText(
                String.format("%02d", totalPages)
        );

        // ==================== SELLER MANAGEMENT ====================

        btnEditBinder.setVisible(canManage);
        btnDeleteBinder.setVisible(canManage);

        coverToolbar.setVisible(canManage);

        coverMainPanel.revalidate();
        coverMainPanel.repaint();
    }

    // ==================== PAGE BACKGROUND HELPERS ====================

    private void installPageBackground() {
        // Paint on the existing GUI Designer root panel, behind its children.
        // The rounded center surface and buttons keep their original colors.
        coverMainPanel.setUI(new BasicPanelUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                super.paint(g, c);
                paintPageBackground(g, c.getWidth(), c.getHeight(), pageBackground);
            }
        });
        coverMainPanel.setBackground(BASE);
        coverMainPanel.setOpaque(true);
    }

    private static String chooseBackgroundPath(String binderName, boolean catalogMode) {
        if (!catalogMode) {
            // Pick once when a different binder is selected, never during repaint.
            int index = ThreadLocalRandom.current().nextInt(SCENERY_BACKGROUNDS.length);
            return SCENERY_BACKGROUNDS[index];
        }

        String name = binderName == null ? "" : binderName.trim().toLowerCase(Locale.ROOT);
        return switch (name) {
            case "character cards", "character" -> CHARACTER_BACKGROUND;
            case "equipment cards", "equipment" -> EQUIPMENT_BACKGROUND;
            case "event cards", "event" -> EVENT_BACKGROUND;
            case "support cards", "support" -> SUPPORT_BACKGROUND;
            default -> OTHER_BACKGROUND;
        };
    }

    private static BufferedImage loadPageBackground(String path) {
        URL resource = BinderCoverForm.class.getResource(path);
        if (resource == null) {
            System.err.println("Binder background not found: " + path);
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(resource);
            if (image == null) {
                System.err.println("Unsupported binder background: " + path);
            }
            return image;
        } catch (IOException ex) {
            System.err.println("Cannot load binder background: " + path + " - " + ex.getMessage());
            return null;
        }
    }

    static void paintPageBackground(Graphics g, int width, int height,
                                    BufferedImage image) {
        if (width <= 0 || height <= 0) return;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setColor(BASE);
            g2.fillRect(0, 0, width, height);
            paintWallpaper(g2, width, height, image);
        } finally {
            g2.dispose();
        }
    }

    // Also used by the inner binder surface, so its wallpaper stays aligned
    // with the outer page rather than restarting or stretching at its edges.
    static void paintWallpaper(Graphics g, int width, int height,
                               BufferedImage image) {
        if (image == null || width <= 0 || height <= 0) return;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            // Cover the page while preserving the wallpaper's aspect ratio.
            double scale = Math.max((double) width / image.getWidth(),
                    (double) height / image.getHeight());
            int drawWidth = (int) Math.ceil(image.getWidth() * scale);
            int drawHeight = (int) Math.ceil(image.getHeight() * scale);
            int x = (width - drawWidth) / 2;
            int y = (height - drawHeight) / 2;

            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            g2.setComposite(AlphaComposite.SrcOver.derive(BACKGROUND_OPACITY));
            g2.drawImage(image, x, y, drawWidth, drawHeight, null);
        } finally {
            g2.dispose();
        }
    }

    // ==================== STAT CARD ====================

    private JPanel createStatCard(
            JLabel value,
            String description
    ) {

        RoundedPanel panel = new RoundedPanel(
                WINE, null, 14
        );

        panel.setLayout(
                new GridLayout(2, 1, 0, 2)
        );

        panel.setBorder(
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        );

        JLabel text = label(
                description,
                LIGHT_WINE,
                Font.PLAIN,
                12
        );

        panel.add(value);
        panel.add(text);

        return panel;
    }

    // ==================== PANEL HELPER ====================

    private static JPanel transparentPanel(
            LayoutManager layout
    ) {

        JPanel panel = new JPanel(layout);

        panel.setOpaque(false);

        return panel;
    }

    // ==================== LABEL HELPER ====================

    private static JLabel label(
            String text,
            Color color,
            int style,
            int size
    ) {

        JLabel label = new JLabel(text);

        label.setForeground(color);

        label.setFont(
                new Font("SansSerif", style, size)
        );

        return label;
    }

    // ==================== DIVIDER ====================

    private static JPanel divider() {

        JPanel line = new JPanel();

        line.setBackground(BORDER);

        line.setPreferredSize(
                new Dimension(1, 1)
        );

        return line;
    }

    // ==================== BUTTON STYLING ====================

    private static void styleButton(
            JButton button,
            boolean primary
    ) {

        button.setUI(new BasicButtonUI() {

            @Override
            public void paint(Graphics g, JComponent c) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                ButtonModel model = button.getModel();

                Color fill;

                if (!button.isEnabled()) {

                    fill = WINE.darker();

                } else if (primary) {

                    fill = model.isPressed()
                            ? LIGHT_WINE
                            : model.isRollover()
                              ? WHITE
                              : MIST;

                } else {

                    fill = model.isPressed()
                            ? WINE
                            : model.isRollover()
                              ? PLUM
                              : BASE;
                }

                g2.setColor(fill);

                // UPDATED: Prevent button outlines from being cut off
                g2.fillRoundRect(
                        1, 1,
                        c.getWidth() - 3,
                        c.getHeight() - 3,
                        14, 14
                );

                if (!primary) {

                    g2.setColor(BORDER);
                    g2.setStroke(new BasicStroke(1.2f));

                    g2.drawRoundRect(
                            1, 1,
                            c.getWidth() - 3,
                            c.getHeight() - 3,
                            14, 14
                    );
                }

                // Keyboard focus outline

                if (button.hasFocus() && button.isEnabled()) {

                    g2.setColor(primary ? PLUM : MIST);

                    g2.drawRoundRect(
                            3, 3,
                            c.getWidth() - 7,
                            c.getHeight() - 7,
                            10, 10
                    );
                }

                g2.dispose();

                super.paint(g, c);
            }

            @Override
            protected void paintText(
                    Graphics g,
                    AbstractButton b,
                    Rectangle r,
                    String text
            ) {

                FontMetrics fm = g.getFontMetrics();

                g.setColor(
                        b.isEnabled()
                                ? (primary ? PLUM : WHITE)
                                : LIGHT_WINE
                );

                g.drawString(
                        text,
                        r.x,
                        r.y + fm.getAscent()
                );
            }
        });

        button.setForeground(
                primary ? PLUM : WHITE
        );

        button.setFont(
                new Font(
                        "SansSerif",
                        primary ? Font.BOLD : Font.PLAIN,
                        13
                )
        );

        button.setBorder(
                BorderFactory.createEmptyBorder(9, 16, 9, 16)
        );

        button.setPreferredSize(null);
        button.setMinimumSize(null);
        button.setMaximumSize(null);

        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);

        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );
    }

    // ==================== ROUNDED PANEL ====================

    private static final class RoundedPanel extends JPanel {

        private final Color fill;
        private final Color outline;
        private final int arc;

        RoundedPanel(
                Color fill,
                Color outline,
                int arc
        ) {

            this.fill = fill;
            this.outline = outline;
            this.arc = arc;

            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            Shape shape = new RoundRectangle2D.Float(
                    0.5f,
                    0.5f,
                    getWidth() - 1f,
                    getHeight() - 1f,
                    arc,
                    arc
            );

            g2.setColor(fill);
            g2.fill(shape);

            if (outline != null) {

                g2.setColor(outline);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }

            g2.dispose();
        }
    }

    // ==================== CUSTOM BINDER COVER ====================

    private static final class BinderCoverIcon implements Icon {

        private static final int WIDTH = 220;
        private static final int HEIGHT = 320;

        private final String binderName;
        private final Image binderArt;

        BinderCoverIcon(String binderName) {

            this.binderName =
                    binderName == null || binderName.trim().isEmpty()
                            ? "Character Cards"
                            : binderName.trim();

            this.binderArt = loadBinderImage(
                    this.binderName
            );
        }

        @Override
        public int getIconWidth() {
            return WIDTH;
        }

        @Override
        public int getIconHeight() {
            return HEIGHT;
        }

        @Override
        public void paintIcon(
                Component c,
                Graphics g,
                int x,
                int y
        ) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.translate(x, y);

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            // ==================== BINDER SHADOW ====================

            g2.setColor(BASE);

            g2.fillRoundRect(
                    12, 9,
                    202, 308,
                    20, 20
            );

            // ==================== GRADIENT COVER ====================

            GradientPaint gradient = new GradientPaint(
                    0, 0, BORDER,
                    WIDTH, HEIGHT, PLUM
            );

            g2.setPaint(gradient);

            g2.fillRoundRect(
                    3, 2,
                    202, 308,
                    20, 20
            );

            // Thin light wine outline — no yellow border

            g2.setColor(LIGHT_WINE);
            g2.setStroke(new BasicStroke(1.2f));

            g2.drawRoundRect(
                    3, 2,
                    202, 308,
                    20, 20
            );

            // ==================== BINDER SPINE ====================

            g2.setColor(PLUM);

            g2.fillRoundRect(
                    13, 12,
                    15, 288,
                    8, 8
            );

            // ==================== LARGE BINDER ARTWORK ====================

            int artX = 34;
            int artY = 12;

            int artW = 158;
            int artH = 244;

            if (binderArt != null &&
                    binderArt.getWidth(null) > 0 &&
                    binderArt.getHeight(null) > 0) {

                int originalW = binderArt.getWidth(null);
                int originalH = binderArt.getHeight(null);

                // Maintain the original aspect ratio

                double scale = Math.min(
                        (double) artW / originalW,
                        (double) artH / originalH
                );

                int imageW = Math.max(
                        1,
                        (int) Math.round(originalW * scale)
                );

                int imageH = Math.max(
                        1,
                        (int) Math.round(originalH * scale)
                );

                // Center the image inside the binder cover

                int imageX =
                        artX + (artW - imageW) / 2;

                int imageY =
                        artY + (artH - imageH) / 2;

                // Rounded artwork corners

                Graphics2D artGraphics =
                        (Graphics2D) g2.create();

                artGraphics.clip(
                        new RoundRectangle2D.Float(
                                imageX,
                                imageY,
                                imageW,
                                imageH,
                                14,
                                14
                        )
                );

                artGraphics.drawImage(
                        binderArt,
                        imageX,
                        imageY,
                        imageW,
                        imageH,
                        null
                );

                artGraphics.dispose();

            } else {

                // Fallback if the PNG is unavailable

                g2.setColor(WINE);

                g2.fillRoundRect(
                        artX, artY,
                        artW, artH,
                        12, 12
                );

                g2.setColor(MIST);

                g2.setFont(
                        new Font("SansSerif", Font.PLAIN, 12)
                );

                drawCentered(
                        g2,
                        "NO COVER IMAGE",
                        artX + artW / 2,
                        artY + artH / 2
                );
            }

            // ==================== BINDER NAME ====================

            g2.setColor(WHITE);

            int fontSize = 18;

            g2.setFont(
                    new Font("SansSerif", Font.BOLD, fontSize)
            );

            // Automatically resize longer binder names

            while (g2.getFontMetrics()
                    .stringWidth(binderName) > 158
                    && fontSize > 10) {

                fontSize--;

                g2.setFont(
                        new Font(
                                "SansSerif",
                                Font.BOLD,
                                fontSize
                        )
                );
            }

            String displayName = binderName;

            // Prevent very long names from overflowing

            if (g2.getFontMetrics()
                    .stringWidth(displayName) > 158) {

                while (displayName.length() > 1 &&
                        g2.getFontMetrics()
                                .stringWidth(displayName + "...") > 158) {

                    displayName = displayName.substring(
                            0,
                            displayName.length() - 1
                    );
                }

                displayName += "...";
            }

            // Display the binder name directly below the artwork

            drawCentered(
                    g2,
                    displayName,
                    113,
                    287
            );

            g2.dispose();
        }

        // ==================== BINDER IMAGE MAPPING ====================

        private static Image loadBinderImage(
                String binderName
        ) {

            String name = binderName.toLowerCase(
                    Locale.ROOT
            );

            if (name.contains("character")) {

                return loadImage("/images/character.png");

            } else if (name.contains("equipment")) {

                return loadImage("/images/equipment.png");

            } else if (name.contains("event")) {

                return loadImage("/images/event.png");

            } else if (name.contains("support")) {

                return loadImage("/images/support.png");
            }

            // Default artwork for Other Cards
            // and custom binder names

            return loadImage("/images/character.png");
        }

        // ==================== IMAGE RESOURCE LOADER ====================

        private static Image loadImage(
                String resourcePath
        ) {

            URL url = BinderCoverForm.class
                    .getResource(resourcePath);

            if (url == null) {

                System.out.println(
                        "Cover image not found: " + resourcePath
                );

                return null;
            }

            return new ImageIcon(url).getImage();
        }

        // ==================== CENTER TEXT ====================

        private static void drawCentered(
                Graphics2D g2,
                String text,
                int centerX,
                int baseline
        ) {

            int textWidth = g2.getFontMetrics()
                    .stringWidth(text);

            g2.drawString(
                    text,
                    centerX - textWidth / 2,
                    baseline
            );
        }
    }

    // ==================== GET MAIN PANEL ====================

    public JPanel getMainPanel() {
        return coverMainPanel;
    }

    // ==================== FORM VALIDATION ====================

    private void requireForm() {

        System.out.println("===== BINDER COVER FORM CHECK =====");

        System.out.println("coverMainPanel: " + (coverMainPanel != null));
        System.out.println("binderCoverPanel: " + (binderCoverPanel != null));

        System.out.println("lblCoverImage: " + (lblCoverImage != null));
        System.out.println("lblCoverTitle: " + (lblCoverTitle != null));
        System.out.println("lblCollectionName: " + (lblCollectionName != null));

        System.out.println("btnOpenBinder: " + (btnOpenBinder != null));
        System.out.println("btnBackToCollection: " + (btnBackToCollection != null));

        System.out.println("coverToolbar: " + (coverToolbar != null));
        System.out.println("btnEditBinder: " + (btnEditBinder != null));
        System.out.println("btnDeleteBinder: " + (btnDeleteBinder != null));

        if (coverMainPanel == null ||
                binderCoverPanel == null ||
                lblCoverImage == null ||
                lblCoverTitle == null ||
                lblCollectionName == null ||
                btnOpenBinder == null ||
                btnBackToCollection == null ||
                coverToolbar == null ||
                btnEditBinder == null ||
                btnDeleteBinder == null) {

            throw new IllegalStateException(
                    "BinderCoverForm.form was not initialized."
            );
        }
    }
}
