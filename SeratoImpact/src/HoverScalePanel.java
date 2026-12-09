import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/** Wraps an existing Swing component and gently scales it on hover. */
public final class HoverScalePanel extends JPanel {
    private float scale = 1f;
    private float target = 1f;
    private Timer timer;

    public HoverScalePanel(JComponent content) {
        super(new BorderLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        Dimension preferred = content.getPreferredSize();
        setPreferredSize(preferred);
        setMinimumSize(content.getMinimumSize());
        add(content, BorderLayout.CENTER);
        installRecursively(content);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { animate(1.045f); }
            @Override public void mouseExited(MouseEvent e) {
                Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(),
                        HoverScalePanel.this);
                if (!contains(p)) animate(1f);
            }
        });
    }

    private void installRecursively(Component component) {
        component.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { animate(1.045f); }
            @Override public void mouseExited(MouseEvent e) {
                Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(),
                        HoverScalePanel.this);
                if (!contains(p)) animate(1f);
            }
        });
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) installRecursively(child);
        }
    }

    private void animate(float next) {
        target = next;
        if (timer != null && timer.isRunning()) timer.stop();
        timer = new Timer(15, e -> {
            float difference = target - scale;
            if (Math.abs(difference) < 0.002f) {
                scale = target;
                timer.stop();
            } else scale += difference * 0.28f;
            repaint();
        });
        timer.start();
    }

    @Override protected void paintChildren(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        int cx = getWidth() / 2, cy = getHeight() / 2;
        g.translate(cx, cy);
        g.scale(scale, scale);
        g.translate(-cx, -cy);
        super.paintChildren(g);
        g.dispose();
    }
}
