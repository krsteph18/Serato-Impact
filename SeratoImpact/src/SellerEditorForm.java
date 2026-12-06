
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class SellerEditorForm {

    // ==================== COLOR PALETTE ====================

    private static final Color BASE = new Color(0x200D1B);
    private static final Color PLUM = new Color(0x44142C);
    private static final Color WINE = new Color(0x642444);

    private static final Color MIST = new Color(0xE4E4EC);
    private static final Color WHITE = Color.WHITE;
    private static final Color LIGHT_WINE = new Color(0xD5ABC4);
    private static final Color BORDER = new Color(0xA46B8A);
    private static final Color MUTED = new Color(0xBA91A9);

    // ==================== COMPONENTS ====================

    private JPanel mainPanel;

    private JTextField txtName;
    private JTextField txtContact;

    private boolean accepted = false;

    // ==================== DIMENSIONS ====================

    private static final int DIALOG_WIDTH = 640;
    private static final int DIALOG_HEIGHT = 390;

    private static final int FIELD_WIDTH = 460;
    private static final int FIELD_HEIGHT = 42;

    // ==================== CONSTRUCTOR ====================

    public SellerEditorForm(User existing) {

        requireForm();

        // Populate existing information.

        if (existing != null) {
            txtName.setText(existing.getDisplayName());
            txtContact.setText(existing.getContact());
        }

        buildLayout();
    }

    // ==================== MAIN LAYOUT ====================

    private void buildLayout() {

        mainPanel.removeAll();

        mainPanel.setLayout(new BorderLayout(0, 20));
        mainPanel.setBackground(BASE);

        mainPanel.setBorder(
                new EmptyBorder(25, 30, 25, 30)
        );

        // ==================== HEADER ====================

        JPanel header = new JPanel();

        header.setLayout(
                new BoxLayout(header, BoxLayout.Y_AXIS)
        );

        header.setOpaque(false);

        JLabel brand = label(
                "SERATO IMPACT",
                LIGHT_WINE,
                Font.BOLD,
                12
        );

        JLabel title = label(
                "Seller Profile",
                WHITE,
                Font.BOLD,
                24
        );

        JLabel subtitle = label(
                "Manage your seller information.",
                MIST,
                Font.PLAIN,
                13
        );

        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(brand);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(3));
        header.add(subtitle);

        // ==================== FORM CARD ====================

        RoundedPanel card = new RoundedPanel(
                PLUM,
                BORDER,
                16
        );

        card.setLayout(
                new GridBagLayout()
        );

        card.setBorder(
                new EmptyBorder(25, 30, 25, 30)
        );

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.insets = new Insets(12, 10, 12, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Seller name

        JLabel lblName = label(
                "Seller display name",
                MIST,
                Font.PLAIN,
                13
        );

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.35;

        card.add(lblName, gbc);

        styleTextField(txtName);

        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 0.65;

        card.add(txtName, gbc);

        // Contact

        JLabel lblContact = label(
                "Contact / message details",
                MIST,
                Font.PLAIN,
                13
        );

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.35;

        card.add(lblContact, gbc);

        styleTextField(txtContact);

        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 0.65;

        card.add(txtContact, gbc);

        // ==================== FOOTER ====================

        JPanel footer = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 12, 0)
        );

        footer.setOpaque(false);

        JButton btnCancel = new RoundedButton("CANCEL", false);
        JButton btnSave = new RoundedButton("SAVE CHANGES", true);

        footer.add(btnCancel);
        footer.add(btnSave);

        // ==================== ASSEMBLE ====================

        mainPanel.add(header, BorderLayout.NORTH);
        mainPanel.add(card, BorderLayout.CENTER);
        mainPanel.add(footer, BorderLayout.SOUTH);

        // Button actions

        btnCancel.addActionListener(e -> {
            accepted = false;

            Window window = SwingUtilities.getWindowAncestor(mainPanel);

            if (window != null) {
                window.dispose();
            }
        });

        btnSave.addActionListener(e -> save());

        txtName.addActionListener(e -> save());
        txtContact.addActionListener(e -> save());

        mainPanel.revalidate();
        mainPanel.repaint();
    }

    // ==================== SAVE VALIDATION ====================

    private void save() {

        if (txtName.getText().trim().isEmpty()) {

            JOptionPane.showMessageDialog(
                    mainPanel,
                    "Seller name is required.",
                    "Missing Information",
                    JOptionPane.WARNING_MESSAGE
            );

            txtName.requestFocusInWindow();

            return;
        }

        accepted = true;

        Window window = SwingUtilities.getWindowAncestor(mainPanel);

        if (window != null) {
            window.dispose();
        }
    }

    // ==================== SHOW DIALOG ====================

    public static SellerEditorForm show(
            Component parent,
            User existing
    ) {

        SellerEditorForm form = new SellerEditorForm(existing);

        Window owner = parent == null
                ? null
                : SwingUtilities.getWindowAncestor(parent);

        String title = existing == null
                ? "New Seller Profile"
                : "Edit Seller Profile";

        JDialog dialog = new JDialog(
                owner,
                title,
                Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        dialog.setContentPane(form.mainPanel);

        dialog.setSize(
                DIALOG_WIDTH,
                DIALOG_HEIGHT
        );

        dialog.setMinimumSize(
                new Dimension(DIALOG_WIDTH, DIALOG_HEIGHT)
        );

        dialog.setResizable(false);

        dialog.setLocationRelativeTo(parent);

        dialog.setVisible(true);

        return form.accepted ? form : null;
    }

    // ==================== GETTERS ====================

    public String getName() {
        return txtName.getText().trim();
    }

    public String getContact() {
        return txtContact.getText().trim();
    }

    // ==================== TEXT FIELD STYLING ====================

    private void styleTextField(JTextField field) {

        field.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        field.setForeground(PLUM);
        field.setBackground(LIGHT_WINE);
        field.setCaretColor(PLUM);

        field.setPreferredSize(
                new Dimension(FIELD_WIDTH, FIELD_HEIGHT)
        );

        field.setMinimumSize(
                new Dimension(FIELD_WIDTH, FIELD_HEIGHT)
        );

        field.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        BorderFactory.createEmptyBorder(8, 12, 8, 12)
                )
        );

        field.setOpaque(true);
    }


    // ==================== LABEL HELPER ====================

    private static JLabel label(
            String text,
            Color color,
            int style,
            int size
    ) {

        JLabel label = new JLabel(text);

        label.setForeground(color);

        label.setFont(
                new Font("SansSerif", style, size)
        );

        return label;
    }

    // ==================== ROUNDED PANEL ====================

    private static final class RoundedPanel extends JPanel {

        private final Color fill;
        private final Color outline;
        private final int arc;

        RoundedPanel(
                Color fill,
                Color outline,
                int arc
        ) {

            this.fill = fill;
            this.outline = outline;
            this.arc = arc;

            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(fill);

            g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    arc, arc
            );

            if (outline != null) {

                g2.setColor(outline);

                g2.drawRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        arc, arc
                );
            }

            g2.dispose();
        }
    }


    private static final class RoundedButton extends JButton {

        private final boolean primary;
        private boolean hovered = false;

        RoundedButton(String text, boolean primary) {
            super(text);

            this.primary = primary;

            setFont(new Font("SansSerif", Font.BOLD, 12));
            setForeground(primary ? PLUM : LIGHT_WINE);

            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);

            setPreferredSize(
                    new Dimension(primary ? 190 : 160, 44)
            );

            setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );

            addMouseListener(new java.awt.event.MouseAdapter() {

                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            Color background;

            if (primary) {
                background = hovered
                        ? LIGHT_WINE
                        : new Color(0xE4E4EC);
            } else {
                background = hovered
                        ? WINE
                        : BASE;
            }

            g2.setColor(background);

            g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    14, 14
            );

            g2.setColor(primary ? LIGHT_WINE : BORDER);

            g2.drawRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    14, 14
            );

            g2.dispose();

            setForeground(primary ? PLUM : LIGHT_WINE);

            super.paintComponent(g);
        }
    }


    // ==================== FORM VALIDATION ====================

    private void requireForm() {

        if (mainPanel == null ||
                txtName == null ||
                txtContact == null) {

            throw new IllegalStateException(
                    "SellerEditorForm.form was not initialized. " +
                            "Check the IntelliJ Swing UI Designer field bindings."
            );
        }
    }
}
