import javax.swing.*;

public final class BinderTileEquipmentForm {

    private JPanel tilePanel;
    private JLabel lblBinderCover;
    private JLabel lblBinderName;
    private JLabel lblSellerName;

    public BinderTileEquipmentForm(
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
                "/images/equipment.png",
                open
        );
    }

    public JPanel getPanel() {
        return tilePanel;
    }
}