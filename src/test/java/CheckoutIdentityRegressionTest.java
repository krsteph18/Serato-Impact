import java.math.BigDecimal;
import java.util.List;

/** Regression tests for guest vs. signed-in checkout, stock and totals. */
public final class CheckoutIdentityRegressionTest {
    private static int assertions;
    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
        assertions++;
    }
    private static void rejects(Runnable action, String description) {
        try { action.run(); throw new AssertionError("Should reject: " + description); }
        catch (IllegalArgumentException expected) { assertions++; }
    }
    private static InventoryItem stocked(Marketplace marketplace, Binder binder,
                                         String name, String price, int qty) {
        InventoryItem item = new InventoryItem(new Card(name, "Character", "", "", ""),
                "Near Mint", qty, new BigDecimal(price), true);
        binder.addCard(item);
        return item;
    }
    public static void main(String[] args) {
        Marketplace marketplace = new Marketplace();
        AuthenticationService auth = new AuthenticationService(marketplace);
        User seller = auth.signUp("Seller", "seller-phone", "seller@sample.test",
                "SellerPass1".toCharArray(), "SellerPass1".toCharArray(), AccountRole.SELLER);
        Binder binder = marketplace.addBinder(seller, "Public showcase", "", true);
        InventoryItem card = stocked(marketplace, binder, "Test Card", "125.50", 3);
        Cart cart = new Cart();
        cart.add(binder, card, 2);
        check(CheckoutService.currentTotal(marketplace, cart).compareTo(new BigDecimal("251.00")) == 0,
                "total correct before purchase");
        rejects(() -> CheckoutService.checkout(marketplace, cart, "", "contact"),
                "guest name required");
        rejects(() -> CheckoutService.checkout(marketplace, cart, "Guest", ""),
                "guest contact required");
        check(card.getQuantity() == 3 && cart.totalQuantity() == 2,
                "bad guest checkout does not change inventory");
        List<Order> orders = CheckoutService.checkout(marketplace, cart, "Guest", "guest-phone");
        check(orders.size() == 1, "guest order created");
        check("Guest".equals(orders.get(0).getBuyerName()), "guest entered name");
        check("guest-phone".equals(orders.get(0).getBuyerContact()), "guest entered contact");
        check(new BigDecimal("251.00").compareTo(orders.get(0).getTotal()) == 0,
                "guest order uses visible total");
        check(card.getQuantity() == 1 && cart.isEmpty(), "guest purchase deducts stock and clears cart");

        User buyer = auth.signUp("Buyer Account", "", "buyer@sample.test",
                "BuyerPass1".toCharArray(), "BuyerPass1".toCharArray(), AccountRole.BUYER);
        check("buyer@sample.test".equals(CheckoutService.contactForSignedInUser(marketplace, buyer)),
                "signed in buyer with blank contact uses login email");
        card.restock(2);
        cart.add(binder, card, 1);
        card.getListing().update(new BigDecimal("180.00"), true);
        check(new BigDecimal("180.00").compareTo(CheckoutService.currentTotal(marketplace, cart)) == 0,
                "visible amount reflects changed price before checkout");
        orders = CheckoutService.checkoutForSignedInUser(marketplace, cart, buyer);
        check("Buyer Account".equals(orders.get(0).getBuyerName()), "registered name auto used");
        check("buyer@sample.test".equals(orders.get(0).getBuyerContact()), "registered contact auto used");
        check(new BigDecimal("180.00").compareTo(orders.get(0).getTotal()) == 0,
                "registered checkout pays updated price");
        check(cart.isEmpty(), "registered checkout clears cart");
        check("seller-phone".equals(CheckoutService.contactForSignedInUser(marketplace, seller)),
                "seller account uses its profile contact");
        User stranger = new User("Injected", "stranger-phone");
        rejects(() -> CheckoutService.contactForSignedInUser(marketplace, stranger),
                "unregistered User object not trusted as login");
        System.out.println("PASS: " + assertions + " guest/signed-in checkout assertions");
    }
}
