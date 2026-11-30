
import javax.swing.*;
import java.awt.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.util.List;
import java.util.function.Consumer;

public final class SeratoImpactLook {

    private JPanel mainPanel;
    private JPanel homePanel;
    private JLabel lblMainTitle;
    private JTextField txtSearch;
    private JLabel lblMyBinders;
    private JPanel binderGridPanel;
    private JScrollPane bindersScrollPane;
    private JPanel homeToolbar;

    private JButton btnCreateBinder, btnNewSeller,
            btnSwitchSeller, btnToggleMode, btnCart, btnOrders;
    private final java.util.function.IntSupplier cartQuantity;

    private final Marketplace marketplace;
    private final Consumer<Binder> onOpen;

    private User seller;
    private boolean sellerMode = true;


    public SeratoImpactLook(
            Marketplace marketplace,
            Consumer<Binder> onOpen,
            Runnable newBinder,
            Runnable newSeller,
            Runnable switchSeller,
            Runnable toggleMode,
            Runnable openCart,
            Runnable openOrders,
            java.util.function.IntSupplier cartQuantity
    ) {

        this.marketplace = marketplace;
        this.onOpen = onOpen;
        this.cartQuantity = cartQuantity;

        if (mainPanel == null ||
                binderGridPanel == null ||
                txtSearch == null || btnCart == null || btnOrders == null ||
                bindersScrollPane == null) {

            throw new IllegalStateException(
                    "SeratoImpactLook.form was not initialized. " +
                            "In IntelliJ, enable Swing UI Designer and " +
                            "generate GUI into binary class files."
            );
        }

        // Display the logo image instead of the title text
        setTitleImage();

        // Button actions
        btnCreateBinder.addActionListener(e -> newBinder.run());
        btnNewSeller.addActionListener(e -> newSeller.run());
        btnSwitchSeller.addActionListener(e -> switchSeller.run());
        btnToggleMode.addActionListener(e -> toggleMode.run());
        btnCart.addActionListener(e -> openCart.run());
        btnOrders.addActionListener(e -> openOrders.run());

        // Search listener
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refresh();
            }

        });

        // Configure the binder scrolling area
        bindersScrollPane.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        bindersScrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        bindersScrollPane.getVerticalScrollBar().setUnitIncrement(20);

        // Limit the visible height of the binder section
        Dimension scrollSize = bindersScrollPane.getPreferredSize();

        bindersScrollPane.setPreferredSize(
                new Dimension(scrollSize.width, 450)
        );
    }


    public void show(User seller, boolean sellerMode) {

        this.seller = seller;
        this.sellerMode = sellerMode;

        refresh();
    }


    public void refresh() {

        if (sellerMode && seller == null) return;

        binderGridPanel.removeAll();

        String q = txtSearch.getText().trim().toLowerCase();

        int shown = 0;
        if (sellerMode) {
            List<Binder> own = marketplace.bindersFor(seller);
            addHeading("MY BINDERS — " + seller.getDisplayName(), 0);
            int count = addBinderTiles(own, q, true, 1);
            shown = count;
            lblMyBinders.setText("MY BINDERS — " + seller.getDisplayName() + " (" + count + ")");
        } else {
            addHeading("CARD CATALOG — NO SELLER", 0);
            List<Binder> categories = new java.util.ArrayList<>();
            for (String type : Marketplace.CATALOG_CATEGORIES) categories.add(marketplace.catalogBinder(type));
            int categoryCount = addBinderTiles(categories, q, false, 1);
            int sellerHeadingRow = 1 + (categoryCount + 1) / 2;
            addHeading("SELLER BINDERS — AVAILABLE TO BUY", sellerHeadingRow);
            int sellerCount = addBinderTiles(marketplace.availableSellerBinders(), q, false, sellerHeadingRow + 1);
            if (sellerCount == 0) addEmptySellerMessage(sellerHeadingRow + 1, q);
            shown = categoryCount + sellerCount;
            lblMyBinders.setText("CARD CATALOG (" + categoryCount + ")  •  SELLER BINDERS (" + sellerCount + ")");
        }

        // Update buttons according to the current mode
        btnToggleMode.setText(
                sellerMode ? "BUYER VIEW" : (seller == null ? "SELLER LOGIN" : "SELLER VIEW")
        );

        btnCreateBinder.setVisible(sellerMode);
        btnCart.setVisible(!sellerMode);
        btnCart.setText("CART (" + cartQuantity.getAsInt() + ")");
        btnOrders.setVisible(sellerMode);
        btnNewSeller.setText(sellerMode ? "+ NEW ACCOUNT" : "SIGN UP");
        btnSwitchSeller.setText(sellerMode ? "MY ACCOUNT" : "LOG IN");
        btnNewSeller.setVisible(true);
        btnSwitchSeller.setVisible(true);

        // Update the scroll pane
        binderGridPanel.revalidate();
        binderGridPanel.repaint();

        bindersScrollPane.revalidate();
        bindersScrollPane.repaint();

        SwingUtilities.invokeLater(() -> {

            System.out.println(
                    "Viewport height: " +
                            bindersScrollPane.getViewport().getExtentSize().height
            );

            System.out.println(
                    "Binder preferred height: " +
                            binderGridPanel.getPreferredSize().height
            );

        });
    }


    private void addHeading(String heading, int row) {
        JLabel headingLabel = new JLabel(heading);
        // Content is dynamic; palette is inherited from the form.
        headingLabel.setForeground(lblMyBinders.getForeground());
        headingLabel.setFont(lblMyBinders.getFont().deriveFont(Font.BOLD));
        headingLabel.setBorder(BorderFactory.createEmptyBorder(10, 6, 5, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        gbc.weightx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        binderGridPanel.add(headingLabel, gbc);
    }

    private void addEmptySellerMessage(int row, String search) {
        JLabel message = new JLabel(search.isEmpty()
                ? "No seller binders with available cards yet. Sellers can create a binder and list cards for sale."
                : "No seller binders with available cards match your search.");
        message.setForeground(lblMyBinders.getForeground());
        message.setFont(lblMyBinders.getFont());
        message.setBorder(BorderFactory.createEmptyBorder(14, 8, 18, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        gbc.weightx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        binderGridPanel.add(message, gbc);
    }

    private int addBinderTiles(List<Binder> binders, String q, boolean editing, int startingRow) {
        int shown = 0;
        for (Binder binder : binders) {
            boolean isCatalog = marketplace.isCatalogBinder(binder);
            boolean match = Marketplace.contains(binder.getName(), q) ||
                    Marketplace.contains(binder.getDescription(), q);
            if (!match) for (InventoryItem item : binder.getVisibleItems(editing || isCatalog)) {
                Card card = item.getCard();
                if (Marketplace.contains(card.getName(), q) ||
                        Marketplace.contains(card.getCategory(), q) ||
                        Marketplace.contains(card.getSetName(), q) ||
                        Marketplace.contains(card.getRarity(), q)) { match = true; break; }
            }
            if (!match) continue;
            User owner = isCatalog ? null : marketplace.getOwner(binder);
            int count = binder.getVisibleItems(editing || isCatalog).size();
            int template = Math.max(0, shown % 4);
            String name = binder.getName().toLowerCase(java.util.Locale.ROOT);
            if (name.equals("character cards")) template = 0;
            else if (name.equals("equipment cards")) template = 1;
            else if (name.equals("event cards")) template = 2;
            else if (name.equals("support cards")) template = 3;
            Runnable open = () -> onOpen.accept(binder);
            JPanel tile;
            switch (template) {
                case 1: tile = new BinderTileEquipmentForm(binder,owner,count,editing,open).getPanel(); break;
                case 2: tile = new BinderTileEventForm(binder,owner,count,editing,open).getPanel(); break;
                case 3: tile = new BinderTileSupportForm(binder,owner,count,editing,open).getPanel(); break;
                default: tile = new BinderTileForm(binder,owner,count,editing,open).getPanel(); break;
            }
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = shown % 2; gbc.gridy = startingRow + shown / 2;
            gbc.weightx = 0.5; gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.anchor = GridBagConstraints.NORTH;
            gbc.insets = new Insets(6,6,6,6);
            binderGridPanel.add(tile,gbc);
            shown++;
        }
        return shown;
    }

    // Load and display the Serato Impact logo
    private void setTitleImage() {

        java.net.URL imageURL =
                getClass().getResource("/images/serato-title.png");

        if (imageURL == null) {
            System.out.println("Title image not found!");
            return;
        }

        ImageIcon original = new ImageIcon(imageURL);

        Image scaled = original.getImage().getScaledInstance(
                250,
                100,
                Image.SCALE_SMOOTH
        );

        lblMainTitle.setText("");
        lblMainTitle.setIcon(new ImageIcon(scaled));

        lblMainTitle.setHorizontalAlignment(SwingConstants.CENTER);
        lblMainTitle.setVerticalAlignment(SwingConstants.CENTER);
    }


    public JPanel getMainPanel() {
        return mainPanel;
    }

}
