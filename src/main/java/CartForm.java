import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Cart actions only; all presentation is owned by CartForm.form. */
public final class CartForm {
    private JPanel mainPanel;
    private JLabel lblHeading, lblTotal;
    private JTable tblItems;
    private JButton btnIncrease, btnDecrease, btnRemove, btnCheckout, btnClose, btnDismiss;

    private final Marketplace marketplace;
    private final Cart cart;
    private final Runnable onCheckout, onCartChanged;
    private JDialog dialog;
    private List<CartItem> entries = new ArrayList<>();

    public CartForm(Marketplace marketplace, Cart cart,
                    Runnable onCheckout, Runnable onCartChanged) {
        this.marketplace = marketplace;
        this.cart = cart;
        this.onCheckout = onCheckout;
        this.onCartChanged = onCartChanged;
        requireForm();
        tblItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // A five-column header is already defined in CartForm.form.
        tblItems.setTableHeader(null);
        tblItems.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateButtons();
        });
        btnIncrease.addActionListener(e -> change(+1));
        btnDecrease.addActionListener(e -> change(-1));
        btnRemove.addActionListener(e -> {
            CartItem selected = selected();
            if (selected != null) { cart.remove(selected); changed(); }
        });
        btnCheckout.addActionListener(e -> {
            // Close the cart first, then open Checkout (avoid stacking modal dialogs).
            closeDialog();
            onCheckout.run();
            onCartChanged.run();
        });
        btnClose.addActionListener(e -> closeDialog());
        btnDismiss.addActionListener(e -> closeDialog());
        refresh();
    }

    public void showDialog(JFrame parent) {
        refresh();
        dialog = new JDialog(parent, "Shopping Cart", true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setUndecorated(true); // Screenshot-style modal; visual styling remains in CartForm.form.
        dialog.setContentPane(mainPanel);
        dialog.getRootPane().registerKeyboardAction(e -> closeDialog(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private void closeDialog() {
        if (dialog != null) dialog.dispose();
    }

    private CartItem selected() {
        int viewRow = tblItems.getSelectedRow();
        if (viewRow < 0) return null;
        int row = tblItems.convertRowIndexToModel(viewRow);
        return row >= 0 && row < entries.size() ? entries.get(row) : null;
    }

    private void change(int delta) {
        CartItem selected = selected();
        if (selected == null) return;
        int next = selected.getQuantity() + delta;
        if (next > 0) {
            try {
                CheckoutService.ResolvedCartItem resolved = CheckoutService.findCartItem(marketplace, selected);
                if (next > resolved.item.getQuantity())
                    throw new IllegalArgumentException("Only " + resolved.item.getQuantity() + " in stock.");
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(mainPanel, ex.getMessage(),
                        "Stock Unavailable", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        cart.changeQuantity(selected, next);
        changed();
    }

    private void changed() {
        refresh();
        onCartChanged.run();
    }

    public void refresh() {
        CartItem previous = selected();
        entries = new ArrayList<>(cart.getItems());
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Card", "Seller", "Quantity", "Unit Price", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        BigDecimal total = BigDecimal.ZERO;
        boolean invalid = false;
        for (CartItem entry : entries) {
            try {
                CheckoutService.ResolvedCartItem resolved = CheckoutService.findCartItem(marketplace, entry);
                BigDecimal price = resolved.item.getListing().getPrice();
                BigDecimal subtotal = price.multiply(BigDecimal.valueOf(entry.getQuantity()));
                User seller = marketplace.getOwner(resolved.binder);
                model.addRow(new Object[]{resolved.item.getCard().getName(),
                        seller == null ? "Unavailable" : seller.getDisplayName(),
                        entry.getQuantity(), money(price), money(subtotal)});
                total = total.add(subtotal);
                if (!resolved.item.isAvailableForSale() || entry.getQuantity() > resolved.item.getQuantity()) invalid = true;
            } catch (IllegalArgumentException ex) {
                model.addRow(new Object[]{"Unavailable card", "—", entry.getQuantity(), "—", "Remove item"});
                invalid = true;
            }
        }
        tblItems.setModel(model);
        int index = entries.indexOf(previous);
        if (index >= 0 && index < model.getRowCount())
            tblItems.setRowSelectionInterval(index, index);
        lblTotal.setText(invalid ? money(total) + "  (review unavailable items)" : money(total));
        updateButtons();
        btnCheckout.setEnabled(!cart.isEmpty() && !invalid);
    }

    private static String money(BigDecimal amount) {
        int scale = Math.max(2, amount.stripTrailingZeros().scale());
        return "PHP " + amount.setScale(scale, RoundingMode.UNNECESSARY).toPlainString();
    }

    private void updateButtons() {
        boolean selected = selected() != null;
        btnIncrease.setEnabled(selected);
        btnDecrease.setEnabled(selected);
        btnRemove.setEnabled(selected);
    }

    private void requireForm() {
        if (mainPanel == null || tblItems == null || lblHeading == null || lblTotal == null
                || btnIncrease == null || btnDecrease == null || btnRemove == null
                || btnCheckout == null || btnClose == null || btnDismiss == null)
            throw new IllegalStateException("CartForm.form bindings missing; rebuild with IntelliJ GUI Designer.");
    }
}
