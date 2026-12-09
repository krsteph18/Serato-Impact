
import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.math.BigDecimal;
import java.io.IOException;
import java.util.Objects;

public final class CardEditorForm {

    // ==========================================
    // EXISTING FORM COMPONENTS
    // ==========================================

    private JPanel mainPanel;

    private JTextField txtName, txtSet, txtRarity,
            txtQuantity, txtPrice, txtImagePath;

    private JComboBox<String> cmbCategory;
    private JComboBox<String> cmbCondition;

    private JCheckBox chkForSale;
    private JButton btnBrowseImage;

    private final String referenceCategory;
    private final InventoryItem existing;


    // ==========================================
    // COLOR PALETTE
    // ==========================================

    private static final Color PLUM = new Color(0x44142C);
    private static final Color DARK_PLUM = new Color(0x351022);
    private static final Color LIGHT_PLUM = new Color(0x58213B);

    private static final Color TEXT_WHITE = new Color(0xE4E4EC);
    private static final Color MUTED_PINK = new Color(0xD5ABC4);
    private static final Color INPUT_PINK = new Color(0xF4DCE8);
    private static final Color BUTTON_PINK = new Color(0xDCA4C1);
    private static final Color BORDER_PINK = new Color(0x88516D);

    private static final Font LABEL_FONT =
            new Font("SansSerif", Font.PLAIN, 13);

    private static final Font INPUT_FONT =
            new Font("SansSerif", Font.PLAIN, 13);

    private static final Font SECTION_FONT =
            new Font("SansSerif", Font.BOLD, 13);

    private static final Font HEADER_FONT =
            new Font("SansSerif", Font.BOLD, 21);


    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public CardEditorForm(InventoryItem existing) {
        this(existing, null);
    }

    private CardEditorForm(
            InventoryItem existing,
            String referenceCategory
    ) {

        requireForm();

        this.existing = existing;
        this.referenceCategory = referenceCategory;

        // Populate categories
        if (cmbCategory.getItemCount() == 0) {
            for (String category : Marketplace.CATALOG_CATEGORIES) {
                cmbCategory.addItem(category);
            }
        }

        // Browse image button
        btnBrowseImage.addActionListener(e -> {

            JFileChooser chooser = new JFileChooser();

            chooser.setDialogTitle(
                    "Choose card image (JPEG or PNG)"
            );

            chooser.setFileFilter(
                    new javax.swing.filechooser.FileNameExtensionFilter(
                            "Images (*.jpg, *.jpeg, *.png)",
                            "jpg", "jpeg", "png"
                    )
            );

            if (chooser.showOpenDialog(mainPanel)
                    == JFileChooser.APPROVE_OPTION) {

                txtImagePath.setText(
                        chooser.getSelectedFile().getAbsolutePath()
                );
            }
        });

        // Populate existing card information
        if (existing != null) {

            Card c = existing.getCard();

            txtName.setText(c.getName());
            cmbCategory.setSelectedItem(c.getCategory());
            txtSet.setText(c.getSetName());
            txtRarity.setText(c.getRarity());
            txtImagePath.setText(c.getImagePath());

            cmbCondition.setSelectedItem(
                    existing.getCondition()
            );

            txtQuantity.setText(
                    String.valueOf(existing.getQuantity())
            );

            txtPrice.setText(
                    existing.getListing().getPrice().toPlainString()
            );

            chkForSale.setSelected(
                    existing.getListing().isForSale()
            );

        } else {

            txtQuantity.setText("1");
            txtPrice.setText("0");
            chkForSale.setSelected(false);
        }

        // Reference card configuration
        if (referenceCategory != null) {
            configureReferenceForm();
        }

        // Construct new layout
        buildEditorLayout();
    }


    // ==========================================
    // REFERENCE CARD CONFIGURATION
    // ==========================================

    private void configureReferenceForm() {

        cmbCategory.removeAllItems();
        cmbCategory.addItem(referenceCategory);
        cmbCategory.setSelectedItem(referenceCategory);
        cmbCategory.setEnabled(false);

        txtQuantity.setText("0");
        txtPrice.setText("0");

        chkForSale.setSelected(false);
    }


    // ==========================================
    // BUILD GUI LAYOUT
    // ==========================================

    private void buildEditorLayout() {

        mainPanel.removeAll();

        mainPanel.setLayout(new GridBagLayout());
        mainPanel.setBackground(PLUM);

        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(
                        22, 26, 22, 26
                )
        );

        // Style components
        styleTextField(txtName);
        styleTextField(txtSet);
        styleTextField(txtRarity);
        styleTextField(txtQuantity);
        styleTextField(txtPrice);
        styleTextField(txtImagePath);

        styleComboBox(cmbCategory);
        styleComboBox(cmbCondition);

        styleButton(btnBrowseImage);
        styleCheckBox(chkForSale);

        // Main title
        JLabel title = new JLabel(
                referenceCategory == null
                        ? (existing == null
                        ? "Add New Card"
                        : "Edit Card")
                        : (existing == null
                        ? "Add Reference Card"
                        : "Edit Reference Card")
        );

        title.setFont(HEADER_FONT);
        title.setForeground(TEXT_WHITE);

        addComponent(
                title, 0, 0, 2, 1,
                GridBagConstraints.HORIZONTAL,
                0, 0, new Insets(0, 0, 4, 0)
        );

        // Subtitle
        JLabel subtitle = new JLabel(
                referenceCategory == null
                        ? "Manage your card information and inventory."
                        : "Add a card to the reference catalog."
        );

        subtitle.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );

        subtitle.setForeground(MUTED_PINK);

        addComponent(
                subtitle, 0, 1, 2, 1,
                GridBagConstraints.HORIZONTAL,
                0, 0, new Insets(0, 0, 22, 0)
        );

        int row = 2;

        // CARD INFORMATION
        row = addSection("CARD INFORMATION", row);

        row = addRow("Card name *", txtName, row);
        row = addRow("Category", cmbCategory, row);
        row = addRow("Set / Collection", txtSet, row);
        row = addRow("Rarity", txtRarity, row);

        // CARD IMAGE
        row = addSection("CARD IMAGE", row);

        txtImagePath.setColumns(22);

        JPanel imagePanel = new JPanel(
                new BorderLayout(8, 0)
        );

        imagePanel.setOpaque(false);

        imagePanel.add(
                txtImagePath,
                BorderLayout.CENTER
        );

        imagePanel.add(
                btnBrowseImage,
                BorderLayout.EAST
        );

        row = addRow("Image file", imagePanel, row);

        // INVENTORY AND PRICING
        if (referenceCategory == null) {

            row = addSection("INVENTORY & PRICING", row);

            row = addRow("Condition", cmbCondition, row);

            JPanel inventoryPanel = new JPanel(
                    new GridLayout(1, 2, 12, 0)
            );

            inventoryPanel.setOpaque(false);

            inventoryPanel.add(
                    createMiniField("Quantity", txtQuantity)
            );

            inventoryPanel.add(
                    createMiniField("Price (PHP)", txtPrice)
            );

            addComponent(
                    inventoryPanel,
                    0, row, 2, 1,
                    GridBagConstraints.HORIZONTAL,
                    1, 0,
                    new Insets(5, 0, 12, 0)
            );

            row++;

            JPanel salePanel = new JPanel(
                    new FlowLayout(FlowLayout.LEFT, 8, 7)
            );

            salePanel.setBackground(LIGHT_PLUM);

            salePanel.setBorder(
                    BorderFactory.createEmptyBorder(
                            2, 5, 2, 5
                    )
            );

            salePanel.add(chkForSale);

            addComponent(
                    salePanel,
                    0, row, 2, 1,
                    GridBagConstraints.HORIZONTAL,
                    1, 0,
                    new Insets(7, 0, 8, 0)
            );

            row++;
        }

        // FOOTER HELPER TEXT
        JLabel footer = new JLabel(
                referenceCategory == null
                        ? "* Required fields. Check your card details before saving."
                        : "Reference card - Not for sale."
        );

        footer.setFont(
                new Font("SansSerif", Font.ITALIC, 11)
        );

        footer.setForeground(MUTED_PINK);

        addComponent(
                footer,
                0, row, 2, 1,
                GridBagConstraints.HORIZONTAL,
                1, 0,
                new Insets(14, 0, 0, 0)
        );

        // Let the layout calculate its natural height.
        // The dialog's scroll pane handles overflow.
        mainPanel.setPreferredSize(null);
        mainPanel.setMinimumSize(new Dimension(0, 0));

        mainPanel.revalidate();
        mainPanel.repaint();
    }


    // ==========================================
    // SECTION HEADERS
    // ==========================================

    private int addSection(String text, int row) {

        JLabel section = new JLabel(text);

        section.setFont(SECTION_FONT);
        section.setForeground(BUTTON_PINK);

        Border bottomBorder =
                BorderFactory.createMatteBorder(
                        0, 0, 1, 0, BORDER_PINK
                );

        section.setBorder(
                BorderFactory.createCompoundBorder(
                        bottomBorder,
                        BorderFactory.createEmptyBorder(
                                0, 0, 7, 0
                        )
                )
        );

        addComponent(
                section,
                0, row, 2, 1,
                GridBagConstraints.HORIZONTAL,
                1, 0,
                new Insets(12, 0, 8, 0)
        );

        return row + 1;
    }


    // ==========================================
    // FORM ROW
    // ==========================================

    private int addRow(
            String labelText,
            JComponent input,
            int row
    ) {

        JLabel label = new JLabel(labelText);

        label.setFont(LABEL_FONT);
        label.setForeground(TEXT_WHITE);

        label.setPreferredSize(
                new Dimension(125, 30)
        );

        addComponent(
                label,
                0, row, 1, 1,
                GridBagConstraints.HORIZONTAL,
                0, 0,
                new Insets(5, 0, 5, 12)
        );

        addComponent(
                input,
                1, row, 1, 1,
                GridBagConstraints.HORIZONTAL,
                1, 0,
                new Insets(5, 0, 5, 0)
        );

        return row + 1;
    }


    // ==========================================
    // GRIDBAG COMPONENT HELPER
    // ==========================================

    private void addComponent(
            Component component,
            int x,
            int y,
            int width,
            int height,
            int fill,
            double weightX,
            double weightY,
            Insets insets
    ) {

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = x;
        gbc.gridy = y;

        gbc.gridwidth = width;
        gbc.gridheight = height;

        gbc.fill = fill;

        gbc.weightx = weightX;
        gbc.weighty = weightY;

        gbc.anchor = GridBagConstraints.WEST;

        gbc.insets = insets;

        mainPanel.add(component, gbc);
    }


    // ==========================================
    // MINI FIELD PANEL
    // ==========================================

    private JPanel createMiniField(
            String labelText,
            JComponent input
    ) {

        JPanel panel = new JPanel(
                new BorderLayout(0, 5)
        );

        panel.setOpaque(false);

        JLabel label = new JLabel(labelText);

        label.setFont(LABEL_FONT);
        label.setForeground(TEXT_WHITE);

        panel.add(label, BorderLayout.NORTH);
        panel.add(input, BorderLayout.CENTER);

        return panel;
    }


    // ==========================================
    // TEXT FIELD STYLING
    // ==========================================

    private void styleTextField(JTextField field) {

        field.setFont(INPUT_FONT);

        field.setForeground(PLUM);
        field.setBackground(INPUT_PINK);

        field.setCaretColor(PLUM);

        field.setOpaque(true);

        field.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                BORDER_PINK, 1
                        ),
                        BorderFactory.createEmptyBorder(
                                7, 10, 7, 10
                        )
                )
        );

        field.setPreferredSize(
                new Dimension(180, 36)
        );

        field.setMinimumSize(
                new Dimension(100, 36)
        );

        field.setSelectionColor(BUTTON_PINK);
    }


    // ==========================================
    // COMBO BOX STYLING
    // ==========================================

    private void styleComboBox(JComboBox<String> combo) {

        combo.setFont(INPUT_FONT);

        combo.setForeground(PLUM);
        combo.setBackground(INPUT_PINK);

        combo.setOpaque(true);

        combo.setBorder(
                BorderFactory.createLineBorder(
                        BORDER_PINK, 1
                )
        );

        combo.setPreferredSize(
                new Dimension(180, 36)
        );

        combo.setRenderer(new DefaultListCellRenderer() {

            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean isSelected,
                    boolean cellHasFocus
            ) {

                JLabel label = (JLabel)
                        super.getListCellRendererComponent(
                                list,
                                value,
                                index,
                                isSelected,
                                cellHasFocus
                        );

                label.setFont(INPUT_FONT);
                label.setForeground(PLUM);

                label.setBackground(
                        isSelected ? BUTTON_PINK : INPUT_PINK
                );

                label.setBorder(
                        BorderFactory.createEmptyBorder(
                                5, 8, 5, 8
                        )
                );

                return label;
            }
        });
    }


    // ==========================================
    // BROWSE BUTTON STYLING
    // ==========================================

    private void styleButton(JButton button) {

        button.setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );

        button.setForeground(PLUM);
        button.setBackground(BUTTON_PINK);

        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(false);

        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                BORDER_PINK, 1
                        ),
                        BorderFactory.createEmptyBorder(
                                7, 13, 7, 13
                        )
                )
        );
    }


    // ==========================================
    // CHECKBOX STYLING
    // ==========================================

    private void styleCheckBox(JCheckBox checkBox) {

        checkBox.setFont(LABEL_FONT);

        checkBox.setForeground(TEXT_WHITE);
        checkBox.setBackground(LIGHT_PLUM);

        checkBox.setOpaque(false);
        checkBox.setFocusPainted(false);

        checkBox.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );
    }


    // ==========================================
    // CUSTOM DIALOG BUTTON STYLING
    // ==========================================

    private static void styleDialogButton(
            JButton button,
            boolean primary
    ) {

        button.setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );

        button.setForeground(
                primary ? PLUM : TEXT_WHITE
        );

        button.setBackground(
                primary ? BUTTON_PINK : LIGHT_PLUM
        );

        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(false);

        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                primary ? BUTTON_PINK : BORDER_PINK,
                                1
                        ),
                        BorderFactory.createEmptyBorder(
                                9, 20, 9, 20
                        )
                )
        );
    }


    // ==========================================
    // SHOW INVENTORY EDITOR
    // ==========================================

    public static CardEditorForm show(
            Component parent,
            InventoryItem existing
    ) {

        return showEditor(
                parent,
                new CardEditorForm(existing),
                existing == null
                        ? "Add Card to Binder"
                        : "Edit Card"
        );
    }


    // ==========================================
    // SHOW REFERENCE EDITOR
    // ==========================================

    public static CardEditorForm showReference(
            Component parent,
            InventoryItem existing,
            String category
    ) {

        if (!Marketplace.CATALOG_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException(
                    "Invalid reference category."
            );
        }

        return showEditor(
                parent,
                new CardEditorForm(existing, category),
                existing == null
                        ? "Add Reference Card"
                        : "Edit Reference Card"
        );
    }


    // ==========================================
    // CUSTOM DIALOG
    // ==========================================

    private static CardEditorForm showEditor(
            Component parent,
            CardEditorForm form,
            String title
    ) {

        Window owner = parent == null
                ? null
                : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                title,
                Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setUndecorated(true);

        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        // MAIN WINDOW
        JPanel root = new JPanel(new BorderLayout());

        root.setBackground(PLUM);

        root.setBorder(
                BorderFactory.createLineBorder(
                        BORDER_PINK, 1
                )
        );


        // HEADER
        JPanel header = new JPanel(new BorderLayout());

        header.setBackground(DARK_PLUM);

        header.setBorder(
                BorderFactory.createEmptyBorder(
                        12, 22, 12, 16
                )
        );

        JPanel headerText = new JPanel(
                new GridLayout(2, 1, 0, 3)
        );

        headerText.setOpaque(false);

        JLabel brand = new JLabel(
                "SERATO IMPACT / MARKETPLACE"
        );

        brand.setFont(
                new Font("SansSerif", Font.BOLD, 10)
        );

        brand.setForeground(MUTED_PINK);

        JLabel heading = new JLabel(title);

        heading.setFont(
                new Font("SansSerif", Font.BOLD, 21)
        );

        heading.setForeground(TEXT_WHITE);

        headerText.add(brand);
        headerText.add(heading);


        // CLOSE BUTTON
        JButton closeButton = new JButton("×");

        closeButton.setFont(
                new Font("SansSerif", Font.PLAIN, 24)
        );

        closeButton.setForeground(TEXT_WHITE);
        closeButton.setBackground(DARK_PLUM);

        closeButton.setFocusPainted(false);
        closeButton.setContentAreaFilled(false);

        closeButton.setBorder(
                BorderFactory.createLineBorder(
                        BORDER_PINK, 1
                )
        );

        closeButton.setPreferredSize(
                new Dimension(42, 42)
        );

        closeButton.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        closeButton.addActionListener(
                e -> dialog.dispose()
        );

        header.add(headerText, BorderLayout.CENTER);
        header.add(closeButton, BorderLayout.EAST);


        // SCROLLABLE FORM
        JScrollPane scroll = new JScrollPane(
                form.mainPanel
        );

        scroll.setBorder(
                BorderFactory.createMatteBorder(
                        1, 0, 1, 0, BORDER_PINK
                )
        );

        scroll.setBackground(PLUM);

        scroll.getViewport().setBackground(PLUM);
        scroll.getViewport().setOpaque(true);

        scroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        scroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        scroll.getVerticalScrollBar().setUnitIncrement(18);

        scroll.getVerticalScrollBar().setPreferredSize(
                new Dimension(10, 0)
        );


        // FOOTER
        JPanel footer = new JPanel(new BorderLayout());

        footer.setBackground(PLUM);

        footer.setBorder(
                BorderFactory.createEmptyBorder(
                        12, 20, 12, 20
                )
        );

        JLabel errorLabel = new JLabel(" ");

        errorLabel.setForeground(
                new Color(0xF0A4BD)
        );

        errorLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );


        // FOOTER BUTTONS
        JPanel buttons = new JPanel(
                new FlowLayout(
                        FlowLayout.RIGHT, 10, 0
                )
        );

        buttons.setOpaque(false);

        JButton saveButton = new JButton("Save Card");
        JButton cancelButton = new JButton("Cancel");

        styleDialogButton(saveButton, true);
        styleDialogButton(cancelButton, false);

        cancelButton.setForeground(PLUM);

        buttons.add(saveButton);
        buttons.add(cancelButton);

        footer.add(errorLabel, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);


        // BUTTON ACTIONS
        CardEditorForm[] result = {null};

        saveButton.addActionListener(e -> {

            try {

                form.validateFields();

                result[0] = form;

                dialog.dispose();

            } catch (IllegalArgumentException ex) {

                errorLabel.setText(ex.getMessage());
            }
        });

        cancelButton.addActionListener(
                e -> dialog.dispose()
        );


        // ESCAPE KEY CANCELS DIALOG
        root.registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );


        // ASSEMBLE WINDOW
        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);

        // Dialog dimensions
        dialog.setMinimumSize(
                new Dimension(680, 560)
        );

        dialog.setSize(
                new Dimension(820, 760)
        );

        dialog.setLocationRelativeTo(parent);

        dialog.setVisible(true);

        return result[0];
    }


    // ==========================================
    // VALIDATION
    // ==========================================

    private void validateFields() {

        if (getName().isEmpty()) {

            throw new IllegalArgumentException(
                    "Card name is required."
            );
        }

        if (cmbCategory.getSelectedItem() == null
                || getCategory().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Please select a card category."
            );
        }

        if (referenceCategory == null) {

            try {

                int qty = getQuantity();
                BigDecimal price = getPrice();

                if (qty < 0) {

                    throw new IllegalArgumentException(
                            "Quantity cannot be negative."
                    );
                }

                if (price.signum() < 0) {

                    throw new IllegalArgumentException(
                            "Price cannot be negative."
                    );
                }

                if (chkForSale.isSelected()
                        && (qty < 1 || price.signum() <= 0)) {

                    throw new IllegalArgumentException(
                            "For-sale cards need positive stock and price."
                    );
                }

            } catch (NumberFormatException e) {

                throw new IllegalArgumentException(
                        "Quantity must be an integer, and price must be a number."
                );
            }
        }

        String path = txtImagePath.getText().trim();

        if (!path.isEmpty()
                && !unchangedPath(path)
                && !java.nio.file.Files.isRegularFile(
                java.nio.file.Path.of(path)
        )) {

            throw new IllegalArgumentException(
                    "Image file does not exist. Select an existing JPG or PNG."
            );
        }
    }


    // ==========================================
    // IMAGE PATH
    // ==========================================

    private boolean unchangedPath(String path) {

        return existing != null
                && Objects.equals(
                path,
                existing.getCard().getImagePath()
        );
    }


    // ==========================================
    // BUILD CARD
    // ==========================================

    private Card buildCard(String path) {

        return new CardBuilder()
                .name(getName())
                .category(getCategory())
                .setName(txtSet.getText().trim())
                .rarity(txtRarity.getText().trim())
                .imagePath(path)
                .build();
    }


    // ==========================================
    // CREATE REFERENCE CARD
    // ==========================================

    public Card createReferenceCard() throws IOException {

        if (referenceCategory == null) {

            throw new IllegalStateException(
                    "Not a reference editor."
            );
        }

        validateFields();

        String path = txtImagePath.getText().trim();

        return buildCard(
                unchangedPath(path)
                        ? path
                        : CardImage.importImage(path)
        );
    }


    // ==========================================
    // CREATE INVENTORY ITEM
    // ==========================================

    public InventoryItem createItem() throws IOException {

        if (referenceCategory != null) {

            throw new IllegalStateException(
                    "Reference cards are not inventory."
            );
        }

        Card card = buildCard(
                CardImage.importImage(txtImagePath.getText())
        );

        return new InventoryItemBuilder()
                .card(card)
                .condition(
                        String.valueOf(
                                cmbCondition.getSelectedItem()
                        )
                )
                .quantity(getQuantity())
                .price(getPrice())
                .forSale(chkForSale.isSelected())
                .build();
    }


    // ==========================================
    // UPDATE INVENTORY ITEM
    // ==========================================

    public void updateItem(InventoryItem item) throws IOException {

        if (referenceCategory != null) {

            throw new IllegalStateException(
                    "Reference cards are not inventory."
            );
        }

        String path = txtImagePath.getText().trim();

        if (!Objects.equals(
                path,
                item.getCard().getImagePath()
        )) {

            path = CardImage.importImage(path);
        }

        item.getCard().update(
                getName(),
                getCategory(),
                txtSet.getText().trim(),
                txtRarity.getText().trim(),
                path
        );

        item.update(
                String.valueOf(cmbCondition.getSelectedItem()),
                getQuantity(),
                getPrice(),
                chkForSale.isSelected()
        );
    }


    // ==========================================
    // GETTERS
    // ==========================================

    private String getName() {
        return txtName.getText().trim();
    }

    private String getCategory() {
        return String.valueOf(
                cmbCategory.getSelectedItem()
        );
    }

    private int getQuantity() {
        return Integer.parseInt(
                txtQuantity.getText().trim()
        );
    }

    private BigDecimal getPrice() {
        return new BigDecimal(
                txtPrice.getText().trim()
        );
    }


    // ==========================================
    // FORM INITIALIZATION CHECK
    // ==========================================

    private void requireForm() {

        if (mainPanel == null
                || txtName == null
                || cmbCategory == null
                || txtSet == null
                || txtRarity == null
                || txtQuantity == null
                || txtPrice == null
                || txtImagePath == null
                || cmbCondition == null
                || chkForSale == null
                || btnBrowseImage == null) {

            throw new IllegalStateException(
                    "CardEditorForm.form was not initialized. "
                            + "Build with IntelliJ Swing UI Designer "
                            + "(binary class files)."
            );
        }
    }
}
