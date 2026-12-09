import java.util.LinkedHashMap;
import java.util.Map;

/** Shares bounded image proxies between binder page flips and details screens. */
public final class CardImageProxies {
    private static final int MAX_ENTRIES = 120;
    private static final Map<String, ImageProxy> CACHE = new LinkedHashMap<String, ImageProxy>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, ImageProxy> entry) {
            return size() > MAX_ENTRIES;
        }
    };
    private CardImageProxies() { }
    public static synchronized ImageProxy get(String path, int width, int height) {
        String key = (path == null ? "" : path) + "|" + width + "x" + height;
        return CACHE.computeIfAbsent(key, ignored -> new ImageProxy(path, width, height));
    }
}
