package com.school.view.components;

import com.school.view.theme.UITheme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight, responsive Java2D bar/line chart panel styled for FlatLaf dashboards.
 */
public class SimpleChartPanel extends JPanel {

    public enum ChartType {
        BAR, LINE
    }

    private final String title;
    private final ChartType chartType;
    private final Color seriesColor;
    private final String valuePrefix;
    private final String valueSuffix;
    private Map<String, Double> data = new LinkedHashMap<>();

    public SimpleChartPanel(String title, ChartType chartType, Color seriesColor,
                            String valuePrefix, String valueSuffix) {
        this.title = title;
        this.chartType = chartType;
        this.seriesColor = seriesColor;
        this.valuePrefix = valuePrefix == null ? "" : valuePrefix;
        this.valueSuffix = valueSuffix == null ? "" : valueSuffix;
        setBackground(UITheme.WHITE);
        setBorder(UITheme.cardBorder());
        setPreferredSize(new Dimension(320, 230));
    }

    public void setData(Map<String, Double> data) {
        this.data = data != null ? new LinkedHashMap<>(data) : new LinkedHashMap<>();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            // Title
            g2.setFont(UITheme.FONT_SUBTITLE);
            g2.setColor(UITheme.NAVY_PRIMARY);
            g2.drawString(title, 18, 28);

            if (data.isEmpty()) {
                g2.setFont(UITheme.FONT_BODY);
                g2.setColor(UITheme.TEXT_SECONDARY);
                String empty = "No data available yet";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(empty, (w - fm.stringWidth(empty)) / 2, h / 2);
                return;
            }

            int padLeft = 50;
            int padRight = 22;
            int padTop = 46;
            int padBottom = 38;
            int plotW = Math.max(40, w - padLeft - padRight);
            int plotH = Math.max(40, h - padTop - padBottom);

            double maxVal = data.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
            if (maxVal <= 0) {
                maxVal = 10.0;
            }

            // Gridlines
            g2.setFont(UITheme.FONT_SMALL);
            for (int i = 0; i <= 4; i++) {
                int y = padTop + plotH - (i * plotH / 4);
                g2.setColor(UITheme.BORDER_GREY);
                g2.drawLine(padLeft, y, padLeft + plotW, y);
                g2.setColor(UITheme.TEXT_SECONDARY);
                String tick = formatCompact(maxVal * i / 4.0);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(tick, padLeft - fm.stringWidth(tick) - 6, y + 4);
            }

            int n = data.size();
            int step = plotW / Math.max(1, n);
            int idx = 0;
            int prevX = -1;
            int prevY = -1;

            for (Map.Entry<String, Double> entry : data.entrySet()) {
                double val = Math.max(0, entry.getValue());
                int barH = (int) Math.round((val / maxVal) * plotH);
                int centerX = padLeft + idx * step + step / 2;
                int topY = padTop + plotH - barH;

                if (chartType == ChartType.BAR) {
                    int barW = Math.max(12, Math.min(36, step - 12));
                    int barX = centerX - barW / 2;
                    g2.setColor(seriesColor);
                    g2.fillRoundRect(barX, topY, barW, barH, 6, 6);

                    g2.setColor(UITheme.TEXT_PRIMARY);
                    g2.setFont(UITheme.FONT_SMALL);
                    String valLabel = valuePrefix + formatCompact(val) + valueSuffix;
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(valLabel, centerX - fm.stringWidth(valLabel) / 2, Math.max(padTop - 2, topY - 4));
                } else {
                    if (prevX >= 0) {
                        g2.setColor(seriesColor);
                        g2.setStroke(new BasicStroke(2.5f));
                        g2.drawLine(prevX, prevY, centerX, topY);
                    }
                    g2.setColor(seriesColor);
                    g2.fillOval(centerX - 4, topY - 4, 8, 8);
                    g2.setColor(UITheme.WHITE);
                    g2.fillOval(centerX - 2, topY - 2, 4, 4);

                    g2.setColor(UITheme.TEXT_PRIMARY);
                    g2.setFont(UITheme.FONT_SMALL);
                    String valLabel = valuePrefix + formatCompact(val) + valueSuffix;
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(valLabel, centerX - fm.stringWidth(valLabel) / 2, Math.max(padTop - 2, topY - 8));

                    prevX = centerX;
                    prevY = topY;
                }

                // X-axis label
                g2.setColor(UITheme.TEXT_SECONDARY);
                g2.setFont(UITheme.FONT_SMALL);
                String lbl = entry.getKey();
                if (lbl.length() > 7) {
                    lbl = lbl.substring(0, 7);
                }
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(lbl, centerX - fm.stringWidth(lbl) / 2, padTop + plotH + 18);
                idx++;
            }
        } finally {
            g2.dispose();
        }
    }

    private String formatCompact(double val) {
        if (val >= 1_000_000) {
            return String.format("%.1fM", val / 1_000_000.0);
        }
        if (val >= 1000) {
            return String.format("%.1fk", val / 1000.0);
        }
        if (Math.abs(val - Math.rint(val)) < 0.05) {
            return String.valueOf((long) Math.rint(val));
        }
        return String.format("%.1f", val);
    }
}
