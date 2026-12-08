import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.io.IOException;
import java.util.Objects;

public final class CardEditorForm {
    private JPanel mainPanel;
    private JTextField txtName, txtSet, txtRarity,
            txtQuantity, txtPrice, txtImagePath;
    private JComboBox<String> cmbCategory;
    private JComboBox<String> cmbCondition;
    private JCheckBox chkForSale;
    private JButton btnBrowseImage;
    private final String referenceCategory;
    private final InventoryItem existing;

    public CardEditorForm(InventoryItem existing) {
        this(existing, null);
    }

    private CardEditorForm(InventoryItem existing, String referenceCategory) {
        requireForm();
        this.existing = existing;
        this.referenceCategory = referenceCategory;
        if (cmbCategory.getItemCount() == 0) {
            for (String category : Marketplace.CATALOG_CATEGORIES) cmbCategory.addItem(category);
        }
        btnBrowseImage.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Choose card image (JPEG or PNG)");
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                    "Images (*.jpg, *.jpeg, *.png)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(mainPanel) == JFileChooser.APPROVE_OPTION) {
                txtImagePath.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        if (existing != null) {
            Card c = existing.getCard();
            txtName.setText(c.getName());
            cmbCategory.setSelectedItem(c.getCategory());
            txtSet.setText(c.getSetName());
            txtRarity.setText(c.getRarity());
            txtImagePath.setText(c.getImagePath());
            cmbCondition.setSelectedItem(existing.getCondition());
            txtQuantity.setText(String.valueOf(existing.getQuantity()));
            txtPrice.setText(existing.getListing().getPrice().toPlainString());
            chkForSale.setSelected(existing.getListing().isForSale());
        } else {
            txtQuantity.setText("1");
            txtPrice.setText("0");
            chkForSale.setSelected(false);
        }
        if (referenceCategory != null) configureReferenceForm();
    }

    // Reuse the existing bound inputs from CardEditorForm.form. The reference
    // layout excludes all inventory-only inputs, without changing the seller form.
    private void configureReferenceForm() {
        cmbCategory.removeAllItems();
        cmbCategory.addItem(referenceCategory);
        cmbCategory.setEnabled(false);
        txtQuantity.setText("0");
        txtPrice.setText("0");
        chkForSale.setSelected(false);
        mainPanel.removeAll();
        mainPanel.setLayout(new GridBagLayout());
        mainPanel.setBackground(new Color(0x44142C));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        mainPanel.setPreferredSize(null);
        mainPanel.setMinimumSize(null);
        referenceRow(0, "Card name *", txtName);
        referenceRow(1, "Category", cmbCategory);
        referenceRow(2, "Set / Collection", txtSet);
        referenceRow(3, "Rarity", txtRarity);
        referenceRow(4, "Card image", txtImagePath);
        referenceRow(5, "Select image", btnBrowseImage);
        GridBagConstraints note = new GridBagConstraints();
        note.gridx = 0; note.gridy = 6; note.gridwidth = 2;
        note.anchor = GridBagConstraints.WEST;
        note.insets = new Insets(10, 0, 0, 0);
        JLabel message = new JLabel("Reference card - not for sale.");
        message.setForeground(new Color(0xD5ABC4));
        mainPanel.add(message, note);
    }

    private void referenceRow(int row, String title, JComponent input) {
        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0; label.gridy = row;
        label.anchor = GridBagConstraints.WEST;
        label.insets = new Insets(5, 0, 5, 14);
        JLabel text = new JLabel(title);
        text.setForeground(new Color(0xE4E4EC));
        mainPanel.add(text, label);
        GridBagConstraints field = new GridBagConstraints();
        field.gridx = 1; field.gridy = row; field.weightx = 1;
        field.fill = GridBagConstraints.HORIZONTAL;
        field.insets = new Insets(5, 0, 5, 0);
        if (input instanceof JTextField) ((JTextField) input).setColumns(25);
        mainPanel.add(input, field);
    }

    public static CardEditorForm show(Component parent, InventoryItem existing) {
        return showEditor(parent, new CardEditorForm(existing),
                existing == null ? "Add Card to Binder" : "Edit Card");
    }

    public static CardEditorForm showReference(Component parent, InventoryItem existing, String category) {
        if (!Marketplace.CATALOG_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Invalid reference category.");
        }
        return showEditor(parent, new CardEditorForm(existing, category),
                existing == null ? "Add Reference Card" : "Edit Reference Card");
    }

    private static CardEditorForm showEditor(Component parent, CardEditorForm form, String title) {
        JScrollPane scroll = new JScrollPane(form.mainPanel);
        for (;;) {
            int choice = JOptionPane.showConfirmDialog(parent, scroll, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return null;
            try {
                form.validateFields();
                return form;
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(parent, ex.getMessage(),
                        "Check card details", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void validateFields() {
        if (getName().isEmpty()) throw new IllegalArgumentException("Card name is required.");
        if (cmbCategory.getSelectedItem() == null || getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Please select a card category.");
        }
        if (referenceCategory == null) {
            try {
                int qty = getQuantity();
                BigDecimal price = getPrice();
                if (qty < 0) throw new IllegalArgumentException("Quantity cannot be negative.");
                if (price.signum() < 0) throw new IllegalArgumentException("Price cannot be negative.");
                if (chkForSale.isSelected() && (qty < 1 || price.signum() <= 0)) {
                    throw new IllegalArgumentException("For-sale cards need positive stock and price.");
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Quantity must be an integer, and price must be a number.");
            }
        }
        String path = txtImagePath.getText().trim();
        if (!path.isEmpty() && !unchangedPath(path) &&
                !java.nio.file.Files.isRegularFile(java.nio.file.Path.of(path))) {
            throw new IllegalArgumentException("Image file does not exist. Select an existing JPG or PNG.");
        }
    }

    private boolean unchangedPath(String path) {
        return existing != null && Objects.equals(path, existing.getCard().getImagePath());
    }

    private Card buildCard(String path) {
        return new CardBuilder().name(getName()).category(getCategory())
                .setName(txtSet.getText().trim()).rarity(txtRarity.getText().trim())
                .imagePath(path).build();
    }

    public Card createReferenceCard() throws IOException {
        if (referenceCategory == null) throw new IllegalStateException("Not a reference editor.");
        validateFields();
        String path = txtImagePath.getText().trim();
        return buildCard(unchangedPath(path) ? path : CardImage.importImage(path));
    }

    public InventoryItem createItem() throws IOException {
        if (referenceCategory != null) throw new IllegalStateException("Reference cards are not inventory.");
        Card card = buildCard(CardImage.importImage(txtImagePath.getText()));
        return new InventoryItemBuilder().card(card)
                .condition(String.valueOf(cmbCondition.getSelectedItem()))
                .quantity(getQuantity()).price(getPrice())
                .forSale(chkForSale.isSelected()).build();
    }

    public void updateItem(InventoryItem item) throws IOException {
        if (referenceCategory != null) throw new IllegalStateException("Reference cards are not inventory.");
        String path = txtImagePath.getText().trim();
        if (!Objects.equals(path, item.getCard().getImagePath())) path = CardImage.importImage(path);
        item.getCard().update(getName(), getCategory(), txtSet.getText().trim(),
                txtRarity.getText().trim(), path);
        item.update(String.valueOf(cmbCondition.getSelectedItem()), getQuantity(),
                getPrice(), chkForSale.isSelected());
    }

    private String getName() { return txtName.getText().trim(); }
    private String getCategory() { return String.valueOf(cmbCategory.getSelectedItem()); }
    private int getQuantity() { return Integer.parseInt(txtQuantity.getText().trim()); }
    private BigDecimal getPrice() { return new BigDecimal(txtPrice.getText().trim()); }
    private void requireForm() {
        if (mainPanel == null || txtName == null || cmbCategory == null || txtSet == null ||
                txtRarity == null || txtQuantity == null || txtPrice == null || txtImagePath == null ||
                cmbCondition == null || chkForSale == null || btnBrowseImage == null) {
            throw new IllegalStateException("CardEditorForm.form was not initialized. " +
                    "Build with IntelliJ Swing UI Designer (binary class files).");
        }
    }
}
