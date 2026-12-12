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

            lblTotal.setText("PHP " + amount.setScale(
                    digits, RoundingMode.UNNECESSARY).toPlainString());

            btnPlaceOrder.setEnabled(!cart.isEmpty());

        } catch (IllegalArgumentException ex) {

            lblTotal.setText("Unavailable — review cart");
            btnPlaceOrder.setEnabled(false);

            JOptionPane.showMessageDialog(
                    dialog,
                    ex.getMessage() == null ? "Please review your cart and try again." : ex.getMessage(),
                    "Review Your Cart",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void placeOrder() {
        try {
            List<Order> orders = signedInUser == null
                    ? CheckoutService.checkout(
                    marketplace,
                    cart,
                    txtBuyerName.getText(),
                    txtBuyerContact.getText())
                    : CheckoutService.checkoutForSignedInUser(
                    marketplace,
                    cart,
                    signedInUser);

            save.run();
            placed = true;

            StringBuilder details = new StringBuilder();
            BigDecimal total = BigDecimal.ZERO;


            for (Order order : orders) {
                User seller = marketplace.findSellerById(order.getSellerId());

                if (details.length() > 0) {
                    details.append("\n\n");
                }

                details.append("ORDER #").append(order.getShortId())
                        .append("\nSeller: ").append(seller == null
                                ? "Unknown" : seller.getDisplayName())
                        .append("\nContact: ").append(seller == null
                                || seller.getContact() == null
                                || seller.getContact().isBlank()
                                ? "Not provided" : seller.getContact());

                details.append("\n\nITEMS PURCHASED:");

                for (OrderItem item : order.getItems()) {
                    details.append("\n  • ").append(item.getCardName());
                }

                details.append("\n\nOrder Amount: PHP ")
                        .append(order.getTotal().toPlainString());

                total = total.add(order.getTotal());
            }


            Color PLUM = new Color(0x1B0915);
            Color WINE = new Color(0x321024);
            Color LIGHT_WINE = new Color(0x481A32);
            Color PINK = new Color(0xE7B4CE);
            Color LIGHT_PINK = new Color(0xF7EAF1);
            Color TEXT = new Color(0xFFFFFF);
            Color MUTED = new Color(0xD5ABC4);

            JPanel receiptPanel = new JPanel(new BorderLayout(0, 0));
            receiptPanel.setBackground(WINE);
            receiptPanel.setPreferredSize(new Dimension(650, 700));
            receiptPanel.setBorder(BorderFactory.createLineBorder(PLUM, 8));

            JPanel header = new JPanel();
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.setBackground(PLUM);
            header.setBorder(BorderFactory.createEmptyBorder(22, 24, 15, 24));

            JLabel brand = new JLabel("SERATO IMPACT / MARKETPLACE");
            brand.setFont(new Font("SansSerif", Font.BOLD, 11));
            brand.setForeground(MUTED);

            JLabel heading = new JLabel("Order Placed!");
            heading.setFont(new Font("SansSerif", Font.BOLD, 27));
            heading.setForeground(TEXT);

            JLabel subtitle = new JLabel("Your purchase has been recorded!");
            subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
            subtitle.setForeground(MUTED);

            JLabel instructions = new JLabel(
                    "Please coordinate cash payment and card pickup directly with each seller."
            );
            instructions.setFont(new Font("SansSerif", Font.PLAIN, 12));
            instructions.setForeground(MUTED);

            JSeparator separator = new JSeparator();
            separator.setForeground(LIGHT_WINE);
            separator.setBackground(LIGHT_WINE);

            header.add(brand);
            header.add(Box.createVerticalStrut(15));
            header.add(heading);
            header.add(Box.createVerticalStrut(10));
            header.add(separator);
            header.add(Box.createVerticalStrut(12));
            header.add(subtitle);
            header.add(Box.createVerticalStrut(5));
            header.add(instructions);

            receiptPanel.add(header, BorderLayout.NORTH);

            JPanel center = new JPanel();
            center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
            center.setBackground(WINE);
            center.setBorder(BorderFactory.createEmptyBorder(18, 20, 12, 20));

            JLabel detailsHeading = new JLabel("ORDER DETAILS");
            detailsHeading.setFont(new Font("SansSerif", Font.BOLD, 12));
            detailsHeading.setForeground(PINK);
            detailsHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

            center.add(detailsHeading);
            center.add(Box.createVerticalStrut(10));

            JTextArea detailsArea = new JTextArea(details.toString());
            detailsArea.setEditable(false);
            detailsArea.setFocusable(false);
            detailsArea.setLineWrap(true);
            detailsArea.setWrapStyleWord(true);
            detailsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            detailsArea.setForeground(TEXT);
            detailsArea.setBackground(LIGHT_WINE);
            detailsArea.setBorder(BorderFactory.createEmptyBorder(13, 15, 13, 15));
            detailsArea.setCaretPosition(0);

            detailsArea.setRows(Math.max(3, details.toString().split("\n").length));
            detailsArea.setColumns(55);
            detailsArea.setLineWrap(true);
            detailsArea.setWrapStyleWord(true);
            detailsArea.setBackground(LIGHT_WINE);
            detailsArea.setForeground(TEXT);
            detailsArea.setEditable(false);
            detailsArea.setFocusable(false);
            detailsArea.setBorder(BorderFactory.createEmptyBorder(13, 15, 13, 15));
            detailsArea.setCaretPosition(0);

            detailsArea.setAlignmentX(Component.LEFT_ALIGNMENT);

            // SCROLLABLE ORDER DETAILS
            // SCROLLABLE ORDER DETAILS
            JScrollPane detailsScroll = new JScrollPane(
                    detailsArea,
                    JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            );

            detailsScroll.setBorder(BorderFactory.createLineBorder(PLUM));
            detailsScroll.setBackground(LIGHT_WINE);
            detailsScroll.getViewport().setBackground(LIGHT_WINE);

// Scrollbar styling
            JScrollBar verticalBar = detailsScroll.getVerticalScrollBar();
            verticalBar.setBackground(LIGHT_WINE);
            verticalBar.setForeground(PINK);
            verticalBar.setUnitIncrement(16);

// ACTUAL CONTAINER SIZE
            Dimension detailsSize = new Dimension(620, 250);

            detailsScroll.setPreferredSize(detailsSize);
            detailsScroll.setMinimumSize(detailsSize);
            detailsScroll.setMaximumSize(
                    new Dimension(Integer.MAX_VALUE, 250)
            );

            detailsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

            center.add(detailsScroll);
            center.add(Box.createVerticalStrut(12));

            JPanel totalPanel = new JPanel(new BorderLayout());
            totalPanel.setBackground(LIGHT_WINE);
            totalPanel.setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));
            totalPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            totalPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 65));

            JLabel totalHeading = new JLabel("ORDER TOTAL");
            totalHeading.setFont(new Font("SansSerif", Font.BOLD, 11));
            totalHeading.setForeground(MUTED);

            int digits = Math.max(2, total.stripTrailingZeros().scale());

            JLabel totalAmount = new JLabel(
                    "PHP " + total.setScale(digits, RoundingMode.UNNECESSARY).toPlainString()
            );
            totalAmount.setFont(new Font("SansSerif", Font.BOLD, 20));
            totalAmount.setForeground(TEXT);

            totalPanel.add(totalHeading, BorderLayout.WEST);
            totalPanel.add(totalAmount, BorderLayout.EAST);

            center.add(totalPanel);
            center.add(Box.createVerticalStrut(12));

            JLabel payment = new JLabel(
                    "Payment: Cash on pickup"
            );
            payment.setFont(new Font("SansSerif", Font.PLAIN, 12));
            payment.setForeground(TEXT);
            payment.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel reminder = new JLabel(
                    "Keep your order numbers for pickup."
            );
            reminder.setFont(new Font("SansSerif", Font.PLAIN, 11));
            reminder.setForeground(MUTED);
            reminder.setAlignmentX(Component.LEFT_ALIGNMENT);

            center.add(payment);
            center.add(Box.createVerticalStrut(5));
            center.add(reminder);

            receiptPanel.add(center, BorderLayout.CENTER);

            JPanel footer = new JPanel(new BorderLayout());
            footer.setBackground(WINE);
            footer.setBorder(BorderFactory.createEmptyBorder(10, 20, 18, 20));

            JSeparator footerSeparator = new JSeparator();
            footerSeparator.setForeground(LIGHT_WINE);

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 10));
            buttonPanel.setBackground(WINE);

            JButton continueButton = new JButton("Continue Browsing  →");
            continueButton.setFont(new Font("SansSerif", Font.BOLD, 12));
            continueButton.setForeground(PLUM);
            continueButton.setBackground(LIGHT_PINK);
            continueButton.setFocusPainted(false);
            continueButton.setOpaque(true);
            continueButton.setBorderPainted(false);
            continueButton.setBorder(
                    BorderFactory.createEmptyBorder(12, 30, 12, 30)
            );
            continueButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

            buttonPanel.add(continueButton);

            footer.add(footerSeparator, BorderLayout.NORTH);
            footer.add(buttonPanel, BorderLayout.SOUTH);

            receiptPanel.add(footer, BorderLayout.SOUTH);

            JDialog receiptDialog = new JDialog(
                    dialog,
                    "Order Placed!",
                    Dialog.ModalityType.APPLICATION_MODAL
            );

            receiptDialog.setUndecorated(true);
            receiptDialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            receiptDialog.setContentPane(receiptPanel);

            continueButton.addActionListener(e -> receiptDialog.dispose());

            receiptDialog.getRootPane().registerKeyboardAction(
                    e -> receiptDialog.dispose(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW
            );

            receiptDialog.pack();
            receiptDialog.setLocationRelativeTo(dialog);
            receiptDialog.setVisible(true);

            closeDialog();

        } catch (IllegalArgumentException | IllegalStateException ex) {

            JOptionPane.showMessageDialog(
                    dialog,
                    ex.getMessage() == null ? "Please try again." : ex.getMessage(),
                    "Cannot Confirm Purchase",
                    JOptionPane.ERROR_MESSAGE
            );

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
