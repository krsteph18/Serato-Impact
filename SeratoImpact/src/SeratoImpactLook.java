import javax.swing.*;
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

/** Presentation controller: the layout, colors, type and spacing live in SeratoImpactLook.form. */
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
        // Scrollbar policies and the fixed dimensions are defined in the .form file.
        bindersScrollPane.getVerticalScrollBar().setUnitIncrement(24);
        catalogScrollPane.getHorizontalScrollBar().setUnitIncrement(30);
        sellerScrollPane.getHorizontalScrollBar().setUnitIncrement(30);
        // Only responsive sizing lives in Java. Static layout and visual styling remain in .form.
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
        Image scaled=logo.getImage().getScaledInstance(250,100,Image.SCALE_SMOOTH);
        lblMainTitle.setText("");
        lblMainTitle.setIcon(new ImageIcon(scaled));
        lblMainTitle.setHorizontalAlignment(SwingConstants.CENTER);
    }
    public JPanel getMainPanel(){return mainPanel;}
}
