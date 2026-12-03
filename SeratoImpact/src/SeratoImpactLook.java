import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.*;
import java.net.URL;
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
    private JPanel catalogTilesPanel;
    private JPanel sellerTilesPanel;
    private JButton btnCreateBinder,btnNewSeller,btnSwitchSeller,btnToggleMode,btnCart,btnOrders;

    private final Marketplace marketplace;
    private final Consumer<Binder> onOpen;
    private final IntSupplier cartQuantity;
    private User seller;
    private boolean sellerMode=true;
    private boolean reflowQueued;

    public SeratoImpactLook(Marketplace marketplace, Consumer<Binder> onOpen,
                            Runnable newBinder, Runnable newSeller, Runnable switchSeller,
                            Runnable toggleMode, Runnable openCart, Runnable openOrders,
                            IntSupplier cartQuantity){
        this.marketplace=marketplace;
        this.onOpen=onOpen;
        this.cartQuantity=cartQuantity;
        if(mainPanel==null || txtSearch==null || binderGridPanel==null ||
                catalogTilesPanel==null || sellerTilesPanel==null ||
                catalogScrollPane==null || sellerScrollPane==null ||
                lblCatalogHeading==null || lblSellerHeading==null ||
                btnCart==null || btnOrders==null || bindersScrollPane==null)
            throw new IllegalStateException("SeratoImpactLook.form bindings missing. Enable Swing GUI Designer and rebuild.");
        applyVisualStyle();
        setTitleImage();
        btnCreateBinder.addActionListener(e->newBinder.run());
        btnNewSeller.addActionListener(e->newSeller.run());
        btnSwitchSeller.addActionListener(e->switchSeller.run());
        btnToggleMode.addActionListener(e->toggleMode.run());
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
        ComponentAdapter reflowListener = new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { queueReflow(); }
        };
        mainPanel.addComponentListener(reflowListener);
        catalogScrollPane.getViewport().addComponentListener(reflowListener);
        sellerScrollPane.getViewport().addComponentListener(reflowListener);
    }

    public void show(User seller,boolean sellerMode){
        this.seller=seller;
        this.sellerMode=sellerMode;
        refresh();
    }

    public void refresh(){
        if(sellerMode && seller==null) return;
        String term=txtSearch.getText().trim().toLowerCase(Locale.ROOT);
        boolean showCatalog=!sellerMode;
        lblCatalogHeading.setVisible(showCatalog);
        catalogScrollPane.setVisible(showCatalog);
        lblSellerHeading.setText(sellerMode ? "MY BINDERS — " + seller.getDisplayName() :
                "SELLER BINDERS — AVAILABLE TO BUY");
        int total;
        if(sellerMode){
            clearRow(catalogTilesPanel);
            total=populateRow(sellerTilesPanel,marketplace.bindersFor(seller),term,true);
            lblMyBinders.setText("MY BINDERS — " + seller.getDisplayName() + " (" + total + ")");
            if(total==0) addEmptyMessage(sellerTilesPanel,term.isEmpty()?
                    "No binders yet. Create one with + NEW BINDER.":"No binders match your search.");
        } else {
            List<Binder> categories=new ArrayList<>();
            for(String category:Marketplace.CATALOG_CATEGORIES)
                categories.add(marketplace.catalogBinder(category));
            int categoryCount=populateRow(catalogTilesPanel,categories,term,false);
            int sellerCount=populateRow(sellerTilesPanel,marketplace.availableSellerBinders(),term,false);
            total=categoryCount+sellerCount;
            lblMyBinders.setText("CARD CATALOG ("+categoryCount+")  •  SELLER BINDERS ("+sellerCount+")");
            if(categoryCount==0) addEmptyMessage(catalogTilesPanel,"No categories match your search.");
            if(sellerCount==0) addEmptyMessage(sellerTilesPanel,term.isEmpty()?
                    "No seller binders with available cards yet.":"No available seller binders match your search.");
        }
        btnToggleMode.setText(sellerMode?"BUYER VIEW":(seller==null?"SELLER LOGIN":"SELLER VIEW"));
        btnCreateBinder.setVisible(sellerMode);
        btnCart.setVisible(!sellerMode);
        btnCart.setText("CART ("+cartQuantity.getAsInt()+")");
        btnOrders.setVisible(sellerMode);
        btnNewSeller.setText(sellerMode?"+ NEW ACCOUNT":"SIGN UP");
        btnSwitchSeller.setText(sellerMode?"MY ACCOUNT":"LOG IN");
        btnNewSeller.setVisible(true);
        btnSwitchSeller.setVisible(true);
        reflowRows();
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
            boolean match=Marketplace.contains(binder.getName(),term) ||
                    Marketplace.contains(binder.getDescription(),term);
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
            User owner=isCatalog?null:marketplace.getOwner(binder);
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
            panel.add(tile);
            shown++;
        }
        reflowRow(panel);
        return shown;
    }
    private void addEmptyMessage(JPanel panel,String message){
        JLabel label=new JLabel(message);
        label.setForeground(lblSellerHeading.getForeground());
        label.setFont(lblSellerHeading.getFont());
        panel.add(label);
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
    }

    private void reflowRow(JPanel panel){
        JScrollPane scroll=panel==catalogTilesPanel?catalogScrollPane:sellerScrollPane;
        int viewportWidth=scroll.getViewport().getWidth();
        if(viewportWidth<150) viewportWidth=Math.max(500,mainPanel.getWidth()-80);
        if(viewportWidth<150) viewportWidth=1000;
        int count=panel.getComponentCount();
        boolean containsTiles=count>0 && panel.getComponent(0) instanceof JPanel;
        int tileWidth=BinderRowSizing.tileWidth(viewportWidth,count);
        int rowHeight=containsTiles?BinderRowSizing.rowHeight(tileWidth):78;
        int rowWidth=containsTiles?BinderRowSizing.rowWidth(viewportWidth,count,tileWidth):viewportWidth;
        if(containsTiles)for(Component component:panel.getComponents()){
            if(component instanceof JPanel tile)
                BinderTileBehavior.resizeImageTile(tile,tileWidth);
        }
        Dimension preferred=new Dimension(rowWidth,rowHeight);
        if(!preferred.equals(panel.getPreferredSize())) panel.setPreferredSize(preferred);
        // A viewport-wide scrollpane shrinks on small windows; only the content scrolls horizontally.
        Dimension scrollPreferred=new Dimension(0,rowHeight+10);
        if(!scrollPreferred.equals(scroll.getPreferredSize()))scroll.setPreferredSize(scrollPreferred);
        panel.revalidate();
        panel.repaint();
        scroll.revalidate();
    }

    private void setTitleImage(){
        URL url=getClass().getResource("/images/serato-title.png");
        if(url==null){
            for(java.nio.file.Path p:new java.nio.file.Path[]{
                    java.nio.file.Path.of("src/images/serato-title.png"),
                    java.nio.file.Path.of("SeratoImpact/src/images/serato-title.png")}){
                if(java.nio.file.Files.isRegularFile(p))try{
                    url=p.toUri().toURL();break;
                }catch(java.net.MalformedURLException ignored){}
            }
        }
        if(url==null)return;
        ImageIcon logo=new ImageIcon(url);
        Image scaled=logo.getImage().getScaledInstance(360,144,Image.SCALE_SMOOTH);
        lblMainTitle.setText("");
        lblMainTitle.setIcon(new ImageIcon(scaled));
        lblMainTitle.setHorizontalAlignment(SwingConstants.CENTER);
        lblMainTitle.setVerticalAlignment(SwingConstants.CENTER);
        lblMainTitle.setPreferredSize(new Dimension(390, 150));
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
        mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 24, 12, 24));

        if (homePanel != null) {
            homePanel.setBackground(BASE);
            homePanel.setOpaque(true);
        }
        if (binderGridPanel != null) {
            binderGridPanel.setBackground(BASE);
            binderGridPanel.setOpaque(true);
        }

        // The logo remains on its own centered header; account actions stay in the toolbar.
        if (lblMainTitle != null) {
            lblMainTitle.setOpaque(false);
            lblMainTitle.setHorizontalAlignment(SwingConstants.CENTER);
            lblMainTitle.setForeground(WHITE);
            lblMainTitle.setPreferredSize(new Dimension(390, 150));
            lblMainTitle.setMinimumSize(new Dimension(300, 130));
            Container titleParent = lblMainTitle.getParent();
            if (titleParent instanceof JPanel titlePanel) {
                titlePanel.setBackground(BASE);
                titlePanel.setOpaque(true);
                titlePanel.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
                titlePanel.setPreferredSize(new Dimension(0, 158));
            }
        }

        // Center the search field and constrain its width instead of stretching it.
        if (searchContainer != null) {
            searchContainer.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 5));
            searchContainer.setBackground(BASE);
            searchContainer.setOpaque(true);
        }
        txtSearch.setPreferredSize(new Dimension(460, 36));
        txtSearch.setMinimumSize(new Dimension(260, 36));
        txtSearch.setMaximumSize(new Dimension(460, 36));
        txtSearch.setBackground(PLUM);
        txtSearch.setForeground(WHITE);
        txtSearch.setCaretColor(WHITE);
        txtSearch.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(WINE, 1, true),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)));

        styleHeading(lblMyBinders);
        styleHeading(lblCatalogHeading);
        styleHeading(lblSellerHeading);

        if (homeToolbar != null) {
            homeToolbar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
            homeToolbar.setBackground(BASE);
            homeToolbar.setOpaque(true);
        }
        styleButton(btnCreateBinder, true);
        styleButton(btnNewSeller, false);
        styleButton(btnSwitchSeller, false);
        styleButton(btnToggleMode, false);
        styleButton(btnCart, false);
        styleButton(btnOrders, false);

        styleHorizontalScroll(catalogScrollPane, catalogTilesPanel);
        styleHorizontalScroll(sellerScrollPane, sellerTilesPanel);

        if (bindersScrollPane != null) {
            bindersScrollPane.setBorder(BorderFactory.createEmptyBorder());
            bindersScrollPane.setOpaque(false);
            bindersScrollPane.getViewport().setOpaque(false);
            bindersScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            bindersScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        }
    }

    private static void styleHeading(JLabel label) {
        if (label == null) return;
        label.setForeground(WHITE);
        label.setFont(new Font("SansSerif", Font.BOLD, 15));
        label.setOpaque(false);
    }

    private static void styleHorizontalScroll(JScrollPane scroll, JPanel row) {
        if (scroll == null || row == null) return;
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scroll.getHorizontalScrollBar().setUnitIncrement(30);
        scroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
        scroll.getHorizontalScrollBar().setBackground(PLUM);
        scroll.getHorizontalScrollBar().setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = LIGHT_WINE;
                trackColor = PLUM;
            }
            @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
            private JButton zeroButton() {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(0, 0));
                button.setMinimumSize(new Dimension(0, 0));
                button.setMaximumSize(new Dimension(0, 0));
                return button;
            }
        });
        row.setBackground(PLUM);
        row.setOpaque(true);
        row.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        row.setLayout(new FlowLayout(FlowLayout.LEFT, 18, 2));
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
                else if (model.isRollover()) fill = PLUM;
                else fill = BASE;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 14, 14);
                if (!primary && button.isEnabled()) {
                    g2.setColor(BORDER);
                    g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 14, 14);
                }
                if (button.hasFocus() && button.isEnabled()) {
                    g2.setColor(primary ? PLUM : MIST);
                    g2.drawRoundRect(3, 3, c.getWidth() - 7, c.getHeight() - 7, 10, 10);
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
