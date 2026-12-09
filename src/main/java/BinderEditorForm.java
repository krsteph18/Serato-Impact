
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class BinderEditorForm {

    private JPanel mainPanel;
    private JTextField txtName;
    private JTextField txtDescription;
    private JCheckBox chkPublic;

    // ==============================
    // COLOR PALETTE
    // ==============================

    private static final Color PLUM =
            new Color(0x44142C);

    private static final Color WINE =
            new Color(0x642444);

    private static final Color LIGHT_WINE =
            new Color(0xD5ABC4);

    private static final Color PINK =
            new Color(0xE7B4CE);

    private static final Color DARK_TEXT =
            new Color(0x351525);

    // ==============================
    // CONSTRUCTOR
    // ==============================

    public BinderEditorForm(Binder existing) {

        requireForm();

        if (existing != null) {
            txtName.setText(existing.getName());
            txtDescription.setText(existing.getDescription());
            chkPublic.setSelected(existing.isPublic());
        } else {
            chkPublic.setSelected(true);
        }

        styleComponents();
    }

    // ==============================
    // SHOW CUSTOM DIALOG
    // ==============================

    public static BinderEditorForm show(
            Component parent,
            Binder existing
    ) {

        BinderEditorForm form =
                new BinderEditorForm(existing);

        Window owner = SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                existing == null ? "Create Binder" : "Edit Binder",
                Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        // ==============================
        // MAIN DIALOG CONTAINER
        // ==============================

        JPanel root = new JPanel(new BorderLayout(0, 12));

        root.setBackground(PLUM);

        root.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(WINE, 1),
                        new EmptyBorder(16, 16, 16, 16)
                )
        );

        // ==============================
        // TITLE
        // ==============================

        JLabel title = new JLabel(
                existing == null ? "Create Binder" : "Edit Binder"
        );

        title.setForeground(Color.WHITE);

        title.setFont(
                new Font("SansSerif", Font.BOLD, 20)
        );

        title.setBorder(
                new EmptyBorder(0, 0, 6, 0)
        );

        root.add(title, BorderLayout.NORTH);

        // ==============================
        // FORM CONTENT
        // ==============================

        root.add(form.mainPanel, BorderLayout.CENTER);

        // ==============================
        // BUTTON PANEL
        // ==============================

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );

        buttonPanel.setBackground(PLUM);

        JButton btnSave = createButton(
                "SAVE CHANGES",
                true
        );

        JButton btnCancel = createButton(
                "CANCEL",
                false
        );

        buttonPanel.add(btnSave);
        buttonPanel.add(btnCancel);

        root.add(buttonPanel, BorderLayout.SOUTH);

        // ==============================
        // BUTTON ACTIONS
        // ==============================

        final BinderEditorForm[] result = {null};

        btnSave.addActionListener(e -> {

            if (form.getName().isEmpty()) {

                JOptionPane.showMessageDialog(
                        dialog,
                        "Please enter a binder name.",
                        "Missing Binder Name",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            result[0] = form;
            dialog.dispose();
        });

        btnCancel.addActionListener(e -> {
            dialog.dispose();
        });

        // ESCAPE KEY = CANCEL

        root.getInputMap(
                JComponent.WHEN_IN_FOCUSED_WINDOW
        ).put(
                KeyStroke.getKeyStroke("ESCAPE"),
                "cancel"
        );

        root.getActionMap().put(
                "cancel",
                new AbstractAction() {
                    @Override
                    public void actionPerformed(
                            java.awt.event.ActionEvent e
                    ) {
                        dialog.dispose();
                    }
                }
        );

        // ==============================
        // DISPLAY
        // ==============================

        dialog.setContentPane(root);

        dialog.pack();

        dialog.setMinimumSize(
                new Dimension(600, dialog.getHeight())
        );

        dialog.setLocationRelativeTo(parent);

        dialog.setVisible(true);

        return result[0];
    }

    // ==============================
    // CUSTOM BUTTON DESIGN
    // ==============================

    private static JButton createButton(
            String text,
            boolean primary
    ) {

        JButton button = new JButton(text) {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                Color background = primary
                        ? PINK
                        : PLUM;

                if (getModel().isPressed()) {
                    background = primary
                            ? LIGHT_WINE
                            : WINE;
                }

                g2.setColor(background);

                g2.fillRoundRect(
                        0, 0,
                        getWidth(),
                        getHeight(),
                        14, 14
                );

                g2.setColor(primary ? PINK : LIGHT_WINE);

                g2.setStroke(new BasicStroke(1));

                g2.drawRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        14, 14
                );

                g2.dispose();

                super.paintComponent(g);
            }
        };

        button.setForeground(
                primary ? DARK_TEXT : LIGHT_WINE
        );

        button.setFont(
                new Font("SansSerif", Font.BOLD, 13)
        );

        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);

        button.setBorder(
                new EmptyBorder(10, 18, 10, 18)
        );

        button.setPreferredSize(
                new Dimension(
                        primary ? 170 : 106,
                        48
                )
        );

        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        return button;
    }

    // ==============================
    // COMPONENT STYLING
    // ==============================

    private void styleComponents() {

        mainPanel.setBackground(PLUM);
        mainPanel.setOpaque(true);

        mainPanel.setBorder(
                new EmptyBorder(16, 16, 16, 16)
        );

        styleTextField(txtName);
        styleTextField(txtDescription);

        for (Component component : mainPanel.getComponents()) {

            if (component instanceof JLabel) {

                JLabel label = (JLabel) component;

                label.setForeground(LIGHT_WINE);

                label.setFont(
                        new Font(
                                "SansSerif",
                                Font.BOLD,
                                14
                        )
                );

                label.setBorder(
                        new EmptyBorder(8, 8, 8, 12)
                );
            }
        }

        // CHECKBOX

        chkPublic.setForeground(LIGHT_WINE);
        chkPublic.setBackground(PLUM);

        chkPublic.setOpaque(false);
        chkPublic.setFocusPainted(false);

        chkPublic.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        13
                )
        );

        chkPublic.setBorder(
                new EmptyBorder(8, 4, 8, 4)
        );

        chkPublic.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );
    }

    // ==============================
    // TEXT FIELD STYLING
    // ==============================

    private void styleTextField(JTextField field) {

        field.setBackground(PINK);
        field.setForeground(DARK_TEXT);

        field.setCaretColor(WINE);
        field.setOpaque(true);

        field.setFont(
                new Font(
                        "SansSerif",
                        Font.PLAIN,
                        14
                )
        );

        field.setBorder(
                BorderFactory.createCompoundBorder(

                        BorderFactory.createLineBorder(
                                WINE,
                                1
                        ),

                        new EmptyBorder(
                                9, 12, 9, 12
                        )
                )
        );

        field.setPreferredSize(
                new Dimension(440, 44)
        );
    }

    // ==============================
    // GETTERS
    // ==============================

    public String getName() {
        return txtName.getText().trim();
    }

    public String getDescription() {
        return txtDescription.getText().trim();
    }

    public boolean isPublic() {
        return chkPublic.isSelected();
    }

    // ==============================
    // FORM VALIDATION
    // ==============================

    private void requireForm() {

        if (mainPanel == null ||
                txtName == null ||
                txtDescription == null ||
                chkPublic == null) {

            throw new IllegalStateException(
                    "BinderEditorForm.form was not initialized. " +
                            "Build with IntelliJ Swing UI Designer " +
                            "(binary class files)."
            );
        }
    }
}
