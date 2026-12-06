import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTableUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Shopping cart controller. Reuses the controls bound in CartForm.form. */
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

    private static final Color BASE = new Color(0x200D1B);
    private static final Color PLUM = new Color(0x44142C);
    private static final Color WINE = new Color(0x642444);
    private static final Color MIST = new Color(0xE4E4EC);
    private static final Color WHITE = Color.WHITE;
    private static final Color LIGHT_WINE = new Color(0xD5ABC4);
    private static final Color BORDER = new Color(0xA46B8A);
    private static final Color MUTED = new Color(0xBA91A9);
    private static final Color ALT_ROW = new Color(0x381326);
    private static final int GAP = 12;
    private static final int DIALOG_PADDING = 20;
    private static final int TABLE_HEIGHT = 230;
    private static final int TABLE_WIDTH = 690;

    public CartForm(Marketplace marketplace, Cart cart,
                    Runnable onCheckout, Runnable onCartChanged) {
        this.marketplace = marketplace;
        this.cart = cart;
        this.onCheckout = onCheckout;
        this.onCartChanged = onCartChanged;
        requireForm();
        applyVisualStyle();

        tblItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblItems.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateButtons();
        });
        btnIncrease.addActionListener(e -> change(+1));
        btnDecrease.addActionListener(e -> change(-1));
        btnRemove.addActionListener(e -> {
            CartItem selected = selected();
            if (selected != null) { cart.remove(selected); changed(); }
        });
        btnCheckout.addActionListener(e -> { onCheckout.run(); changed(); });
        btnClose.addActionListener(e -> closeDialog());
        refresh();
    }

    public void showDialog(JFrame parent) {
        refresh();
        dialog = new JDialog(parent, "Shopping Cart", true);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(mainPanel);
        dialog.getRootPane().registerKeyboardAction(e -> closeDialog(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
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
                JOptionPane.showMessageDialog(mainPanel, ex.getMessage(),
                        "Stock unavailable", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        cart.changeQuantity(selected, next);
        changed();
    }

    private void changed() { refresh(); onCartChanged.run(); }

    public void refresh() {
        CartItem previous = selected();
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
                        seller == null ? "Unavailable" : seller.getDisplayName(),
                        item.getQuantity(), unit, line});
                total = total.add(line);
            } catch (IllegalArgumentException ex) {
                model.addRow(new Object[]{"Unavailable card", "\u2014", item.getQuantity(), "\u2014", "Remove item"});
            }
        }
        tblItems.setModel(model);
        setColumnWidths();
        int index = entries.indexOf(previous);
        if (index >= 0) {
            int view = tblItems.convertRowIndexToView(index);
            if (view >= 0) tblItems.setRowSelectionInterval(view, view);
        }
        lblTotal.setText(money(total));
        updateButtons();
        tblItems.repaint();
    }

    private static String money(BigDecimal amount) {
        // Retain full precision if the stored price has more than two decimals.
        int scale = Math.max(2, amount.stripTrailingZeros().scale());
        return "PHP " + amount.setScale(scale, RoundingMode.UNNECESSARY).toPlainString();
    }

    private void updateButtons() {
        boolean hasSelection = selected() != null;
        btnIncrease.setEnabled(hasSelection);
        btnDecrease.setEnabled(hasSelection);
        btnRemove.setEnabled(hasSelection);
        btnCheckout.setEnabled(!cart.isEmpty());
    }

    private void requireForm() {
        if (mainPanel == null || tblItems == null || lblHeading == null || lblTotal == null
                || btnIncrease == null || btnDecrease == null || btnRemove == null
                || btnCheckout == null || btnClose == null) {
            throw new IllegalStateException("CartForm.form is not initialized. Rebuild with IntelliJ GUI Designer.");
        }
    }

    private void applyVisualStyle() {
        // Reuse the unbound JScrollPane already in CartForm.form.
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, tblItems);
        if (scroll == null) throw new IllegalStateException("tblItems must be inside its JScrollPane.");

        styleTable(scroll);
        styleButton(btnDecrease, false);
        styleButton(btnIncrease, false);
        styleButton(btnRemove, false);
        styleButton(btnClose, false);
        styleButton(btnCheckout, true);
        btnDecrease.setText("\u2212 Decrease");
        btnIncrease.setText("+ Increase");
        btnRemove.setText("Remove card");
        btnClose.setText("\u2039 Continue shopping");
        btnCheckout.setText("Checkout \u2192");

        // Keep the .form controls and their bindings, but rearrange them
        // using small Java-only layout panels for the running dialog.
        mainPanel.removeAll();
        mainPanel.setLayout(new BorderLayout(0, GAP));
        mainPanel.setBackground(BASE);
        mainPanel.setOpaque(true);
        mainPanel.setPreferredSize(null);
        mainPanel.setMinimumSize(null);
        mainPanel.setMaximumSize(null);
        mainPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(DIALOG_PADDING, DIALOG_PADDING, DIALOG_PADDING, DIALOG_PADDING)));

        JPanel header = transparent(new BorderLayout(0, 10));
        JPanel headingRow = transparent(new BorderLayout(12, 0));
        JPanel title = transparent(new BorderLayout(0, 4));
        JLabel eyebrow = new JLabel("SERATO IMPACT / MARKETPLACE");
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 11));
        eyebrow.setForeground(LIGHT_WINE);
        lblHeading.setText("Shopping Cart");
        lblHeading.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblHeading.setForeground(WHITE);
        lblHeading.setOpaque(false);
        lblHeading.setBorder(null);
        resetSize(lblHeading);
        title.add(eyebrow, BorderLayout.NORTH);
        title.add(lblHeading, BorderLayout.CENTER);
        headingRow.add(title, BorderLayout.CENTER);

        JButton cross = new JButton("\u00D7");

        styleButton(cross, false);

        cross.setFont(new Font("SansSerif", Font.PLAIN, 22));
        cross.setForeground(LIGHT_WINE);

        cross.setBorder(
                BorderFactory.createEmptyBorder(0, 0, 0, 0)
        );

        cross.setPreferredSize(new Dimension(34, 34));
        cross.setMinimumSize(new Dimension(34, 34));

        cross.setHorizontalAlignment(SwingConstants.CENTER);
        cross.setVerticalAlignment(SwingConstants.CENTER);

        cross.setToolTipText("Close shopping cart");
        cross.getAccessibleContext().setAccessibleName("Close shopping cart");

        cross.addActionListener(e -> closeDialog());

        JPanel closeHolder = new JPanel(new FlowLayout(
                FlowLayout.RIGHT, 0, 0
        ));

        closeHolder.setOpaque(false);
        closeHolder.add(cross);

        headingRow.add(closeHolder, BorderLayout.EAST);

        headingRow.add(cross, BorderLayout.EAST);
        enableDrag(title, eyebrow, lblHeading);
        header.add(headingRow, BorderLayout.CENTER);
        header.add(separator(), BorderLayout.SOUTH);
        mainPanel.add(header, BorderLayout.NORTH);

        JPanel body = transparent(new BorderLayout(0, 10));
        JLabel subtitle = new JLabel("Your selected cards");
        subtitle.setForeground(LIGHT_WINE);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        body.add(subtitle, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        JPanel actions = transparent(new BorderLayout(8, 0));
        JPanel quantity = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        quantity.add(btnDecrease);
        quantity.add(btnIncrease);
        actions.add(quantity, BorderLayout.WEST);
        actions.add(btnRemove, BorderLayout.EAST);
        body.add(actions, BorderLayout.SOUTH);
        mainPanel.add(body, BorderLayout.CENTER);

        JPanel footer = transparent(new BorderLayout(0, GAP));
        JPanel summary = new JPanel(new BorderLayout(8, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PLUM);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
            }
        };
        summary.setOpaque(false);
        summary.setBorder(BorderFactory.createEmptyBorder(13, 14, 13, 14));
        JPanel totalPanel = transparent(new BorderLayout(0, 4));
        JLabel totalCaption = new JLabel("ORDER TOTAL");
        totalCaption.setForeground(LIGHT_WINE);
        totalCaption.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblTotal.setForeground(WHITE);
        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 23));
        lblTotal.setOpaque(false);
        lblTotal.setBorder(null);
        resetSize(lblTotal);
        totalPanel.add(totalCaption, BorderLayout.NORTH);
        totalPanel.add(lblTotal, BorderLayout.CENTER);
        summary.add(totalPanel, BorderLayout.WEST);
        JLabel note = new JLabel("Seller cards only");
        note.setForeground(LIGHT_WINE);
        note.setFont(new Font("SansSerif", Font.PLAIN, 12));
        summary.add(note, BorderLayout.EAST);
        footer.add(summary, BorderLayout.NORTH);
        footer.add(separator(), BorderLayout.CENTER);
        JPanel buttons = transparent(new BorderLayout(8, 0));
        buttons.add(btnClose, BorderLayout.WEST);
        buttons.add(btnCheckout, BorderLayout.EAST);
        footer.add(buttons, BorderLayout.SOUTH);
        mainPanel.add(footer, BorderLayout.SOUTH);
    }

    private void styleTable(JScrollPane scroll) {
        tblItems.setUI(new BasicTableUI() {
            @Override public void paint(Graphics g, JComponent c) {
                super.paint(g, c);
                if (tblItems.getRowCount() != 0) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int y = Math.max(35, c.getHeight() / 2 - 4);
                g2.setFont(new Font("SansSerif", Font.BOLD, 17));
                g2.setColor(MIST);
                drawCentered(g2, "Your cart is empty", c.getWidth(), y);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
                g2.setColor(LIGHT_WINE);
                drawCentered(g2, "Explore seller binders to add cards to your cart.", c.getWidth(), y + 24);
                g2.dispose();
            }
        });
        tblItems.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tblItems.setBackground(PLUM);
        tblItems.setForeground(WHITE);
        tblItems.setSelectionBackground(WINE);
        tblItems.setSelectionForeground(WHITE);
        tblItems.setRowHeight(40);
        tblItems.setShowGrid(false);
        tblItems.setIntercellSpacing(new Dimension(0, 0));
        tblItems.setFillsViewportHeight(true);
        tblItems.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tblItems.setAutoCreateRowSorter(false);
        tblItems.setRowSorter(null);
        tblItems.setBorder(null);
        resetSize(tblItems);
        tblItems.setPreferredScrollableViewportSize(new Dimension(TABLE_WIDTH, TABLE_HEIGHT));
        tblItems.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                                                                     boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table,
                        value instanceof BigDecimal amount ? money(amount) : value,
                        selected, focused, row, column);
                setOpaque(true);
                setBackground(selected ? WINE : (row % 2 == 0 ? PLUM : ALT_ROW));
                setForeground(WHITE);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(column == 2 ? CENTER : column >= 3 ? RIGHT : LEFT);
                return this;
            }
        });
        JTableHeader header = tblItems.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);
        header.setOpaque(true);
        header.setBackground(WINE);
        header.setForeground(WHITE);
        header.setPreferredSize(new Dimension(TABLE_WIDTH, 36));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                                                                     boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                setOpaque(true);
                setBackground(WINE);
                setForeground(WHITE);
                setFont(new Font("SansSerif", Font.BOLD, 12));
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(column == 2 ? CENTER : column >= 3 ? RIGHT : LEFT);
                return this;
            }
        });
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.setViewportBorder(null);
        scroll.setBackground(PLUM);
        scroll.getViewport().setBackground(PLUM);
        scroll.getViewport().setOpaque(true);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        resetSize(scroll);
        scroll.setPreferredSize(new Dimension(TABLE_WIDTH, TABLE_HEIGHT + 36));
        styleScrollBar(scroll.getVerticalScrollBar());
    }

    private void setColumnWidths() {
        if (tblItems.getColumnCount() != 5) return;
        int[] widths = {185, 145, 90, 125, 145};
        for (int i = 0; i < widths.length; i++)
            tblItems.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
    }

    private static void drawCentered(Graphics2D g, String text, int width, int y) {
        g.drawString(text, Math.max(8, (width - g.getFontMetrics().stringWidth(text)) / 2), y);
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static void resetSize(JComponent c) {
        c.setPreferredSize(null);
        c.setMinimumSize(null);
        c.setMaximumSize(null);
    }

    private static JComponent separator() {
        JPanel line = new JPanel();
        line.setBackground(BORDER);
        line.setPreferredSize(new Dimension(0, 1));
        return line;
    }

    private void enableDrag(Component... components) {
        MouseAdapter drag = new MouseAdapter() {
            private Point start;
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && dialog != null)
                    start = new Point(e.getXOnScreen() - dialog.getX(), e.getYOnScreen() - dialog.getY());
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (start != null && dialog != null)
                    dialog.setLocation(e.getXOnScreen() - start.x, e.getYOnScreen() - start.y);
            }
            @Override public void mouseReleased(MouseEvent e) { start = null; }
        };
        for (Component c : components) {
            c.addMouseListener(drag);
            c.addMouseMotionListener(drag);
        }
    }

    private static void styleButton(JButton button, boolean primary) {
        button.setUI(new BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                ButtonModel model = button.getModel();
                Color fill = !button.isEnabled() ? PLUM : primary
                                                          ? (model.isPressed() ? LIGHT_WINE : model.isRollover() ? WHITE : MIST)
                                                          : (model.isPressed() ? WINE : model.isRollover() ? PLUM : BASE);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
                if (!primary || !button.isEnabled() || button.hasFocus()) {
                    g2.setColor(!button.isEnabled() ? WINE : button.hasFocus() ? LIGHT_WINE : BORDER);
                    g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
                }
                g2.dispose();
                super.paint(g, c);
            }
            @Override protected void paintText(Graphics g, AbstractButton b, Rectangle r, String text) {
                g.setColor(!b.isEnabled() ? MUTED : primary ? PLUM : WHITE);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(text, r.x, r.y + fm.getAscent());
            }
        });
        button.setFont(new Font("SansSerif", primary ? Font.BOLD : Font.PLAIN, 13));
        button.setForeground(primary ? PLUM : WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        resetSize(button);
    }

    private static void styleScrollBar(JScrollBar bar) {
        bar.setUI(new BasicScrollBarUI() {
            private JButton zero() {
                JButton b = new JButton();
                Dimension d = new Dimension(0, 0);
                b.setPreferredSize(d);
                b.setMinimumSize(d);
                b.setMaximumSize(d);
                return b;
            }
            @Override protected JButton createDecreaseButton(int orientation) { return zero(); }
            @Override protected JButton createIncreaseButton(int orientation) { return zero(); }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                g.setColor(PLUM);
                g.fillRect(r.x, r.y, r.width, r.height);
            }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !bar.isEnabled()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isThumbRollover() ? LIGHT_WINE : BORDER);
                g2.fillRoundRect(r.x + 2, r.y + 2, Math.max(0, r.width - 4),
                        Math.max(0, r.height - 4), 8, 8);
                g2.dispose();
            }
        });
        bar.setBorder(null);
        bar.setBackground(PLUM);
        bar.setPreferredSize(new Dimension(10, 0));
        bar.setUnitIncrement(24);
    }
}
