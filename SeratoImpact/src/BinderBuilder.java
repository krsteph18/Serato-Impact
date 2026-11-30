/** Builds a new binder with a stable owner, validated by Binder itself. */
public final class BinderBuilder implements Builder<Binder> {
    private String ownerId, name, description = "";
    private boolean publicVisible;
    public BinderBuilder owner(String id) { ownerId = id; return this; }
    public BinderBuilder name(String value) { name = value; return this; }
    public BinderBuilder description(String value) { description = value; return this; }
    public BinderBuilder publicVisible(boolean value) { publicVisible = value; return this; }
    @Override public Binder build() {
        if (ownerId == null || ownerId.isBlank()) throw new IllegalArgumentException("Binder owner is required.");
        return new Binder(ownerId, name, description, publicVisible);
    }
}
