import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Reusable transitions for the application's CardLayout screens.
 *
 * play(...) keeps the original screenshot-overlay fade for polished auth/home
 * and seller/buyer transitions. playVeil(...) performs a screenshot-free
 * transition by fading a solid plum veil over the real Swing components.
 */
public final class ScreenTransition {
    public enum Effect { FADE, SLIDE, ZOOM }

    private static final int FRAME_DELAY_MS = 15;
    private static final int SCREENSHOT_FADE_DURATION_MS = 180;
    private static final int VEIL_HALF_DURATION_MS = 110;
    private static final float VEIL_MAX_OPACITY = 0.92f;
    // Matches Serato Impact's PLUM palette (#44142C).
    private static final Color PLUM = new Color(0x44142C);

    private ScreenTransition() { }

    /** Original screenshot-based transition, retained for the home screen. */
    public static void play(JFrame frame, JComponent content,
                            Runnable switchPage, Effect effect) {
        if (switchPage == null) return;
        if (frame == null || content == null || !frame.isShowing()
                || content.getWidth() <= 0 || content.getHeight() <= 0) {
            switchPage.run();
            if (content != null) {
                content.revalidate();
                content.repaint();
            }
            return;
        }

        BufferedImage previous = snapshot(content);
        switchPage.run();
        content.revalidate();
        content.repaint();

        Component previousGlass = frame.getGlassPane();
        boolean previousGlassVisible = previousGlass != null && previousGlass.isVisible();
        ScreenshotOverlay overlay = new ScreenshotOverlay(previous, effect);
        frame.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.start(() -> restoreGlassPane(frame, previousGlass, previousGlassVisible));
    }

    /** Screenshot-free plum veil transition for binder navigation. */
    public static void playVeil(JFrame frame, JComponent content, Runnable switchPage) {
        if (switchPage == null) return;
        if (frame == null || content == null || !frame.isShowing()
                || content.getWidth() <= 0 || content.getHeight() <= 0) {
            switchPage.run();
            if (content != null) {
                content.revalidate();
                content.repaint();
            }
            return;
        }

        Component previousGlass = frame.getGlassPane();
        boolean previousGlassVisible = previousGlass != null && previousGlass.isVisible();
        VeilOverlay overlay = new VeilOverlay();
        frame.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.start(() -> {
            switchPage.run();
            content.revalidate();
            content.repaint();
        }, () -> restoreGlassPane(frame, previousGlass, previousGlassVisible));
    }

    private static void restoreGlassPane(JFrame frame, Component previousGlass,
                                         boolean previousGlassVisible) {
        if (previousGlass != null) {
            frame.setGlassPane(previousGlass);
            previousGlass.setVisible(previousGlassVisible);
        }
    }

    private static BufferedImage snapshot(JComponent component) {
        int width = Math.max(1, component.getWidth() / 2);
        int height = Math.max(1, component.getHeight() / 2);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.scale(0.5, 0.5);
        component.printAll(g);
        g.dispose();
        return image;
    }

    private static final class ScreenshotOverlay extends JComponent {
        private final BufferedImage image;
        private final Effect effect;
        private float progress;
        private Timer timer;

        ScreenshotOverlay(BufferedImage image, Effect effect) {
            this.image = image;
            this.effect = effect == null ? Effect.FADE : effect;
            setOpaque(false);
            setLayout(null);
        }

        void start(Runnable finished) {
            timer = new Timer(FRAME_DELAY_MS, event -> {
                progress = Math.min(1f, progress + FRAME_DELAY_MS
                        / (float) SCREENSHOT_FADE_DURATION_MS);
                repaint();
                if (progress >= 1f) {
                    timer.stop();
                    finished.run();
                }
            });
            timer.start();
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            float eased = progress * progress * (3f - 2f * progress);
            int w = getWidth(), h = getHeight();
            switch (effect) {
                case FADE -> {
                    g.setComposite(AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER, 1f - eased));
                    g.drawImage(image, 0, 0, w, h, null);
                }
                case SLIDE -> g.drawImage(image, (int) (-w * eased), 0, w, h, null);
                case ZOOM -> {
                    float scale = 1f - 0.10f * eased;
                    int dw = (int) (w * scale), dh = (int) (h * scale);
                    g.setComposite(AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER, 1f - eased));
                    g.drawImage(image, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                }
            }
            g.dispose();
        }
    }

    private static final class VeilOverlay extends JComponent {
        private float opacity;
        private boolean fadingOut;
        private Timer timer;

        VeilOverlay() {
            setOpaque(false);
            setFocusable(false);
            setLayout(null);
        }

        void start(Runnable switchPage, Runnable finished) {
            timer = new Timer(FRAME_DELAY_MS, event -> {
                float step = FRAME_DELAY_MS / (float) VEIL_HALF_DURATION_MS;
                if (!fadingOut) {
                    opacity = Math.min(VEIL_MAX_OPACITY, opacity + VEIL_MAX_OPACITY * step);
                    if (opacity >= VEIL_MAX_OPACITY) {
                        fadingOut = true;
                        switchPage.run();
                    }
                } else {
                    opacity = Math.max(0f, opacity - VEIL_MAX_OPACITY * step);
                    if (opacity <= 0f) {
                        timer.stop();
                        finished.run();
                    }
                }
                repaint();
            });
            timer.start();
        }

        @Override protected void paintComponent(Graphics graphics) {
            if (opacity <= 0f) return;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, Math.min(1f, opacity)));
            g.setColor(PLUM);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }
}
