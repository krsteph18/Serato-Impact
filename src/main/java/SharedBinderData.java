import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;

/**
 * Explicit, sanitized Git-exportable snapshot of public seller binders and catalog cards.
 * No Account, password hashes, contact info, buyer details, or orders are written.
 * The repository's seed-data/ folder is NOT a synchronized live marketplace database.
 */
public final class SharedBinderData {
    public static final String IMAGE_PREFIX = "seed:images/";
    private static final String SCHEMA = "1";
    private static final String MANIFEST = "manifest.properties";
    private static final String MARKER = "shared-seed.sha256";

    private SharedBinderData() { }

    /** Override via -Dserato.projectRoot=... for unusual IntelliJ run configurations. */
    public static Path projectRoot() {
        String override = System.getProperty("serato.projectRoot");
        if (override != null && !override.isBlank()) return Path.of(override).toAbsolutePath().normalize();
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        for (int i = 0; i < 9 && dir != null; i++, dir = dir.getParent()) {
            if (Files.isDirectory(dir.resolve("src/main/java")) || Files.isDirectory(dir.resolve(".git")))
                return dir;
            // Sometimes the extracted project has one additional folder level.
            if (Files.isDirectory(dir.resolve("SeratoImpact/src/main/java"))) return dir.resolve("SeratoImpact");
        }
        throw new IllegalStateException("Cannot find the IntelliJ project folder. "
                + "Set the working directory to the SeratoImpact project root.");
    }

    public static Path resolveImage(String path) throws IOException {
        if (path == null || path.isBlank()) throw new IOException("No card artwork specified.");
        if (!path.startsWith(IMAGE_PREFIX)) return Path.of(path).toAbsolutePath().normalize();
        String filename = path.substring(IMAGE_PREFIX.length());
        if (!filename.matches("[a-f0-9]{64}\\.(png|jpg|jpeg)"))
            throw new IOException("Invalid shared image reference: " + path);
        Path image = projectRoot().resolve("seed-data/images").resolve(filename).normalize();
        if (!image.startsWith(projectRoot().resolve("seed-data/images")))
            throw new IOException("Invalid shared image reference.");
        return image;
    }

    /** Writes one explicit public-only snapshot into the Git working tree. */
    public static ExportSummary exportPublic(Marketplace marketplace) throws IOException {
        Path root = projectRoot();
        Path seedDir = root.resolve("seed-data");
        Path temp = root.resolve(".seed-data-temp-" + UUID.randomUUID());
        Files.createDirectories(temp.resolve("images"));
        Properties p = new Properties();
        p.setProperty("schema", SCHEMA);
        List<Binder> publicBinders = new ArrayList<>();
        for (Binder binder : marketplace.getBinders()) {
            User seller = marketplace.getOwner(binder);
            // Include previously imported public demo binders too. Otherwise a second
            // developer's export would accidentally delete the first developer's work.
            if (binder.isPublic() && !binder.getItems().isEmpty() && seller != null) {
                publicBinders.add(binder);
            }
        }
        Map<String, Integer> sellerIndices = new HashMap<>();
        int copiedImages = 0;
        int inventoryCount = 0;
        Path old = root.resolve(".seed-data-backup-" + UUID.randomUUID());
        boolean movedOriginal = false;
        try {
            for (Binder binder : publicBinders) {
                User seller = marketplace.getOwner(binder);
                String sourceSellerId = seller.getSharedSeedId() == null
                        ? seller.getUserId() : seller.getSharedSeedId();
                if (!sellerIndices.containsKey(sourceSellerId)) {
                    int i = sellerIndices.size();
                    sellerIndices.put(sourceSellerId, i);
                    p.setProperty("seller." + i + ".sourceId", sourceSellerId);
                    p.setProperty("seller." + i + ".displayName", seller.getDisplayName());
                    // Explicitly NEVER export seller contact, email, Account, or credentials.
                }
                int bi = publicBinders.indexOf(binder);
                String prefix = "binder." + bi + ".";
                p.setProperty(prefix + "sourceId", binder.getSharedSeedId() == null
                        ? binder.getBinderId() : binder.getSharedSeedId());
                p.setProperty(prefix + "sellerSourceId", sourceSellerId);
                p.setProperty(prefix + "name", binder.getName());
                p.setProperty(prefix + "description", binder.getDescription());
                p.setProperty(prefix + "item.count", Integer.toString(binder.getItems().size()));
                for (int j = 0; j < binder.getItems().size(); j++) {
                    InventoryItem item = binder.getItems().get(j);
                    String itemPrefix = prefix + "item." + j + ".";
                    writeCard(p, itemPrefix, item.getCard(), temp);
                    p.setProperty(itemPrefix + "condition", item.getCondition());
                    p.setProperty(itemPrefix + "quantity", Integer.toString(item.getQuantity()));
                    p.setProperty(itemPrefix + "price", item.getListing().getPrice().toPlainString());
                    p.setProperty(itemPrefix + "forSale", Boolean.toString(item.getListing().isForSale()));
                    inventoryCount++;
                }
            }
            p.setProperty("seller.count", Integer.toString(sellerIndices.size()));
            p.setProperty("binder.count", Integer.toString(publicBinders.size()));
            // The global catalog also indexes PRIVATE seller cards. Do not export it:
            // shared categories are automatically populated from public binder cards on import.
            p.setProperty("catalog.count", "0");
            // Stable file output: identical public data must not cause needless Git diffs.
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            p.store(buffer, "public seed only");
            String sorted = buffer.toString(StandardCharsets.ISO_8859_1).lines()
                    .filter(line -> !line.startsWith("#") && !line.isBlank())
                    .sorted().collect(java.util.stream.Collectors.joining("\n", "", "\n"));
            Files.writeString(temp.resolve(MANIFEST), sorted, StandardCharsets.ISO_8859_1);
            Files.writeString(temp.resolve("README.md"), "# Shared public binder snapshot\n\n"
                    + "Commit this folder so teammates can browse the same public demo binders.\n"
                    + "Export inside Serato Impact using My Account > Export Public Binders for GitHub.\n"
                    + "Accounts, order history, contact fields, and private binders are intentionally absent.\n"
                    + "Each computer keeps its own live marketplace in ~/.serato-impact/marketplace.dat.\n"
                    + "Pulling new commits refreshes only imported demo binders on the next launch.\n",
                    StandardCharsets.UTF_8);
            try (var files = Files.list(temp.resolve("images"))) {
                copiedImages = (int) files.count();
            }
            if (Files.exists(seedDir)) {
                Files.move(seedDir, old, StandardCopyOption.REPLACE_EXISTING);
                movedOriginal = true;
            }
            try { Files.move(temp, seedDir); }
            catch (IOException e) {
                if (movedOriginal) Files.move(old, seedDir);
                throw e;
            }
            if (movedOriginal) deleteTree(old);
            return new ExportSummary(publicBinders.size(), inventoryCount, copiedImages, seedDir);
        } finally {
            if (Files.exists(temp)) deleteTree(temp);
        }
    }

    private static void writeCard(Properties p, String prefix, Card card, Path stage) throws IOException {
        p.setProperty(prefix + "name", card.getName());
        p.setProperty(prefix + "category", card.getCategory());
        p.setProperty(prefix + "set", card.getSetName());
        p.setProperty(prefix + "rarity", card.getRarity());
        String original = card.getImagePath();
        if (original == null || original.isBlank()) {
            p.setProperty(prefix + "image", "");
            return;
        }
        Path source = resolveImage(original);
        if (!Files.isRegularFile(source)) throw new IOException("Missing artwork for card '"
                + card.getName() + "': " + source);
        if (ImageIO.read(source.toFile()) == null) throw new IOException("Invalid card artwork: " + source);
        byte[] data = Files.readAllBytes(source);
        String suffix = original.toLowerCase().endsWith(".png") ? ".png"
                : original.toLowerCase().endsWith(".jpeg") ? ".jpeg" : ".jpg";
        String filename = sha256(data) + suffix;
        Files.write(stage.resolve("images").resolve(filename), data);
        p.setProperty(prefix + "image", IMAGE_PREFIX + filename);
    }

    private static String sha256(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public static boolean importIfChanged(Marketplace marketplace, MarketplaceRepository repository) throws IOException {
        Path manifest = projectRoot().resolve("seed-data").resolve(MANIFEST);
        if (!Files.isRegularFile(manifest)) return false;
        String hash = sha256(Files.readAllBytes(manifest));
        Path marker = repository.getFile().getParent().resolve(MARKER);
        if (Files.isRegularFile(marker)
                && Files.readString(marker, StandardCharsets.UTF_8).trim().equals(hash)) return false;
        // Parse and validate EVERYTHING before modifying the live marketplace.
        SeedSnapshot snapshot = readSnapshot(manifest);
        repository.backupBeforeSeedImport();
        merge(marketplace, snapshot);
        repository.save(marketplace);
        Files.createDirectories(marker.getParent());
        Files.writeString(marker, hash, StandardCharsets.UTF_8);
        return true;
    }

    public static int importInto(Marketplace marketplace) throws IOException {
        Path manifest = projectRoot().resolve("seed-data").resolve(MANIFEST);
        if (!Files.isRegularFile(manifest)) throw new IOException("No seed-data/manifest.properties found.");
        SeedSnapshot snapshot = readSnapshot(manifest);
        return merge(marketplace, snapshot);
    }

    private static SeedSnapshot readSnapshot(Path path) throws IOException {
        Properties p = new Properties();
        try (InputStream input = Files.newInputStream(path)) { p.load(input); }
        if (!SCHEMA.equals(p.getProperty("schema"))) throw new IOException("Unsupported seed-data schema.");
        int sellerCount = boundedCount(p, "seller.count");
        int binderCount = boundedCount(p, "binder.count");
        int catalogCount = boundedCount(p, "catalog.count");
        SeedSnapshot snapshot = new SeedSnapshot();
        for (int i = 0; i < sellerCount; i++) {
            String prefix = "seller." + i + ".";
            snapshot.sellers.put(required(p, prefix + "sourceId"), required(p, prefix + "displayName"));
        }
        for (int i = 0; i < binderCount; i++) {
            String prefix = "binder." + i + ".";
            SeedBinder b = new SeedBinder();
            b.id = required(p, prefix + "sourceId");
            b.sellerId = required(p, prefix + "sellerSourceId");
            b.name = required(p, prefix + "name");
            b.description = p.getProperty(prefix + "description", "");
            if (!snapshot.sellers.containsKey(b.sellerId)) throw new IOException("Unknown seed seller " + b.sellerId);
            int itemCount = boundedCount(p, prefix + "item.count");
            for (int j = 0; j < itemCount; j++) {
                String itemPrefix = prefix + "item." + j + ".";
                Card card = readCard(p, itemPrefix);
                int quantity = parseQuantity(required(p, itemPrefix + "quantity"));
                java.math.BigDecimal price;
                try { price = new java.math.BigDecimal(required(p, itemPrefix + "price")); }
                catch (NumberFormatException e) { throw new IOException("Invalid seed price.", e); }
                boolean forSale = Boolean.parseBoolean(p.getProperty(itemPrefix + "forSale", "false"));
                try {
                    InventoryItem item = new InventoryItem(card, p.getProperty(itemPrefix + "condition", ""),
                            quantity, price, false);
                    item.getListing().update(price, forSale);
                    b.items.add(item);
                } catch (IllegalArgumentException e) { throw new IOException("Invalid demo card stock: " + e.getMessage(), e); }
            }
            snapshot.binders.add(b);
        }
        for (int i = 0; i < catalogCount; i++) snapshot.catalog.add(readCard(p, "catalog." + i + "."));
        return snapshot;
    }

    private static Card readCard(Properties p, String prefix) throws IOException {
        String image = p.getProperty(prefix + "image", "");
        if (!image.isBlank() && !image.startsWith(IMAGE_PREFIX))
            throw new IOException("Seed artwork must use portable seed:images/ references.");
        if (!image.isBlank() && !Files.isRegularFile(resolveImage(image)))
            throw new IOException("A shared card image is missing: " + image);
        try { return new Card(required(p, prefix + "name"), p.getProperty(prefix + "category", "Other"),
                p.getProperty(prefix + "set", ""), p.getProperty(prefix + "rarity", ""), image); }
        catch (IllegalArgumentException e) { throw new IOException("Invalid demo card: " + e.getMessage(), e); }
    }

    private static int parseQuantity(String value) throws IOException {
        try {
            int count = Integer.parseInt(value);
            if (count < 0 || count > 1000000) throw new NumberFormatException();
            return count;
        } catch (NumberFormatException e) { throw new IOException("Invalid demo stock quantity.", e); }
    }
    private static int boundedCount(Properties p, String key) throws IOException {
        try {
            int count = Integer.parseInt(required(p, key));
            if (count < 0 || count > 10000) throw new NumberFormatException();
            return count;
        } catch (NumberFormatException e) { throw new IOException("Invalid seed count: " + key, e); }
    }
    private static String required(Properties p, String key) throws IOException {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) throw new IOException("Missing shared demo field: " + key);
        return value;
    }

    /** Returns number of shared binders created or refreshed. Never touches personal binders. */
    private static int merge(Marketplace marketplace, SeedSnapshot snapshot) {
        int updated = 0;
        Set<String> currentKeys = new HashSet<>();
        Map<String, User> importedSellers = new HashMap<>();
        for (Map.Entry<String, String> sourceSeller : snapshot.sellers.entrySet()) {
            String sourceId = sourceSeller.getKey();
            User found = null;
            for (User candidate : marketplace.getSellers()) {
                if (sourceId.equals(candidate.getSharedSeedId()) || sourceId.equals(candidate.getUserId())) {
                    found = candidate;
                    break;
                }
            }
            if (found == null) {
                found = marketplace.addSeller(sourceSeller.getValue(), "");
                found.setSharedSeedId(sourceId);
            } else if (found.getSharedSeedId() != null) {
                found.update(sourceSeller.getValue(), "");
            }
            importedSellers.put(sourceId, found);
        }
        for (SeedBinder data : snapshot.binders) {
            currentKeys.add(data.id);
            boolean localOwnBinder = false;
            Binder found = null;
            for (Binder existing : marketplace.getBinders()) {
                if (data.id.equals(existing.getBinderId())) localOwnBinder = true;
                if (data.id.equals(existing.getSharedSeedId())) found = existing;
            }
            if (localOwnBinder) continue; // On the exporter machine, never copy your own binder twice.
            User seller = importedSellers.get(data.sellerId);
            if (found == null) {
                found = marketplace.addBinder(seller, data.name, data.description, true);
                found.setSharedSeedId(data.id);
            } else {
                found.update(data.name, data.description, true);
                for (InventoryItem entry : new ArrayList<>(found.getItems())) found.removeCard(entry);
            }
            for (InventoryItem item : data.items) { found.addCard(item); marketplace.indexCard(item.getCard()); }
            updated++;
        }
        for (Binder existing : new ArrayList<>(marketplace.getBinders())) {
            if (existing.getSharedSeedId() != null && !currentKeys.contains(existing.getSharedSeedId()))
                marketplace.removeBinder(existing);
        }
        for (Card card : snapshot.catalog) marketplace.indexCard(card);
        return updated;
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (var files = Files.walk(root)) {
            for (Path path : files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }

    private static final class SeedSnapshot {
        final Map<String, String> sellers = new HashMap<>();
        final List<SeedBinder> binders = new ArrayList<>();
        final List<Card> catalog = new ArrayList<>();
    }
    private static final class SeedBinder {
        String id, sellerId, name, description;
        final List<InventoryItem> items = new ArrayList<>();
    }
    public static final class ExportSummary {
        public final int binders, cards, images;
        public final Path folder;
        ExportSummary(int binders, int cards, int images, Path folder) {
            this.binders = binders;
            this.cards = cards;
            this.images = images;
            this.folder = folder;
        }
    }
}
