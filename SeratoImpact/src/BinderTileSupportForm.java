import javax.swing.*;

public final class BinderTileSupportForm {

    private JPanel tilePanel;
    private JLabel lblBinderCover;
    private JLabel lblBinderName;
    private JLabel lblSellerName;

    public BinderTileSupportForm(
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
                "/images/support.png",
                open
        );
    }

    public JPanel getPanel() {
        return tilePanel;
    }
}