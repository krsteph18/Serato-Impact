import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;

public final class AuthForm {

    @FunctionalInterface
    public interface LoginAction {
        void accept(String email, char[] password);
    }

    @FunctionalInterface
    public interface SignupAction {
        void accept(String name, String contact, String email,
                    char[] password, char[] confirmation, AccountRole role);
    }

    private static final Color BASE = new Color(0x200D1B);
    private static final Color PLUM = new Color(0x44142C);
    private static final Color WINE = new Color(0x642444);
    private static final Color MIST = new Color(0xE4E4EC);
    private static final Color WHITE = Color.WHITE;
    private static final Color LIGHT_WINE = new Color(0xD5ABC4);
    private static final Color BORDER = new Color(0xA46B8A);
    private static final Color MUTED = new Color(0xBA91A9);


    // 1.0 = fully visible wallpaper (0% transparency).
    private static final float BACKGROUND_OPACITY = 0.10f;
    private static final int WELCOME_LOGO_WIDTH = 290;
    private static final int WELCOME_LOGO_HEIGHT = 88;
    private static final int AUTH_CARD_WIDTH = 480;
    private static final int AUTH_CONTENT_WIDTH = 380;
    private static final int FIELD_HEIGHT = 38;
    private static final int BUTTON_HEIGHT = 42;


    private JPanel mainPanel;

    private JPanel screenContainer;
    private CardLayout screenLayout;

    private JTextField txtLoginEmail;
    private JPasswordField txtLoginPassword;

    private JTextField txtSignupName;
    private JTextField txtSignupContact;
    private JTextField txtSignupEmail;
    // Bound in AuthForm.form so the role control is editable in IntelliJ GUI Designer.
    private JComboBox<AccountRole> cmbSignupRole;

    private JPasswordField txtSignupPassword;
    private JPasswordField txtSignupConfirm;

    private JButton btnLogin;
    private JButton btnSignup;

    private final LoginAction loginAction;
    private final SignupAction signupAction;
    private final Runnable guestAction;

    private static final String WELCOME = "WELCOME";
    private static final String LOGIN = "LOGIN";
    private static final String SIGNUP = "SIGNUP";

    public AuthForm(
            LoginAction login,
            SignupAction signup,
            Runnable guest
    ) {

        this.loginAction = login;
        this.signupAction = signup;
        this.guestAction = guest;

        if (mainPanel == null) {
            throw new IllegalStateException(
                    "AuthForm.form not initialized. " +
                            "Check the mainPanel field binding."
            );
        }

        buildLayout();
    }


    private void buildLayout() {

        mainPanel.removeAll();

        mainPanel.setLayout(new BorderLayout());
        mainPanel.setBackground(BASE);
        mainPanel.setOpaque(true);
        mainPanel.setBorder(null);

        // Keep the Swing Designer's bound mainPanel as the root.
        // Paint the wallpaper underneath all authentication screens.
        JPanel background = new BackgroundPanel();
        background.setLayout(new BorderLayout(0, 12));
        background.setBorder(
                BorderFactory.createEmptyBorder(24, 30, 20, 30)
        );
        mainPanel.add(background, BorderLayout.CENTER);

        JPanel heading = transparentPanel(null);

        heading.setLayout(
                new BoxLayout(heading, BoxLayout.Y_AXIS)
        );

        JLabel brand = label(
                "SERATO IMPACT",
                LIGHT_WINE,
                Font.BOLD,
                13
        );

        JLabel title = label(
                "Digital Binders",
                WHITE,
                Font.BOLD,
                26
        );

        JLabel subtitle = label(
                "Your collection, all in one place.",
                MIST,
                Font.PLAIN,
                13
        );

        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        heading.add(brand);
        heading.add(Box.createVerticalStrut(3));
        heading.add(title);
        heading.add(Box.createVerticalStrut(3));
        heading.add(subtitle);

        JPanel headerArea = transparentPanel(
                new BorderLayout(0, 12)
        );

        headerArea.add(heading, BorderLayout.CENTER);
        headerArea.add(divider(), BorderLayout.SOUTH);

        background.add(headerArea, BorderLayout.NORTH);

        screenLayout = new CardLayout();

        screenContainer = transparentPanel(screenLayout);

        screenContainer.add(createWelcomeScreen(), WELCOME);
        screenContainer.add(createLoginScreen(), LOGIN);
        screenContainer.add(createSignupScreen(), SIGNUP);

        background.add(screenContainer, BorderLayout.CENTER);

        screenLayout.show(screenContainer, WELCOME);

        mainPanel.revalidate();
        mainPanel.repaint();
    }

    private JPanel createWelcomeScreen() {

        JPanel page = transparentPanel(
                new GridBagLayout()
        );

        RoundedPanel card = new RoundedPanel(
                PLUM, null, 22
        );

        card.setLayout(
                new BoxLayout(card, BoxLayout.Y_AXIS)
        );

        card.setBorder(
                BorderFactory.createEmptyBorder(24, 45, 24, 45)
        );

        JLabel logo = createWelcomeLogo();



        JLabel title = label(
                "Your collection starts here.",
                WHITE,
                Font.BOLD,
                23
        );

        JLabel description = label(
                "<html><div style='text-align:center;'>" +
                        "Manage your binders, discover cards, and " +
                        "connect with fellow collectors." +
                        "</div></html>",
                MIST,
                Font.PLAIN,
                13
        );

        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        description.setAlignmentX(Component.CENTER_ALIGNMENT);
        description.setHorizontalAlignment(SwingConstants.CENTER);
        description.setPreferredSize(new Dimension(AUTH_CONTENT_WIDTH, 34));
        description.setMinimumSize(new Dimension(AUTH_CONTENT_WIDTH, 34));
        description.setMaximumSize(new Dimension(AUTH_CONTENT_WIDTH, 34));

        // Buttons

        JButton login = new JButton("LOG IN");
        JButton signup = new JButton("CREATE AN ACCOUNT");

        styleButton(login, true);
        styleButton(signup, false);

        setButtonSize(login);
        setButtonSize(signup);

        login.addActionListener(e -> showScreen(LOGIN));
        signup.addActionListener(e -> showScreen(SIGNUP));

        // Guest option as clickable text

        JLabel lblGuest = label(
                "Browse public binders as guest",
                LIGHT_WINE,
                Font.PLAIN,
                12
        );

        lblGuest.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblGuest.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        lblGuest.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {
                guestAction.run();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                lblGuest.setForeground(WHITE);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                lblGuest.setForeground(LIGHT_WINE);
            }
        });


        card.add(Box.createVerticalGlue());
        card.add(logo);
        card.add(Box.createVerticalStrut(28));

        card.add(title);
        card.add(Box.createVerticalStrut(12));

        card.add(description);
        card.add(Box.createVerticalStrut(22));

        card.add(login);
        card.add(Box.createVerticalStrut(12));

        card.add(signup);
        card.add(Box.createVerticalStrut(16));

        card.add(lblGuest);
        card.add(Box.createVerticalGlue());

        setCardSize(card, 410);

        page.add(card);

        return page;
    }


    private static JLabel createWelcomeLogo() {
        JLabel logo = label("Serato Impact", LIGHT_WINE, Font.BOLD, 25);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setVerticalAlignment(SwingConstants.CENTER);
        logo.setOpaque(false);
        Dimension size = new Dimension(WELCOME_LOGO_WIDTH, WELCOME_LOGO_HEIGHT);
        logo.setPreferredSize(size);
        logo.setMinimumSize(size);
        logo.setMaximumSize(size);
        URL resource = AuthForm.class.getResource("/images/serato-title.png");
        if (resource != null) {
            try {
                BufferedImage image = ImageIO.read(resource);
                if (image != null) {
                    logo.setIcon(new HighQualityLogoIcon(trimTransparentLogo(image),
                            WELCOME_LOGO_WIDTH, WELCOME_LOGO_HEIGHT));
                    logo.setText("");
                    logo.getAccessibleContext().setAccessibleName("Serato Impact");
                }
            } catch (IOException ex) {
                System.err.println("Cannot load welcome logo: " + ex.getMessage());
            }
        }
        return logo;
    }

    private static BufferedImage trimTransparentLogo(BufferedImage source) {
        int left = source.getWidth(), top = source.getHeight();
        int right = -1, bottom = -1;
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                if ((source.getRGB(x, y) >>> 24) > 8) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < left || bottom < top ? source : source.getSubimage(
                left, top, right - left + 1, bottom - top + 1);
    }

    // Keep the original PNG pixels instead of creating a low-resolution icon.
    // Swing's Graphics2D transform handles the monitor's HiDPI scale.
    private static final class HighQualityLogoIcon implements Icon {
        private final BufferedImage source;
        private final int width;
        private final int height;

        HighQualityLogoIcon(BufferedImage source, int maxWidth, int maxHeight) {
            this.source = source;
            double scale = Math.min((double) maxWidth / source.getWidth(),
                    (double) maxHeight / source.getHeight());
            width = Math.max(1, (int) Math.round(source.getWidth() * scale));
            height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        }

        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }

        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
                        RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
                // Draw directly from the full-resolution artwork, once, at paint time.
                g2.drawImage(source, x, y, width, height, c);
            } finally {
                g2.dispose();
            }
        }
    }

    private JPanel createLoginScreen() {

        JPanel page = transparentPanel(
                new GridBagLayout()
        );

        RoundedPanel card = createFormCard();

        JLabel title = label(
                "SIGN IN",
                WHITE,
                Font.BOLD,
                22
        );

        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Fields

        txtLoginEmail = createTextField();
        txtLoginPassword = createPasswordField();

        // Buttons

        btnLogin = new JButton("LOG IN");

        JButton btnBack = new JButton("‹ Back");
        JButton btnSwitch = new JButton("Don't have an account? Sign up");

        styleButton(btnLogin, true);
        styleButton(btnBack, false);
        styleButton(btnSwitch, false);

        setButtonSize(btnLogin);
        setButtonSize(btnBack);
        setButtonSize(btnSwitch);

        // Login action

        btnLogin.addActionListener(e -> {

            char[] password = txtLoginPassword.getPassword();

            try {

                loginAction.accept(
                        txtLoginEmail.getText().trim(),
                        password
                );

            } finally {

                Arrays.fill(password, '\0');
                txtLoginPassword.setText("");
            }
        });

        txtLoginPassword.addActionListener(e ->
                btnLogin.doClick()
        );

        // Navigation

        btnBack.addActionListener(e ->
                showScreen(WELCOME)
        );

        btnSwitch.addActionListener(e ->
                showScreen(SIGNUP)
        );

        // Layout

        card.add(title);
        card.add(Box.createVerticalStrut(25));

        addField(card, "Email address", txtLoginEmail);
        addField(card, "Password", txtLoginPassword);

        card.add(Box.createVerticalStrut(10));
        card.add(btnLogin);

        card.add(Box.createVerticalStrut(15));
        card.add(btnSwitch);

        card.add(Box.createVerticalStrut(10));
        card.add(btnBack);

        setCardSize(card, 440);

        page.add(card);

        return page;
    }


    private JComponent createSignupScreen() {

        JPanel page = transparentPanel(
                new GridBagLayout()
        );

        RoundedPanel card = createFormCard();

        JLabel title = label(
                "CREATE AN ACCOUNT",
                WHITE,
                Font.BOLD,
                22
        );

        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Fields

        txtSignupName = createTextField();
        txtSignupContact = createTextField();
        txtSignupEmail = createTextField();
        if (cmbSignupRole == null) throw new IllegalStateException(
                "cmbSignupRole is missing from AuthForm.form. Rebuild with Swing GUI Designer.");
        cmbSignupRole.setModel(new DefaultComboBoxModel<>(AccountRole.values()));
        cmbSignupRole.setSelectedItem(AccountRole.BUYER);
        cmbSignupRole.setToolTipText("Buyer: shop and checkout. Seller: publish binders and manage sales.");
        // UPDATED: Match the Buyer/Seller dropdown to the pink input fields.
        styleSignupRoleDropdown(cmbSignupRole);

        txtSignupPassword = createPasswordField();
        txtSignupConfirm = createPasswordField();

        // Buttons

        btnSignup = new JButton("SIGN UP");

        JButton btnBack = new JButton("‹ Back");

        JButton btnSwitch = new JButton(
                "Already have an account? Log in"
        );

        styleButton(btnSignup, true);
        styleButton(btnBack, false);
        styleButton(btnSwitch, false);

        setButtonSize(btnSignup);
        setButtonSize(btnBack);
        setButtonSize(btnSwitch);

        // Signup action

        btnSignup.addActionListener(e -> {

            char[] password = txtSignupPassword.getPassword();
            char[] confirm = txtSignupConfirm.getPassword();

            try {

                signupAction.accept(
                        txtSignupName.getText().trim(),
                        txtSignupContact.getText().trim(),
                        txtSignupEmail.getText().trim(),
                        password,
                        confirm,
                        (AccountRole) cmbSignupRole.getSelectedItem()
                );

            } finally {

                Arrays.fill(password, '\0');
                Arrays.fill(confirm, '\0');

                txtSignupPassword.setText("");
                txtSignupConfirm.setText("");
            }
        });

        // Navigation

        btnBack.addActionListener(e ->
                showScreen(WELCOME)
        );

        btnSwitch.addActionListener(e ->
                showScreen(LOGIN)
        );

        // Layout

        card.add(title);
        card.add(Box.createVerticalStrut(18));

        addField(
                card,
                "Display name",
                txtSignupName
        );
        addField(card, "Register as", cmbSignupRole);

        addField(
                card,
                "Contact (public for Sellers)",
                txtSignupContact
        );

        addField(
                card,
                "Login email (private)",
                txtSignupEmail
        );

        addField(
                card,
                "Password (8+ characters)",
                txtSignupPassword
        );

        addField(
                card,
                "Confirm password",
                txtSignupConfirm
        );

        card.add(Box.createVerticalStrut(5));
        card.add(btnSignup);

        card.add(Box.createVerticalStrut(12));
        card.add(btnSwitch);

        card.add(Box.createVerticalStrut(10));
        card.add(btnBack);

        setCardSize(card, 725);

        page.add(card);

        // The full form is taller than some laptop windows. Keep it scrollable.
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    public void openSignup() { showScreen(SIGNUP); }
    public void openLogin() { showScreen(LOGIN); }
    public void openWelcome() { showScreen(WELCOME); }

    private void showScreen(String screen) {

        screenLayout.show(screenContainer, screen);

        // Clear password fields when leaving a screen.

        if (!LOGIN.equals(screen) && txtLoginPassword != null) {
            txtLoginPassword.setText("");
        }

        if (!SIGNUP.equals(screen)) {

            if (txtSignupPassword != null) {
                txtSignupPassword.setText("");
            }

            if (txtSignupConfirm != null) {
                txtSignupConfirm.setText("");
            }
        }

        screenContainer.revalidate();
        screenContainer.repaint();
    }


    private RoundedPanel createFormCard() {

        RoundedPanel card = new RoundedPanel(
                PLUM, BORDER, 18
        );

        card.setLayout(
                new BoxLayout(card, BoxLayout.Y_AXIS)
        );

        card.setBorder(
                BorderFactory.createEmptyBorder(28, 45, 28, 45)
        );

        return card;
    }

    private void setCardSize(
            RoundedPanel card,
            int height
    ) {

        Dimension size = new Dimension(
                AUTH_CARD_WIDTH,
                height
        );

        card.setPreferredSize(size);
        card.setMinimumSize(size);
        card.setMaximumSize(size);
    }

    private void addField(
            JPanel parent,
            String name,
            JComponent field
    ) {

        JLabel fieldLabel = label(
                name,
                MIST,
                Font.PLAIN,
                12
        );

        fieldLabel.setHorizontalAlignment(SwingConstants.LEFT);
        fieldLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        Dimension labelSize = new Dimension(
                AUTH_CONTENT_WIDTH,
                18
        );

        fieldLabel.setPreferredSize(labelSize);
        fieldLabel.setMinimumSize(labelSize);
        fieldLabel.setMaximumSize(labelSize);

        Dimension fieldSize = new Dimension(
                AUTH_CONTENT_WIDTH,
                FIELD_HEIGHT
        );

        field.setPreferredSize(fieldSize);
        field.setMinimumSize(fieldSize);
        field.setMaximumSize(fieldSize);

        field.setAlignmentX(Component.CENTER_ALIGNMENT);

        parent.add(fieldLabel);
        parent.add(Box.createVerticalStrut(7));
        parent.add(field);
        parent.add(Box.createVerticalStrut(16));
    }


    private JTextField createTextField() {

        JTextField field = new JTextField();

        styleTextField(field);

        return field;
    }

    private JPasswordField createPasswordField() {

        JPasswordField field = new JPasswordField();

        styleTextField(field);

        return field;
    }

    private void styleTextField(JTextField field) {

        field.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );

        field.setForeground(PLUM);
        field.setBackground(LIGHT_WINE);
        field.setCaretColor(PLUM);

        field.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        BorderFactory.createEmptyBorder(7, 10, 7, 10)
                )
        );

        field.setOpaque(true);
    }


    // ==================== UPDATED: REGISTER AS DROPDOWN STYLING ====================
    private static void styleSignupRoleDropdown(JComboBox<AccountRole> combo) {
        // Use a custom UI so the Windows look and feel cannot paint it white.
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton(new Icon() {
                    @Override public int getIconWidth() { return 12; }
                    @Override public int getIconHeight() { return 8; }
                    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(PLUM);
                        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND,
                                BasicStroke.JOIN_ROUND));
                        g2.drawLine(x + 2, y + 2, x + 6, y + 6);
                        g2.drawLine(x + 6, y + 6, x + 10, y + 2);
                        g2.dispose();
                    }
                });
                arrow.setBackground(LIGHT_WINE);
                arrow.setOpaque(true);
                arrow.setContentAreaFilled(false);
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setBorderPainted(false);
                arrow.setFocusPainted(false);
                arrow.setFocusable(false);
                return arrow;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds,
                                                    boolean hasFocus) {
                g.setColor(LIGHT_WINE);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });

        combo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        combo.setBackground(LIGHT_WINE); // Same pink as the text fields.
        combo.setForeground(PLUM);
        combo.setOpaque(true);
        combo.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                label.setFont(combo.getFont());
                label.setForeground(PLUM);
                // Only highlight choices in the open dropdown, not the closed field.
                label.setBackground(index >= 0 && isSelected ? MIST : LIGHT_WINE);
                label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                label.setOpaque(true);
                return label;
            }
        });
    }


    private void setButtonSize(JButton button) {

        Dimension size = new Dimension(
                AUTH_CONTENT_WIDTH,
                BUTTON_HEIGHT
        );

        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);

        button.setAlignmentX(Component.CENTER_ALIGNMENT);
    }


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

                Color fill;

                if (!button.isEnabled()) {
                    fill = WINE.darker();

                } else if (primary) {
                    fill = model.isRollover() ? WHITE : MIST;

                } else if (model.isPressed()) {
                    fill = WINE;

                } else if (model.isRollover()) {
                    fill = PLUM;

                } else {
                    fill = BASE;
                }

                g2.setColor(fill);

                g2.fillRoundRect(
                        0,
                        0,
                        c.getWidth() - 1,
                        c.getHeight() - 1,
                        12,
                        12
                );

                if (!primary && button.isEnabled()) {

                    g2.setColor(BORDER);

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

                FontMetrics fm = g.getFontMetrics();

                g.setColor(
                        b.isEnabled()
                                ? (primary ? PLUM : WHITE)
                                : MUTED
                );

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
                        12
                )
        );

        button.setBorder(
                BorderFactory.createEmptyBorder(9, 16, 9, 16)
        );

        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);

        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );
    }

    private static JPanel transparentPanel(
            LayoutManager layout
    ) {

        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);

        return panel;
    }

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



    private static JPanel divider() {

        JPanel line = new JPanel();

        line.setBackground(BORDER);

        line.setPreferredSize(
                new Dimension(1, 1)
        );

        return line;
    }


    // Responsive center-cropped wallpaper. No extra .form binding needed.
    private static final class BackgroundPanel extends JPanel {
        private final BufferedImage wallpaper;

        BackgroundPanel() {
            setOpaque(true);
            setBackground(BASE);
            wallpaper = loadWallpaper();
        }

        private static BufferedImage loadWallpaper() {
            String[] paths = {
                    "/images/genshin-background.jpg",
                    "/images/genshin-background.png",
                    "/images/genshin-background.jpeg"
            };
            for (String path : paths) {
                URL resource = AuthForm.class.getResource(path);
                if (resource == null) continue;
                try {
                    BufferedImage image = ImageIO.read(resource);
                    if (image != null) return image;
                } catch (IOException ex) {
                    System.err.println("Cannot load wallpaper: " + path);
                }
            }
            System.err.println("Genshin wallpaper not found; using plum background.");
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (wallpaper == null || getWidth() <= 0 || getHeight() <= 0) return;

            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                double scale = Math.max(
                        (double) getWidth() / wallpaper.getWidth(),
                        (double) getHeight() / wallpaper.getHeight());
                int width = (int) Math.ceil(wallpaper.getWidth() * scale);
                int height = (int) Math.ceil(wallpaper.getHeight() * scale);
                int x = (getWidth() - width) / 2;
                int y = (getHeight() - height) / 2;

                g2.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER, BACKGROUND_OPACITY));
                g2.drawImage(wallpaper, x, y, width, height, this);
            } finally {
                g2.dispose();
            }
        }
    }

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

            Shape shape = new RoundRectangle2D.Float(
                    0.5f,
                    0.5f,
                    getWidth() - 1f,
                    getHeight() - 1f,
                    arc,
                    arc
            );

            g2.setColor(fill);
            g2.fill(shape);

            if (outline != null) {

                g2.setColor(outline);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }

            g2.dispose();
        }
    }

    public JPanel getMainPanel() {
        return mainPanel;
    }
}
