import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Checkout form; cash-on-pickup is recorded, not online payment. */
public final class CheckoutForm {
    private JPanel mainPanel;
    private JLabel lblHeading, lblName, lblContact, lblTotal;
    private JTextField txtBuyerName, txtBuyerContact;
    private JButton btnPlaceOrder, btnCancel;
    private final Marketplace marketplace;
    private final Cart cart;
    private final Runnable save;
    private JDialog dialog;
    private boolean placed;

    public CheckoutForm(Marketplace marketplace, Cart cart, Runnable save) {
        this.marketplace=marketplace;
        this.cart=cart;
        this.save=save;
        if (mainPanel == null || btnPlaceOrder == null || txtBuyerName == null)
            throw new IllegalStateException("CheckoutForm.form is not initialized.");
        btnPlaceOrder.addActionListener(e -> placeOrder());
        btnCancel.addActionListener(e -> { if (dialog != null) dialog.dispose(); });
    }
    public boolean showDialog(JFrame parent) {
        lblTotal.setText("Current total: PHP " + CheckoutService.currentTotal(marketplace, cart).toPlainString());
        dialog = new JDialog(parent, "Cash on Pickup Checkout", true);
        dialog.setContentPane(mainPanel);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(530,430));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return placed;
    }
    private void placeOrder() {
        try {
            List<Order> orders = CheckoutService.checkout(marketplace, cart,
                    txtBuyerName.getText(), txtBuyerContact.getText());
            save.run();
            placed = true;
            StringBuilder receipt = new StringBuilder(
                    "Order placed. Please coordinate pickup and payment with each seller.\n\n");
            for (Order order : orders) {
                User seller = marketplace.findSellerById(order.getSellerId());
                receipt.append("Order #").append(order.getShortId())
                        .append("\nSeller: ").append(seller == null ? "Unknown" : seller.getDisplayName())
                        .append("\nContact: ").append(seller == null ? "Not provided" : seller.getContact())
                        .append("\nTotal: PHP ").append(order.getTotal().toPlainString()).append("\n\n");
            }
            JOptionPane.showMessageDialog(mainPanel, receipt.toString(), "Order confirmation",
                    JOptionPane.INFORMATION_MESSAGE);
            dialog.dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(mainPanel, ex.getMessage(), "Cannot place order", JOptionPane.WARNING_MESSAGE);
        }
    }
}
