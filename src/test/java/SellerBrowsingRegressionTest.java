import java.math.BigDecimal;
import java.util.List;

/** Fast, headless regression checks for marketplace separation in Seller View. */
public final class SellerBrowsingRegressionTest {
    private static int checks;
    private static void assertThat(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
        checks++;
    }
    private static InventoryItem item(String name, boolean forSale, int quantity) {
        return new InventoryItem(new Card(name, "Character", "Test Set", "Common", ""),
                "Near Mint", quantity, new BigDecimal("12.50"), forSale);
    }
    public static void main(String[] args) {
        Marketplace market = new Marketplace();
        User alice = market.registerAccount("Alice", "", "alice@example.test", "SecurePass1".toCharArray());
        User bob = market.registerAccount("Bob", "", "bob@example.test", "SecurePass1".toCharArray());
        User buyer = market.registerAccount("Buyer", "", "buyer2@example.test", "SecurePass1".toCharArray(), AccountRole.BUYER);

        Binder alicePublic = market.addBinder(alice, "Alice public", "", true);
        alicePublic.addCard(item("Amber", true, 2));
        Binder alicePrivate = market.addBinder(alice, "Alice private", "", false);
        alicePrivate.addCard(item("Private Character", true, 1));
        Binder bobPublic = market.addBinder(bob, "Bob public", "", true);
        bobPublic.addCard(item("Diluc", true, 1));
        Binder bobEmpty = market.addBinder(bob, "Bob empty", "", true);
        Binder bobNotForSale = market.addBinder(bob, "Bob display only", "", true);
        bobNotForSale.addCard(item("Not for sale", false, 1));

        assertThat(market.catalogBinder("Character").getOwnerId() == null, "catalog has no owner");
        assertThat(market.CATALOG_CATEGORIES.size() == 5, "catalog has all five virtual categories");
        assertThat(market.bindersFor(alice).contains(alicePublic), "seller sees own binder");
        assertThat(market.bindersFor(alice).contains(alicePrivate), "seller sees own private binder");
        assertThat(!market.bindersFor(alice).contains(bobPublic), "seller cannot manage another seller's binder");
        assertThat(market.otherSellerBinders(alice).equals(List.of(bobPublic, bobNotForSale)), "other seller row includes both sale and display-only public binders");
        assertThat(market.otherSellerBinders(bob).equals(List.of(alicePublic)), "Bob sees Alice's public sale binder");
        assertThat(!market.otherSellerBinders(alice).contains(alicePublic), "no own binder in other sellers section");
        assertThat(!market.otherSellerBinders(alice).contains(bobEmpty), "empty binder filtered");
        assertThat(market.otherSellerBinders(alice).contains(bobNotForSale), "display-only public binder visible");
        assertThat(!market.otherSellerBinders(bob).contains(alicePrivate), "private binder filtered");
        assertThat(bobNotForSale.getVisibleItems(false).size() == 1, "buyer can see display-only card");
        try {
            new Cart().add(bobNotForSale, bobNotForSale.getItems().get(0), 1);
            throw new AssertionError("Display-only card was added to a cart");
        } catch (IllegalArgumentException expected) {
            checks++;
        }
        assertThat(alicePrivate.getVisibleItems(false).isEmpty(), "private cards stay invisible");
        assertThat(market.availableSellerBinders().size() == 3, "public Buyer View includes display-only binders");
        assertThat(market.otherSellerBinders(buyer).size() == 3, "buyer sees all nonempty public binders");
        assertThat(market.bindersFor(buyer).isEmpty(), "buyer still has no seller inventory");

        Cart cart = new Cart();
        cart.add(bobPublic, bobPublic.getItems().get(0), 1);
        assertThat(cart.totalQuantity() == 1, "seller can shop from other seller's binder");
        assertThat(CheckoutService.checkout(market, cart, "Alice", "email@example.test").size() == 1,
                "checkout still functions");
        assertThat(market.otherSellerBinders(alice).contains(bobPublic), "sold-out binder stays browsable");
        System.out.println("PASS: " + checks + " seller-browsing and marketplace assertions.");
    }
}
