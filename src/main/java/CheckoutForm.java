import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class CheckoutForm {
    private JPanel mainPanel;
    private JPanel guestFieldsPanel;
    private JLabel lblHeading, lblName, lblContact, lblTotal, lblAccountDetails;
    private JTextField txtBuyerName, txtBuyerContact;
    private JButton btnPlaceOrder, btnCancel, btnDismiss;

    private final Marketplace marketplace;
    private final Cart cart;
    private final Runnable save;
    private final User signedInUser;
    private JDialog dialog;
    private boolean placed;

    public CheckoutForm(Marketplace marketplace, Cart cart, Runnable save) {
        this(marketplace, cart, save, null);
    }

    public CheckoutForm(Marketplace marketplace, Cart cart, Runnable save, User signedInUser) {
        this.marketplace = java.util.Objects.requireNonNull(marketplace);
        this.cart = java.util.Objects.requireNonNull(cart);
        this.save = java.util.Objects.requireNonNull(save);
        this.signedInUser = signedInUser;
        requireForm();

        btnPlaceOrder.addActionListener(e -> placeOrder());
        btnCancel.addActionListener(e -> closeDialog());
        btnDismiss.addActionListener(e -> closeDialog());
    }

    public boolean showDialog(JFrame parent) {
        placed = false;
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
            SeratoModalForm.showError(dialog, "Review your cart", ex.getMessage());
        }
    }

    private void placeOrder() {
        try {
            List<Order> orders = signedInUser == null
                    ? CheckoutService.checkout(marketplace, cart,
                    txtBuyerName.getText(), txtBuyerContact.getText())
                    : CheckoutService.checkoutForSignedInUser(marketplace, cart, signedInUser);
            save.run();
            placed = true;
            SeratoModalForm.showReceipt(dialog, marketplace, orders);
            closeDialog();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            SeratoModalForm.showError(dialog, "Cannot confirm purchase", ex.getMessage());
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
