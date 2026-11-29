import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class SeratoImpactLook {

    // ==========================================
    // SWING FORM COMPONENTS
    // ==========================================

    private JPanel mainPanel;
    private JPanel homePanel;
    private JLabel lblMainTitle;
    private JTextField txtSearch;
    private JLabel lblMyBinders;
    private JLabel lblSellerName;
    private JPanel searchContainer;
    private JPanel binderGridPanel;
    private JScrollPane bindersScrollPane;
    private JPanel homeToolbar;

    private JButton btnCreateBinder;
    private JButton btnNewSeller;
    private JButton btnSwitchSeller;
    private JButton btnToggleMode;

    // ==========================================
    // FIXED BINDER DIMENSIONS
    // Keep these consistent with BinderTileBehavior
    // ==========================================

    private static final int BINDER_WIDTH = 250;
    private static final int BINDER_COVER_HEIGHT = 379;
    private static final int BINDER_TILE_HEIGHT = 440;
    private static final int BINDER_GAP = 25;
    private static final int BINDER_SECTION_HEIGHT = 560;

    // ==========================================
    // SEARCH PLACEHOLDER
    // ==========================================

    private static final String SEARCH_HINT =
            "Search binders or cards...";

    private boolean searchHintShowing = true;

    // ==========================================
    // MARKETPLACE DATA
    // ==========================================

    private final Marketplace marketplace;
    private final Consumer<Binder> onOpen;

    private User seller;
    private boolean sellerMode = true;


    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public SeratoImpactLook(
            Marketplace marketplace,
            Consumer<Binder> onOpen,
            Runnable newBinder,
            Runnable newSeller,
            Runnable switchSeller,
            Runnable toggleMode
    ) {

        this.marketplace = marketplace;
        this.onOpen = onOpen;

        // Check that all required IntelliJ form fields are bound.
        if (mainPanel == null
                || lblMainTitle == null
                || txtSearch == null
                || searchContainer == null
                || lblMyBinders == null
                || lblSellerName == null
                || binderGridPanel == null
                || bindersScrollPane == null
                || homeToolbar == null
                || btnCreateBinder == null
                || btnNewSeller == null
                || btnSwitchSeller == null
                || btnToggleMode == null) {

            throw new IllegalStateException(
                    "SeratoImpactLook.form was not initialized correctly. " +
                            "Check the field bindings, including searchContainer " +
                            "and lblSellerName."
            );
        }

        // Configure the search bar and its placeholder.
        configureSearchField();

        // Arrange the toolbar into left and right button groups.
        configureToolbar();

        // Apply the pink outlined button styling.
        styleButtons();

        // Arrange binder tiles horizontally.
        binderGridPanel.setLayout(
                new BoxLayout(binderGridPanel, BoxLayout.X_AXIS)
        );

        // Binder collection background
        Color binderBackground = new Color(0x4B1532);

        binderGridPanel.setBackground(binderBackground);
        binderGridPanel.setOpaque(true);

// Scroll pane background
        bindersScrollPane.setBackground(binderBackground);

        bindersScrollPane.getViewport().setBackground(
                binderBackground
        );

        bindersScrollPane.getViewport().setOpaque(true);

// Remove white borders
        bindersScrollPane.setBorder(null);
        binderGridPanel.setBorder(null);
        binderGridPanel.setOpaque(false);

        // Display the Serato Impact logo.
        setTitleImage();

        // ==========================================
        // BUTTON ACTIONS
        // ==========================================

        btnCreateBinder.addActionListener(e -> newBinder.run());
        btnNewSeller.addActionListener(e -> newSeller.run());
        btnSwitchSeller.addActionListener(e -> switchSeller.run());
        btnToggleMode.addActionListener(e -> toggleMode.run());

        // ==========================================
        // SEARCH LISTENER
        // ==========================================

        txtSearch.getDocument().addDocumentListener(
                new DocumentListener() {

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
                }
        );

        // ==========================================
        // HORIZONTAL SCROLLING
        // No responsive tile-resizing listener is installed.
        // ==========================================

        bindersScrollPane.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_NEVER
        );

        bindersScrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        bindersScrollPane.getHorizontalScrollBar()
                .setUnitIncrement(25);

        bindersScrollPane.setPreferredSize(
                new Dimension(
                        bindersScrollPane.getPreferredSize().width,
                        BINDER_SECTION_HEIGHT
                )
        );
    }


    // ==========================================
    // SEARCH FIELD CONFIGURATION
    // ==========================================

    private void configureSearchField() {

        Color hintColor = new Color(0xB98AA7);
        Color textColor = new Color(0xF7EAF2);
        Color searchBackground = new Color(0x4A1832);
        Color accent = new Color(0xD49AB9);

        // The search container fills its form row;
        // FlowLayout keeps the actual field centered.
        searchContainer.setLayout(
                new FlowLayout(FlowLayout.CENTER, 0, 0)
        );
        searchContainer.setOpaque(false);

        // Fixed search field width and height.
        Dimension searchSize = new Dimension(650, 46);
        txtSearch.setColumns(35);
        txtSearch.setPreferredSize(searchSize);
        txtSearch.setMinimumSize(new Dimension(280, 46));
        txtSearch.setMaximumSize(searchSize);

        // Initial placeholder.
        txtSearch.setText(SEARCH_HINT);
        searchHintShowing = true;
        txtSearch.setForeground(hintColor);
        txtSearch.setBackground(searchBackground);
        txtSearch.setCaretColor(textColor);
        txtSearch.setOpaque(true);

        txtSearch.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(accent, 1),
                        BorderFactory.createEmptyBorder(10, 14, 10, 14)
                )
        );

        // Clear the hint only when the user starts typing,
        // deleting, or pasting text.
        txtSearch.addKeyListener(new KeyAdapter() {

            @Override
            public void keyPressed(KeyEvent e) {

                boolean printable =
                        e.getKeyChar() != KeyEvent.CHAR_UNDEFINED
                                && !Character.isISOControl(e.getKeyChar())
                                && !e.isControlDown()
                                && !e.isAltDown();

                boolean editingKey =
                        e.getKeyCode() == KeyEvent.VK_BACK_SPACE
                                || e.getKeyCode() == KeyEvent.VK_DELETE
                                || (e.isControlDown()
                                && e.getKeyCode() == KeyEvent.VK_V);

                if (searchHintShowing && (printable || editingKey)) {
                    searchHintShowing = false;
                    txtSearch.setText("");
                    txtSearch.setForeground(textColor);
                }
            }
        });

        // Restore the placeholder when the user leaves an empty field.
        txtSearch.addFocusListener(new FocusAdapter() {

            @Override
            public void focusLost(FocusEvent e) {

                if (txtSearch.getText().trim().isEmpty()) {
                    searchHintShowing = true;
                    txtSearch.setText(SEARCH_HINT);
                    txtSearch.setForeground(hintColor);
                }
            }
        });
    }


    // ==========================================
    // TOOLBAR CONFIGURATION
    // Left: New Binder / Seller
    // Right: Switch Seller / Buyer View
    // ==========================================

    private void configureToolbar() {

        JPanel leftGroup = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0)
        );

        JPanel rightGroup = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );

        leftGroup.setOpaque(false);
        rightGroup.setOpaque(false);
        homeToolbar.setOpaque(false);

        leftGroup.add(btnCreateBinder);
        leftGroup.add(btnNewSeller);

        rightGroup.add(btnSwitchSeller);
        rightGroup.add(btnToggleMode);

        homeToolbar.removeAll();
        homeToolbar.setLayout(new BorderLayout());
        homeToolbar.add(leftGroup, BorderLayout.WEST);
        homeToolbar.add(rightGroup, BorderLayout.EAST);

        homeToolbar.revalidate();
        homeToolbar.repaint();
    }


    // ==========================================
    // BUTTON STYLING
    // ==========================================

    private void styleButtons() {

        Color accent = new Color(0xD49AB9);

        JButton[] buttons = {
                btnCreateBinder,
                btnNewSeller,
                btnSwitchSeller,
                btnToggleMode
        };

        for (JButton button : buttons) {

            button.setForeground(accent);
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorderPainted(true);

            button.setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(
                                    accent, 1, true
                            ),
                            BorderFactory.createEmptyBorder(
                                    8, 18, 8, 18
                            )
                    )
            );

            button.setFocusPainted(false);
            button.setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );
        }
    }


    // ==========================================
    // SHOW MARKETPLACE
    // ==========================================

    public void show(User seller, boolean sellerMode) {

        this.seller = seller;
        this.sellerMode = sellerMode;

        refresh();
    }


    // ==========================================
    // REFRESH BINDERS
    // ==========================================

    public void refresh() {

        if (seller == null) {
            return;
        }

        binderGridPanel.removeAll();

        // Never search for the placeholder text.
        String q = searchHintShowing
                ? ""
                : txtSearch.getText().trim().toLowerCase(Locale.ROOT);

        List<Binder> binders = sellerMode
                ? marketplace.bindersFor(seller)
                : marketplace.publicBinders();

        int shown = 0;

        for (Binder binder : binders) {

            boolean match =
                    Marketplace.contains(binder.getName(), q)
                            || Marketplace.contains(binder.getDescription(), q);

            if (!match) {

                for (InventoryItem item : binder.getVisibleItems(sellerMode)) {

                    Card card = item.getCard();

                    if (Marketplace.contains(card.getName(), q)
                            || Marketplace.contains(card.getCategory(), q)
                            || Marketplace.contains(card.getSetName(), q)
                            || Marketplace.contains(card.getRarity(), q)) {

                        match = true;
                        break;
                    }
                }
            }

            if (!match) {
                continue;
            }

            User owner = marketplace.getOwner(binder);
            int count = binder.getVisibleItems(sellerMode).size();

            // Select one of the four binder templates.
            int template = marketplace.getBinders().indexOf(binder) % 4;
            String name = binder.getName().toLowerCase(Locale.ROOT);

            if (name.equals("character cards")) {
                template = 0;
            } else if (name.equals("equipment cards")) {
                template = 1;
            } else if (name.equals("event cards")) {
                template = 2;
            } else if (name.equals("support cards")) {
                template = 3;
            }

            Runnable open = () -> onOpen.accept(binder);

            JPanel tilePanel;

            switch (template) {

                case 1:
                    tilePanel = new BinderTileEquipmentForm(
                            binder, owner, count, sellerMode, open
                    ).getPanel();
                    break;

                case 2:
                    tilePanel = new BinderTileEventForm(
                            binder, owner, count, sellerMode, open
                    ).getPanel();
                    break;

                case 3:
                    tilePanel = new BinderTileSupportForm(
                            binder, owner, count, sellerMode, open
                    ).getPanel();
                    break;

                default:
                    tilePanel = new BinderTileForm(
                            binder, owner, count, sellerMode, open
                    ).getPanel();
                    break;
            }

            // Fixed tile dimensions. These are not recalculated
            // when the window or viewport is resized.
            Dimension tileSize = new Dimension(
                    BINDER_WIDTH,
                    BINDER_TILE_HEIGHT
            );

            tilePanel.setPreferredSize(tileSize);
            tilePanel.setMinimumSize(tileSize);
            tilePanel.setMaximumSize(tileSize);
            tilePanel.setAlignmentY(Component.TOP_ALIGNMENT);

            if (shown > 0) {
                binderGridPanel.add(
                        Box.createHorizontalStrut(BINDER_GAP)
                );
            }

            binderGridPanel.add(tilePanel);
            shown++;
        }

        // ==========================================
        // UPDATE TWO-LINE HEADING
        // ==========================================

        if (sellerMode) {
            lblMyBinders.setText("My Binders");
            lblSellerName.setText(seller.getDisplayName());
        } else {
            lblMyBinders.setText("Public Binders");
            lblSellerName.setText("Buyer View");
        }

        if (shown == 0) {
            lblSellerName.setText(
                    sellerMode
                            ? seller.getDisplayName() + " — No matching binders"
                            : "No matching public binders"
            );
        }

        // ==========================================
        // UPDATE BUTTONS ACCORDING TO MODE
        // ==========================================

        btnToggleMode.setText(
                sellerMode ? "Buyer View" : "Seller View"
        );

        btnCreateBinder.setVisible(sellerMode);
        btnNewSeller.setVisible(sellerMode);
        btnSwitchSeller.setVisible(sellerMode);

        // ==========================================
        // REFRESH CONTAINERS
        // ==========================================

        binderGridPanel.revalidate();
        binderGridPanel.repaint();

        bindersScrollPane.revalidate();
        bindersScrollPane.repaint();

        homeToolbar.revalidate();
        homeToolbar.repaint();
    }


    // ==========================================
    // LOGO IMAGE
    // ==========================================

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


    // ==========================================
    // GET MAIN PANEL
    // ==========================================

    public JPanel getMainPanel() {
        return mainPanel;
    }
}
