import javax.swing.*;

public final class CardDetailsForm {
    private JPanel mainPanel;
    private JPanel infoPanel;
    private JLabel lblCardImage;
    private JLabel lblName;
    private JLabel lblCategory;
    private JLabel lblSet;
    private JLabel lblRarity;
    private JLabel lblCondition;
    private JLabel lblStock;
    private JLabel lblPrice;
    private JLabel lblSeller;
    private JLabel lblContact;

    public CardDetailsForm(InventoryItem item, User owner) {
        if (mainPanel == null || lblCardImage == null || lblName == null || lblContact == null) {
            throw new IllegalStateException("CardDetailsForm.form was not initialized. Build with IntelliJ Swing UI Designer (binary class files).");
        }
        Card card = item.getCard();
        ImageProxy imageProxy = CardImageProxies.get(card.getImagePath(), 220, 300);
        ImageIcon image = imageProxy.getThumbnail();
        lblCardImage.setIcon(image);
        lblCardImage.setText(image == null ? "NO IMAGE" : "");
        lblCardImage.setToolTipText(image == null ? "No image uploaded" : "Click to open full-resolution image");
        lblCardImage.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (image == null) return;
                try {
                    java.awt.image.BufferedImage full = imageProxy.getFullImage();
                    JLabel fullLabel = new JLabel(new ImageIcon(full));
                    JScrollPane scroll = new JScrollPane(fullLabel);
                    scroll.setPreferredSize(new java.awt.Dimension(
                            Math.min(720, full.getWidth()), Math.min(620, full.getHeight())));
                    JOptionPane.showMessageDialog(mainPanel, scroll,
                            "Full image: " + card.getName(), JOptionPane.PLAIN_MESSAGE);
                } catch (java.io.IOException ex) {
                    JOptionPane.showMessageDialog(mainPanel, ex.getMessage(),
                            "Image error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        lblName.setText(card.getName());
        lblCategory.setText(card.getCategory());
        lblSet.setText(card.getSetName());
        lblRarity.setText(card.getRarity());
        lblCondition.setText(owner == null ? "Reference card" : item.getCondition());
        lblStock.setText(owner == null ? "—" : Integer.toString(item.getQuantity()));
        lblPrice.setText(owner == null ? "CATALOG ONLY" :
                (item.isAvailableForSale() ? "PHP " + item.getListing().getPrice().toPlainString() : "NOT FOR SALE"));
        lblSeller.setText(owner == null ? "No seller" : owner.getDisplayName());
        lblContact.setText(owner == null ? "Not applicable" : owner.getContact());
    }

    public JPanel getPanel() { return mainPanel; }
}
