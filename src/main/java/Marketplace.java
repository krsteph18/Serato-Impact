import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
public final class Marketplace implements Searchable, Serializable {
    private static final long serialVersionUID = 1L;
    private final List<User> sellers = new ArrayList<>();
    // Separate from seller inventory. Non-final for backward-compatible deserialization.
    private List<User> buyers = new ArrayList<>();
    private final List<Binder> binders = new ArrayList<>();

    private List<Order> orders = new ArrayList<>();
    // Non-final to support legacy marketplace.dat files created before signup existed.
    private List<Account> accounts = new ArrayList<>();
    // Global card definitions have no owner, sale price, or inventory quantity.
    // Non-final so marketplaces serialized by previous versions can be loaded.
    private List<Card> catalogCards = new ArrayList<>();
    // Keep explicitly removed references from being auto-indexed again at startup.
    private Set<String> removedReferenceKeys = new HashSet<>();
    public static final List<String> CATALOG_CATEGORIES = List.of(
            "Character", "Equipment", "Event", "Support", "Other");

    private List<Card> catalog() {
        if (catalogCards == null) catalogCards = new ArrayList<>();
        return catalogCards;
    }
    public List<Card> getCatalogCards() { return Collections.unmodifiableList(catalog()); }
    private Set<String> removedReferences() {
        if (removedReferenceKeys == null) removedReferenceKeys = new HashSet<>();
        return removedReferenceKeys;
    }

    private static String keyPart(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        return normalized.length() + ":" + normalized;
    }

    private static String referenceKey(Card card) {
        return keyPart(card.getName()) + keyPart(card.getSetName())
                + keyPart(normalizeCategory(card.getCategory()));
    }

    private static Card referenceCopy(Card card) {
        return new CardBuilder().name(card.getName()).category(card.getCategory())
                .setName(card.getSetName()).rarity(card.getRarity())
                .imagePath(card.getImagePath()).build();
    }

    private boolean hasReferenceKey(String key, Card except) {
        for (Card entry : catalog()) {
            if (entry != except && referenceKey(entry).equals(key)) return true;
        }
        return false;
    }

    public synchronized void indexCard(Card card) {
        if (card == null) return;
        String key = referenceKey(card);
        if (removedReferences().contains(key) || hasReferenceKey(key, null)) return;
        // Reference definitions must not share mutable seller Card objects.
        catalog().add(referenceCopy(card));
    }

    public synchronized void addReferenceCard(Card card) {
        if (card == null) throw new IllegalArgumentException("Card is required.");
        String key = referenceKey(card);
        if (hasReferenceKey(key, null)) throw new IllegalArgumentException("This reference card already exists.");
        Card copy = referenceCopy(card);
        catalog().add(copy);
        removedReferences().remove(key);
    }

    public synchronized void replaceReferenceCard(Card oldCard, Card replacement) {
        int index = catalog().indexOf(oldCard);
        if (index < 0 || replacement == null) throw new IllegalArgumentException("Reference card not found.");
        String oldKey = referenceKey(oldCard);
        String newKey = referenceKey(replacement);
        if (hasReferenceKey(newKey, oldCard)) throw new IllegalArgumentException("This reference card already exists.");
        Card copy = referenceCopy(replacement);
        catalog().set(index, copy);
        if (!oldKey.equals(newKey)) removedReferences().add(oldKey);
        removedReferences().remove(newKey);
    }

    public synchronized void removeReferenceCard(Card card) {
        if (card != null && catalog().remove(card)) removedReferences().add(referenceKey(card));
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
    /** Virtual catalog view, rebuilt from persisted reference definitions. */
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
        // Detach legacy catalog entries which still share mutable seller cards.
        for (int i = 0; i < catalog().size(); i++) {
            Card entry = catalog().get(i);
            boolean shared = binders.stream().flatMap(b -> b.getItems().stream())
                    .anyMatch(item -> item.getCard() == entry);
            if (shared) {
                catalog().set(i, referenceCopy(entry));
                changed = true;
            }
        }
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
    private List<User> buyers() {
        if (buyers == null) buyers = new ArrayList<>();
        return buyers;
    }
    public List<User> getBuyers() { return Collections.unmodifiableList(buyers()); }
    public User findUserById(String userId) {
        User seller = findSellerById(userId);
        if (seller != null) return seller;
        for (User buyer : buyers()) if (buyer.getUserId().equals(userId)) return buyer;
        return null;
    }
    public AccountRole roleForUser(User user) {
        if (user == null) return null;
        for (Account account : accounts())
            if (account.getOwnerId().equals(user.getUserId())) return account.getRole();
        return null;
    }
    /**
     * Promote an authenticated buyer profile into a seller profile while preserving its ID.
     * The caller (AuthenticationService/UI) must ensure that this is the signed-in user.
     */
    public synchronized void promoteBuyerToSeller(User buyer) {
        if (buyer == null) throw new IllegalArgumentException("Sign in to become a seller.");
        Account account = null;
        for (Account candidate : accounts()) {
            if (candidate.getOwnerId().equals(buyer.getUserId())) {
                account = candidate;
                break;
            }
        }
        if (account == null || account.getRole() != AccountRole.BUYER || !buyers().contains(buyer))
            throw new IllegalArgumentException("Only registered buyer accounts can be upgraded.");
        if (findSellerById(buyer.getUserId()) != null)
            throw new IllegalStateException("This profile already has seller access.");
        account.promoteToSeller();
        buyers().remove(buyer);
        sellers.add(buyer);
    }

    /** Revert an upgrade when the save fails; do not call after a successful save. */
    synchronized void rollbackBuyerPromotion(User user) {
        if (user == null || !sellers.contains(user) || !bindersFor(user).isEmpty())
            throw new IllegalStateException("Cannot roll back a seller with inventory.");
        Account account = null;
        for (Account candidate : accounts())
            if (candidate.getOwnerId().equals(user.getUserId())) { account = candidate; break; }
        if (account == null || account.getRole() != AccountRole.SELLER)
            throw new IllegalStateException("Cannot roll back an unregistered seller.");
        account.rollbackSellerPromotion();
        sellers.remove(user);
        buyers().add(user);
    }

    public User findSellerById(String ownerId) {
        for (User user : sellers) if (user.getUserId().equals(ownerId)) return user;
        return null;
    }
    /** New accounts can manage only their own User profile and binders. */
    /** Old API registers a seller; preserved for older clients and tests. */
    public synchronized User registerAccount(String name, String contact, String email, char[] password) {
        return registerAccount(name, contact, email, password, AccountRole.SELLER);
    }
    public synchronized User registerAccount(String name, String contact, String email,
                                             char[] password, AccountRole role) {
        String normalized = Account.normalizeEmail(email);
        if (findAccount(normalized) != null) throw new IllegalArgumentException("Email is already registered.");
        if (role == null) throw new IllegalArgumentException("Choose Buyer or Seller.");
        User newUser = new User(name, contact);
        Account account = new Account(newUser.getUserId(), normalized, password, role);
        if (role == AccountRole.SELLER) sellers.add(newUser);
        else buyers().add(newUser);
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
    /**
     * Public seller collections shown to buyers: only real seller-owned binders
     * with cards. Individual cards may be for sale, display-only, or sold out.
     * We keep the existing method name for compatibility with older callers.
     * Legacy empty starter binders are excluded by the nonempty condition.
     */
    public List<Binder> availableSellerBinders() {
        List<Binder> result = new ArrayList<>();
        for (Binder binder : binders) {
            if (binder.isPublic() && getOwner(binder) != null &&
                    !binder.getItems().isEmpty()) result.add(binder);
        }
        return result;
    }
    /** Public binders from other sellers, excluding the viewer's own binders.
     * Non-sale cards may be browsed but cannot be added to the cart.
     */
    public List<Binder> otherSellerBinders(User viewer) {
        List<Binder> result = new ArrayList<>();
        for (Binder binder : availableSellerBinders()) {
            if (viewer == null || !viewer.getUserId().equals(binder.getOwnerId())) {
                result.add(binder);
            }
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
