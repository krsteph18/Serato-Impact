import javax.swing.*;
import java.awt.*;
import java.io.IOException;


public final class Main {
    private final MarketplaceRepository repository=new MarketplaceRepository();
    private Marketplace marketplace;
    private User currentUser;
    private Binder currentBinder;
    private boolean sellerMode=false;
    private JFrame frame;
    private CardLayout navigation;
    private JPanel screens;
    private SeratoImpactLook home;
    private BinderCoverForm cover;
    private BinderPagesForm pages;
    private AuthForm auth;
    private AuthenticationService authentication;
    private final Cart cart = new Cart();
    private boolean catalogMode;

    // Authenticated accounts
    private static final String CATALOG_MANAGERS =
            "paradero@gmail.com,roden@gmail.com,montanes@gmail.com";


    static void main(String[] args){
        try {UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}
        catch (Exception ignored) { }
        SwingUtilities.invokeLater(()->new Main().launch());
    }
    private void launch() {
        try {marketplace=repository.load();}
        catch (IllegalStateException ex) {
            showNotice("Cannot Load Marketplace", "Saved data could not be loaded",
                    ex.getMessage()+"\nThe data file was not overwritten.", "warning");
            return;
        }
        boolean migratedCatalog = marketplace.migrateLegacyCatalog();
        if (migratedCatalog) {
            try { repository.backupBeforeMigration(); }
            catch (IOException ex) {
                showNotice("Data Backup Failed", "Migration was not saved",
                        "The saved marketplace could not be backed up:\n" + ex.getMessage(), "warning");
                return;
            }
            save();
        }


        try {
            SharedBinderData.importIfChanged(marketplace, repository);
        } catch (IOException | IllegalArgumentException ex) {
            showNotice("Shared Demo Import", "Import could not be completed",
                    "Shared demo binders could not be imported:\n" + ex.getMessage()
                            + "\nYour previous local marketplace is preserved on disk.", "warning");
        }
        authentication = new AuthenticationService(marketplace);
        currentUser = null;
        sellerMode = false;
        navigation=new CardLayout();screens=new JPanel(navigation);
        auth = new AuthForm(this::signIn, this::signUp, this::browseGuest);
        pages=new BinderPagesForm(this::showCover,this::showHome,this::addCard,this::showCardDetails,this::openCart);
        cover=new BinderCoverForm(this::showPages,this::showHome,this::addCard,this::editBinder,this::deleteBinder);
        home=new SeratoImpactLook(marketplace,this::openBinder,this::createBinder,
                this::newSeller,this::switchOrEditSeller,this::toggleSellerView,
                this::openCart,this::openSellerOrders,cart::totalQuantity);
        screens.add(auth.getMainPanel(), "AUTH");
        screens.add(home.getMainPanel(),"HOME");
        screens.add(cover.getMainPanel(),"COVER");
        screens.add(pages.getMainPanel(),"PAGES");
        frame = new JFrame("Serato Impact - Digital Binder Marketplace");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(screens);


        Rectangle workArea=GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        int preferredWidth= Math.clamp(workArea.width - 60, 780, 1220);
        int preferredHeight= Math.clamp(workArea.height - 60, 600, 880);
        frame.setMinimumSize(new Dimension(780,600));
        frame.setSize(preferredWidth,preferredHeight);
        frame.setLocationRelativeTo(null);

        showAuth();
        frame.setVisible(true);
    }
    private void save() {
        try {repository.save(marketplace);}
        catch(IOException ex) {
            showNotice("Save Failed", "Changes could not be saved",
                    "Changes were made in memory but could NOT be saved:\n" + ex.getMessage(), "warning");
        }
    }
    private void showAuth() {
        navigation.show(screens, "AUTH");
    }

    private void showHome() {
        home.show(currentUser, sellerMode, marketplace.roleForUser(currentUser));
        navigation.show(screens, "HOME");
    }

    private void showHomeWithFade() {
        ScreenTransition.play(frame, screens, () -> {
            home.show(currentUser, sellerMode, marketplace.roleForUser(currentUser));
            navigation.show(screens, "HOME");
        }, ScreenTransition.Effect.FADE);
    }

    private void signIn(String email, char[] password) {
        try {
            currentUser = authentication.logIn(email, password);
            currentBinder = null;
            catalogMode = false;
            cart.clear();
            sellerMode = false;
            showHomeWithFade();
        } catch (IllegalArgumentException | IllegalStateException ex) { error(ex); }
    }
    private void signUp(String name, String contact, String email, char[] password,
                        char[] confirmation, AccountRole role) {
        try {
            currentUser = authentication.signUp(name, contact, email, password, confirmation, role);
            currentBinder = null;
            catalogMode = false;
            cart.clear();
            sellerMode = false;
            save();
            showHomeWithFade();
        } catch (IllegalArgumentException | IllegalStateException ex) { error(ex); }
    }
    private void browseGuest() {
        currentUser = null;
        currentBinder = null;
        catalogMode = false;
        cart.clear();
        sellerMode = false;
        showHomeWithFade();
    }
    private void logout() {
        currentUser = null;
        currentBinder = null;
        catalogMode = false;
        cart.clear();
        sellerMode = false;
        auth.openWelcome();
        showAuth();
    }
    private void openBinder(Binder binder) {
        if (binder == null) return;
        boolean reference = marketplace.isCatalogBinder(binder);
        boolean owned = currentUser != null && binder.getOwnerId() != null
                && binder.getOwnerId().equals(currentUser.getUserId())
                && marketplace.roleForUser(currentUser) == AccountRole.SELLER;

        if (!reference && !owned && (!binder.isPublic() ||
                binder.getVisibleItems(false).isEmpty())) return;
        catalogMode = reference;
        currentBinder = binder;
        showCover();
    }
    private void showCover() {
        if (currentBinder == null) {
            showHome();
            return;
        }

        cover.setBinder(currentBinder, marketplace.getOwner(currentBinder), canManage(), catalogMode);
        navigation.show(screens, "COVER");
    }

    private void showPages() {
        if (currentBinder == null) {
            showHome();
            return;
        }

        pages.setBinder(currentBinder, canManage(), catalogMode, canManageCatalog());
        navigation.show(screens, "PAGES");
    }

    private void toggleSellerView() {
        if (currentUser == null) { showAuth(); auth.openLogin(); return; }
        if (sellerMode) {
            sellerMode = false;
            currentBinder = null;
            catalogMode = false;
            showHomeWithFade();
            return;
        }
        if (marketplace.roleForUser(currentUser) == AccountRole.BUYER) {
            if (confirmAction("Become a Seller", "Enable seller access?",
                    "Use your existing account to create binders and sell cards. You can still browse and buy as usual.",
                    "Enable Seller Account", "store")) return;
            try {
                authentication.becomeSeller(currentUser);

                try {
                    repository.save(marketplace);
                } catch (IOException ex) {
                    marketplace.rollbackBuyerPromotion(currentUser);
                    showNotice("Account Update Failed", "Buyer account unchanged",
                            "Could not save your new seller access:\n" + ex.getMessage(), "warning");
                    return;
                }
            } catch (IllegalArgumentException | IllegalStateException ex) { error(ex); return; }
        }
        if (marketplace.roleForUser(currentUser) != AccountRole.SELLER) {
            showNotice("Seller Access Only", "Registered account required",
                    "Seller access requires a registered account.", "warning");
            return;
        }
        sellerMode = true;
        currentBinder = null;
        catalogMode = false;
        showHomeWithFade();
    }
    private boolean canManage(){return sellerMode && !catalogMode && currentUser!=null &&
            marketplace.roleForUser(currentUser)==AccountRole.SELLER && currentBinder!=null &&
            currentBinder.getOwnerId().equals(currentUser.getUserId());}
    private boolean canManageCatalog() {
        if (marketplace.roleForUser(currentUser) != AccountRole.SELLER) return false;
        if (!catalogMode || currentUser == null
                || !marketplace.isCatalogBinder(currentBinder)) return false;
        for (Account account : marketplace.getAccounts()) {
            if (!currentUser.getUserId().equals(account.getOwnerId())) continue;
            for (String email : CATALOG_MANAGERS.split(",")) {
                if (!email.isBlank() && account.getEmail().equalsIgnoreCase(email.trim())) return true;
            }
        }
        return false;
    }

    private String referenceCategory() {
        return Marketplace.normalizeCategory(currentBinder.getName());
    }

    private void refreshCatalogPages(boolean showLastPage) {
        currentBinder = marketplace.catalogBinder(referenceCategory());
        home.refresh();
        pages.refreshCatalogBinder(currentBinder, showLastPage);
    }

    private void createBinder(){
        if(!sellerMode || currentUser == null || marketplace.roleForUser(currentUser) != AccountRole.SELLER)return;
        BinderEditorForm editor=BinderEditorForm.show(frame,null);
        if(editor==null)return;
        try {
            Binder b=marketplace.addBinder(currentUser,editor.getName(),editor.getDescription(),editor.isPublic());
            save();openBinder(b);
        }catch(IllegalArgumentException ex){error(ex);}
    }
    private void editBinder(){
        if(!canManage())return;
        BinderEditorForm editor=BinderEditorForm.show(frame,currentBinder);
        if(editor==null)return;
        try{currentBinder.update(editor.getName(),editor.getDescription(),editor.isPublic());save();showCover();}
        catch(IllegalArgumentException ex){error(ex);}
    }
    private void deleteBinder(){
        if(!canManage())return;
        if (!confirmRemoval("Delete Binder", "Delete this binder?",
                "Delete binder '" + currentBinder.getName() + "' and all its cards. This cannot be undone.",
                "Delete Binder")) return;
        marketplace.removeBinder(currentBinder);currentBinder=null;save();showHome();
    }
    private void addCard() {
        if (catalogMode) {
            if (!canManageCatalog()) return;
            CardEditorForm editor = CardEditorForm.showReference(frame, null, referenceCategory());
            if (editor == null) return;
            try {
                marketplace.addReferenceCard(editor.createReferenceCard());
                save();
                refreshCatalogPages(true);
            } catch (IOException | IllegalArgumentException ex) { error(ex); }
            return;
        }

        if (!canManage()) return;

        CardEditorForm editor = CardEditorForm.show(frame, null);

        if (editor == null) return;

        try {

            InventoryItem item = editor.createItem();

            currentBinder.addCard(item);
            marketplace.indexCard(item.getCard());

            save();
            showPages();

        } catch (IOException | IllegalArgumentException ex) {
            error(ex);
        }
    }
    private void showCardDetails(InventoryItem item){
        if (currentBinder == null) return;
        User owner = catalogMode ? null : marketplace.getOwner(currentBinder);
        Card card = item.getCard();
        JPanel details = new CardDetailsForm(item, owner).getPanel();
        if (catalogMode) {
            if (!canManageCatalog()) {
                showStyledCardDialog(details, "Catalog Card — Not For Sale", "Close");
                return;
            }
            int option = showStyledCardDialog(details, "Reference Card Details",
                    "Edit card", "Remove card", "Close");
            if (option == 0 && canManageCatalog()) {
                CardEditorForm editor = CardEditorForm.showReference(frame, item, referenceCategory());
                if (editor != null) {
                    try {
                        marketplace.replaceReferenceCard(card, editor.createReferenceCard());
                        save();
                        refreshCatalogPages(false);
                    } catch (IOException | IllegalArgumentException ex) { error(ex); }
                }
            } else if (option == 1 && canManageCatalog()) {
                if (confirmRemoval("Remove Reference Card", "Remove this reference card?",
                        "Remove '" + card.getName() + "' from the reference catalog.\nSeller inventory will not be removed.",
                        "Remove Card")) {
                    marketplace.removeReferenceCard(card);
                    save();
                    refreshCatalogPages(false);
                }
            }
            return;
        }
        if (!canManage()) {
            if (!item.isAvailableForSale()) {
                showStyledCardDialog(
                        details,
                        "Card Details",
                        "Close"
                );
                return;
            }
            int option = showStyledCardDialog(
                    details,
                    "Card for Sale",
                    "Add to cart",
                    "Close"
            );
            if (option == 0) {
                Integer quantity = showQuantityDialog(card.getName(), item.getQuantity());
                if (quantity == null) return;
                try {
                    cart.add(currentBinder, item, quantity);
                    showNotice("Added to Cart", "Added successfully!",
                            quantity + " x " + card.getName() + "\nYou can continue browsing or open your cart.",
                            "success", "Continue Shopping");
                    home.refresh();
                } catch (IllegalArgumentException ex) { error(ex); }
            }
            return;
        }
        if(!canManage())return;
        int option = showStyledCardDialog(
                details,
                "Card Details",
                "Edit card",
                "Remove card",
                "Close"
        );
        if(option==0){
            CardEditorForm editor=CardEditorForm.show(frame,item);
            if(editor!=null){
                try{editor.updateItem(item);marketplace.indexCard(item.getCard());save();pages.refresh();}
                catch(IOException | IllegalArgumentException ex){error(ex);}
            }
        }else if(option==1){
            if (confirmRemoval("Remove Card", "Remove this card?",
                    "Remove '" + card.getName() + "' from this binder?", "Remove Card")) {
                currentBinder.removeCard(item);save();pages.refresh();
            }
        }
    }
    private void openCart() {
        new CartForm(marketplace,cart,this::openCheckout,home::refresh).showDialog(frame);
        home.refresh();
    }
    private void openCheckout() {
        if (cart.isEmpty()) {
            showNotice("Your Cart Is Empty", "Nothing to check out yet",
                    "Discover collectible cards in the marketplace and add them to your cart.", "cart");
            return;
        }
        try {
            boolean done = new CheckoutForm(marketplace,cart,this::save,currentUser).showDialog(frame);
            if (done) { home.refresh(); if (currentBinder != null) pages.refresh(); }
        } catch (IllegalArgumentException ex) { error(ex); }
    }
    private void openSellerOrders() {
        if (currentUser == null || !sellerMode || marketplace.roleForUser(currentUser) != AccountRole.SELLER) { showAuth(); return; }
        new OrdersForm(marketplace,currentUser,this::save).showDialog(frame);
        home.refresh();
    }
    private void newSeller() {
        if (currentUser != null) {
            if (confirmAction("New Account", "Sign out of your account?",
                    "You will be signed out before registering another account.", "Sign Out", "logout")) return;
        }
        logout();
        auth.openSignup();
    }
    private void switchOrEditSeller() {
        if (currentUser == null) { showAuth(); auth.openLogin(); return; }
        String[] choices = marketplace.roleForUser(currentUser) == AccountRole.SELLER
                ? new String[]{"EDIT MY PROFILE", "EXPORT PUBLIC BINDERS FOR GITHUB", "LOG OUT", "CANCEL"}
                : new String[]{"EDIT MY PROFILE", "LOG OUT", "CANCEL"};
        int action = showAccountDialog(choices);
        if (action < 0 || action == choices.length - 1) return;
        if ("LOG OUT".equals(choices[action])) { logout(); return; }
        if ("EXPORT PUBLIC BINDERS FOR GITHUB".equals(choices[action])) {
            if (confirmAction("Share Public Demo Binders", "Export public collections?",
                    "Export ALL sellers' public binders, display names, card names, prices, and images "
                            + "to seed-data/ in this Git project?\n"
                            + "Private binders, account email/contact fields, passwords, and orders are excluded.\n"
                            + "Review the generated files before pushing to GitHub.",
                    "Export Binders", "export")) return;
            try {
                SharedBinderData.ExportSummary summary = SharedBinderData.exportPublic(marketplace);
                showNotice("Export Complete", "Public binders exported",
                        "Shared demo exported: " + summary.binders + " binders, " + summary.cards
                                + " inventory entries, " + summary.images + " artwork files.\n"
                                + "Folder: " + summary.folder + "\nCommit the seed-data folder to GitHub.", "success");
            } catch (IOException | IllegalStateException ex) { error(ex); }
            return;
        }
        SellerEditorForm form = SellerEditorForm.show(frame, currentUser);
        if (form != null) {
            try {
                currentUser.update(form.getName(), form.getContact());
                save(); showHome();
            } catch (IllegalArgumentException ex) { error(ex); }
        }
    }

    private int showAccountDialog(String[] choices) {
        Color base = new Color(0x200D1B);
        Color plum = new Color(0x44142C);
        Color wine = new Color(0x642444);
        Color lightWine = new Color(0xD5ABC4);
        Color border = new Color(0xA46B8A);

        JDialog dialog = new JDialog(frame, "My Account", true);
        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        int[] selected = {-1};

        JPanel container = new JPanel(new BorderLayout(0, 16));
        container.setBackground(base);
        container.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("My Account");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 23));
        JButton close = new JButton("×");
        close.setFont(new Font("SansSerif", Font.PLAIN, 25));
        close.setForeground(lightWine);
        close.setContentAreaFilled(false);
        close.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        close.setFocusPainted(false);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.setToolTipText("Close");
        close.getAccessibleContext().setAccessibleName("Close account menu");
        close.addActionListener(e -> dialog.dispose());
        header.add(title, BorderLayout.WEST);
        header.add(close, BorderLayout.EAST);
        container.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(accountDivider(border));
        body.add(Box.createVerticalStrut(17));

        JPanel profile = new JPanel(new BorderLayout(14, 0));
        profile.setOpaque(false);
        profile.setAlignmentX(Component.LEFT_ALIGNMENT);
        profile.setPreferredSize(new Dimension(366, 66));
        profile.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        JLabel avatar = new JLabel(new AccountMenuIcon("profile", 62, lightWine, wine));
        profile.add(avatar, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel signedIn = new JLabel("SIGNED IN AS");
        signedIn.setFont(new Font("SansSerif", Font.BOLD, 10));
        signedIn.setForeground(lightWine);
        JLabel name = new JLabel(currentUser.getDisplayName());
        name.putClientProperty("html.disable", Boolean.TRUE);
        name.setFont(new Font("SansSerif", Font.BOLD, 23));
        name.setForeground(Color.WHITE);
        name.setToolTipText(currentUser.getDisplayName());
        name.setMaximumSize(new Dimension(280, 30));
        boolean seller = marketplace.roleForUser(currentUser) == AccountRole.SELLER;
        JLabel role = new JLabel(seller ? "Seller account" : "Buyer account");
        role.setFont(new Font("SansSerif", Font.PLAIN, 12));
        role.setForeground(lightWine);
        info.add(Box.createVerticalGlue());
        info.add(signedIn);
        info.add(name);
        info.add(role);
        info.add(Box.createVerticalGlue());
        profile.add(info, BorderLayout.CENTER);
        body.add(profile);
        body.add(Box.createVerticalStrut(17));
        body.add(accountDivider(border));
        body.add(Box.createVerticalStrut(14));

        for (int i = 0; i < choices.length; i++) {
            final int index = i;
            String choice = choices[i];
            JButton button;
            switch (choice) {
                case "CANCEL" -> {
                    body.add(Box.createVerticalStrut(5));
                    body.add(accountDivider(border));
                    body.add(Box.createVerticalStrut(12));
                    button = accountMenuButton("Cancel", null, null, base, border, lightWine);
                }
                case "EDIT MY PROFILE" ->
                        button = accountMenuButton("Edit My Profile", "Manage your personal information",
                                "edit", plum, border, lightWine);
                case "EXPORT PUBLIC BINDERS FOR GITHUB" ->
                        button = accountMenuButton("Export Public Binders", "Export public collections for GitHub",
                                "export", plum, border, lightWine);
                case "LOG OUT" -> button = accountMenuButton("Log Out", "Sign out of your account",
                        "logout", wine, border, lightWine);
                case null, default -> button = accountMenuButton(choice, null, null, plum, border, lightWine);
            }
            button.addActionListener(e -> {
                selected[0] = index;
                dialog.dispose();
            });
            body.add(button);
            if (i < choices.length - 1) body.add(Box.createVerticalStrut(8));
        }
        container.add(body, BorderLayout.CENTER);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setContentPane(container);
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
        return selected[0];
    }

    private static JPanel accountDivider(Color color) {
        JPanel line = new JPanel();
        line.setBackground(color);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        line.setPreferredSize(new Dimension(366, 1));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return line;
    }

    private static JButton accountMenuButton(String title, String subtitle, String icon,
                                             Color fill, Color border, Color muted) {
        JButton button = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                ButtonModel model = getModel();
                g2.setColor(model.isPressed() ? fill.darker() :
                        model.isRollover() ? fill.brighter() : fill);
                g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 14, 14);
                if (subtitle == null || hasFocus()) {
                    g2.setColor(hasFocus() ? muted : border);
                    g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 14, 14);
                }
                if (subtitle != null) {
                    g2.setColor(muted);
                    g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int x = getWidth()-19, y = getHeight()/2;
                    g2.drawLine(x-5, y-5, x, y);
                    g2.drawLine(x, y, x-5, y+5);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        int height = subtitle == null ? 38 : 61;
        button.setPreferredSize(new Dimension(366, height));
        button.setMinimumSize(new Dimension(366, height));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 30));
        if (subtitle == null) {
            button.setText(title);
            button.setHorizontalAlignment(SwingConstants.CENTER);
        } else {
            button.setText("<html><b>" + title + "</b><br><span style='font-size:10px;color:#D5ABC4;font-weight:normal'>"
                    + subtitle + "</span></html>");
            button.setIcon(new AccountMenuIcon(icon, 28, muted, null));
            button.setIconTextGap(14);
            button.setHorizontalAlignment(SwingConstants.LEFT);
        }
        button.getAccessibleContext().setAccessibleName(title);
        return button;
    }

    private static final class AccountMenuIcon implements Icon {
        private final String type;
        private final int size;
        private final Color ink, background;
        AccountMenuIcon(String type, int size, Color ink, Color background) {
            this.type = type; this.size = size; this.ink = ink; this.background = background;
        }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D p = (Graphics2D) g.create();
            p.translate(x, y);
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (background != null) {
                p.setColor(background);
                p.fillOval(0, 0, size, size);
                p.translate(size*.22, size*.22);
                p.scale(size*.56/24.0, size*.56/24.0);
            } else {
                p.scale(size/24.0, size/24.0);
            }
            p.setColor(ink);
            p.setStroke(new BasicStroke(1.65f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case "export" -> {
                    p.drawLine(12, 3, 12, 15);
                    p.drawLine(7, 10, 12, 15);
                    p.drawLine(12, 15, 17, 10);
                    p.drawPolyline(new int[]{4, 4, 20, 20}, new int[]{15, 21, 21, 15}, 4);
                }
                case "logout" -> {
                    p.drawPolyline(new int[]{10, 4, 4, 10}, new int[]{4, 4, 20, 20}, 4);
                    p.drawLine(9, 12, 21, 12);
                    p.drawLine(16, 7, 21, 12);
                    p.drawLine(21, 12, 16, 17);
                }
                case "edit" -> {
                    p.drawOval(5, 3, 8, 8);
                    p.drawArc(2, 12, 14, 14, 0, 180);
                    p.drawLine(14, 20, 21, 13);
                    p.drawLine(14, 20, 17, 20);
                    p.drawLine(14, 20, 14, 17);
                    p.drawLine(19, 15, 21, 17);
                }
                case null, default -> {
                    p.drawOval(8, 3, 8, 8);
                    p.drawArc(3, 13, 18, 14, 0, 180);
                }
            }
            p.dispose();
        }
    }

    private boolean confirmRemoval(String title, String heading, String message, String action) {
        Color base = new Color(0x200D1B);
        Color plum = new Color(0x44142C);
        Color wine = new Color(0x642444);
        Color lightWine = new Color(0xD5ABC4);
        Color border = new Color(0xA46B8A);
        Color mist = new Color(0xE4E4EC);

        JDialog dialog = new JDialog(frame, title, true);
        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        boolean[] confirmed = {false};

        JPanel container = new JPanel(new BorderLayout(0, 16));
        container.setBackground(base);
        container.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 21));
        titleLabel.setForeground(Color.WHITE);
        JButton close = new JButton("×");
        close.setFont(new Font("SansSerif", Font.PLAIN, 25));
        close.setForeground(lightWine);
        close.setContentAreaFilled(false);
        close.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        close.setFocusPainted(false);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.setToolTipText("Close");
        close.getAccessibleContext().setAccessibleName("Cancel and close");
        close.addActionListener(e -> dialog.dispose());
        header.add(titleLabel, BorderLayout.WEST);
        header.add(close, BorderLayout.EAST);
        JPanel headerArea = new JPanel(new BorderLayout(0, 12));
        headerArea.setOpaque(false);
        headerArea.add(header, BorderLayout.CENTER);
        headerArea.add(accountDivider(border), BorderLayout.SOUTH);
        container.add(headerArea, BorderLayout.NORTH);

        JPanel warning = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D p = (Graphics2D) g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                p.setColor(plum);
                p.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                p.dispose();
                super.paintComponent(g);
            }
        };
        warning.setOpaque(false);
        warning.setBorder(BorderFactory.createEmptyBorder(16, 15, 16, 15));
        JLabel symbol = new JLabel(new Icon() {
            public int getIconWidth() { return 48; }
            public int getIconHeight() { return 48; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D p = (Graphics2D) g.create();
                p.translate(x, y);
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                p.setColor(wine);
                p.fillOval(0, 0, 48, 48);
                p.setColor(lightWine);
                p.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                p.drawPolygon(new int[]{24, 11, 37}, new int[]{10, 35, 35}, 3);
                p.drawLine(24, 18, 24, 25);
                p.fillOval(23, 29, 3, 3);
                p.dispose();
            }
        });
        symbol.setVerticalAlignment(SwingConstants.TOP);
        warning.add(symbol, BorderLayout.WEST);

        JPanel copy = new JPanel(new BorderLayout(0, 7));
        copy.setOpaque(false);
        JLabel question = new JLabel(heading);
        question.setForeground(Color.WHITE);
        question.setFont(new Font("SansSerif", Font.BOLD, 15));
        copy.add(question, BorderLayout.NORTH);
        JTextArea body = new JTextArea(message);
        body.setFont(new Font("SansSerif", Font.PLAIN, 13));
        body.setForeground(mist);
        body.setOpaque(false);
        body.setEditable(false);
        body.setFocusable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setBorder(null);
        body.setSize(282, Short.MAX_VALUE);
        int textHeight = body.getPreferredSize().height;
        if (textHeight > 132) {
            JScrollPane scroll = new JScrollPane(body);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setPreferredSize(new Dimension(282, 132));
            copy.add(scroll, BorderLayout.CENTER);
        } else {
            body.setPreferredSize(new Dimension(282, textHeight));
            copy.add(body, BorderLayout.CENTER);
        }
        warning.add(copy, BorderLayout.CENTER);
        container.add(warning, BorderLayout.CENTER);

        JButton cancel = removalButton("Cancel", base, border, mist);
        JButton proceed = removalButton(action, wine, border, Color.WHITE);
        cancel.addActionListener(e -> dialog.dispose());
        proceed.addActionListener(e -> { confirmed[0] = true; dialog.dispose(); });
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(proceed);
        JPanel footer = new JPanel(new BorderLayout(0, 14));
        footer.setOpaque(false);
        footer.add(accountDivider(border), BorderLayout.NORTH);
        footer.add(buttons, BorderLayout.CENTER);
        container.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(container);
        dialog.getRootPane().setDefaultButton(cancel);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) {
                cancel.requestFocusInWindow();
            }
        });
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
        return confirmed[0];
    }

    private static JButton removalButton(String text, Color fill, Color border, Color ink) {
        JButton button = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D p = (Graphics2D) g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                ButtonModel model = getModel();
                p.setColor(model.isPressed() ? fill.darker() : model.isRollover() ? fill.brighter() : fill);
                p.fillRoundRect(1, 1, getWidth()-3, getHeight()-3, 13, 13);

                p.setColor(border);
                p.setStroke(new BasicStroke(1.2f));
                p.drawRoundRect(1, 1, getWidth()-3, getHeight()-3, 13, 13);
                p.dispose();
                super.paintComponent(g);
            }
        };
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setForeground(ink);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setPreferredSize(new Dimension(180, 40));
        button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static final Color POPUP_BASE = new Color(0x200D1B);
    private static final Color POPUP_PLUM = new Color(0x44142C);
    private static final Color POPUP_WINE = new Color(0x642444);
    private static final Color POPUP_BORDER = new Color(0xA46B8A);
    private static final Color POPUP_MUTED = new Color(0xD5ABC4);
    private static final Color POPUP_MIST = new Color(0xE4E4EC);

    private JDialog themedPopup(String title, JPanel content, JPanel buttons, JButton defaultButton) {
        JDialog dialog = new JDialog(frame, title, true);
        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(POPUP_BASE);
        root.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(POPUP_BORDER),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setForeground(Color.WHITE);
        heading.setFont(new Font("SansSerif", Font.BOLD, 21));
        JButton close = new JButton("×");
        close.setFont(new Font("SansSerif", Font.PLAIN, 25));
        close.setForeground(POPUP_MUTED);
        close.setContentAreaFilled(false);
        close.setFocusPainted(false);
        close.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.setToolTipText("Close");
        close.getAccessibleContext().setAccessibleName("Close dialog");
        close.addActionListener(e -> dialog.dispose());
        header.add(heading, BorderLayout.CENTER);
        header.add(close, BorderLayout.EAST);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(header, BorderLayout.CENTER);
        top.add(accountDivider(POPUP_BORDER), BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 14));
        footer.setOpaque(false);
        footer.add(accountDivider(POPUP_BORDER), BorderLayout.NORTH);
        footer.add(buttons, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(defaultButton);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        return dialog;
    }

    private static JPanel popupBody(String heading, String message, String icon) {
        JPanel panel = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D p = (Graphics2D) g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                p.setColor(POPUP_PLUM);
                p.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                p.dispose();
                super.paintComponent(g);
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 15, 16, 15));
        JLabel symbol = new JLabel(new PopupIcon(icon));
        symbol.setVerticalAlignment(SwingConstants.TOP);
        panel.add(symbol, BorderLayout.WEST);
        JPanel copy = new JPanel(new BorderLayout(0, 7));
        copy.setOpaque(false);
        JLabel label = new JLabel(heading);
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setFont(new Font("SansSerif", Font.BOLD, 15));
        label.setForeground(Color.WHITE);
        copy.add(label, BorderLayout.NORTH);
        JTextArea text = new JTextArea(message == null ? "" : message);
        text.setFont(new Font("SansSerif", Font.PLAIN, 13));
        text.setForeground(POPUP_MIST);
        text.setOpaque(false);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBorder(null);
        text.setSize(316, Short.MAX_VALUE);
        int height = text.getPreferredSize().height;
        if (height > 170) {
            JScrollPane scroll = new JScrollPane(text);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setPreferredSize(new Dimension(316, 170));
            copy.add(scroll, BorderLayout.CENTER);
        } else {
            text.setPreferredSize(new Dimension(316, Math.max(18, height)));
            copy.add(text, BorderLayout.CENTER);
        }
        panel.add(copy, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel popupButtons(JButton... buttons) {
        JPanel row = new JPanel(new GridLayout(1, buttons.length, 10, 0));
        row.setOpaque(false);
        for (JButton button : buttons) row.add(button);
        return row;
    }

    private static JButton popupButton(String text, boolean primary) {
        JButton button = removalButton(text, primary ? POPUP_MIST : POPUP_BASE,
                POPUP_BORDER, primary ? POPUP_PLUM : POPUP_MIST);
        int width = Math.max(180, button.getFontMetrics(button.getFont()).stringWidth(text) + 30);
        button.setPreferredSize(new Dimension(width, 40));
        return button;
    }

    private boolean confirmAction(String title, String heading, String message,
                                  String action, String icon) {
        JButton cancel = popupButton("Cancel", false);
        JButton proceed = popupButton(action, true);
        JDialog dialog = themedPopup(title, popupBody(heading, message, icon),
                popupButtons(cancel, proceed), cancel);
        boolean[] confirmed = {false};
        cancel.addActionListener(e -> dialog.dispose());
        proceed.addActionListener(e -> { confirmed[0] = true; dialog.dispose(); });
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) {
                cancel.requestFocusInWindow();
            }
        });
        dialog.setVisible(true);
        return !confirmed[0];
    }

    private void showNotice(String title, String heading, String message, String icon) {
        showNotice(title, heading, message, icon, "Close");
    }

    private void showNotice(String title, String heading, String message, String icon, String action) {
        JButton done = popupButton(action, true);
        JDialog dialog = themedPopup(title, popupBody(heading, message, icon),
                popupButtons(done), done);
        done.addActionListener(e -> dialog.dispose());
        dialog.setVisible(true);
    }

    private Integer showQuantityDialog(String cardName, int available) {
        if (available < 1) {
            showNotice("Unavailable Card", "No copies available", "This card is out of stock.", "cart");
            return null;
        }
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(popupBody("Choose quantity", cardName + "\nAvailable copies: " + available, "cart"),
                BorderLayout.NORTH);
        JPanel controls = new JPanel(new BorderLayout(8, 8));
        controls.setOpaque(false);
        JLabel quantityLabel = new JLabel("Quantity");
        quantityLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        quantityLabel.setForeground(POPUP_MUTED);
        controls.add(quantityLabel, BorderLayout.NORTH);
        JButton minus = popupButton("\u2212", false);
        JButton plus = popupButton("+", false);
        minus.setPreferredSize(new Dimension(52, 44));
        plus.setPreferredSize(new Dimension(52, 44));
        minus.getAccessibleContext().setAccessibleName("Decrease quantity");
        plus.getAccessibleContext().setAccessibleName("Increase quantity");
        JTextField quantity = new JTextField("1");
        quantity.setHorizontalAlignment(SwingConstants.CENTER);
        quantity.setFont(new Font("SansSerif", Font.BOLD, 19));
        quantity.setForeground(POPUP_PLUM);
        quantity.setBackground(POPUP_MIST);
        quantity.setCaretColor(POPUP_PLUM);
        quantity.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(POPUP_BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        quantityLabel.setLabelFor(quantity);
        controls.add(minus, BorderLayout.WEST);
        controls.add(quantity, BorderLayout.CENTER);
        controls.add(plus, BorderLayout.EAST);
        JLabel feedback = new JLabel(" ");
        feedback.setFont(new Font("SansSerif", Font.PLAIN, 12));
        feedback.setForeground(new Color(0xF0A4BD));
        controls.add(feedback, BorderLayout.SOUTH);
        // Clear a previous validation error as soon as the user edits the field.
        quantity.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { feedback.setText(" "); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { feedback.setText(" "); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { feedback.setText(" "); }
        });
        content.add(controls, BorderLayout.CENTER);
        minus.addActionListener(e -> stepQuantity(quantity, -1, available, feedback));
        plus.addActionListener(e -> stepQuantity(quantity, 1, available, feedback));
        JButton cancel = popupButton("Cancel", false);
        JButton add = popupButton("Add to Cart", true);
        JDialog dialog = themedPopup("Add to Cart", content, popupButtons(cancel, add), add);
        Integer[] result = {null};
        cancel.addActionListener(e -> dialog.dispose());
        add.addActionListener(e -> {
            try {
                int value = Integer.parseInt(quantity.getText().trim());
                if (value < 1 || value > available) {
                    feedback.setText("Enter a quantity from 1 to " + available + ".");
                    quantity.requestFocusInWindow();
                    return;
                }
                result[0] = value;
                dialog.dispose();
            } catch (NumberFormatException ex) {
                feedback.setText("Please enter a whole number.");
                quantity.requestFocusInWindow();
            }
        });
        quantity.addActionListener(e -> add.doClick());
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) {
                quantity.requestFocusInWindow();
                quantity.selectAll();
            }
        });
        dialog.setVisible(true);
        return result[0];
    }

    private static void stepQuantity(JTextField field, int delta, int available, JLabel feedback) {
        try {
            long value = (long) Integer.parseInt(field.getText().trim()) + delta;
            field.setText(String.valueOf(Math.clamp(available, 1L, value)));
        } catch (NumberFormatException ex) {
            field.setText("1");
        }
        feedback.setText(" ");
    }

    private static final class PopupIcon implements Icon {
        private final String type;
        PopupIcon(String type) { this.type = type; }
        public int getIconWidth() { return 48; }
        public int getIconHeight() { return 48; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D p = (Graphics2D) g.create();
            p.translate(x, y);
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            p.setColor(POPUP_WINE);
            p.fillOval(0, 0, 48, 48);
            p.setColor(POPUP_MUTED);
            p.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case "success":
                    p.drawPolyline(new int[]{13, 21, 35}, new int[]{24, 32, 16}, 3); break;
                case "cart":
                    p.drawPolyline(new int[]{10, 15, 19, 33, 38, 17}, new int[]{13, 13, 29, 29, 18, 18}, 6);
                    p.drawLine(19, 33, 33, 33); p.fillOval(19, 36, 4, 4); p.fillOval(30, 36, 4, 4); break;
                case "store":
                    p.drawRect(13, 21, 22, 15); p.drawRect(22, 27, 7, 9);
                    p.drawPolygon(new int[]{10, 15, 33, 38, 38, 10}, new int[]{21, 12, 12, 21, 24, 24}, 6); break;
                case "export":
                case "logout":
                    new AccountMenuIcon(type, 30, POPUP_MUTED, null).paintIcon(c, p, 9, 9); break;
                default:
                    p.drawPolygon(new int[]{24, 11, 37}, new int[]{10, 35, 35}, 3);
                    p.drawLine(24, 18, 24, 25); p.fillOval(23, 29, 3, 3);
            }
            p.dispose();
        }
    }

    private void error(Exception ex) {
        showNotice("Unable to Complete Action", "Something needs your attention",
                ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage(), "warning");
    }


    private int showStyledCardDialog(
            JPanel details,
            String title,
            String... actions
    ) {
        Color BASE = new Color(0x200D1B);
        Color PLUM = new Color(0x44142C);
        Color WINE = new Color(0x642444);
        Color MIST = new Color(0xE4E4EC);
        Color LIGHT_WINE = new Color(0xD5ABC4);
        Color BORDER = new Color(0xA46B8A);

        JDialog dialog = new JDialog(frame, title, true);

        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        int[] selected = {-1};

        JPanel container = new JPanel(
                new BorderLayout(0, 6)
        );

        container.setBackground(BASE);

        container.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        BorderFactory.createEmptyBorder(
                                16, 18, 16, 18
                        )
                )
        );

        // header part

        JPanel header = new JPanel(
                new BorderLayout()
        );

        header.setOpaque(false);

        JLabel lblTitle = new JLabel(title);

        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(
                new Font("SansSerif", Font.BOLD, 20)
        );

        JButton btnClose = new JButton("×");

        btnClose.setFont(
                new Font("SansSerif", Font.PLAIN, 22)
        );

        btnClose.setFocusPainted(false);
        btnClose.setBorderPainted(false);

        btnClose.setForeground(LIGHT_WINE);
        btnClose.setContentAreaFilled(false);
        btnClose.setBorder(
                BorderFactory.createEmptyBorder(0, 8, 0, 8)
        );

        btnClose.setToolTipText("Close");
        btnClose.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        btnClose.addActionListener(e -> dialog.dispose());

        header.add(lblTitle, BorderLayout.WEST);
        header.add(btnClose, BorderLayout.EAST);

        JPanel headerArea = new JPanel(
                new BorderLayout(0, 10)
        );

        headerArea.setOpaque(false);

        JPanel headerLine = new JPanel();
        headerLine.setBackground(BORDER);
        headerLine.setPreferredSize(new Dimension(1, 1));

        headerArea.add(header, BorderLayout.CENTER);
        headerArea.add(headerLine, BorderLayout.SOUTH);

        container.add(headerArea, BorderLayout.NORTH);


        JPanel contentHolder = new JPanel(new BorderLayout());
        contentHolder.setOpaque(false);
        contentHolder.add(details, BorderLayout.NORTH);

        container.add(contentHolder, BorderLayout.CENTER);

        // footer part

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );

        buttons.setOpaque(false);

        for (int i = 0; i < actions.length; i++) {

            final int index = i;

            JButton button = new JButton(actions[i]);

            button.setUI(
                    new javax.swing.plaf.basic.BasicButtonUI()
            );

            boolean primary = i == 0;

            button.setBackground(primary ? MIST : WINE);
            button.setForeground(primary ? PLUM : Color.WHITE);

            button.setFont(
                    new Font("SansSerif", Font.BOLD, 13)
            );

            button.setOpaque(true);
            button.setContentAreaFilled(true);

            button.setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(BORDER),
                            BorderFactory.createEmptyBorder(
                                    9, 20, 9, 20
                            )
                    )
            );

            button.setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );

            button.addActionListener(e -> {
                selected[0] = index;
                dialog.dispose();
            });

            buttons.add(button);
        }

        JPanel footer = new JPanel(
                new BorderLayout(0, 12)
        );

        footer.setOpaque(false);

        JPanel footerLine = new JPanel();
        footerLine.setBackground(BORDER);
        footerLine.setPreferredSize(new Dimension(1, 1));

        footer.add(footerLine, BorderLayout.NORTH);
        footer.add(buttons, BorderLayout.CENTER);

        container.add(footer, BorderLayout.SOUTH);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(
                        java.awt.event.KeyEvent.VK_ESCAPE, 0
                ),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        dialog.setContentPane(container);
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);

        return selected[0];
    }
}
