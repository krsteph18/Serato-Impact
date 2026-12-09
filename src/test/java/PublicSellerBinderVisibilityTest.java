import java.io.*;
import java.math.BigDecimal;
import java.util.List;

/** A buyer should see each public seller collection even when stock is display-only or sold out. */
public final class PublicSellerBinderVisibilityTest {
    private static int passed = 0;
    private static void check(boolean test, String description) {
        if (!test) throw new AssertionError(description);
        passed++;
    }
    private static InventoryItem card(String name, int stock, boolean forSale) {
        return new InventoryItem(new Card(name, "Character", "Genius Invokation", "Common", ""),
                "Mint", stock, new BigDecimal("45.00"), forSale);
    }
    private static void noPurchase(Binder binder, InventoryItem item) {
        try {
            new Cart().add(binder, item, 1);
            throw new AssertionError("Card should not be purchasable: " + item.getCard().getName());
        } catch (IllegalArgumentException expected) { passed++; }
    }
    public static void main(String[] args) throws Exception {
        Marketplace marketplace = new Marketplace();
        User seller = marketplace.registerAccount("Specific Seller", "123", "seller@test.com",
                "Welcome123".toCharArray());
        User buyer = marketplace.registerAccount("Buyer", "123", "buyer@test.com",
                "Welcome123".toCharArray(), AccountRole.BUYER);
        Binder publicBinder = marketplace.addBinder(seller, "Personal Collection", "Display-only cards", true);
        InventoryItem displayOnly = card("Diluc", 1, false);
        publicBinder.addCard(displayOnly);
        marketplace.indexCard(displayOnly.getCard());
        Binder privateBinder = marketplace.addBinder(seller, "Secret Binder", "Private", false);
        privateBinder.addCard(card("Kaeya", 1, true));
        Binder emptyBinder = marketplace.addBinder(seller, "Empty", "", true);

        check(marketplace.catalogBinder("Character").getVisibleItems(true).size() == 1,
                "reference catalog tracks the card");
        check(marketplace.availableSellerBinders().equals(List.of(publicBinder)),
                "buyers see seller public binder even without sale listings");
        check(marketplace.otherSellerBinders(buyer).equals(List.of(publicBinder)),
                "buyer can locate binder of specific seller");
        check(marketplace.getOwner(publicBinder) == seller, "seller name stays attached to public binder");
        check(publicBinder.getVisibleItems(false).contains(displayOnly),
                "buyer can flip to display-only card");
        check(privateBinder.getVisibleItems(false).isEmpty(), "private binder cards protected");
        check(!marketplace.availableSellerBinders().contains(privateBinder), "private binder not public");
        check(!marketplace.availableSellerBinders().contains(emptyBinder), "empty binder not displayed");
        noPurchase(publicBinder, displayOnly);

        displayOnly.update("Mint", 1, new BigDecimal("45.00"), true);
        check(displayOnly.isAvailableForSale(), "seller can mark card for sale");
        new Cart().add(publicBinder, displayOnly, 1);
        check(marketplace.searchCards("Diluc").contains(displayOnly), "public search finds card");
        Cart paidCart = new Cart();
        paidCart.add(publicBinder, displayOnly, 1);
        CheckoutService.checkout(marketplace, paidCart, "Buyer", "buyer@test.com");
        check(!displayOnly.isAvailableForSale(), "sold out card no longer for sale");
        check(marketplace.availableSellerBinders().contains(publicBinder), "sold-out binder remains browsable");
        check(publicBinder.getVisibleItems(false).contains(displayOnly), "sold-out card remains visible");
        noPurchase(publicBinder, displayOnly);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(marketplace); }
        Marketplace loaded;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            loaded = (Marketplace) in.readObject();
        }
        check(loaded.availableSellerBinders().size() == 1, "seller public binder survives reload");
        check(loaded.availableSellerBinders().get(0).getVisibleItems(false).size() == 1,
                "display visibility survives reload");
        System.out.println("PASS: " + passed + " public seller binder visibility assertions.");
    }
}
