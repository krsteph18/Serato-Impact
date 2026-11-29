import javax.swing.*;

public final class BinderTileForm {
    private JPanel tilePanel;
    private JLabel lblBinderCover;
    private JLabel lblBinderName;
    private JLabel lblSellerName;

    public BinderTileForm(
            Binder binder,
            User owner,
            int cardCount,
            boolean sellerMode,
            Runnable open
    ) {

        BinderTileBehavior.bindImageTile(
                tilePanel,
                lblBinderCover,
                lblBinderName,
                lblSellerName,
                binder,
                owner,
                "/images/character.png",
                open
        );
    }

    public JPanel getPanel() {
        return tilePanel;
    }
}