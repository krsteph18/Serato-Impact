import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
public final class Marketplace implements Searchable, Serializable {
    private static final long serialVersionUID = 1L;
    private final List<User> sellers = new ArrayList<>();
    private final List<Binder> binders = new ArrayList<>();

    private List<Order> orders = new ArrayList<>();
    // Non-final to support legacy marketplace.dat files created before signup existed.
    private List<Account> accounts = new ArrayList<>();
    // Global card definitions have no owner, sale price, or inventory quantity.
    // Non-final so marketplaces serialized by previous versions can be loaded.
    private List<Card> catalogCards = new ArrayList<>();
    public static final List<String> CATALOG_CATEGORIES = List.of(
            "Character", "Equipment", "Event", "Support", "Other");

    private List<Card> catalog() {
        if (catalogCards == null) catalogCards = new ArrayList<>();
        return catalogCards;
    }
    public List<Card> getCatalogCards() { return Collections.unmodifiableList(catalog()); }
    public synchronized void indexCard(Card card) {
        if (card == null) return;
        // Cards can be offered by more than one seller without duplicate catalog entries.
        for (Card entry : catalog()) {
            if (entry.getName().equalsIgnoreCase(card.getName()) &&
                entry.getSetName().equalsIgnoreCase(card.getSetName()) &&
                normalizeCategory(entry.getCategory()).equals(normalizeCategory(card.getCategory()))) return;
        }
        catalog().add(card);
    }
    public static String normalizeCategory(String text) {
        if (text == null) return "Other";
        String q = text.trim().toLowerCase(Locale.ROOT);
        if (q.contains("character")) return "Character";
        if (q.contains("equipment") || q.contains("weapon") || q.contains("artifact")) return "Equipment";
        if (q.contains("event")) return "Event";
        if (q.contains("support")) return "Support";
        return "Other";
    }
    /** Read-only virtual catalog binder, never persisted as a seller's property. */
    public Binder catalogBinder(String category) {
        Binder binder = new Binder(null, category + " Cards", "Card reference catalog — no seller", true);
        for (Card card : catalog()) if (normalizeCategory(card.getCategory()).equals(category)) {
            binder.addCard(new InventoryItem(card, "", 0, java.math.BigDecimal.ZERO, false));
        }
        return binder;
    }
    public boolean isCatalogBinder(Binder binder) {
        return binder != null && binder.getOwnerId() == null && !binders.contains(binder);
    }
    /** Identifies templates created by the original four-binder starter project.
        Names alone are NOT sufficient: a seller may intentionally create a binder
        called "Character Cards". The original description is an additional signature. */
    public static boolean isOriginalStarterTemplate(Binder binder) {
        if (binder == null) return false;
        for (String type : List.of("Character", "Equipment", "Event", "Support")) {
            if (binder.getName().equalsIgnoreCase(type + " Cards") &&
                binder.getDescription().equalsIgnoreCase(type + " card collection")) return true;
        }
        return false;
    }

    /** Migrate the unauthenticated Sample Seller's original category cards into the
        seller-neutral catalog. Remove EMPTY original starter templates left attached
        to later seller accounts. Never delete a seller binder containing any cards. */
    public synchronized boolean migrateLegacyCatalog() {
        boolean changed = false;
        List<Binder> obsolete = new ArrayList<>();
        for (Binder binder : binders) {
            if (!isOriginalStarterTemplate(binder)) continue;
            User owner = findSellerById(binder.getOwnerId());
            boolean sampleWithoutAccount = owner != null &&
                    "Sample Seller".equals(owner.getDisplayName()) &&
                    accounts().stream().noneMatch(a -> a.getOwnerId().equals(owner.getUserId()));
            if (sampleWithoutAccount) {
                // Old sample content belongs in the reference catalog, never to a seller.
                for (InventoryItem item : binder.getItems()) indexCard(item.getCard());
                obsolete.add(binder);
            } else if (binder.getItems().isEmpty()) {
                // Empty old starter placeholders do not belong under any seller.
                obsolete.add(binder);
            }
            // Preserve nonempty binders belonging to real sellers, regardless of name.
        }
        if (!obsolete.isEmpty()) {
            binders.removeAll(obsolete);
            changed = true;
        }
        // Preserve sample-seller accounts or independent seller binders when present.
        sellers.removeIf(user -> "Sample Seller".equals(user.getDisplayName())
            && accounts().stream().noneMatch(a -> a.getOwnerId().equals(user.getUserId()))
            && binders.stream().noneMatch(b -> user.getUserId().equals(b.getOwnerId()))
            && getOrders().stream().noneMatch(o -> user.getUserId().equals(o.getSellerId())));
        // Catalog also tracks cards which existing sellers have listed.
        int oldCount = catalog().size();
        for (Binder binder : binders) for (InventoryItem item : binder.getItems()) indexCard(item.getCard());
        return changed || catalog().size() != oldCount;
    }
    public List<Order> getOrders() {
        if (orders == null) orders = new ArrayList<>();
        return Collections.unmodifiableList(orders);
    }
    public List<Order> ordersForSeller(User seller) {
        List<Order> result = new ArrayList<>();
        if (seller != null) for (Order order : getOrders())
            if (order.getSellerId().equals(seller.getUserId())) result.add(order);
        return result;
    }

    private List<Account> accounts() {
        if (accounts == null) accounts = new ArrayList<>();
        return accounts;
    }
    public synchronized Account findAccount(String normalizedEmail) {
        for (Account account : accounts()) if (account.getEmail().equals(normalizedEmail)) return account;
        return null;
    }
    public User findSellerById(String ownerId) {
        for (User user : sellers) if (user.getUserId().equals(ownerId)) return user;
        return null;
    }
    /** New accounts can manage only their own User profile and binders. */
    public synchronized User registerAccount(String name, String contact, String email, char[] password) {
        String normalized = Account.normalizeEmail(email);
        if (findAccount(normalized) != null) throw new IllegalArgumentException("Email is already registered.");
        User newUser = new User(name, contact);
        Account account = new Account(newUser.getUserId(), normalized, password);
        sellers.add(newUser);
        accounts().add(account);
        return newUser;
    }
    public List<Account> getAccounts() { return Collections.unmodifiableList(accounts()); }

    public Marketplace() {
        // New installations begin with four *virtual* reference categories,
        // not four inventory binders assigned to a fictional seller.
    }
    public User addSeller(String name, String contact) {
        User seller = new User(name, contact); sellers.add(seller); return seller;
    }
    public Binder addBinder(User seller, String name, String description, boolean isPublic) {
        if (seller == null || !sellers.contains(seller)) throw new IllegalArgumentException("Unknown seller.");
        Binder binder = new BinderBuilder().owner(seller.getUserId()).name(name)
                .description(description).publicVisible(isPublic).build();
        binders.add(binder); return binder;
    }

    public Order addOrder(Order order) {
        if (orders == null) orders = new ArrayList<>();
        orders.add(order);
        return order;
    }
    public void removeBinder(Binder binder) { binders.remove(binder); }
    public List<User> getSellers() { return Collections.unmodifiableList(sellers); }
    public List<Binder> getBinders() { return Collections.unmodifiableList(binders); }
    public User getOwner(Binder binder) {
        if (binder == null || binder.getOwnerId() == null) return null;
        return findSellerById(binder.getOwnerId());
    }
    public List<Binder> bindersFor(User seller) {
        List<Binder> result = new ArrayList<>();
        if (seller != null) for (Binder b : binders) if (b.getOwnerId().equals(seller.getUserId())) result.add(b);
        return result;
    }
    public List<Binder> publicBinders() {
        List<Binder> result = new ArrayList<>();
        for (Binder b : binders) if (b.isPublic()) result.add(b);
        return result;
    }
    /** Buyer marketplace: only seller-owned binders with at least one card currently
        listed for sale. Empty/private/non-sellable collections never appear here. */
    public List<Binder> availableSellerBinders() {
        List<Binder> result = new ArrayList<>();
        for (Binder binder : binders) {
            if (binder.isPublic() && getOwner(binder) != null &&
                    !binder.getVisibleItems(false).isEmpty()) result.add(binder);
        }
        return result;
    }
    @Override
    public List<InventoryItem> searchCards(String keyword) {
        String search = keyword == null ? "" : keyword.toLowerCase(Locale.ROOT).trim();
        List<InventoryItem> result = new ArrayList<>();
        for (Binder binder : availableSellerBinders()) for (InventoryItem item : binder.getVisibleItems(false)) {
            Card c = item.getCard();
            if (contains(c.getName(), search) || contains(c.getCategory(), search)
                    || contains(c.getSetName(), search) || contains(c.getRarity(), search)
                    || contains(binder.getName(), search)) result.add(item);
        }
        return result;
    }
    public static boolean contains(String value, String search) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(search);
    }
}
