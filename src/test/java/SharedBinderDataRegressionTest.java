import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class SharedBinderDataRegressionTest {
    private static int checks;
    private static void ok(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        checks++;
    }
    public static void main(String[] unused) throws Exception {
        String oldRoot = System.getProperty("serato.projectRoot");
        String oldHome = System.getProperty("user.home");
        Path work = Files.createTempDirectory("serato-shared-demo-test-");
        Path homeA = work.resolve("home-A");
        Path homeB = work.resolve("home-B");
        Files.createDirectories(homeA);
        Files.createDirectories(homeB);
        Path root = work.resolve("project");
        Files.createDirectories(root.resolve("src/main/java"));
        System.setProperty("serato.projectRoot", root.toString());
        try {
            System.setProperty("user.home", homeA.toString());
            Path publicImage = work.resolve("public.png");
            Path privateImage = work.resolve("private.png");
            BufferedImage img = new BufferedImage(3, 5, BufferedImage.TYPE_INT_RGB);
            ImageIO.write(img, "png", publicImage.toFile());
            ImageIO.write(img, "png", privateImage.toFile());
            Marketplace origin = new Marketplace();
            User seller = origin.registerAccount("Seller One", "123-PRIVATE-CONTACT", "seller@secret.test",
                    "password123".toCharArray(), AccountRole.SELLER);
            User buyer = origin.registerAccount("Buyer", "PRIVATE-USER", "buyer@secret.test",
                    "password123".toCharArray(), AccountRole.BUYER);
            Binder publicBinder = origin.addBinder(seller, "Trading Binder", "Public cards", true);
            Card visible = new Card("Amber", "Character", "Set 1", "Rare", publicImage.toString());
            publicBinder.addCard(new InventoryItem(visible, "Mint", 3, BigDecimal.valueOf(40), true));
            origin.indexCard(visible);
            Binder privateBinder = origin.addBinder(seller, "SECRET PRIVATE BINDER", "SECRET DESC", false);
            Card privateCard = new Card("SECRET PRIVATE CARD", "Support", "", "", privateImage.toString());
            privateBinder.addCard(new InventoryItem(privateCard, "Mint", 1, BigDecimal.valueOf(20), true));
            origin.indexCard(privateCard); // private indexed cards must still never export

            SharedBinderData.ExportSummary summary = SharedBinderData.exportPublic(origin);
            ok(summary.binders == 1 && summary.cards == 1, "only public binder exported");
            ok(summary.images == 1, "only public image exported");
            String properties = Files.readString(root.resolve("seed-data/manifest.properties"));
            for (String secret : new String[]{"seller@secret.test", "buyer@secret.test", "password123",
                    "123-PRIVATE-CONTACT", "PRIVATE-USER", "SECRET PRIVATE BINDER", "SECRET PRIVATE CARD",
                    homeA.toString(), publicImage.toString()}) {
                ok(!properties.contains(secret), "manifest excludes " + secret);
            }
            ok(properties.contains("seed\\:images/"), "shared image paths are portable");

            System.setProperty("user.home", homeB.toString());
            MarketplaceRepository repoB = new MarketplaceRepository();
            Marketplace other = repoB.load();
            User localBuyer = other.registerAccount("My Buyer", "", "mine@localhost.test",
                    "password123".toCharArray(), AccountRole.BUYER);
            ok(SharedBinderData.importIfChanged(other, repoB), "first import runs");
            ok(other.availableSellerBinders().size() == 1, "shared binder visible to buyer");
            ok(Files.isRegularFile(homeB.resolve(".serato-impact/marketplace.pre-shared-demo.bak")) == false,
                    "new installs have no existing save file needing backup");
            Binder imported = other.availableSellerBinders().get(0);
            ok(imported.getSharedSeedId() != null, "imported binder has stable origin id");
            ok(other.getOwner(imported).getSharedSeedId() != null, "imported seller has stable origin id");
            ok(other.findAccount("seller@secret.test") == null, "no shared seller credentials");
            ok(other.findUserById(localBuyer.getUserId()) == localBuyer, "personal buyer preserved");
            ok(ImageIO.read(SharedBinderData.resolveImage(imported.getItems().get(0).getCard().getImagePath()).toFile()) != null,
                    "imported portable artwork works");
            ok(!SharedBinderData.importIfChanged(other, repoB), "unchanged manifest skips reimport");
            ok(repoB.load().availableSellerBinders().size() == 1, "persisted imported seller binder survives relaunch");
            ok(repoB.load().getAccounts().size() == 1, "account data belongs only to local buyer");

            // Re-export a changed public inventory from original machine.
            System.setProperty("user.home", homeA.toString());
            publicBinder.addCard(new InventoryItem(new Card("Jean", "Character", "", "", ""),
                    "Good", 2, BigDecimal.valueOf(22), true));
            SharedBinderData.exportPublic(origin);
            System.setProperty("user.home", homeB.toString());
            ok(SharedBinderData.importIfChanged(other, repoB), "changed manifest reimports");
            ok(other.availableSellerBinders().size() == 1, "updated seed does not duplicate binder");
            ok(other.availableSellerBinders().get(0).getItems().size() == 2, "shared binder updated in place");
            ok(other.findUserById(localBuyer.getUserId()) == localBuyer, "local buyer preserved after update");
            // Developer B should retain A's shared binder when exporting B's own addition.
            User otherSeller = other.registerAccount("Seller B", "DO NOT SHARE", "b@private.test",
                    "password123".toCharArray(), AccountRole.SELLER);
            Binder bBinder = other.addBinder(otherSeller, "Second Developer", "", true);
            bBinder.addCard(new InventoryItem(new Card("Lisa", "Character", "", "", ""),
                    "Mint", 1, BigDecimal.valueOf(19), true));
            SharedBinderData.ExportSummary mergedExport = SharedBinderData.exportPublic(other);
            ok(mergedExport.binders == 2, "export preserves previously shared binders plus new seller binders");
            System.setProperty("user.home", homeA.toString());
            ok(SharedBinderData.importInto(origin) == 1, "origin imports only the other developer's new binder");
            ok(origin.availableSellerBinders().size() == 2, "origin's original binder not duplicated");
            ok(!Files.readString(root.resolve("seed-data/manifest.properties")).contains("b@private.test"),
                    "developer B account email is never exported");
            System.out.println("PASS: " + checks + " shared demo export/import assertions");
        } finally {
            if (oldRoot == null) System.clearProperty("serato.projectRoot"); else System.setProperty("serato.projectRoot", oldRoot);
            if (oldHome == null) System.clearProperty("user.home"); else System.setProperty("user.home", oldHome);
        }
    }
}
