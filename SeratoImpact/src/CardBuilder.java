/** Builds a new card. Never use a builder to edit an existing card ID. */
public final class CardBuilder implements Builder<Card> {
    private String name, category = "", setName = "", rarity = "", imagePath = "";
    public CardBuilder name(String value) { name = value; return this; }
    public CardBuilder category(String value) { category = value; return this; }
    public CardBuilder setName(String value) { setName = value; return this; }
    public CardBuilder rarity(String value) { rarity = value; return this; }
    public CardBuilder imagePath(String value) { imagePath = value; return this; }
    @Override public Card build() { return new Card(name, category, setName, rarity, imagePath); }
}
