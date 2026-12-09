import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Checkout actions and close button styling. Layout remains in CheckoutForm.form. */
public final class CheckoutForm {
    private JPanel mainPanel;
    private JPanel guestFieldsPanel;
    private JLabel lblHeading, lblName, lblContact, lblTotal, lblAccountDetails;
    private JTextField txtBuyerName, txtBuyerContact;
    private JButton btnPlaceOrder, btnCancel, btnDismiss;

    private final Marketplace marketplace;
    private final Cart cart;
    private final Runnable save;
    private final User signedInUser;  // Null only for guest checkout.
    private JDialog dialog;
    private boolean placed;

    /** Backwards-compatible constructor: guest checkout. */
    public CheckoutForm(Marketplace marketplace, Cart cart, Runnable save) {
        this(marketplace, cart, save, null);
    }

    public CheckoutForm(Marketplace marketplace, Cart cart, Runnable save, User signedInUser) {
        this.marketplace = java.util.Objects.requireNonNull(marketplace);
        this.cart = java.util.Objects.requireNonNull(cart);
        this.save = java.util.Objects.requireNonNull(save);
        this.signedInUser = signedInUser;
        requireForm();

        // UPDATED: Apply the custom checkout X button styling.
        styleDismissButton();

        btnPlaceOrder.addActionListener(e -> placeOrder());
        btnCancel.addActionListener(e -> closeDialog());
        btnDismiss.addActionListener(e -> closeDialog());
    }

    // ==================== UPDATED: CHECKOUT CLOSE BUTTON ====================
    private void styleDismissButton() {
        btnDismiss.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        btnDismiss.setText("\u00D7");
        btnDismiss.setFont(new Font("SansSerif", Font.BOLD, 24));
        btnDismiss.setForeground(new Color(0xD5ABC4));
        btnDismiss.setHorizontalAlignment(SwingConstants.RIGHT);
        btnDismiss.setVerticalAlignment(SwingConstants.TOP);
        btnDismiss.setMargin(new Insets(0, 0, 0, 0));
        btnDismiss.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 4));
        btnDismiss.setBorderPainted(false);
        btnDismiss.setContentAreaFilled(false);
        btnDismiss.setOpaque(false);
        btnDismiss.setFocusPainted(true);
        btnDismiss.setPreferredSize(new Dimension(36, 36));
        btnDismiss.setMinimumSize(new Dimension(36, 36));
        btnDismiss.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        btnDismiss.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDismiss.setToolTipText("Close checkout");
        btnDismiss.getAccessibleContext().setAccessibleName("Close checkout");

        // Match the existing IntelliJ GUI Designer cell when it uses GridLayoutManager.
        // Reflection keeps this source independent of GUI Designer runtime imports.
        Container parent = btnDismiss.getParent();
        if (parent != null) {
            LayoutManager layout = parent.getLayout();
            if (layout != null && layout.getClass().getName().equals("com.intellij.uiDesigner.core.GridLayoutManager")) {
                try {
                    Object constraints = layout.getClass()
                            .getMethod("getConstraintsForComponent", Component.class)
                            .invoke(layout, btnDismiss);
                    if (constraints != null) {
                        Class<?> type = constraints.getClass();
                        int northeast = type.getField("ANCHOR_NORTHEAST").getInt(null);
                        int none = type.getField("FILL_NONE").getInt(null);
                        type.getMethod("setAnchor", int.class).invoke(constraints, northeast);
                        type.getMethod("setFill", int.class).invoke(constraints, none);
                    }
                } catch (ReflectiveOperationException | SecurityException ignored) {
                    // The larger right-aligned X still works with the original form layout.
                }
            }
            parent.revalidate();
            parent.repaint();
        }
    }
    // ==================== END CHECKOUT CLOSE BUTTON UPDATE ====================

    public boolean showDialog(JFrame parent) {
        placed = false;
        // Only guests are asked to enter buyer details. The signed-in account is
        // used on purchase, not text fields that could be accidentally edited.
        boolean guest = signedInUser == null;
        guestFieldsPanel.setVisible(guest);
        lblAccountDetails.setVisible(!guest);
        if (guest) {
            txtBuyerName.setText("");
            txtBuyerContact.setText("");
        } else {
            lblAccountDetails.setText("Buying as: " + signedInUser.getDisplayName()
                    + " (" + CheckoutService.contactForSignedInUser(marketplace, signedInUser) + ")");
        }
        updateTotal();

        dialog = new JDialog(parent, "Checkout", true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setUndecorated(true); // Modal behavior; panel design lives in CheckoutForm.form.
        dialog.setContentPane(mainPanel);
        dialog.getRootPane().registerKeyboardAction(e -> closeDialog(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().setDefaultButton(btnPlaceOrder);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return placed;
    }

    private void updateTotal() {
        try {
            BigDecimal amount = CheckoutService.currentTotal(marketplace, cart);
            int digits = Math.max(2, amount.stripTrailingZeros().scale());
            lblTotal.setText("PHP " + amount.setScale(digits, RoundingMode.UNNECESSARY).toPlainString());
            btnPlaceOrder.setEnabled(!cart.isEmpty());
        } catch (IllegalArgumentException ex) {
            lblTotal.setText("Unavailable \u2014 review cart");
            btnPlaceOrder.setEnabled(false);
            JOptionPane.showMessageDialog(mainPanel, ex.getMessage(),
                    "Review Cart", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void placeOrder() {
        try {
            // Revalidate current stock/prices at the moment of purchase.
            List<Order> orders = signedInUser == null
                    ? CheckoutService.checkout(marketplace, cart,
                    txtBuyerName.getText(), txtBuyerContact.getText())
                    : CheckoutService.checkoutForSignedInUser(marketplace, cart, signedInUser);
            save.run();
            placed = true;
            StringBuilder receipt = new StringBuilder("Order placed!\n\n"
                    + "Please coordinate cash payment and pickup with each seller.\n\n");
            for (Order order : orders) {
                User seller = marketplace.findSellerById(order.getSellerId());
                receipt.append("Order #").append(order.getShortId())
                        .append("\nSeller: ").append(seller == null ? "Unknown" : seller.getDisplayName())
                        .append("\nContact: ").append(seller == null ? "Not provided" : seller.getContact())
                        .append("\nTotal: PHP ").append(order.getTotal().toPlainString())
                        .append("\n\n");
            }
            JOptionPane.showMessageDialog(dialog, receipt.toString(),
                    "Order Confirmation", JOptionPane.INFORMATION_MESSAGE);
            closeDialog();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                    "Cannot Confirm Purchase", JOptionPane.WARNING_MESSAGE);
            updateTotal();
        }
    }

    private void closeDialog() {
        if (dialog != null) dialog.dispose();
    }

    private void requireForm() {
        if (mainPanel == null || guestFieldsPanel == null || lblHeading == null
                || lblName == null || lblContact == null || lblTotal == null
                || lblAccountDetails == null || txtBuyerName == null || txtBuyerContact == null
                || btnPlaceOrder == null || btnCancel == null || btnDismiss == null) {
            throw new IllegalStateException("CheckoutForm.form bindings missing; rebuild with IntelliJ GUI Designer.");
        }
    }
}
