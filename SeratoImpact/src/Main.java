import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.List;

public final class Main {
    private final MarketplaceRepository repository=new MarketplaceRepository();
    private Marketplace marketplace;
    private User currentSeller;
    private Binder currentBinder;
    private boolean sellerMode=true;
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
        authentication = new AuthenticationService(marketplace);
        // No seller is trusted until they log in. Legacy profiles stay read-only until migrated.
        currentSeller = null;
        sellerMode = false;
        navigation=new CardLayout();screens=new JPanel(navigation);
        auth = new AuthForm(this::signIn, this::signUp, this::browseGuest);
        pages=new BinderPagesForm(this::showCover,this::showHome,this::addCard,this::showCardDetails,this::openCart);
        cover=new BinderCoverForm(this::showPages,this::showHome,this::addCard,this::editBinder,this::deleteBinder);
        home=new SeratoImpactLook(marketplace,this::openBinder,this::createBinder,
                this::newSeller,this::switchOrEditSeller,this::toggleMode,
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
    private void showAuth() { navigation.show(screens, "AUTH"); }
    private void showHome(){home.show(currentSeller,sellerMode);navigation.show(screens,"HOME");}

    private void signIn(String email, char[] password) {
        try {
            currentSeller = authentication.logIn(email, password);
            currentBinder = null;
            catalogMode = false;
            cart.clear();
            sellerMode = true;
            showHome();
        } catch (IllegalArgumentException | IllegalStateException ex) { error(ex); }
    }
    private void signUp(String name, String contact, String email, char[] password, char[] confirmation) {
        try {
            currentSeller = authentication.signUp(name, contact, email, password, confirmation);
            currentBinder = null;
            catalogMode = false;
            cart.clear();
            sellerMode = true;
            save();
            showHome();
        } catch (IllegalArgumentException | IllegalStateException ex) { error(ex); }
    }
    private void browseGuest() {
        currentSeller = null;
        currentBinder = null;
        catalogMode = false;
        cart.clear();
        sellerMode = false;
        showHome();
    }
    private void logout() {
        currentSeller = null;
        currentBinder = null;
        catalogMode = false;
        cart.clear();
        sellerMode = false;
        showAuth();
    }
    private void openBinder(Binder binder) {
        catalogMode = marketplace.isCatalogBinder(binder);
        if (!catalogMode && !sellerMode && !binder.isPublic()) return;
        if (!catalogMode && sellerMode && currentSeller == null) { showAuth(); return; }
        if (!catalogMode && sellerMode &&
                !binder.getOwnerId().equals(currentSeller.getUserId())) return;
        currentBinder = binder;
        showCover();
    }
    private void showCover(){
        if(currentBinder==null){showHome();return;}
        cover.setBinder(currentBinder,marketplace.getOwner(currentBinder),sellerMode,catalogMode);
        navigation.show(screens,"COVER");
    }
    private void showPages() {
        if (currentBinder == null) { showHome(); return; }
        pages.setBinder(currentBinder, sellerMode && !catalogMode, catalogMode);
        navigation.show(screens, "PAGES");
    }
    private void toggleMode(){
        if (!sellerMode && currentSeller == null) { showAuth(); return; }
        sellerMode=!sellerMode;
        currentBinder=null;
        catalogMode=false;
        showHome();
    }
    private boolean canManage(){return sellerMode && !catalogMode && currentSeller!=null && currentBinder!=null &&
            currentBinder.getOwnerId().equals(currentSeller.getUserId());}
    private void createBinder(){
        if(!sellerMode)return;
        BinderEditorForm editor=BinderEditorForm.show(frame,null);
        if(editor==null)return;
        try {
            Binder b=marketplace.addBinder(currentSeller,editor.getName(),editor.getDescription(),editor.isPublic());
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
            JOptionPane.showMessageDialog(frame, details, "Catalog Card — Not For Sale", JOptionPane.PLAIN_MESSAGE);
            return;
        }
        if (!sellerMode) {
            if (!item.isAvailableForSale()) {
                JOptionPane.showMessageDialog(frame, details, "Card details", JOptionPane.PLAIN_MESSAGE);
                return;
            }
            String[] actions = {"ADD TO CART", "CLOSE"};
            int option = JOptionPane.showOptionDialog(frame, details, "Card for sale",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, actions, actions[0]);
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
        String[] actions={"EDIT CARD","REMOVE CARD","CLOSE"};
        int option=JOptionPane.showOptionDialog(frame,details,"Card Details",
                JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,actions,actions[2]);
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
        if (sellerMode) { JOptionPane.showMessageDialog(frame, "Switch to Buyer View to shop."); return; }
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
        if (currentSeller == null || !sellerMode) { showAuth(); return; }
        new OrdersForm(marketplace,currentSeller,this::save).showDialog(frame);
        home.refresh();
    }
    private void newSeller() {
        // Each seller must use their own login. No one-click unrestricted seller creation.
        if (currentSeller != null) {
            int answer = JOptionPane.showConfirmDialog(frame,
                    "Sign out to register another seller account?", "New Account",
                    JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
        }
        logout();
    }
    private void switchOrEditSeller() {
        if (currentSeller == null || !sellerMode) { showAuth(); return; }
        String[] choices = {"EDIT MY PROFILE", "LOG OUT", "CANCEL"};
        int action = JOptionPane.showOptionDialog(frame,
                "Signed in as " + currentSeller.getDisplayName(), "My Account",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, choices, choices[0]);
        if (action == 1) { logout(); return; }
        if (action == 0) {
            SellerEditorForm form = SellerEditorForm.show(frame, currentSeller);
            if (form != null) {
                try {
                    currentSeller.update(form.getName(), form.getContact());
                    save(); showHome();
                } catch (IllegalArgumentException ex) { error(ex); }
            }
        }
    }
    private void error(Exception ex){JOptionPane.showMessageDialog(frame,ex.getMessage(),"Unable to complete action",JOptionPane.ERROR_MESSAGE);}
}
