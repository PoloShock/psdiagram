package cz.miroslavbartyzal.psdiagram.app.gui;

import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import javax.swing.Icon;

/**
 * The icon of a symbol in the symbol column: a black outline drawing, 24 ?? 24 px at 100 %. It is drawn as vector
 * shapes, so it stays sharp at every display scale.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class SymbolIcon implements Icon
{

    private static final int SIZE = 24;
    private static final BasicStroke THICK = new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
    private static final BasicStroke THIN = new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
    private static final BasicStroke LIGHT = new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
    private static final BasicStroke HAIRLINE = new BasicStroke(1f);
    private static final BasicStroke DASHED = new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
            new float[]{3f, 2f}, 0f);

    private final EnumSymbol symbol;
    private final Color color;

    /**
     * @param symbol the symbol to draw
     */
    public SymbolIcon(EnumSymbol symbol)
    {
        this(symbol, Color.BLACK);
    }

    /**
     * @param symbol the symbol to draw
     * @param color the colour of the drawing
     */
    public SymbolIcon(EnumSymbol symbol, Color color)
    {
        this.symbol = symbol;
        this.color = color;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y)
    {
        Graphics2D g2d = (Graphics2D) g.create();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2d.translate(x, y);
            g2d.setColor(c != null && !c.isEnabled() ? Color.GRAY : color);
            paintSymbol(g2d);
        } finally {
            g2d.dispose();
        }
    }

    private void paintSymbol(Graphics2D g)
    {
        switch (symbol) {
            case PROCESS:
                draw(g, THICK, new Rectangle2D.Double(1.25, 6.25, 21.5, 12.5));
                break;
            case SUBROUTINE:
                draw(g, THICK, new Rectangle2D.Double(1.25, 6.25, 21.5, 12.5));
                draw(g, HAIRLINE, new Line2D.Double(6.5, 7.5, 6.5, 17.5));
                draw(g, HAIRLINE, new Line2D.Double(17.5, 7.5, 17.5, 17.5));
                break;
            case IO:
                draw(g, THICK, polygon(6.5, 8.25, 22.75, 8.25, 17.5, 18.75, 1.25, 18.75));
                break;
            case FOR:
                draw(g, THICK, polygon(1.4, 11.75, 4.6, 6.6, 19.4, 6.6, 22.6, 11.75, 19.4, 16.9, 4.6, 16.9));
                break;
            case LOOPCONDITIONUP:
                draw(g, THICK, polygon(4.8, 5.25, 19.2, 5.25, 22.75, 10.5, 22.75, 21.25, 1.25, 21.25, 1.25, 10.5));
                break;
            case LOOPCONDITIONDOWN:
                draw(g, THICK, polygon(1.25, 2.25, 22.75, 2.25, 22.75, 13, 19.2, 18.25, 4.8, 18.25, 1.25, 13));
                break;
            case DECISION:
                draw(g, THIN, polygon(12, 0.75, 23.25, 12, 12, 23.25, 0.75, 12));
                break;
            case SWITCH:
                draw(g, LIGHT, polygon(6.75, 2.75, 12.75, 8.75, 6.75, 14.75, 0.75, 8.75));
                draw(g, LIGHT, new Line2D.Double(6.75, 14.75, 6.75, 24));
                draw(g, LIGHT, new Line2D.Double(12.75, 8.75, 23.25, 8.75));
                for (double prong : new double[]{15.25, 19.25, 23.25}) {
                    draw(g, LIGHT, new Line2D.Double(prong, 8.75, prong, 24));
                }
                break;
            case STARTEND:
                draw(g, THIN, new Ellipse2D.Double(0.75, 7.25, 22.5, 11.5));
                break;
            case ELLIPSIS:
                for (double dotY : new double[]{2.25, 9.25, 16.25}) {
                    g.fill(new Ellipse2D.Double(9.75, dotY, 5, 5));
                }
                break;
            case GOTO:
                draw(g, THIN, new Ellipse2D.Double(4.25, 8, 14.5, 14));
                draw(g, THIN, new Line2D.Double(11.5, 0, 11.5, 7.5));
                draw(g, THIN, polyline(8.5, 4.5, 11.5, 7.5, 14.5, 4.5));
                break;
            case GOTOLABEL:
                draw(g, THIN, new Ellipse2D.Double(0.75, 4.75, 14.5, 14));
                draw(g, THIN, new Line2D.Double(15.25, 11.75, 23, 11.75));
                draw(g, THIN, polyline(19.75, 8.5, 23, 11.75, 19.75, 15));
                break;
            case COMMENT:
                draw(g, DASHED, new Line2D.Double(0.5, 11.25, 13.5, 11.25));
                draw(g, LIGHT, polyline(22, 2.75, 14.25, 2.75, 14.25, 21.25, 22, 21.25));
                break;
            default:
                throw new IllegalArgumentException("No icon for " + symbol);
        }
    }

    private static void draw(Graphics2D g, BasicStroke stroke, Shape shape)
    {
        g.setStroke(stroke);
        g.draw(shape);
    }

    private static Path2D polygon(double... xy)
    {
        Path2D path = polyline(xy);
        path.closePath();
        return path;
    }

    private static Path2D polyline(double... xy)
    {
        Path2D path = new Path2D.Double();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            path.lineTo(xy[i], xy[i + 1]);
        }
        return path;
    }

    @Override
    public int getIconWidth()
    {
        return SIZE;
    }

    @Override
    public int getIconHeight()
    {
        return SIZE;
    }

}
