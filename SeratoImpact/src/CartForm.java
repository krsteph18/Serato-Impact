import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** The visual layout and controls are defined in CartForm.form. */
public final class CartForm {
    private JPanel mainPanel;
    private JLabel lblHeading, lblTotal;
    private JTable tblItems;
    private JButton btnIncrease, btnDecrease, btnRemove, btnCheckout, btnClose;
    private final Marketplace marketplace;
    private final Cart cart;
    private final Runnable onCheckout, onCartChanged;
    private JDialog dialog;
    private List<CartItem> entries = new ArrayList<>();

    public CartForm(Marketplace marketplace, Cart cart, Runnable onCheckout, Runnable onCartChanged) {
        this.marketplace = marketplace;
        this.cart = cart;
        this.onCheckout = onCheckout;
        this.onCartChanged = onCartChanged;
        if (mainPanel == null || tblItems == null || btnCheckout == null || btnClose == null)
            throw new IllegalStateException("CartForm.form is not initialized. Rebuild with IntelliJ GUI Designer.");
        tblItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        btnIncrease.addActionListener(e -> change(+1));
        btnDecrease.addActionListener(e -> change(-1));
        btnRemove.addActionListener(e -> {
            CartItem selected = selected();
            if (selected != null) { cart.remove(selected); changed(); }
        });
        btnCheckout.addActionListener(e -> { onCheckout.run(); changed(); });
        btnClose.addActionListener(e -> { if (dialog != null) dialog.dispose(); });
        refresh();
    }
    public void showDialog(JFrame parent) {
        dialog = new JDialog(parent, "Shopping Cart", true);
        dialog.setContentPane(mainPanel);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(550, 430));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
    private CartItem selected() {
        int viewRow = tblItems.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = tblItems.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < entries.size() ? entries.get(modelRow) : null;
    }
    private void change(int delta) {
        CartItem selected = selected();
        if (selected == null) return;
        int next = selected.getQuantity() + delta;
        if (next > 0) {
            try {
                CheckoutService.ResolvedCartItem resolved = CheckoutService.findCartItem(marketplace, selected);
                if (next > resolved.item.getQuantity()) throw new IllegalArgumentException(
                        "Only " + resolved.item.getQuantity() + " in stock.");
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(mainPanel, ex.getMessage(), "Stock unavailable", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        cart.changeQuantity(selected, next);
        changed();
    }
    private void changed() { refresh(); onCartChanged.run(); }
    public void refresh() {
        entries = new ArrayList<>(cart.getItems());
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Card", "Seller", "Quantity", "Unit Price", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : entries) {
            try {
                CheckoutService.ResolvedCartItem resolved = CheckoutService.findCartItem(marketplace, item);
                BigDecimal unit = resolved.item.getListing().getPrice();
                BigDecimal line = unit.multiply(BigDecimal.valueOf(item.getQuantity()));
                User seller = marketplace.getOwner(resolved.binder);
                model.addRow(new Object[]{resolved.item.getCard().getName(),
                        seller == null ? "Unavailable" : seller.getDisplayName(), item.getQuantity(), unit, line});
                total = total.add(line);
            } catch (IllegalArgumentException ex) {
                model.addRow(new Object[]{"Unavailable card", "—", item.getQuantity(), "—", "Remove item"});
            }
        }
        tblItems.setModel(model);
        lblTotal.setText("Current total: PHP " + total.toPlainString());
        btnCheckout.setEnabled(!cart.isEmpty());
    }
}
