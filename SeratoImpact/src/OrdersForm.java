import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Seller-only order management; visuals are in OrdersForm.form. */
public final class OrdersForm {
    private JPanel mainPanel;
    private JLabel lblHeading, lblStatus;
    private JTable tblItems;
    private JTextArea txtOrderDetails;
    private JButton btnComplete, btnCancelOrder, btnClose;
    private final Marketplace marketplace;
    private final User seller;
    private final Runnable save;
    private List<Order> rows = new ArrayList<>();
    private JDialog dialog;

    public OrdersForm(Marketplace marketplace, User seller, Runnable save) {
        this.marketplace = marketplace;
        this.seller = seller;
        this.save = save;
        if (mainPanel == null || tblItems == null || btnComplete == null)
            throw new IllegalStateException("OrdersForm.form is not initialized.");
        tblItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        btnComplete.addActionListener(e -> act(true));
        btnCancelOrder.addActionListener(e -> act(false));
        btnClose.addActionListener(e -> { if (dialog != null) dialog.dispose(); });
        tblItems.getSelectionModel().addListSelectionListener(e -> showStatus());
        refresh();
    }
    public void showDialog(JFrame parent) {
        dialog = new JDialog(parent, "Seller Orders", true);
        dialog.setContentPane(mainPanel);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(700,450));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
    private Order selected() {
        int r=tblItems.getSelectedRow();
        if (r<0) return null;
        int modelRow=tblItems.convertRowIndexToModel(r);
        return modelRow >=0 && modelRow < rows.size() ? rows.get(modelRow) : null;
    }
    private void showStatus() {
        Order o=selected();
        lblStatus.setText(o==null? "Select an order" :
                "Order #"+o.getShortId()+" — "+o.getStatus()+" — Buyer: "+o.getBuyerContact());
        StringBuilder details = new StringBuilder();
        if (o != null) for (OrderItem line : o.getItems()) {
            details.append(line.getCardName()).append(" ("+line.getCondition()+")")
                    .append(" x").append(line.getQuantity())
                    .append(" @ PHP ").append(line.getUnitPrice()).append("\n");
        }
        txtOrderDetails.setText(details.toString());
        btnComplete.setEnabled(o!=null && o.getStatus()==OrderStatus.AWAITING_PICKUP);
        btnCancelOrder.setEnabled(o!=null && o.getStatus()==OrderStatus.AWAITING_PICKUP);
    }
    private void act(boolean complete) {
        Order order=selected();
        if (order==null || !seller.getUserId().equals(order.getSellerId())) return;
        String action=complete ? "complete" : "cancel and restock";
        if (JOptionPane.showConfirmDialog(mainPanel, "Are you sure you want to "+action+" order #"+
                order.getShortId()+"?", "Confirm order", JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        try {
            if (complete) order.markCollected();
            else CheckoutService.cancelAndRestock(marketplace,order);
            save.run();
            refresh();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(mainPanel, ex.getMessage(), "Order error", JOptionPane.ERROR_MESSAGE);
        }
    }
    private void refresh() {
        rows = marketplace.ordersForSeller(seller);
        DefaultTableModel model=new DefaultTableModel(
                new Object[]{"Order #", "Buyer", "Contact", "Cards", "Total PHP", "Status"},0) {
            @Override public boolean isCellEditable(int row,int column){return false;}
        };
        for (Order order:rows) {
            int n=0;for(OrderItem oi:order.getItems())n+=oi.getQuantity();
            model.addRow(new Object[]{order.getShortId(),order.getBuyerName(),
                    order.getBuyerContact(),n,order.getTotal().toPlainString(),order.getStatus()});
        }
        tblItems.setModel(model);
        showStatus();
    }
}
