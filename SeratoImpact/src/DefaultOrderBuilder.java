import java.util.ArrayList;
import java.util.List;

public final class DefaultOrderBuilder implements OrderBuilder {
    private String sellerId, buyerName, buyerContact;
    private final List<OrderItem> items = new ArrayList<>();
    @Override public OrderBuilder seller(String id) { sellerId = id; return this; }
    @Override public OrderBuilder buyer(String name, String contact) {
        buyerName = name; buyerContact = contact; return this;
    }
    @Override public OrderBuilder addItem(OrderItem item) {
        if (item == null) throw new IllegalArgumentException("Order item is required.");
        items.add(item); return this;
    }
    @Override public Order build() {
        if (sellerId == null || sellerId.isBlank()) throw new IllegalArgumentException("Seller is required.");
        if (buyerName == null || buyerName.isBlank() || buyerContact == null || buyerContact.isBlank())
            throw new IllegalArgumentException("Buyer name and contact are required.");
        // Keep the existing five-argument constructor for saved-order compatibility.
        return new Order(sellerId, buyerName.trim(), buyerContact.trim(), List.copyOf(items));
    }
}
