package gachaLab;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * ChartPanel draws a cumulative probability curve with plain Java2D
 * (standard JDK only - no external libraries).
 */
public class ChartPanel extends JPanel {
    private double[] cumulative = null;
    private String title = "Cumulative probability";

    public ChartPanel() {
        setPreferredSize(new Dimension(720, 460));
        setBackground(Color.WHITE);
    }

    public void setData(double[] cumulative, String title) {
        this.cumulative = cumulative;
        this.title = title;
        repaint();
    }

    public void clear() {
        this.cumulative = null;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        int left = 70, right = 30, top = 55, bottom = 55;
        int plotW = Math.max(50, w - left - right);
        int plotH = Math.max(50, h - top - bottom);

        g.setColor(new Color(31, 56, 100));
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.drawString(title, left, 26);

        // horizontal grid: 0, 25, 50, 75, 100 %
        for (int k = 0; k <= 4; k++) {
            int y = top + plotH - (int) Math.round(plotH * k / 4.0);
            g.setColor(new Color(225, 225, 225));
            g.drawLine(left, y, left + plotW, y);
            g.setColor(new Color(90, 90, 90));
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString((k * 25) + "%", 10, y + 4);
        }

        // axes
        g.setColor(Color.DARK_GRAY);
        g.drawLine(left, top, left, top + plotH);
        g.drawLine(left, top + plotH, left + plotW, top + plotH);

        if (cumulative == null || cumulative.length < 2) {
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString("Click Calculate to show a curve.", left + 20, top + 30);
            return;
        }

        int n = cumulative.length - 1;   // maximum pull number
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("0", left - 5, top + plotH + 20);
        g.drawString(String.valueOf(n), left + plotW - 10, top + plotH + 20);
        g.drawString("pull number (i)", left + plotW / 2 - 45, top + plotH + 36);

        // The curve
        g.setColor(new Color(30, 90, 180));
        g.setStroke(new BasicStroke(2.5f));
        int step = Math.max(1, n / 2000);
        int prevX = left, prevY = top + plotH - (int) Math.round(plotH * cumulative[0]);
        for (int i = step; i <= n; i += step) {
            int x = left + (int) Math.round((double) i * plotW / n);
            int y = top + plotH - (int) Math.round(plotH * cumulative[i]);
            g.drawLine(prevX, prevY, x, y);
            prevX = x; prevY = y;
        }

        // mark the 50% and 90% confidence points
        drawMarker(g, 0.50, left, top, plotW, plotH, n);
        drawMarker(g, 0.90, left, top, plotW, plotH, n);
    }

    private void drawMarker(Graphics2D g, double q, int left, int top, int plotW, int plotH, int n) {
        if (cumulative == null) return;
        int idx = -1;
        for (int i = 0; i <= n; i++) if (cumulative[i] >= q) { idx = i; break; }
        if (idx < 0) return;
        int x = left + (int) Math.round((double) idx * plotW / n);
        int y = top + plotH - (int) Math.round(plotH * cumulative[idx]);
        g.setColor(new Color(200, 60, 40));
        g.fillOval(x - 4, y - 4, 8, 8);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString((int)(q * 100) + "% @ " + idx + " pulls", Math.min(x + 6, left + plotW - 110), y - 6);
    }
}
