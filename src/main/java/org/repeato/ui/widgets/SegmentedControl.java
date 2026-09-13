package org.repeato.ui.widgets;

import org.repeato.ui.theme.RepeatoTheme;

import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Zusammenhängende Pillen-Leiste (Mockups 1a „Geschwindigkeit", 1e „Zeitplan-Typ",
 * `docs/plan.md` §26) — FlatLaf hat keine eingebaute Segmented-Control; das hier ist ein
 * schlanker Ersatz für eine {@code ButtonGroup} aus {@code JRadioButton}s, der wie eine
 * einzelne abgerundete Leiste aussieht.
 */
public class SegmentedControl {

    private final JPanel panel = new JPanel(new GridLayout(1, 0, 0, 0));
    private final List<Segment> segments = new ArrayList<>();
    private final ButtonGroup group = new ButtonGroup();
    private IntConsumer onSelect = i -> { };

    public SegmentedControl(List<String> labels, int selectedIndex) {
        panel.setOpaque(false);
        panel.setBorder(javax.swing.BorderFactory.createLineBorder(new Color(0, 0, 0, 30)));
        for (int i = 0; i < labels.size(); i++) {
            Segment segment = new Segment(labels.get(i), i == 0, i == labels.size() - 1);
            int index = i;
            segment.addActionListener(e -> onSelect.accept(index));
            group.add(segment);
            segments.add(segment);
            panel.add(segment);
        }
        setSelectedIndex(selectedIndex);
    }

    public javax.swing.JComponent getComponent() {
        return panel;
    }

    public void onSelectionChanged(IntConsumer listener) {
        this.onSelect = listener;
    }

    public int getSelectedIndex() {
        for (int i = 0; i < segments.size(); i++) {
            if (segments.get(i).isSelected()) {
                return i;
            }
        }
        return -1;
    }

    /** {@code -1} löscht die Auswahl (z. B. wenn ein externer Wert keinem Segment entspricht). */
    public void setSelectedIndex(int index) {
        if (index < 0) {
            group.clearSelection();
            return;
        }
        segments.get(index).setSelected(true);
    }

    private static final class Segment extends JToggleButton {
        private final boolean first;
        private final boolean last;

        Segment(String text, boolean first, boolean last) {
            super(text);
            this.first = first;
            this.last = last;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(getFont().deriveFont(12f));
            setMargin(new Insets(6, 11, 6, 11));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (isSelected()) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int arc = RepeatoTheme.RADIUS_INPUT;
                    Area shape = new Area(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc));
                    if (!first) {
                        shape.add(new Area(new java.awt.Rectangle(0, 0, getWidth() / 2, getHeight())));
                    }
                    if (!last) {
                        shape.add(new Area(new java.awt.Rectangle(getWidth() / 2, 0, getWidth() / 2, getHeight())));
                    }
                    g2.setColor(new Color(0, 0, 0, 20));
                    g2.fill(shape);
                } finally {
                    g2.dispose();
                }
            }
            setForeground(isSelected() ? RepeatoTheme.textPrimary() : RepeatoTheme.textTertiary());
            super.paintComponent(g);
        }
    }
}
