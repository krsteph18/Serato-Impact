import java.math.BigDecimal;
/** Only creates new inventory; use InventoryItem.update to preserve existing item IDs. */
public final class InventoryItemBuilder implements Builder<InventoryItem> {
    private Card card;
    private String condition = "";
    private int quantity = 1;
    private BigDecimal price = BigDecimal.ZERO;
    private boolean forSale;
    public InventoryItemBuilder card(Card value) { card = value; return this; }
    public InventoryItemBuilder condition(String value) { condition = value; return this; }
    public InventoryItemBuilder quantity(int value) { quantity = value; return this; }
    public InventoryItemBuilder price(BigDecimal value) { price = value; return this; }
    public InventoryItemBuilder forSale(boolean value) { forSale = value; return this; }
    @Override public InventoryItem build() { return new InventoryItem(card, condition, quantity, price, forSale); }
}
