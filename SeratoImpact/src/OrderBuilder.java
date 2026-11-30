/** Fluent order assembly. CheckoutService remains responsible for stock and persistence. */
public interface OrderBuilder extends Builder<Order> {
    OrderBuilder seller(String sellerId);
    OrderBuilder buyer(String name, String contact);
    OrderBuilder addItem(OrderItem item);
}
