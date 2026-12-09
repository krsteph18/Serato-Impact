import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class Binder implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String binderId;
    private final String ownerId;
    private String name;
    private String description;
    private boolean isPublic;
    // Identifies imported GitHub demo records, not personal seller data.
    private String sharedSeedId;
    private final List<InventoryItem> items = new ArrayList<>();

    public Binder(String ownerId, String name, String description, boolean isPublic) {
        this.binderId = UUID.randomUUID().toString();
        this.ownerId = ownerId;
        update(name, description, isPublic);
    }
    public void update(String name, String description, boolean isPublic) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Binder name is required.");
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
        this.isPublic = isPublic;
    }
    public void addCard(InventoryItem item) {
        if (item == null) throw new IllegalArgumentException("Inventory item is required.");
        items.add(item);
    }
    public void removeCard(InventoryItem item) { items.remove(item); }
    public List<InventoryItem> getItems() { return Collections.unmodifiableList(items); }
    public int getTotalPages(boolean sellerMode) {
        int n = getVisibleItems(sellerMode).size();
        return Math.max(1, (n + 14) / 15);
    }
    /**
     * An owner can view all their cards, including in private binders.
     * Visitors may browse every card in a PUBLIC binder, even if it is not
     * currently listed for sale. Purchase eligibility is checked separately
     * by InventoryItem.isAvailableForSale() and the cart/checkout services.
     */
    public List<InventoryItem> getVisibleItems(boolean ownerView) {
        if (ownerView || isPublic) return getItems();
        return Collections.emptyList();
    }
    public String getBinderId() { return binderId; }
    public String getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isPublic() { return isPublic; }
    public String getSharedSeedId() { return sharedSeedId; }
    void setSharedSeedId(String sourceId) { this.sharedSeedId = sourceId; }
}
