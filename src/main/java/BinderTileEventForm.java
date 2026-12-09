import javax.swing.*;

public final class BinderTileEventForm {
    private JPanel tilePanel;
    private JLabel lblBinderCover;
    private JLabel lblBinderName;
    private JLabel lblSellerName;
    private JLabel lblCardCount;

    public BinderTileEventForm(Binder binder, User owner, int cardCount,
                         boolean sellerMode, Runnable open) {
        BinderTileBehavior.bindImageTile(tilePanel, lblBinderCover,
                lblBinderName, lblSellerName, lblCardCount, binder, owner,
                cardCount, sellerMode, "/images/event.png", open);
    }

    public JPanel getPanel() { return tilePanel; }
}
