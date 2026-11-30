/** Responsive binder dimensions (pure calculations; no Swing dependency). */
public final class BinderRowSizing {
    public static final int GAP = 14; // matches both FlowLayouts in the .form
    private BinderRowSizing() { }

    public static int tileWidth(int viewportWidth, int numberOfTiles) {
        int visibleWidth = Math.max(400, viewportWidth);
        int count = Math.max(1, numberOfTiles);
        int fittingWidth = (visibleWidth-GAP*(count+1))/count;
        return Math.max(205, Math.min(280, fittingWidth));
    }

    public static int tileHeight(int tileWidth) {
        // Uploaded art is 592x897; retain the 7px form side margins and 111px label area.
        return (int)Math.round((tileWidth-14)*897.0/592.0)+111;
    }

    public static int rowWidth(int viewportWidth,int numberOfTiles,int tileWidth) {
        return Math.max(viewportWidth,numberOfTiles*(tileWidth+GAP)+GAP);
    }

    public static int rowHeight(int tileWidth) {
        return tileHeight(tileWidth)+12;
    }
}
