
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * Checkout form; cash-on-pickup is recorded, not online payment.
 * Visual layout is handled directly in Java.
 */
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


    // ==============================
    // COLOR PALETTE
    // ==============================

    private static final Color BASE =
            new Color(0x200D1B);

    private static final Color PLUM =
            new Color(0x44142C);

    private static final Color WINE =
            new Color(0x642444);

    private static final Color PINK =
            new Color(0xE7B4CE);

    private static final Color LIGHT_WINE =
            new Color(0xD5ABC4);

    private static final Color DARK_TEXT =
            new Color(0x351525);

    private static final Color MIST =
            new Color(0xE4E4EC);

    private static final Color BORDER =
            new Color(0xA46B8A);

    private static final Color MUTED =
            new Color(0xBA91A9);


    // ==============================
    // CONSTRUCTOR
    // ==============================

    public CheckoutForm(
            Marketplace marketplace,
            Cart cart,
            Runnable save
    ) {

        this.marketplace = marketplace;
        this.cart = cart;
        this.save = save;

        requireForm();

        styleComponents();

        btnPlaceOrder.addActionListener(e -> placeOrder());

        btnCancel.addActionListener(e -> closeDialog());
    }


    // ==============================
    // SHOW DIALOG
    // ==============================

    public boolean showDialog(JFrame parent) {

        placed = false;

        lblTotal.setText(
                "PHP " +
                        CheckoutService.currentTotal(
                                marketplace,
                                cart
                        ).toPlainString()
        );

        dialog = new JDialog(
                parent,
                "Checkout",
                true
        );

        dialog.setUndecorated(true);

        dialog.setDefaultCloseOperation(
                WindowConstants.DISPOSE_ON_CLOSE
        );

        dialog.setContentPane(mainPanel);

        // ESCAPE = CANCEL

        dialog.getRootPane().registerKeyboardAction(
                e -> closeDialog(),

                KeyStroke.getKeyStroke(
                        KeyEvent.VK_ESCAPE,
                        0
                ),

                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        // ENTER = PLACE ORDER

        dialog.getRootPane().setDefaultButton(
                btnPlaceOrder
        );

        dialog.pack();

        dialog.setMinimumSize(
                new Dimension(560, 450)
        );

        dialog.setLocationRelativeTo(parent);

        dialog.setVisible(true);

        return placed;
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
    // PLACE ORDER
    // ==============================

    private void placeOrder() {

        try {

            List<Order> orders = CheckoutService.checkout(
                    marketplace,
                    cart,
                    txtBuyerName.getText(),
                    txtBuyerContact.getText()
            );

            save.run();

            placed = true;

            StringBuilder receipt = new StringBuilder(

                    "Order placed successfully!\n\n" +
                            "Please coordinate pickup and payment " +
                            "with each seller.\n\n"

            );

            for (Order order : orders) {

                User seller = marketplace.findSellerById(
                        order.getSellerId()
                );

                receipt.append("Order #")
                        .append(order.getShortId())

                        .append("\nSeller: ")
                        .append(
                                seller == null
                                        ? "Unknown"
                                        : seller.getDisplayName()
                        )

                        .append("\nContact: ")
                        .append(
                                seller == null
                                        ? "Not provided"
                                        : seller.getContact()
                        )

                        .append("\nTotal: PHP ")
                        .append(order.getTotal().toPlainString())

                        .append("\n\n");
            }

            JOptionPane.showMessageDialog(
                    dialog,
                    receipt.toString(),
                    "Order Confirmation",
                    JOptionPane.INFORMATION_MESSAGE
            );

            dialog.dispose();

        } catch (IllegalArgumentException ex) {

            JOptionPane.showMessageDialog(
                    dialog,
                    ex.getMessage(),
                    "Cannot Place Order",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }


    // ==============================
    // FORM VALIDATION
    // ==============================

    private void requireForm() {

        if (mainPanel == null ||
                lblHeading == null ||
                lblName == null ||
                lblContact == null ||
                lblTotal == null ||
                txtBuyerName == null ||
                txtBuyerContact == null ||
                btnPlaceOrder == null ||
                btnCancel == null) {

            throw new IllegalStateException(
                    "CheckoutForm.form is not initialized. " +
                            "Check your IntelliJ GUI Designer bindings."
            );
        }
    }


    // ==============================
    // STYLE COMPONENTS
    // ==============================

    private void styleComponents() {

        // DETACH COMPONENTS FROM ORIGINAL FORM LAYOUT

        mainPanel.removeAll();

        detach(lblHeading);
        detach(lblName);
        detach(lblContact);
        detach(lblTotal);

        detach(txtBuyerName);
        detach(txtBuyerContact);

        detach(btnPlaceOrder);
        detach(btnCancel);


        // MAIN PANEL

        mainPanel.setLayout(
                new BorderLayout(0, 16)
        );

        mainPanel.setBackground(BASE);

        mainPanel.setOpaque(true);

        mainPanel.setBorder(
                BorderFactory.createCompoundBorder(

                        BorderFactory.createLineBorder(BORDER),

                        new EmptyBorder(
                                20, 22, 20, 22
                        )
                )
        );


        // ==============================
        // HEADER
        // ==============================

        JPanel header = transparent(
                new BorderLayout(0, 10)
        );

        JPanel headingContent = transparent(
                new BorderLayout(0, 5)
        );

        JLabel eyebrow = new JLabel(
                "SERATO IMPACT / MARKETPLACE"
        );

        eyebrow.setForeground(LIGHT_WINE);

        eyebrow.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        11
                )
        );

        lblHeading.setText("Checkout");

        lblHeading.setForeground(Color.WHITE);

        lblHeading.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        25
                )
        );

        lblHeading.setBorder(null);

        lblHeading.setOpaque(false);

        JLabel subtitle = new JLabel(
                "Cash on Pickup"
        );

        subtitle.setForeground(LIGHT_WINE);

        subtitle.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        13
                )
        );

        JPanel titleStack = transparent(
                new GridLayout(3, 1, 0, 3)
        );

        titleStack.add(eyebrow);
        titleStack.add(lblHeading);
        titleStack.add(subtitle);


        // CLOSE BUTTON

        JButton btnClose = new RoundButton(
                "\u00D7",
                false
        );

        btnClose.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        23
                )
        );

        btnClose.setPreferredSize(
                new Dimension(42, 46)
        );

        btnClose.setToolTipText("Close checkout");

        btnClose.addActionListener(e -> closeDialog());


        JPanel closeHolder = transparent(
                new FlowLayout(FlowLayout.RIGHT, 0, 0)
        );

        closeHolder.add(btnClose);

        header.add(
                titleStack,
                BorderLayout.CENTER
        );

        header.add(
                closeHolder,
                BorderLayout.EAST
        );

        header.add(
                separator(),
                BorderLayout.SOUTH
        );

        enableDrag(eyebrow, lblHeading, subtitle, titleStack);


        // ==============================
        // FORM CONTENT
        // ==============================

        JPanel content = transparent(
                new BorderLayout(0, 16)
        );

        JPanel fields = new JPanel();

        fields.setLayout(
                new BoxLayout(
                        fields,
                        BoxLayout.Y_AXIS
                )
        );

        fields.setBackground(PLUM);

        fields.setOpaque(true);

        fields.setBorder(
                new EmptyBorder(
                        16, 16, 16, 16
                )
        );


        // BUYER NAME

        styleLabel(lblName);

        lblName.setText("Buyer name");

        styleTextField(txtBuyerName);

        JPanel nameGroup = createFieldGroup(
                lblName,
                txtBuyerName
        );


        // BUYER CONTACT

        styleLabel(lblContact);

        lblContact.setText(
                "Buyer contact (email or mobile)"
        );

        styleTextField(txtBuyerContact);

        JPanel contactGroup = createFieldGroup(
                lblContact,
                txtBuyerContact
        );


        fields.add(nameGroup);

        fields.add(Box.createVerticalStrut(18));

        fields.add(contactGroup);


        // ==============================
        // ORDER TOTAL
        // ==============================

        JPanel totalPanel = transparent(
                new BorderLayout(0, 8)
        );

        totalPanel.setBackground(WINE);

        totalPanel.setOpaque(true);

        totalPanel.setBorder(
                new EmptyBorder(
                        14, 16, 14, 16
                )
        );

        JLabel totalHeading = new JLabel(
                "ORDER TOTAL"
        );

        totalHeading.setForeground(LIGHT_WINE);

        totalHeading.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        11
                )
        );

        lblTotal.setForeground(Color.WHITE);

        lblTotal.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        25
                )
        );

        lblTotal.setBorder(null);

        lblTotal.setOpaque(false);

        JLabel paymentNote = new JLabel(
                "Cash payment upon pickup"
        );

        paymentNote.setForeground(LIGHT_WINE);

        paymentNote.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        12
                )
        );

        JPanel totalInfo = transparent(
                new BorderLayout(0, 5)
        );

        totalInfo.add(
                totalHeading,
                BorderLayout.NORTH
        );

        totalInfo.add(
                lblTotal,
                BorderLayout.CENTER
        );

        totalInfo.add(
                paymentNote,
                BorderLayout.SOUTH
        );

        totalPanel.add(
                totalInfo,
                BorderLayout.CENTER
        );


        // CONTENT LAYOUT

        JPanel contentStack = transparent(
                new BorderLayout(0, 16)
        );

        contentStack.add(
                fields,
                BorderLayout.NORTH
        );

        contentStack.add(
                totalPanel,
                BorderLayout.CENTER
        );

        content.add(
                contentStack,
                BorderLayout.NORTH
        );


        // ==============================
        // FOOTER BUTTONS
        // ==============================

        styleButton(btnPlaceOrder, true);

        styleButton(btnCancel, false);

        btnPlaceOrder.setText("PLACE ORDER \u2192");

        btnCancel.setText("CANCEL");

        JPanel footer = transparent(
                new BorderLayout(0, 12)
        );

        footer.add(
                separator(),
                BorderLayout.NORTH
        );

        JPanel buttonPanel = transparent(
                new FlowLayout(
                        FlowLayout.RIGHT,
                        10,
                        0
                )
        );

        buttonPanel.add(btnCancel);

        buttonPanel.add(btnPlaceOrder);

        footer.add(
                buttonPanel,
                BorderLayout.SOUTH
        );


        // ==============================
        // FINAL LAYOUT
        // ==============================

        mainPanel.add(
                header,
                BorderLayout.NORTH
        );

        mainPanel.add(
                content,
                BorderLayout.CENTER
        );

        mainPanel.add(
                footer,
                BorderLayout.SOUTH
        );

        mainPanel.setPreferredSize(
                new Dimension(620, 480)
        );

        mainPanel.revalidate();

        mainPanel.repaint();
    }


    // ==============================
    // FIELD GROUP
    // ==============================

    private JPanel createFieldGroup(
            JLabel label,
            JTextField field
    ) {

        JPanel group = transparent(
                new BorderLayout(0, 9)
        );

        label.setBorder(null);

        resetSize(label);

        resetSize(field);

        field.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        44
                )
        );

        group.add(
                label,
                BorderLayout.NORTH
        );

        group.add(
                field,
                BorderLayout.CENTER
        );

        return group;
    }


    // ==============================
    // LABEL STYLING
    // ==============================

    private void styleLabel(JLabel label) {

        label.setForeground(LIGHT_WINE);

        label.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        14
                )
        );

        label.setOpaque(false);

        label.setBorder(null);
    }


    // ==============================
    // TEXT FIELD STYLING
    // ==============================

    private void styleTextField(JTextField field) {

        field.setBackground(PINK);

        field.setForeground(DARK_TEXT);

        field.setCaretColor(WINE);

        field.setSelectionColor(WINE);

        field.setSelectedTextColor(Color.WHITE);

        field.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        14
                )
        );

        field.setOpaque(true);

        field.setBorder(
                BorderFactory.createCompoundBorder(

                        BorderFactory.createLineBorder(
                                WINE,
                                1
                        ),

                        new EmptyBorder(
                                10, 12, 10, 12
                        )
                )
        );

        field.setPreferredSize(
                new Dimension(440, 44)
        );
    }


    // ==============================
    // BUTTON STYLING
    // ==============================

    private void styleButton(
            JButton button,
            boolean primary
    ) {

        button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {

            @Override
            public void paint(Graphics g, JComponent c) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                ButtonModel model = button.getModel();

                Color fill = primary
                        ? model.isPressed()
                        ? LIGHT_WINE
                        : model.isRollover()
                        ? Color.WHITE
                        : MIST

                        : model.isPressed()
                        ? WINE
                        : model.isRollover()
                        ? PLUM
                        : BASE;

                g2.setColor(fill);

                g2.fillRoundRect(
                        0, 0,
                        c.getWidth() - 1,
                        c.getHeight() - 1,
                        12, 12
                );

                if (!primary) {

                    g2.setColor(BORDER);

                    g2.drawRoundRect(
                            0, 0,
                            c.getWidth() - 1,
                            c.getHeight() - 1,
                            12, 12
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
                        primary ? PLUM : LIGHT_WINE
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
                        Font.BOLD,
                        13
                )
        );

        button.setForeground(
                primary ? PLUM : LIGHT_WINE
        );

        button.setBorder(
                new EmptyBorder(
                        10, 20, 10, 20
                )
        );

        button.setOpaque(false);

        button.setContentAreaFilled(false);

        button.setFocusPainted(false);

        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        button.setPreferredSize(
                new Dimension(
                        primary ? 155 : 105,
                        46
                )
        );
    }


    // ==============================
    // CUSTOM CLOSE BUTTON
    // ==============================

    private static class RoundButton extends JButton {

        private final boolean primary;

        RoundButton(
                String text,
                boolean primary
        ) {

            super(text);

            this.primary = primary;

            setForeground(
                    primary ? PLUM : LIGHT_WINE
            );

            setBackground(BASE);

            setBorderPainted(false);

            setContentAreaFilled(false);

            setFocusPainted(false);

            setOpaque(false);

            setCursor(
                    Cursor.getPredefinedCursor(
                            Cursor.HAND_CURSOR
                    )
            );
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(
                    getModel().isPressed()
                            ? WINE
                            : BASE
            );

            g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    12, 12
            );

            g2.setColor(BORDER);

            g2.drawRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    12, 12
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }


    // ==============================
    // SEPARATOR
    // ==============================

    private static JComponent separator() {

        JPanel line = new JPanel();

        line.setBackground(BORDER);

        line.setPreferredSize(
                new Dimension(0, 1)
        );

        return line;
    }


    // ==============================
    // TRANSPARENT PANEL
    // ==============================

    private static JPanel transparent(
            LayoutManager layout
    ) {

        JPanel panel = new JPanel(layout);

        panel.setOpaque(false);

        return panel;
    }


    // ==============================
    // COMPONENT HELPERS
    // ==============================

    private static void detach(Component component) {

        if (component.getParent() != null) {

            component.getParent().remove(component);
        }
    }

    private static void resetSize(
            JComponent component
    ) {

        component.setPreferredSize(null);

        component.setMinimumSize(null);

        component.setMaximumSize(null);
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
}
