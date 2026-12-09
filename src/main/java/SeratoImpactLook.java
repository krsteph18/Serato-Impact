import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicPanelUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicScrollPaneUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** Marketplace home presentation controller. */
public final class SeratoImpactLook {
    private JPanel mainPanel;
    private JPanel homePanel;
    private JPanel searchContainer;
    private JLabel lblMainTitle;
    private JTextField txtSearch;
    private JLabel lblMyBinders;
    private JPanel homeToolbar;
    private JScrollPane bindersScrollPane;
    private JPanel binderGridPanel;
    private JLabel lblCatalogHeading;
    private JLabel lblSellerHeading;
    private JScrollPane catalogScrollPane;
    private JScrollPane sellerScrollPane;
    private JScrollPane otherSellersScrollPane;
    private JPanel otherSellersTilesPanel;
    private JLabel lblOtherSellersHeading;
    private JPanel catalogTilesPanel;
    private JPanel sellerTilesPanel;
    private JButton btnCreateBinder,btnNewSeller,btnSwitchSeller,btnSellerView,btnCart,btnOrders;

    private final Marketplace marketplace;
    private final Consumer<Binder> onOpen;
    private final IntSupplier cartQuantity;
    private User seller;
    private boolean sellerMode=false;
    private AccountRole accountRole;
    private boolean reflowQueued;
    private boolean heroEnabled;
    // Change this path to use a different banner in src/images.
    private static final String HERO_IMAGE_PATH = "/images/banner.jpg";
    private static final float HERO_IMAGE_OPACITY = 0.70f;
    private static final int HERO_PADDING = 20;
    private static final int HERO_RADIUS = 24;

    public SeratoImpactLook(Marketplace marketplace, Consumer<Binder> onOpen,
                            Runnable newBinder, Runnable newSeller, Runnable switchSeller,
                            Runnable enterSellerView, Runnable openCart, Runnable openOrders,
                            IntSupplier cartQuantity){
        this.marketplace=marketplace;
        this.onOpen=onOpen;
        this.cartQuantity=cartQuantity;
        if(mainPanel==null || txtSearch==null || binderGridPanel==null ||
                catalogTilesPanel==null || sellerTilesPanel==null || otherSellersTilesPanel==null ||
                catalogScrollPane==null || sellerScrollPane==null || otherSellersScrollPane==null ||
                lblCatalogHeading==null || lblSellerHeading==null || lblOtherSellersHeading==null ||
                btnCart==null || btnOrders==null || btnSellerView==null || bindersScrollPane==null)
            throw new IllegalStateException("SeratoImpactLook.form bindings missing. Enable Swing GUI Designer and rebuild.");
        applyVisualStyle();
        setTitleImage();
        btnCreateBinder.addActionListener(e->newBinder.run());
        btnNewSeller.addActionListener(e->newSeller.run());
        btnSwitchSeller.addActionListener(e->switchSeller.run());
        btnSellerView.addActionListener(e->enterSellerView.run());
        btnCart.addActionListener(e->openCart.run());
        btnOrders.addActionListener(e->openOrders.run());
        txtSearch.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){refresh();}
            public void removeUpdate(DocumentEvent e){refresh();}
            public void changedUpdate(DocumentEvent e){refresh();}
        });
        bindersScrollPane.getVerticalScrollBar().setUnitIncrement(24);
        catalogScrollPane.getHorizontalScrollBar().setUnitIncrement(30);
        sellerScrollPane.getHorizontalScrollBar().setUnitIncrement(30);
        otherSellersScrollPane.getHorizontalScrollBar().setUnitIncrement(30);
        ComponentAdapter reflowListener = new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { queueReflow(); }
        };
        mainPanel.addComponentListener(reflowListener);
        catalogScrollPane.getViewport().addComponentListener(reflowListener);
        sellerScrollPane.getViewport().addComponentListener(reflowListener);
        otherSellersScrollPane.getViewport().addComponentListener(reflowListener);
    }

    public void show(User seller,boolean sellerMode, AccountRole role){
        this.seller=seller;
        this.sellerMode=sellerMode;
        this.accountRole=role;
        refresh();
        SwingUtilities.invokeLater(() -> {
            bindersScrollPane.getVerticalScrollBar().setValue(0);
            catalogScrollPane.getHorizontalScrollBar().setValue(0);
            sellerScrollPane.getHorizontalScrollBar().setValue(0);
        });
    }

    /** A Seller account can manage its own binders and browse the public marketplace.
     * The catalog is always seller-neutral; other sellers' collections are view-only.
     */
    public void refresh(){
        if(sellerMode && seller==null) return;
        String term=txtSearch.getText().trim().toLowerCase(Locale.ROOT);
        List<Binder> categories=new ArrayList<>();
        for(String category:Marketplace.CATALOG_CATEGORIES)
            categories.add(marketplace.catalogBinder(category));
        int categoryCount=populateRow(catalogTilesPanel,categories,term,false);
        lblCatalogHeading.setVisible(true);
        catalogScrollPane.setVisible(true);
        if(categoryCount==0) addEmptyMessage(catalogTilesPanel,"No categories match your search.");

        if(sellerMode){
            lblSellerHeading.setText("MY BINDERS — " + seller.getDisplayName());
            int ownCount=populateRow(sellerTilesPanel,marketplace.bindersFor(seller),term,true);
            int otherCount=populateRow(otherSellersTilesPanel,marketplace.otherSellerBinders(seller),term,false);
            lblOtherSellersHeading.setText("OTHER SELLERS' PUBLIC BINDERS");
            lblOtherSellersHeading.setVisible(true);
            otherSellersScrollPane.setVisible(true);
            lblMyBinders.setText("CARD CATALOG ("+categoryCount+")  •  MY BINDERS ("+ownCount+")  •  OTHER SELLERS ("+otherCount+")");
            if(ownCount==0) addEmptyMessage(sellerTilesPanel,term.isEmpty()?
                    "No binders yet. Create one with + NEW BINDER.":"No owned binders match your search.");
            if(otherCount==0) addEmptyMessage(otherSellersTilesPanel,term.isEmpty()?
                    "No other sellers have public card binders yet.":"No other seller binders match your search.");
        } else {
            lblSellerHeading.setText("<html>Public Seller Binders<br><span style='font-size:10px;font-weight:normal;color:#D5ABC4'>Browse collections and shop available cards</span></html>");
            int sellerCount=populateRow(sellerTilesPanel,marketplace.availableSellerBinders(),term,false);
            clearRow(otherSellersTilesPanel);
            lblOtherSellersHeading.setVisible(false);
            otherSellersScrollPane.setVisible(false);
            lblMyBinders.setText("CARD CATALOG ("+categoryCount+")  •  SELLER BINDERS ("+sellerCount+")");
            if(sellerCount==0) addEmptyMessage(sellerTilesPanel,term.isEmpty()?
                    "No public seller binders with cards yet.":"No public seller binders match your search.");
        }
        // The same button supports a buyer-to-seller account upgrade and view switching.
        btnSellerView.setText(sellerMode ? "BROWSE MARKETPLACE"
                : accountRole == AccountRole.BUYER ? "BECOME A SELLER"
                : "SWITCH TO SELLER VIEW");
        btnSellerView.setVisible(true);
        btnCreateBinder.setVisible(sellerMode);
        // Seller accounts can also shop from other public sellers' binders.
        btnCart.setVisible(true);
        btnCart.setText("CART ("+cartQuantity.getAsInt()+")");
        btnOrders.setVisible(sellerMode);
        if (homeToolbar != null) homeToolbar.setVisible(sellerMode);
        btnNewSeller.setText("SIGN UP");
        btnSwitchSeller.setText(seller == null ? "LOG IN" : "MY ACCOUNT");
        btnNewSeller.setVisible(seller == null);
        btnSwitchSeller.setVisible(true);
        reflowRows();
        mainPanel.revalidate();
        mainPanel.repaint();
        binderGridPanel.revalidate();
        binderGridPanel.repaint();
        bindersScrollPane.revalidate();
        bindersScrollPane.repaint();
    }

    private void clearRow(JPanel panel){
        panel.removeAll();
        panel.setPreferredSize(null);
    }
    private int populateRow(JPanel panel,List<Binder> binders,String term,boolean editing){
        panel.removeAll();
        int shown=0;
        for(Binder binder:binders){
            boolean isCatalog=marketplace.isCatalogBinder(binder);
            User owner=isCatalog?null:marketplace.getOwner(binder);
            boolean match=Marketplace.contains(binder.getName(),term) ||
                    Marketplace.contains(binder.getDescription(),term) ||
                    (owner != null && Marketplace.contains(owner.getDisplayName(), term));
            if(!match) for(InventoryItem entry:binder.getVisibleItems(editing||isCatalog)){
                Card card=entry.getCard();
                if(Marketplace.contains(card.getName(),term) ||
                        Marketplace.contains(card.getCategory(),term) ||
                        Marketplace.contains(card.getSetName(),term) ||
                        Marketplace.contains(card.getRarity(),term)){
                    match=true;break;
                }
            }
            if(!match)continue;
            int count=binder.getVisibleItems(editing||isCatalog).size();
            int template=shown%4;
            String n=binder.getName().toLowerCase(Locale.ROOT);
            if(n.equals("character cards"))template=0;
            else if(n.equals("equipment cards"))template=1;
            else if(n.equals("event cards"))template=2;
            else if(n.equals("support cards"))template=3;
            Runnable open=()->onOpen.accept(binder);
            JPanel tile=switch(template){
                case 1->new BinderTileEquipmentForm(binder,owner,count,editing,open).getPanel();
                case 2->new BinderTileEventForm(binder,owner,count,editing,open).getPanel();
                case 3->new BinderTileSupportForm(binder,owner,count,editing,open).getPanel();
                default->new BinderTileForm(binder,owner,count,editing,open).getPanel();
            };
            panel.add(styleBinderTile(tile, open));
            shown++;
        }
        reflowRow(panel);
        return shown;
    }
    private void addEmptyMessage(JPanel panel,String message){
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setOpaque(false);
        empty.putClientProperty("emptyCollection", Boolean.TRUE);
        JLabel heading = new JLabel(message.contains("search") ? "No matching collections" :
                panel == catalogTilesPanel ? "No categories found" :
                        panel == otherSellersTilesPanel ? "No other seller binders yet" : "No seller binders yet");
        if (sellerMode && panel == sellerTilesPanel && !message.contains("search")) {
            heading.setText("Your collection is empty");
        }
        heading.setForeground(WHITE);
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        JLabel detail = new JLabel(message);
        detail.setForeground(LIGHT_WINE);
        detail.setFont(new Font("SansSerif", Font.PLAIN, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 7, 0);
        gbc.gridy++; gbc.insets = new Insets(0, 0, 4, 0);
        empty.add(heading, gbc);
        gbc.gridy++; gbc.insets = new Insets(0, 0, 0, 0);
        empty.add(detail, gbc);
        empty.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        panel.add(empty);
        reflowRow(panel);
    }

    private void queueReflow(){
        if(reflowQueued) return;
        reflowQueued=true;
        SwingUtilities.invokeLater(()->{
            reflowQueued=false;
            reflowRows();
        });
    }

    private void reflowRows(){
        reflowRow(catalogTilesPanel);
        reflowRow(sellerTilesPanel);
        if (otherSellersScrollPane.isVisible()) reflowRow(otherSellersTilesPanel);
    }

    // Adjust these values to change the home page proportions.
    private static final int TILE_WIDTH = 180;
    private static final int COVER_MAX_HEIGHT = 275;
    private static final int ROW_GAP = 20;
    private static final int ROW_PADDING = 20;
    private static final int ROW_RADIUS = 28;
    private static final Color CATALOG_SURFACE = new Color(0x44152B);
    private static final Color CATALOG_SCROLL_THUMB = new Color(0xD9AAC0);
    private static final int LOGO_WIDTH = 260;
    private static final int LOGO_HEIGHT = 80;

    private void reflowRow(JPanel panel) {
        JScrollPane scroll = panel == catalogTilesPanel
                ? catalogScrollPane : panel == otherSellersTilesPanel
                ? otherSellersScrollPane : sellerScrollPane;

        // Use the complete one-row width, never compress the individual tiles.
        Dimension content = panel.getLayout().preferredLayoutSize(panel);
        int rowHeight = Math.max(48, content.height);
        Dimension rowSize = new Dimension(content.width, rowHeight);
        if (!rowSize.equals(panel.getPreferredSize()) || !panel.isPreferredSizeSet()) {
            panel.setPreferredSize(rowSize);
        }

        Insets insets = scroll.getInsets();
        int availableWidth = scroll.getWidth() - insets.left - insets.right;
        boolean needsScrollbar = availableWidth > 0 && content.width > availableWidth;
        int barHeight = needsScrollbar
                ? scroll.getHorizontalScrollBar().getPreferredSize().height : 0;
        Dimension scrollSize = new Dimension(0,
                rowHeight + insets.top + insets.bottom + barHeight);
        if (!scrollSize.equals(scroll.getPreferredSize())) {
            scroll.setPreferredSize(scrollSize);
        }
        panel.revalidate();
        panel.repaint();
        scroll.revalidate();
        scroll.repaint();
    }

    // Reuse the form's real artwork, labels and click/keyboard handlers.
    private static JPanel styleBinderTile(JPanel tile, Runnable open) {
        BinderTileBehavior.resizeImageTile(tile, TILE_WIDTH);
        List<JLabel> labels = new ArrayList<>();
        boolean labelOnly = collectTileLabels(tile, labels);
        JLabel cover = null;
        long largestArea = 0;
        for (JLabel label : labels) {
            Icon icon = label.getIcon();
            if (icon != null && icon.getIconWidth() >= 32 && icon.getIconHeight() >= 50) {
                long area = (long) icon.getIconWidth() * icon.getIconHeight();
                if (area > largestArea) {
                    largestArea = area;
                    cover = label;
                }
            }
        }

        if (labelOnly && cover != null) {
            tile.removeAll();
            tile.setLayout(new GridBagLayout());
            tile.setBorder(BorderFactory.createEmptyBorder());
            tile.setPreferredSize(null);
            tile.setMinimumSize(null);
            tile.setMaximumSize(null);
            // No dark box, outline or extra padding around each cover.
            cover.setIcon(fitIcon(cover.getIcon(), TILE_WIDTH, COVER_MAX_HEIGHT, cover));
            cover.setHorizontalTextPosition(SwingConstants.CENTER);
            cover.setVerticalTextPosition(SwingConstants.BOTTOM);
            addTileLabel(tile, cover, 0, TILE_WIDTH, 0);
            int row = 1;
            for (JLabel label : labels) {
                if (label == cover) continue;
                label.setForeground(row == 1 ? WHITE : LIGHT_WINE);
                label.setFont(new Font("SansSerif", row == 1 ? Font.BOLD : Font.PLAIN,
                        row == 1 ? 14 : 11));
                addTileLabel(tile, label, row, TILE_WIDTH, row == 1 ? 5 : 2);
                row++;
            }
        }

        // Individual tiles are transparent so the collection has one surface.
        tile.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        tile.setOpaque(false);
        installTileHover(tile);
        tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // Preserve the original tile itself, including all its listeners.
        Dimension pref = tile.getPreferredSize();
        Dimension min = tile.getMinimumSize();
        tile.setPreferredSize(new Dimension(Math.max(TILE_WIDTH,
                Math.max(pref.width, min.width)), Math.max(pref.height, min.height)));
        return tile;
    }

    private static boolean collectTileLabels(Container parent, List<JLabel> labels) {
        boolean labelOnly = true;
        for (Component child : parent.getComponents()) {
            if (!child.isVisible()) continue;
            if (child instanceof JLabel label) {
                labels.add(label);
            } else if (child instanceof JPanel nested) {
                if (!collectTileLabels(nested, labels)) labelOnly = false;
            } else if (!(child instanceof Box.Filler)
                    && !child.getClass().getSimpleName().equals("Spacer")) {
                labelOnly = false;
            }
        }
        return labelOnly;
    }

    private static void addTileLabel(JPanel tile, JLabel label, int row,
                                     int width, int topGap) {
        label.setOpaque(false);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVerticalAlignment(SwingConstants.CENTER);
        label.setBorder(BorderFactory.createEmptyBorder());
        label.setPreferredSize(null);
        label.setMinimumSize(null);
        label.setMaximumSize(null);
        Dimension natural = label.getPreferredSize();
        label.setPreferredSize(new Dimension(width, natural.height));
        label.setMinimumSize(new Dimension(0, natural.height));
        if (label.getToolTipText() == null && label.getText() != null
                && !label.getText().isBlank()) {
            label.setToolTipText(label.getText());
        }
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(topGap, 0, 0, 0);
        tile.add(label, gbc);
    }

    private static ImageIcon fitIcon(Icon icon, int maxWidth, int maxHeight,
                                     Component observer) {
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        BufferedImage source = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = source.createGraphics();
        icon.paintIcon(observer, g, 0, 0);
        g.dispose();
        return scaleImage(source, maxWidth, maxHeight);
    }

    private static ImageIcon scaleImage(BufferedImage source, int maxWidth, int maxHeight) {
        double scale = Math.min((double) maxWidth / source.getWidth(),
                (double) maxHeight / source.getHeight());
        int w = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source, 0, 0, w, h, null);
        g.dispose();
        return new ImageIcon(result);
    }

    private static BufferedImage trimTransparentLogo(BufferedImage source) {
        int left = source.getWidth(), top = source.getHeight();
        int right = -1, bottom = -1;
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                if ((source.getRGB(x, y) >>> 24) > 8) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < left || bottom < top ? source : source.getSubimage(
                left, top, right - left + 1, bottom - top + 1);
    }

    // Keep the original PNG pixels instead of creating a low-resolution icon.
    // Swing's Graphics2D transform handles the monitor's HiDPI scale.
    private static final class HighQualityLogoIcon implements Icon {
        private final BufferedImage source;
        private final int width;
        private final int height;

        HighQualityLogoIcon(BufferedImage source, int maxWidth, int maxHeight) {
            this.source = source;
            double scale = Math.min((double) maxWidth / source.getWidth(),
                    (double) maxHeight / source.getHeight());
            width = Math.max(1, (int) Math.round(source.getWidth() * scale));
            height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        }

        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }

        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
                        RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
                // Draw directly from the full-resolution artwork, once, at paint time.
                g2.drawImage(source, x, y, width, height, c);
            } finally {
                g2.dispose();
            }
        }
    }

    private void setTitleImage() {
        java.net.URL imageURL = getClass().getResource("/images/serato-title.png");
        if (imageURL == null) {
            lblMainTitle.setText("SERATO IMPACT");
            lblMainTitle.setForeground(WHITE);
            lblMainTitle.setFont(new Font("SansSerif", Font.BOLD, 24));
            return;
        }
        try {
            BufferedImage original = javax.imageio.ImageIO.read(imageURL);
            if (original == null) return;
            Icon logo = new HighQualityLogoIcon(
                    trimTransparentLogo(original), LOGO_WIDTH, LOGO_HEIGHT);
            lblMainTitle.setText("");
            lblMainTitle.setIcon(logo);
            lblMainTitle.setHorizontalAlignment(SwingConstants.LEFT);
            lblMainTitle.setVerticalAlignment(SwingConstants.CENTER);
            Dimension size = new Dimension(LOGO_WIDTH, LOGO_HEIGHT);
            lblMainTitle.setPreferredSize(size);
            lblMainTitle.setMinimumSize(size);
            lblMainTitle.setMaximumSize(size);
            lblMainTitle.setOpaque(false);
        } catch (java.io.IOException ex) {
            System.out.println("Cannot read logo: " + ex.getMessage());
        }
    }

    // ==================== VISUAL STYLE ====================

    private static final Color BASE = new Color(0x200D1B);
    private static final Color PLUM = new Color(0x44142C);
    private static final Color WINE = new Color(0x642444);
    private static final Color MIST = new Color(0xE4E4EC);
    private static final Color WHITE = Color.WHITE;
    private static final Color LIGHT_WINE = new Color(0xD5ABC4);
    private static final Color BORDER = new Color(0xA46B8A);
    private static final Color MUTED = new Color(0xBA91A9);

    private void applyVisualStyle() {
        mainPanel.setBackground(BASE);
        mainPanel.setOpaque(true);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        if (homePanel != null) {
            homePanel.setBackground(BASE);
            homePanel.setOpaque(true);
        }
        if (binderGridPanel != null) {
            binderGridPanel.setBackground(BASE);
            binderGridPanel.setOpaque(true);
        }

        // Keep the header layout and horizontal spacer from the .form.
        // Do not replace the IntelliJ GridLayoutManager with FlowLayout.
        if (lblMainTitle != null) {
            lblMainTitle.setOpaque(false);
            lblMainTitle.setHorizontalAlignment(SwingConstants.LEFT);
            lblMainTitle.setVerticalAlignment(SwingConstants.CENTER);
            lblMainTitle.setForeground(WHITE);

            Container titleParent = lblMainTitle.getParent();
            if (titleParent instanceof JPanel titlePanel) {
                titlePanel.setBackground(BASE);
                titlePanel.setOpaque(true);
            }
        }

        // Style the actual existing account panel; keep its form placement.
        Container accountParent = btnSellerView.getParent();
        if (accountParent instanceof JPanel accountPanel
                && accountParent == btnSwitchSeller.getParent()
                && accountParent == btnNewSeller.getParent()
                && accountParent == btnCart.getParent()
                && accountParent != lblMainTitle.getParent()) {
            accountPanel.setBackground(BASE);
            accountPanel.setOpaque(false);
            accountPanel.setBorder(BorderFactory.createEmptyBorder());
            accountPanel.setPreferredSize(null);
            accountPanel.setMinimumSize(null);
            accountPanel.setMaximumSize(null);
        }

        // Static labels already exist in the .form, without field bindings.
        styleIntroLabels(mainPanel);
        installHeroBanner();
        styleSearchField();

        styleHeading(lblMyBinders);
        lblMyBinders.setForeground(LIGHT_WINE);
        lblMyBinders.setFont(new Font("SansSerif", Font.BOLD, 12));
        styleHeading(lblCatalogHeading);
        lblCatalogHeading.setText("<html>General Card Catalog<br>"
                + "<span style='font-size:10px;font-weight:normal;color:#D5ABC4'>Explore the reference collections</span></html>");
        styleHeading(lblSellerHeading);
        styleHeading(lblOtherSellersHeading);

        if (homeToolbar != null) {
            homeToolbar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
            homeToolbar.setBackground(BASE);
            homeToolbar.setOpaque(true);
        }
        styleButton(btnCreateBinder, true);
        styleButton(btnNewSeller, true);
        styleButton(btnSwitchSeller, false);
        styleButton(btnSellerView, false);
        styleButton(btnCart, false);
        styleButton(btnOrders, false);

        styleHorizontalScroll(catalogScrollPane, catalogTilesPanel);
        styleHorizontalScroll(sellerScrollPane, sellerTilesPanel);
        styleHorizontalScroll(otherSellersScrollPane, otherSellersTilesPanel);

        configureVerticalBinderScroll();
    }

    // Keep the existing .form components; only the collection area scrolls.
    private void configureVerticalBinderScroll() {
        bindersScrollPane.setBorder(BorderFactory.createEmptyBorder());
        bindersScrollPane.setViewportBorder(null);
        bindersScrollPane.setOpaque(false);
        bindersScrollPane.getViewport().setOpaque(false);
        bindersScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        bindersScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        bindersScrollPane.setPreferredSize(new Dimension(0, 350));
        bindersScrollPane.setMinimumSize(new Dimension(0, 0));
        bindersScrollPane.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        bindersScrollPane.setWheelScrollingEnabled(true);
        styleScrollBar(bindersScrollPane.getVerticalScrollBar());
        bindersScrollPane.getVerticalScrollBar().setUnitIncrement(24);

        // The outer viewport must follow its width, but retain the full
        // preferred height of the catalog and seller sections.
        binderGridPanel.setPreferredSize(null);
        binderGridPanel.setMinimumSize(null);
        if (bindersScrollPane.getViewport().getView() == binderGridPanel) {
            BinderSectionsView view = new BinderSectionsView(binderGridPanel);
            bindersScrollPane.setViewportView(view);
        }

        // Release the fixed-height constraints on the scroll area and its
        // ancestors without replacing the GUI Designer layout.
        Component child = bindersScrollPane;
        while (child != mainPanel && child.getParent() != null) {
            Container parent = child.getParent();
            allowScrollAreaToGrow(parent, child);
            if (parent == mainPanel) break;
            if (parent instanceof JPanel panel) {
                panel.setMinimumSize(new Dimension(0, 0));
                panel.setPreferredSize(null);
                panel.setMaximumSize(null);
            }
            child = parent;
        }

        // Wheel over a card row scrolls the outer area vertically.
        // Shift + wheel scrolls that row horizontally instead.
        installRowWheelScrolling(catalogScrollPane);
        installRowWheelScrolling(sellerScrollPane);
        installRowWheelScrolling(otherSellersScrollPane);
    }

    private void installRowWheelScrolling(JScrollPane row) {
        row.setWheelScrollingEnabled(false);
        row.addMouseWheelListener(e -> {
            if (e.isConsumed()) return;
            JScrollBar bar = e.isShiftDown() ? row.getHorizontalScrollBar()
                    : bindersScrollPane.getVerticalScrollBar();
            if (!bar.isVisible()) return;
            int direction = e.getWheelRotation() < 0 ? -1 : 1;
            int amount = e.getScrollType() == java.awt.event.MouseWheelEvent.WHEEL_BLOCK_SCROLL
                    ? bar.getBlockIncrement(direction) * e.getWheelRotation()
                    : bar.getUnitIncrement(direction) * e.getUnitsToScroll();
            bar.setValue(bar.getValue() + amount);
            e.consume();
        });
    }

    private static void allowScrollAreaToGrow(Container parent, Component child) {
        LayoutManager layout = parent.getLayout();
        if (layout instanceof GridBagLayout grid) {
            GridBagConstraints constraints = grid.getConstraints(child);
            constraints.weightx = 1;
            constraints.weighty = 1;
            constraints.fill = GridBagConstraints.BOTH;
            grid.setConstraints(child, constraints);
        } else if (layout != null && layout.getClass().getName().equals(
                "com.intellij.uiDesigner.core.GridLayoutManager")) {
            // IntelliJ's form runtime exposes these constraint setters.
            // Reflection keeps this source independent of a direct library import.
            try {
                Object constraints = layout.getClass()
                        .getMethod("getConstraintsForComponent", Component.class)
                        .invoke(layout, child);
                Class<?> type = constraints.getClass();
                // CAN_SHRINK | CAN_GROW | WANT_GROW, and FILL_BOTH.
                type.getMethod("setVSizePolicy", int.class).invoke(constraints, 7);
                type.getMethod("setHSizePolicy", int.class).invoke(constraints, 7);
                type.getMethod("setFill", int.class).invoke(constraints, 3);
                // Reset explicit GUI Designer size overrides where available.
                for (String fieldName : new String[]{"myMinimumSize", "myPreferredSize", "myMaximumSize"}) {
                    try {
                        Object value = type.getField(fieldName).get(constraints);
                        if (value instanceof Dimension size) size.setSize(-1, -1);
                    } catch (ReflectiveOperationException ignored) {
                        // Some designer runtime versions expose only setters.
                    }
                }
                parent.invalidate();
            } catch (ReflectiveOperationException ex) {
                // The explicit .form size policies can also provide this behavior.
                System.err.println("Set the binder scroll pane size policy to shrink/grow in the GUI Designer: "
                        + ex.getMessage());
            }
        }
    }

    // A width-tracking viewport wrapper prevents the outer vertical scrollbar
    // from hiding the right edge of the two horizontal scroll panes.
    private static final class BinderSectionsView extends JPanel implements Scrollable {
        BinderSectionsView(JPanel sections) {
            super(new BorderLayout());
            setOpaque(false);
            add(sections, BorderLayout.CENTER);
        }

        @Override public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(0, 350);
        }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 24;
        }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(24, (orientation == SwingConstants.VERTICAL ? visible.height : visible.width) - 24);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static void styleHeading(JLabel label) {
        if (label == null) return;
        label.setForeground(WHITE);
        label.setFont(new Font("SansSerif", Font.BOLD, 15));
        label.setOpaque(false);
    }

    private static void styleIntroLabels(Container parent) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JLabel label) {
                String text = label.getText();
                if ("SERATO IMPACT / MARKETPLACE".equalsIgnoreCase(text)) {
                    label.setForeground(LIGHT_WINE);
                    label.setFont(new Font("SansSerif", Font.BOLD, 12));
                    label.setOpaque(false);
                } else if ("Explore Collections".equalsIgnoreCase(text)) {
                    label.setForeground(WHITE);
                    label.setFont(new Font("SansSerif", Font.BOLD, 28));
                    label.setOpaque(false);
                }
            } else if (component instanceof Container child) {
                styleIntroLabels(child);
            }
        }
    }

    // Paint the banner behind the actual designer-bound heading/search components.
    // No new .form field is required and the search Document is left untouched.
    private void installHeroBanner() {
        JLabel eyebrow = findIntroLabel(mainPanel, "SERATO IMPACT / MARKETPLACE");
        JLabel heading = findIntroLabel(mainPanel, "Explore Collections");
        if (eyebrow == null || heading == null) return;
        JPanel host = null;
        for (Container p = eyebrow.getParent(); p != null; p = p.getParent()) {
            if (p instanceof JPanel panel && SwingUtilities.isDescendingFrom(heading, panel)
                    && SwingUtilities.isDescendingFrom(txtSearch, panel)) {
                host = panel;
                break;
            }
        }
        if (host == null) return;
        final JPanel surface = host;
        final BufferedImage wallpaper = loadHeroImage();
        heroEnabled = true;
        eyebrow.setBorder(BorderFactory.createEmptyBorder(20, HERO_PADDING, 0, HERO_PADDING));
        heading.setBorder(BorderFactory.createEmptyBorder(2, HERO_PADDING, 6, HERO_PADDING));
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 12));
        heading.setFont(new Font("SansSerif", Font.BOLD, 30));
        eyebrow.setPreferredSize(null);
        heading.setPreferredSize(null);
        for (Component c : new Component[]{eyebrow, heading, txtSearch}) {
            for (Container p = c.getParent(); p != null && p != surface; p = p.getParent()) {
                if (p instanceof JPanel panel) panel.setOpaque(false);
            }
        }
        surface.setUI(new BasicPanelUI() {
            @Override public void paint(Graphics g, JComponent c) {
                super.paint(g, c);
                if (!eyebrow.isVisible() || !heading.isVisible() || !txtSearch.isVisible()) return;
                Rectangle a = SwingUtilities.convertRectangle(eyebrow.getParent(), eyebrow.getBounds(), surface);
                Rectangle b = SwingUtilities.convertRectangle(heading.getParent(), heading.getBounds(), surface);
                Rectangle d = SwingUtilities.convertRectangle(txtSearch.getParent(), txtSearch.getBounds(), surface);
                Rectangle r = a.union(b).union(d);
                if (r.width <= 0 || r.height <= 0) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                java.awt.geom.RoundRectangle2D shape = new java.awt.geom.RoundRectangle2D.Double(
                        r.x, r.y, r.width, r.height, HERO_RADIUS, HERO_RADIUS);
                g2.clip(shape);
                g2.setColor(PLUM);
                g2.fill(shape);
                if (wallpaper != null) {
                    double scale = Math.max((double) r.width / wallpaper.getWidth(),
                            (double) r.height / wallpaper.getHeight());
                    int w = (int) Math.ceil(wallpaper.getWidth() * scale);
                    int h = (int) Math.ceil(wallpaper.getHeight() * scale);
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2.setComposite(AlphaComposite.SrcOver.derive(HERO_IMAGE_OPACITY));
                    g2.drawImage(wallpaper, r.x + (r.width - w) / 2,
                            r.y + (r.height - h) / 2, w, h, null);
                    g2.setComposite(AlphaComposite.SrcOver);
                }
                // Stronger shade on the text side, lighter on the artwork side.
                g2.setPaint(new LinearGradientPaint(r.x, r.y, r.x + r.width, r.y,
                        new float[]{0f, .45f, 1f}, new Color[]{
                        new Color(32, 13, 27, 238), new Color(32, 13, 27, 190),
                        new Color(32, 13, 27, 38)}));
                g2.fill(shape);
                g2.dispose();
            }
        });
        surface.setBackground(BASE);
        surface.setOpaque(true);
    }

    private BufferedImage loadHeroImage() {
        java.net.URL url = getClass().getResource(HERO_IMAGE_PATH);
        if (url == null) {
            System.err.println("Optional banner image not found: " + HERO_IMAGE_PATH);
            return null;
        }
        try { return javax.imageio.ImageIO.read(url); }
        catch (java.io.IOException ex) {
            System.err.println("Cannot read banner: " + ex.getMessage());
            return null;
        }
    }

    private static JLabel findIntroLabel(Container parent, String text) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JLabel label && text.equalsIgnoreCase(label.getText())) return label;
            if (c instanceof Container nested) {
                JLabel result = findIntroLabel(nested, text);
                if (result != null) return result;
            }
        }
        return null;
    }

    // One left-aligned row with fixed gaps; no squeezing or wrapping on overflow.
    private static final class CollectionRowLayout extends FlowLayout {
        CollectionRowLayout() { super(FlowLayout.LEFT, ROW_GAP, 0); }
        @Override public void layoutContainer(Container parent) {
            synchronized (parent.getTreeLock()) {
                Insets in = parent.getInsets();
                List<Component> children = new ArrayList<>();
                for (Component c : parent.getComponents()) {
                    if (!c.isVisible()) continue;
                    children.add(c);
                }
                if (children.isEmpty()) return;
                int n = children.size();
                int width = parent.getWidth() - in.left - in.right;
                int height = parent.getHeight() - in.top - in.bottom;
                if (n == 1 && children.get(0) instanceof JComponent jc
                        && Boolean.TRUE.equals(jc.getClientProperty("emptyCollection"))) {
                    Dimension p = jc.getPreferredSize();
                    jc.setBounds(in.left, in.top + Math.max(0, (height-p.height)/2),
                            Math.max(width, p.width), p.height);
                    return;
                }
                int gap = ROW_GAP;
                int x = in.left + gap;
                for (Component c : children) {
                    Dimension p = c.getPreferredSize();
                    c.setBounds(x, in.top + Math.max(0, (height - p.height)/2),
                            p.width, p.height);
                    x += p.width + gap;
                }
            }
        }
    }

    // Paint a subtle hover/focus highlight without changing tile dimensions or handlers.
    private static void installTileHover(JPanel tile) {
        tile.setUI(new BasicPanelUI() {
            @Override public void paint(Graphics g, JComponent c) {
                super.paint(g, c);
                if (!Boolean.TRUE.equals(tile.getClientProperty("binderHover")) && !tile.hasFocus()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(213, 171, 196, 24));
                g2.fillRoundRect(1, 1, c.getWidth()-2, c.getHeight()-2, 18, 18);
                g2.setColor(LIGHT_WINE);
                g2.drawRoundRect(1, 1, c.getWidth()-3, c.getHeight()-3, 18, 18);
                g2.dispose();
            }
        });
        java.awt.event.MouseAdapter mouse = new java.awt.event.MouseAdapter() {
            private void update(java.awt.event.MouseEvent e) {
                Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), tile);
                tile.putClientProperty("binderHover", tile.contains(p));
                tile.repaint();
            }
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { update(e); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { update(e); }
        };
        addHoverListener(tile, mouse);
        tile.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { tile.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { tile.repaint(); }
        });
    }

    private static void addHoverListener(Component c, java.awt.event.MouseAdapter mouse) {
        c.addMouseListener(mouse);
        if (c instanceof Container nested) {
            for (Component child : nested.getComponents()) addHoverListener(child, mouse);
        }
    }

    private static final class CollectionIcon implements Icon {
        @Override public int getIconWidth() { return 34; }
        @Override public int getIconHeight() { return 30; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(x, y);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(LIGHT_WINE);
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawRoundRect(3, 3, 20, 24, 5, 5);
            g2.drawLine(8, 4, 8, 26);
            g2.drawRoundRect(25, 6, 6, 21, 3, 3);
            g2.drawLine(12, 10, 19, 10);
            g2.dispose();
        }
    }

    private void styleSearchField() {
        if (searchContainer != null) {
            searchContainer.setBackground(BASE);
            searchContainer.setOpaque(false);
        }
        txtSearch.setUI(new BasicTextFieldUI() {
            @Override protected void paintSafely(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = txtSearch.getWidth(), h = txtSearch.getHeight();
                int side = heroEnabled ? HERO_PADDING : 0;
                int bottom = heroEnabled ? 16 : 0;
                int fieldWidth = Math.max(1, w - side * 2);
                int fieldHeight = Math.max(1, h - bottom);
                g2.setColor(PLUM);
                g2.fillRoundRect(side, 0, fieldWidth, fieldHeight, 14, 14);
                g2.setColor(txtSearch.hasFocus() ? LIGHT_WINE : BORDER);
                g2.drawRoundRect(side, 0, fieldWidth - 1, fieldHeight - 1, 14, 14);
                g2.setColor(LIGHT_WINE);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cy = fieldHeight / 2;
                g2.drawOval(side + 13, cy - 7, 11, 11);
                g2.drawLine(side + 22, cy + 2, side + 27, cy + 7);
                g2.dispose();
                super.paintSafely(g);
                if (txtSearch.getText().isEmpty()) {
                    Graphics2D hint = (Graphics2D) g.create();
                    hint.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    hint.setFont(txtSearch.getFont());
                    hint.setColor(new Color(240, 220, 233, 49));
                    FontMetrics fm = hint.getFontMetrics();
                    int y = (fieldHeight - fm.getHeight()) / 2 + fm.getAscent();
                    // A painted hint never becomes part of the search query.
                    hint.drawString("Search binders or cards...",
                            txtSearch.getInsets().left + (txtSearch.hasFocus() ? 3 : 0), y);
                    hint.dispose();
                }
            }
        });
        txtSearch.setOpaque(false);
        txtSearch.setBackground(PLUM);
        txtSearch.setForeground(WHITE);
        txtSearch.setCaretColor(WHITE);
        txtSearch.setSelectionColor(WINE);
        txtSearch.setSelectedTextColor(WHITE);
        txtSearch.setFont(new Font("SansSerif", Font.PLAIN, 14));
        int side = heroEnabled ? HERO_PADDING : 0;
        int bottom = heroEnabled ? 16 : 0;
        int height = 40 + bottom;
        txtSearch.setBorder(BorderFactory.createEmptyBorder(7, 36 + side, 7 + bottom, 12 + side));
        txtSearch.setPreferredSize(new Dimension(240, height));
        txtSearch.setMinimumSize(new Dimension(150, height));
        txtSearch.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        txtSearch.getAccessibleContext().setAccessibleName("Search binders or cards");
        txtSearch.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { txtSearch.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { txtSearch.repaint(); }
        });
    }

    private static void styleHorizontalScroll(JScrollPane scroll, JPanel row) {
        if (scroll == null || row == null) return;
        // Paint one rounded, wine-plum surface behind the viewport and scrollbar.
        scroll.setUI(new BasicScrollPaneUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CATALOG_SURFACE);
                g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), ROW_RADIUS, ROW_RADIUS);
                g2.dispose();
                super.paint(g, c);
            }
        });
        scroll.setBorder(BorderFactory.createEmptyBorder(ROW_PADDING, 6, ROW_PADDING, 6));
        scroll.setViewportBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        JScrollBar bar = scroll.getHorizontalScrollBar();
        bar.setUnitIncrement(30);
        bar.setBlockIncrement(TILE_WIDTH + ROW_GAP);
        styleCatalogScrollBar(bar);
        row.setBackground(CATALOG_SURFACE);
        row.setPreferredSize(null);
        row.setMinimumSize(null);
        row.setMaximumSize(null);
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder());
        row.setLayout(new CollectionRowLayout());
        scroll.setMinimumSize(new Dimension(0, 0));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
    }

    private static void styleCatalogScrollBar(JScrollBar bar) {
        bar.setUI(new BasicScrollBarUI() {
            @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
            private JButton zeroButton() {
                JButton b = new JButton();
                Dimension zero = new Dimension(0, 0);
                b.setPreferredSize(zero);
                b.setMinimumSize(zero);
                b.setMaximumSize(zero);
                return b;
            }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                // The surface behind the scrollbar is already painted.
            }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !bar.isEnabled()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isThumbRollover() ? LIGHT_WINE : CATALOG_SCROLL_THUMB);
                g2.fillRoundRect(r.x + 2, r.y + 5, Math.max(0, r.width - 4), 4, 4, 4);
                g2.dispose();
            }
        });
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder());
        bar.setBackground(CATALOG_SURFACE);
        bar.setPreferredSize(new Dimension(0, 12));
    }

    private static void styleScrollBar(JScrollBar bar) {
        bar.setUI(new BasicScrollBarUI() {
            @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
            private JButton zeroButton() {
                JButton button = new JButton();
                Dimension zero = new Dimension(0, 0);
                button.setPreferredSize(zero);
                button.setMinimumSize(zero);
                button.setMaximumSize(zero);
                return button;
            }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                g.setColor(BASE);
                g.fillRect(r.x, r.y, r.width, r.height);
            }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !bar.isEnabled()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isThumbRollover() ? LIGHT_WINE : BORDER);
                g2.fillRoundRect(r.x + 2, r.y + 2, Math.max(0, r.width - 4),
                        Math.max(0, r.height - 4), 8, 8);
                g2.dispose();
            }
        });
        bar.setBorder(BorderFactory.createEmptyBorder());
        bar.setBackground(BASE);
        bar.setPreferredSize(bar.getOrientation() == JScrollBar.VERTICAL
                ? new Dimension(10, 0) : new Dimension(0, 10));
    }

    private static void styleButton(JButton button, boolean primary) {
        if (button == null) return;
        button.setUI(new BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                ButtonModel model = button.getModel();
                Color fill;
                if (!button.isEnabled()) fill = WINE.darker();
                else if (primary) fill = model.isRollover() ? WHITE : MIST;
                else if (model.isPressed()) fill = WINE;
                else if (button.getText().startsWith("CART")) fill = model.isRollover() ? BORDER : WINE;
                else if (model.isRollover()) fill = PLUM;
                else fill = BASE;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 14, 14);
                if (!primary && button.isEnabled()) {
                    g2.setColor(BORDER);
                    g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 14, 14);
                }
                if (button.hasFocus() && button.isEnabled()) {
                    g2.setColor(primary ? PLUM : LIGHT_WINE);
                    g2.drawRoundRect(
                            0, 0,
                            c.getWidth() - 1,
                            c.getHeight() - 1,
                            14, 14
                    );
                }
                g2.dispose();
                super.paint(g, c);
            }
            @Override protected void paintText(Graphics g, AbstractButton b, Rectangle r, String text) {
                FontMetrics fm = g.getFontMetrics();
                g.setColor(b.isEnabled() ? (primary ? PLUM : WHITE) : MUTED);
                int textWidth = fm.stringWidth(text);
                int x = r.x + Math.max(0, (r.width - textWidth) / 2);
                g.drawString(text, x, r.y + fm.getAscent());
            }
        });
        button.setFont(new Font("SansSerif", primary ? Font.BOLD : Font.PLAIN, 12));
        button.setForeground(primary ? PLUM : WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(null);
        button.setMinimumSize(null);
        button.setMaximumSize(null);
    }

    public JPanel getMainPanel(){return mainPanel;}
}
