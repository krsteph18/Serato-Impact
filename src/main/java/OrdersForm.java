
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTableUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Seller-only order management.
 * Reuses the controls bound in OrdersForm.form.
 */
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

    // ==============================
    // COLOR PALETTE
    // Same as CartForm
    // ==============================

    private static final Color BASE =
            new Color(0x200D1B);

    private static final Color PLUM =
            new Color(0x44142C);

    private static final Color WINE =
            new Color(0x642444);

    private static final Color MIST =
            new Color(0xE4E4EC);

    private static final Color WHITE =
            Color.WHITE;

    private static final Color LIGHT_WINE =
            new Color(0xD5ABC4);

    private static final Color BORDER =
            new Color(0xA46B8A);

    private static final Color MUTED =
            new Color(0xBA91A9);

    private static final Color ALT_ROW =
            new Color(0x381326);

    private static final int GAP = 12;

    private static final int DIALOG_PADDING = 20;

    private static final int TABLE_HEIGHT = 220;

    private static final int TABLE_WIDTH = 810;


    // ==============================
    // CONSTRUCTOR
    // ==============================

    public OrdersForm(
            Marketplace marketplace,
            User seller,
            Runnable save
    ) {

        this.marketplace = marketplace;
        this.seller = seller;
        this.save = save;

        requireForm();

        applyVisualStyle();

        tblItems.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        tblItems.getSelectionModel()
                .addListSelectionListener(e -> {

                    if (!e.getValueIsAdjusting()) {
                        showStatus();
                    }

                });

        btnComplete.addActionListener(e -> act(true));

        btnCancelOrder.addActionListener(e -> act(false));

        btnClose.addActionListener(e -> closeDialog());

        refresh();
    }


    // ==============================
    // SHOW DIALOG
    // ==============================

    public void showDialog(JFrame parent) {

        refresh();

        dialog = new JDialog(
                parent,
                "Seller Orders",
                true
        );

        dialog.setUndecorated(true);

        dialog.setDefaultCloseOperation(
                WindowConstants.DISPOSE_ON_CLOSE
        );

        dialog.setContentPane(mainPanel);

        dialog.getRootPane().registerKeyboardAction(
                e -> closeDialog(),

                KeyStroke.getKeyStroke(
                        KeyEvent.VK_ESCAPE,
                        0
                ),

                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        dialog.pack();

        dialog.setMinimumSize(
                new Dimension(760, 550)
        );

        dialog.setLocationRelativeTo(parent);

        dialog.setVisible(true);
    }


    // ==============================
    // CLOSE DIALOG
    // ==============================

    private void closeDialog() {

        if (dialog != null) {
            dialog.dispose();
        }
    }


    // ==============================
    // SELECTED ORDER
    // ==============================

    private Order selected() {

        int viewRow = tblItems.getSelectedRow();

        if (viewRow < 0) {
            return null;
        }

        int modelRow = tblItems.convertRowIndexToModel(viewRow);

        return modelRow >= 0 && modelRow < rows.size()
                ? rows.get(modelRow)
                : null;
    }


    // ==============================
    // DISPLAY ORDER DETAILS
    // ==============================

    private void showStatus() {

        Order order = selected();

        lblStatus.setText(
                order == null
                        ? "Select an order"
                        : "Order #" + order.getShortId()
                        + "  \u2014  "
                        + order.getStatus()
                        + "  \u2014  Buyer: "
                        + order.getBuyerContact()
        );

        StringBuilder details = new StringBuilder();

        if (order != null) {

            details.append("BUYER: ")
                    .append(order.getBuyerName())
                    .append("\n");

            details.append("CONTACT: ")
                    .append(order.getBuyerContact())
                    .append("\n\n");

            details.append("ORDERED CARDS\n");

            details.append("--------------------------------\n");

            for (OrderItem line : order.getItems()) {

                details.append(line.getCardName())
                        .append(" (")
                        .append(line.getCondition())
                        .append(")")
                        .append("\n");

                details.append("Quantity: ")
                        .append(line.getQuantity())
                        .append("    |    Unit price: PHP ")
                        .append(line.getUnitPrice())
                        .append("\n\n");
            }

            details.append("--------------------------------\n");

            details.append("TOTAL: PHP ")
                    .append(order.getTotal().toPlainString());
        }

        txtOrderDetails.setText(details.toString());

        txtOrderDetails.setCaretPosition(0);

        boolean canManage = order != null
                && order.getStatus() == OrderStatus.AWAITING_PICKUP;

        btnComplete.setEnabled(canManage);

        btnCancelOrder.setEnabled(canManage);
    }


    // ==============================
    // COMPLETE / CANCEL ORDER
    // ==============================

    private void act(boolean complete) {

        Order order = selected();

        if (order == null ||
                !seller.getUserId().equals(order.getSellerId())) {
            return;
        }

        String action = complete
                ? "mark order #" + order.getShortId() + " as collected / complete"
                : "cancel and restock order #" + order.getShortId();

        int result = JOptionPane.showConfirmDialog(
                dialog,
                "Are you sure you want to " + action + "?",
                "Confirm order",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            if (complete) {

                order.markCollected();

            } else {

                CheckoutService.cancelAndRestock(
                        marketplace,
                        order
                );

            }

            save.run();

            refresh();

        } catch (IllegalArgumentException ex) {

            JOptionPane.showMessageDialog(
                    dialog,
                    ex.getMessage(),
                    "Order error",
                    JOptionPane.ERROR_MESSAGE
            );

        }
    }


    // ==============================
    // REFRESH TABLE
    // ==============================

    private void refresh() {

        Order previous = selected();

        rows = marketplace.ordersForSeller(seller);

        DefaultTableModel model = new DefaultTableModel(

                new Object[]{
                        "Order #",
                        "Buyer",
                        "Contact",
                        "Cards",
                        "Total PHP",
                        "Status"
                },

                0

        ) {

            @Override
            public boolean isCellEditable(
                    int row,
                    int column
            ) {
                return false;
            }

        };

        for (Order order : rows) {

            int quantity = 0;

            for (OrderItem item : order.getItems()) {
                quantity += item.getQuantity();
            }

            model.addRow(

                    new Object[]{

                            order.getShortId(),

                            order.getBuyerName(),

                            order.getBuyerContact(),

                            quantity,

                            order.getTotal().toPlainString(),

                            order.getStatus()

                    }

            );
        }

        tblItems.setModel(model);

        setColumnWidths();

        // Restore previously selected order if possible.

        int index = rows.indexOf(previous);

        if (index >= 0) {

            int view = tblItems.convertRowIndexToView(index);

            if (view >= 0) {
                tblItems.setRowSelectionInterval(view, view);
            }

        } else {

            tblItems.clearSelection();

        }

        showStatus();

        tblItems.repaint();
    }


    // ==============================
    // CHECK FORM
    // ==============================

    private void requireForm() {

        if (mainPanel == null ||
                tblItems == null ||
                lblHeading == null ||
                lblStatus == null ||
                txtOrderDetails == null ||
                btnComplete == null ||
                btnCancelOrder == null ||
                btnClose == null) {

            throw new IllegalStateException(
                    "OrdersForm.form is not initialized. " +
                            "Rebuild with IntelliJ GUI Designer."
            );
        }
    }


    // ==============================
    // APPLY VISUAL STYLE
    // ==============================

    private void applyVisualStyle() {

        // Retrieve existing scroll panes BEFORE rearranging.

        JScrollPane tableScroll =
                (JScrollPane) SwingUtilities.getAncestorOfClass(
                        JScrollPane.class,
                        tblItems
                );

        JScrollPane detailsScroll =
                (JScrollPane) SwingUtilities.getAncestorOfClass(
                        JScrollPane.class,
                        txtOrderDetails
                );

        if (tableScroll == null) {

            throw new IllegalStateException(
                    "tblItems must be inside its JScrollPane."
            );
        }

        if (detailsScroll == null) {
            detailsScroll = new JScrollPane(txtOrderDetails);
        }

        // STYLE COMPONENTS

        styleTable(tableScroll);

        styleDetails(detailsScroll);

        styleButton(btnComplete, true);

        styleButton(btnCancelOrder, false);

        styleButton(btnClose, false);

        btnComplete.setText("Mark collected / complete");

        btnCancelOrder.setText("Cancel order / restock");

        btnClose.setText("\u2039 Close");


        // ==============================
        // MAIN CONTAINER
        // ==============================

        mainPanel.removeAll();

        mainPanel.setLayout(
                new BorderLayout(0, GAP)
        );

        mainPanel.setBackground(BASE);

        mainPanel.setOpaque(true);

        mainPanel.setPreferredSize(null);

        mainPanel.setMinimumSize(null);

        mainPanel.setMaximumSize(null);

        mainPanel.setBorder(
                BorderFactory.createCompoundBorder(

                        BorderFactory.createLineBorder(BORDER),

                        BorderFactory.createEmptyBorder(
                                DIALOG_PADDING,
                                DIALOG_PADDING,
                                DIALOG_PADDING,
                                DIALOG_PADDING
                        )
                )
        );


        // ==============================
        // HEADER
        // ==============================

        JPanel header = transparent(
                new BorderLayout(0, 10)
        );

        JPanel headingRow = transparent(
                new BorderLayout(12, 0)
        );

        JPanel title = transparent(
                new BorderLayout(0, 4)
        );

        JLabel eyebrow = new JLabel(
                "SERATO IMPACT / MARKETPLACE"
        );

        eyebrow.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        11
                )
        );

        eyebrow.setForeground(LIGHT_WINE);

        lblHeading.setText("Seller Orders");

        lblHeading.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        24
                )
        );

        lblHeading.setForeground(WHITE);

        lblHeading.setOpaque(false);

        lblHeading.setBorder(null);

        resetSize(lblHeading);

        title.add(eyebrow, BorderLayout.NORTH);

        title.add(lblHeading, BorderLayout.CENTER);


        // CLOSE BUTTON

        JButton cross = new JButton("\u00D7");

        styleButton(cross, false);

        cross.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        22
                )
        );

        cross.setForeground(LIGHT_WINE);

        cross.setBorder(
                BorderFactory.createEmptyBorder(0, 0, 0, 0)
        );

        cross.setPreferredSize(
                new Dimension(42, 48)
        );

        cross.setMinimumSize(
                new Dimension(42, 48)
        );

        cross.setToolTipText("Close seller orders");

        cross.addActionListener(e -> closeDialog());


        JPanel closeHolder = transparent(
                new FlowLayout(FlowLayout.RIGHT, 0, 0)
        );

        closeHolder.add(cross);

        headingRow.add(title, BorderLayout.CENTER);

        headingRow.add(closeHolder, BorderLayout.EAST);

        enableDrag(title, eyebrow, lblHeading);

        header.add(headingRow, BorderLayout.CENTER);

        header.add(separator(), BorderLayout.SOUTH);

        mainPanel.add(header, BorderLayout.NORTH);


        // ==============================
        // BODY
        // ==============================

        JPanel body = transparent(
                new BorderLayout(0, GAP)
        );


        // TABLE HEADING

        JLabel subtitle = new JLabel(
                "Orders placed with you"
        );

        subtitle.setForeground(LIGHT_WINE);

        subtitle.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        13
                )
        );


        // TABLE SECTION

        JPanel tableSection = transparent(
                new BorderLayout(0, 8)
        );

        tableSection.add(
                subtitle,
                BorderLayout.NORTH
        );

        tableSection.add(
                tableScroll,
                BorderLayout.CENTER
        );


        // ORDER DETAILS SECTION

        JPanel detailsPanel = transparent(
                new BorderLayout(0, 8)
        );

        JPanel detailsHeader = transparent(
                new BorderLayout()
        );

        lblStatus.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        13
                )
        );

        lblStatus.setForeground(LIGHT_WINE);

        lblStatus.setOpaque(false);

        lblStatus.setBorder(null);

        resetSize(lblStatus);

        detailsHeader.add(
                lblStatus,
                BorderLayout.CENTER
        );

        detailsPanel.add(
                detailsHeader,
                BorderLayout.NORTH
        );

        detailsPanel.add(
                detailsScroll,
                BorderLayout.CENTER
        );


        // TABLE + DETAILS

        JPanel content = transparent(
                new BorderLayout(0, GAP)
        );

        content.add(
                tableSection,
                BorderLayout.CENTER
        );

        content.add(
                detailsPanel,
                BorderLayout.SOUTH
        );

        body.add(
                content,
                BorderLayout.CENTER
        );

        mainPanel.add(
                body,
                BorderLayout.CENTER
        );


        // ==============================
        // FOOTER / ACTION BUTTONS
        // ==============================

        JPanel footer = transparent(
                new BorderLayout(0, GAP)
        );


        // ORDER ACTIONS

        JPanel actions = transparent(
                new FlowLayout(
                        FlowLayout.LEFT,
                        8,
                        0
                )
        );

        actions.add(btnComplete);

        actions.add(btnCancelOrder);

        footer.add(
                actions,
                BorderLayout.NORTH
        );


        // SEPARATOR

        footer.add(
                separator(),
                BorderLayout.CENTER
        );


        // CLOSE BUTTON

        JPanel bottom = transparent(
                new BorderLayout()
        );

        bottom.add(
                btnClose,
                BorderLayout.WEST
        );

        footer.add(
                bottom,
                BorderLayout.SOUTH
        );

        mainPanel.add(
                footer,
                BorderLayout.SOUTH
        );
    }


    // ==============================
    // TABLE STYLING
    // ==============================

    private void styleTable(JScrollPane scroll) {

        tblItems.setUI(new BasicTableUI() {

            @Override
            public void paint(Graphics g, JComponent c) {

                super.paint(g, c);

                if (tblItems.getRowCount() != 0) {
                    return;
                }

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON
                );

                int y = Math.max(
                        35,
                        c.getHeight() / 2 - 4
                );

                g2.setFont(
                        new Font(
                                "SansSerif",
                                Font.BOLD,
                                17
                        )
                );

                g2.setColor(MIST);

                drawCentered(
                        g2,
                        "No orders yet",
                        c.getWidth(),
                        y
                );

                g2.setFont(
                        new Font(
                                "SansSerif",
                                Font.PLAIN,
                                13
                        )
                );

                g2.setColor(LIGHT_WINE);

                drawCentered(
                        g2,
                        "Orders from buyers will appear here.",
                        c.getWidth(),
                        y + 24
                );

                g2.dispose();
            }
        });


        // TABLE BODY

        tblItems.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        13
                )
        );

        tblItems.setBackground(PLUM);

        tblItems.setForeground(WHITE);

        tblItems.setSelectionBackground(WINE);

        tblItems.setSelectionForeground(WHITE);

        tblItems.setRowHeight(40);

        tblItems.setShowGrid(false);

        tblItems.setIntercellSpacing(
                new Dimension(0, 0)
        );

        tblItems.setFillsViewportHeight(true);

        tblItems.setAutoResizeMode(
                JTable.AUTO_RESIZE_ALL_COLUMNS
        );

        tblItems.setAutoCreateRowSorter(false);

        tblItems.setRowSorter(null);

        tblItems.setBorder(null);

        resetSize(tblItems);

        tblItems.setPreferredScrollableViewportSize(
                new Dimension(
                        TABLE_WIDTH,
                        TABLE_HEIGHT
                )
        );


        // TABLE CELL RENDERER

        tblItems.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {

                    @Override
                    public Component getTableCellRendererComponent(
                            JTable table,
                            Object value,
                            boolean selected,
                            boolean focused,
                            int row,
                            int column
                    ) {

                        super.getTableCellRendererComponent(
                                table,
                                value,
                                selected,
                                focused,
                                row,
                                column
                        );

                        setOpaque(true);

                        setBackground(
                                selected
                                        ? WINE
                                        : (row % 2 == 0
                                        ? PLUM
                                        : ALT_ROW)
                        );

                        setForeground(WHITE);

                        setFont(
                                new Font(
                                        "SansSerif",
                                        Font.PLAIN,
                                        12
                                )
                        );

                        setBorder(
                                BorderFactory.createEmptyBorder(
                                        0,
                                        12,
                                        0,
                                        12
                                )
                        );

                        setHorizontalAlignment(
                                column == 3
                                        ? CENTER
                                        : column == 4
                                        ? RIGHT
                                        : LEFT
                        );

                        return this;
                    }
                }
        );


        // TABLE HEADER

        JTableHeader header = tblItems.getTableHeader();

        header.setReorderingAllowed(false);

        header.setResizingAllowed(true);

        header.setOpaque(true);

        header.setBackground(WINE);

        header.setForeground(WHITE);

        header.setPreferredSize(
                new Dimension(
                        TABLE_WIDTH,
                        38
                )
        );

        header.setDefaultRenderer(
                new DefaultTableCellRenderer() {

                    @Override
                    public Component getTableCellRendererComponent(
                            JTable table,
                            Object value,
                            boolean selected,
                            boolean focused,
                            int row,
                            int column
                    ) {

                        super.getTableCellRendererComponent(
                                table,
                                value,
                                false,
                                false,
                                row,
                                column
                        );

                        setOpaque(true);

                        setBackground(WINE);

                        setForeground(WHITE);

                        setFont(
                                new Font(
                                        "SansSerif",
                                        Font.BOLD,
                                        12
                                )
                        );

                        setBorder(
                                BorderFactory.createEmptyBorder(
                                        0,
                                        12,
                                        0,
                                        12
                                )
                        );

                        setHorizontalAlignment(
                                column == 3
                                        ? CENTER
                                        : column == 4
                                        ? RIGHT
                                        : LEFT
                        );

                        return this;
                    }
                }
        );


        // SCROLL PANE

        scroll.setBorder(
                BorderFactory.createLineBorder(BORDER)
        );

        scroll.setViewportBorder(null);

        scroll.setBackground(PLUM);

        scroll.getViewport().setBackground(PLUM);

        scroll.getViewport().setOpaque(true);

        scroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        scroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        resetSize(scroll);

        scroll.setPreferredSize(
                new Dimension(
                        TABLE_WIDTH,
                        TABLE_HEIGHT + 38
                )
        );

        styleScrollBar(
                scroll.getVerticalScrollBar()
        );
    }


    // ==============================
    // ORDER DETAILS STYLING
    // ==============================

    private void styleDetails(JScrollPane scroll) {

        txtOrderDetails.setEditable(false);

        txtOrderDetails.setLineWrap(true);

        txtOrderDetails.setWrapStyleWord(true);

        txtOrderDetails.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        12
                )
        );

        txtOrderDetails.setForeground(MIST);

        txtOrderDetails.setBackground(PLUM);

        txtOrderDetails.setCaretColor(LIGHT_WINE);

        txtOrderDetails.setSelectionColor(WINE);

        txtOrderDetails.setSelectedTextColor(WHITE);

        txtOrderDetails.setOpaque(true);

        txtOrderDetails.setBorder(
                BorderFactory.createEmptyBorder(
                        10,
                        12,
                        10,
                        12
                )
        );

        scroll.setBorder(
                BorderFactory.createLineBorder(BORDER)
        );

        scroll.setBackground(PLUM);

        scroll.setViewportBorder(null);

        scroll.getViewport().setBackground(PLUM);

        scroll.getViewport().setOpaque(true);

        scroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        scroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        resetSize(scroll);

        scroll.setPreferredSize(
                new Dimension(
                        TABLE_WIDTH,
                        105
                )
        );

        styleScrollBar(
                scroll.getVerticalScrollBar()
        );
    }


    // ==============================
    // TABLE COLUMN WIDTHS
    // ==============================

    private void setColumnWidths() {

        if (tblItems.getColumnCount() != 6) {
            return;
        }

        int[] widths = {
                105,
                155,
                165,
                85,
                125,
                145
        };

        for (int i = 0; i < widths.length; i++) {

            tblItems.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(widths[i]);

        }
    }


    // ==============================
    // HELPER METHODS
    // ==============================

    private static void drawCentered(
            Graphics2D g,
            String text,
            int width,
            int y
    ) {

        g.drawString(
                text,
                Math.max(
                        8,
                        (width - g.getFontMetrics().stringWidth(text)) / 2
                ),
                y
        );
    }


    private static JPanel transparent(
            LayoutManager layout
    ) {

        JPanel panel = new JPanel(layout);

        panel.setOpaque(false);

        return panel;
    }


    private static void resetSize(
            JComponent component
    ) {

        component.setPreferredSize(null);

        component.setMinimumSize(null);

        component.setMaximumSize(null);
    }


    private static JComponent separator() {

        JPanel line = new JPanel();

        line.setBackground(BORDER);

        line.setPreferredSize(
                new Dimension(0, 1)
        );

        return line;
    }


    // ==============================
    // DRAGGABLE WINDOW
    // ==============================

    private void enableDrag(Component... components) {

        MouseAdapter drag = new MouseAdapter() {

            private Point start;

            @Override
            public void mousePressed(MouseEvent e) {

                if (SwingUtilities.isLeftMouseButton(e)
                        && dialog != null) {

                    start = new Point(
                            e.getXOnScreen() - dialog.getX(),
                            e.getYOnScreen() - dialog.getY()
                    );
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {

                if (start != null && dialog != null) {

                    dialog.setLocation(
                            e.getXOnScreen() - start.x,
                            e.getYOnScreen() - start.y
                    );
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {

                start = null;
            }
        };

        for (Component component : components) {

            component.addMouseListener(drag);

            component.addMouseMotionListener(drag);
        }
    }


    // ==============================
    // CUSTOM BUTTON STYLING
    // Same as CartForm
    // ==============================

    private static void styleButton(
            JButton button,
            boolean primary
    ) {

        button.setUI(new BasicButtonUI() {

            @Override
            public void paint(Graphics g, JComponent c) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                ButtonModel model = button.getModel();

                Color fill = !button.isEnabled()
                        ? PLUM
                        : primary
                        ? (model.isPressed()
                        ? LIGHT_WINE
                        : model.isRollover()
                        ? WHITE
                        : MIST)
                        : (model.isPressed()
                        ? WINE
                        : model.isRollover()
                        ? PLUM
                        : BASE);

                g2.setColor(fill);

                g2.fillRoundRect(
                        0,
                        0,
                        c.getWidth() - 1,
                        c.getHeight() - 1,
                        12,
                        12
                );

                if (!primary ||
                        !button.isEnabled() ||
                        button.hasFocus()) {

                    g2.setColor(
                            !button.isEnabled()
                                    ? WINE
                                    : button.hasFocus()
                                    ? LIGHT_WINE
                                    : BORDER
                    );

                    g2.drawRoundRect(
                            0,
                            0,
                            c.getWidth() - 1,
                            c.getHeight() - 1,
                            12,
                            12
                    );
                }

                g2.dispose();

                super.paint(g, c);
            }

            @Override
            protected void paintText(
                    Graphics g,
                    AbstractButton b,
                    Rectangle r,
                    String text
            ) {

                g.setColor(
                        !b.isEnabled()
                                ? MUTED
                                : primary
                                ? PLUM
                                : WHITE
                );

                FontMetrics fm = g.getFontMetrics();

                g.drawString(
                        text,
                        r.x,
                        r.y + fm.getAscent()
                );
            }
        });

        button.setFont(
                new Font(
                        "SansSerif",
                        primary ? Font.BOLD : Font.PLAIN,
                        13
                )
        );

        button.setForeground(
                primary ? PLUM : WHITE
        );

        button.setBorder(
                BorderFactory.createEmptyBorder(
                        9,
                        14,
                        9,
                        14
                )
        );

        button.setOpaque(false);

        button.setContentAreaFilled(false);

        button.setFocusPainted(false);

        button.setRolloverEnabled(true);

        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        resetSize(button);
    }


    // ==============================
    // CUSTOM SCROLLBAR
    // ==============================

    private static void styleScrollBar(
            JScrollBar bar
    ) {

        bar.setUI(new BasicScrollBarUI() {

            private JButton zero() {

                JButton button = new JButton();

                Dimension d = new Dimension(0, 0);

                button.setPreferredSize(d);

                button.setMinimumSize(d);

                button.setMaximumSize(d);

                return button;
            }

            @Override
            protected JButton createDecreaseButton(
                    int orientation
            ) {
                return zero();
            }

            @Override
            protected JButton createIncreaseButton(
                    int orientation
            ) {
                return zero();
            }

            @Override
            protected void paintTrack(
                    Graphics g,
                    JComponent c,
                    Rectangle r
            ) {

                g.setColor(PLUM);

                g.fillRect(
                        r.x,
                        r.y,
                        r.width,
                        r.height
                );
            }

            @Override
            protected void paintThumb(
                    Graphics g,
                    JComponent c,
                    Rectangle r
            ) {

                if (r.isEmpty() || !bar.isEnabled()) {
                    return;
                }

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setColor(
                        isThumbRollover()
                                ? LIGHT_WINE
                                : BORDER
                );

                g2.fillRoundRect(
                        r.x + 2,
                        r.y + 2,
                        Math.max(0, r.width - 4),
                        Math.max(0, r.height - 4),
                        8,
                        8
                );

                g2.dispose();
            }
        });

        bar.setBorder(null);

        bar.setBackground(PLUM);

        bar.setPreferredSize(
                new Dimension(10, 0)
        );

        bar.setUnitIncrement(24);
    }
}
