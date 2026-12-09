import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.List;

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
    // Only this authenticated account can manage the reference catalog.
    private static final String CATALOG_MANAGERS =
            "paradero@gmail.com,roden@gmail.com,montanes@gmail.com";


    public static void main(String[] args){
        try {UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}
        catch (Exception ignored) { }
        SwingUtilities.invokeLater(()->new Main().launch());
    }
    private void launch() {
        try {marketplace=repository.load();}
        catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(null,ex.getMessage()+"\nThe data file was not overwritten.",
                    "Cannot load saved marketplace",JOptionPane.ERROR_MESSAGE);
            return;
        }
        boolean migratedCatalog = marketplace.migrateLegacyCatalog();
        if (migratedCatalog) {
            try { repository.backupBeforeMigration(); }
            catch (IOException ex) {
                JOptionPane.showMessageDialog(null,
                        "The saved marketplace could not be backed up, so migration was not saved:\n" + ex.getMessage(),
                        "Data Backup Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            save();
        }
        // Import only versioned public demo binders from Git, never account credentials.
        // Existing personal binders, users, and orders are not replaced.
        try {
            SharedBinderData.importIfChanged(marketplace, repository);
        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(null,
                    "Shared demo binders could not be imported:\n" + ex.getMessage()
                            + "\nYour previous local marketplace is preserved on disk.",
                    "Shared Demo Import", JOptionPane.WARNING_MESSAGE);
        }
        authentication = new AuthenticationService(marketplace);
        // No account is trusted until login; seller tools require a SELLER role.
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

        // Start within the usable monitor area, then let the Swing forms resize naturally.
        Rectangle workArea=GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        int preferredWidth=Math.min(1220,Math.max(780,workArea.width-60));
        int preferredHeight=Math.min(880,Math.max(600,workArea.height-60));
        frame.setMinimumSize(new Dimension(780,600));
        frame.setSize(preferredWidth,preferredHeight);
        frame.setLocationRelativeTo(null);

        showAuth();
        frame.setVisible(true);
    }
    private void save() {
        try {repository.save(marketplace);}
        catch(IOException ex) {
            JOptionPane.showMessageDialog(frame,"Changes were made in memory but could NOT be saved:\n"+ex.getMessage(),
                    "Save Failed",JOptionPane.ERROR_MESSAGE);
        }
    }
    private void showAuth() {
        navigation.show(screens, "AUTH");
    }

    /** Direct home refresh for ordinary navigation and non-transition updates. */
    private void showHome() {
        home.show(currentUser, sellerMode, marketplace.roleForUser(currentUser));
        navigation.show(screens, "HOME");
    }

    /** Screenshot-based fade used when entering Home and switching marketplace views. */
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
            sellerMode = false; // Both account roles enter the public marketplace first.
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
            sellerMode = false; // Signup does not silently grant Seller View.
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
        // Browsing someone else's private binder must never be permitted.
        if (!reference && !owned && (!binder.isPublic() ||
                binder.getVisibleItems(false).isEmpty())) return;
        catalogMode = reference;
        currentBinder = binder;
        showCover();
    }
    /** Screenshot-free dark-plum veil for binder-to-binder navigation. */
    private void transitionToBinderScreen(String screenName) {
        ScreenTransition.playVeil(frame, screens,
                () -> navigation.show(screens, screenName));
    }

    private void showCover() {
        if (currentBinder == null) {
            showHome();
            return;
        }

        cover.setBinder(currentBinder, marketplace.getOwner(currentBinder), canManage(), catalogMode);
        transitionToBinderScreen("COVER");
    }

    private void showPages() {
        if (currentBinder == null) {
            showHome();
            return;
        }

        pages.setBinder(currentBinder, canManage(), catalogMode, canManageCatalog());
        transitionToBinderScreen("PAGES");
    }
    /** One view control: buyers may upgrade to seller, and sellers may browse or manage. */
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
            int answer = JOptionPane.showConfirmDialog(frame,
                    "Become a seller using your existing account?\n"
                            + "You can create binders and sell cards, and still browse and buy as usual.",
                    "Enable Seller Account", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) return;
            try {
                authentication.becomeSeller(currentUser);
                // Persist the upgrade before exposing seller editing controls.
                try {
                    repository.save(marketplace);
                } catch (IOException ex) {
                    marketplace.rollbackBuyerPromotion(currentUser);
                    JOptionPane.showMessageDialog(frame,
                            "Could not save your new seller access. Your buyer account is unchanged:\n"
                                    + ex.getMessage(), "Account Update Failed", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (IllegalArgumentException | IllegalStateException ex) { error(ex); return; }
        }
        if (marketplace.roleForUser(currentUser) != AccountRole.SELLER) {
            JOptionPane.showMessageDialog(frame, "Seller access requires a registered account.",
                    "Seller access only", JOptionPane.WARNING_MESSAGE);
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
        if (!catalogMode || currentUser == null || currentBinder == null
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
        // Catalog binders are virtual snapshots; rebuild after every mutation.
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
        int confirmation=JOptionPane.showConfirmDialog(frame,
                "Delete binder '"+currentBinder.getName()+"' and all its cards? This cannot be undone.",
                "Delete Binder",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);
        if(confirmation!=JOptionPane.YES_OPTION)return;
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
                int confirmation = JOptionPane.showConfirmDialog(frame,
                        "Remove '" + card.getName() + "' from the reference catalog?\nSeller inventory will not be removed.",
                        "Remove Reference Card", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (confirmation == JOptionPane.YES_OPTION) {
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
                String value = JOptionPane.showInputDialog(frame,
                        "How many copies of " + card.getName() + "? (Available: " + item.getQuantity() + ")", "1");
                if (value == null) return;
                try {
                    cart.add(currentBinder, item, Integer.parseInt(value.trim()));
                    JOptionPane.showMessageDialog(frame, "Added to cart. You can continue browsing or open your cart.");
                    home.refresh();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(frame, "Please enter a whole number.", "Invalid quantity", JOptionPane.WARNING_MESSAGE);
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
            int confirmation=JOptionPane.showConfirmDialog(frame,
                    "Remove '"+card.getName()+"' from this binder?", "Remove Card",
                    JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);
            if(confirmation==JOptionPane.YES_OPTION){currentBinder.removeCard(item);save();pages.refresh();}
        }
    }
    private void openCart() {
        new CartForm(marketplace,cart,this::openCheckout,home::refresh).showDialog(frame);
        home.refresh();
    }
    private void openCheckout() {
        if (cart.isEmpty()) { JOptionPane.showMessageDialog(frame,"Your cart is empty."); return; }
        try {
            boolean done = new CheckoutForm(marketplace,cart,this::save).showDialog(frame);
            if (done) { home.refresh(); if (currentBinder != null) pages.refresh(); }
        } catch (IllegalArgumentException ex) { error(ex); }
    }
    private void openSellerOrders() {
        if (currentUser == null || !sellerMode || marketplace.roleForUser(currentUser) != AccountRole.SELLER) { showAuth(); return; }
        new OrdersForm(marketplace,currentUser,this::save).showDialog(frame);
        home.refresh();
    }
    private void newSeller() {
        // Each seller must use their own login. No one-click unrestricted seller creation.
        if (currentUser != null) {
            int answer = JOptionPane.showConfirmDialog(frame,
                    "Sign out to register another account?", "New Account",
                    JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
        }
        logout();
        auth.openSignup();
    }
    private void switchOrEditSeller() {
        if (currentUser == null) { showAuth(); auth.openLogin(); return; }
        String[] choices = marketplace.roleForUser(currentUser) == AccountRole.SELLER
                ? new String[]{"EDIT MY PROFILE", "EXPORT PUBLIC BINDERS FOR GITHUB", "LOG OUT", "CANCEL"}
                : new String[]{"EDIT MY PROFILE", "LOG OUT", "CANCEL"};
        int action = JOptionPane.showOptionDialog(frame,
                "Signed in as " + currentUser.getDisplayName(), "My Account",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, choices, choices[0]);
        if (action < 0 || action == choices.length - 1) return;
        if ("LOG OUT".equals(choices[action])) { logout(); return; }
        if ("EXPORT PUBLIC BINDERS FOR GITHUB".equals(choices[action])) {
            int confirmed = JOptionPane.showConfirmDialog(frame,
                    "Export ALL sellers' public binders, display names, card names, prices, and images "
                            + "to seed-data/ in this Git project?\n"
                            + "Private binders, account email/contact fields, passwords, and orders are excluded.\n"
                            + "Review the generated files before pushing to GitHub.",
                    "Share Public Demo Binders", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirmed != JOptionPane.YES_OPTION) return;
            try {
                SharedBinderData.ExportSummary summary = SharedBinderData.exportPublic(marketplace);
                JOptionPane.showMessageDialog(frame,
                        "Shared demo exported: " + summary.binders + " binders, " + summary.cards
                                + " inventory entries, " + summary.images + " artwork files.\n"
                                + "Folder: " + summary.folder + "\nCommit the seed-data folder to GitHub.",
                        "Export complete", JOptionPane.INFORMATION_MESSAGE);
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
    private void error(Exception ex){JOptionPane.showMessageDialog(frame,ex.getMessage(),"Unable to complete action",JOptionPane.ERROR_MESSAGE);}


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

        // Custom popup window
        JDialog dialog = new JDialog(frame, title, true);

        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        int[] selected = {-1};

        // Main popup panel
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

        // ==================== HEADER ====================

        JPanel header = new JPanel(
                new BorderLayout()
        );

        header.setOpaque(false);

        JLabel lblTitle = new JLabel(title);

        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(
                new Font("SansSerif", Font.BOLD, 20)
        );

        JButton btnClose = new JButton("\u00D7");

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

        // ==================== CARD DETAILS ====================

        JPanel contentHolder = new JPanel(new BorderLayout());
        contentHolder.setOpaque(false);
        contentHolder.add(details, BorderLayout.NORTH);

        container.add(contentHolder, BorderLayout.CENTER);

        // ==================== FOOTER ====================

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

        // Close popup using Escape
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
