/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.debug;

import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.font.TextLayout;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * <p>This class only wraps the information needed to draw a symbol
 * in animation mode.</p>
 *
 * <p>The information consists of:<br />
 * - the symbol itself<br />
 * - the gradient of its fill, or its fill color<br />
 * - the gradient of the ball's shine<br />
 * - the relative position of the symbol's shadow, if any<br />
 * - the color of the symbol's shadow<br />
 * - the text describing the processed symbol function<br />
 * - the position of the text</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class DebugSymbol
{

    private Symbol symbol;
    private GradientPaint symbolGradient;
    private Color symbolColor;
    private RadialGradientPaint ballShineGradient;
    private double shadeTransX;
    private double shadeTransY;
    private Color shadeColor;
    private TextLayout progressDesc;
    private String progressString; // only for archiving purposes
    private Point2D progressDescPoint;

    /**
     * The basic constructor of this class. It creates an instance that wraps
     * only the symbol itself.
     *
     * @param symbol the symbol this class represents
     */
    public DebugSymbol(Symbol symbol)
    {
        this(symbol, null, null, 0, 0, null);
    }

    /**
     * Creates an instance holding the symbol, the gradient of its fill and the
     * gradient of the ball's shine.
     *
     * @param symbol the symbol this class represents
     * @param symbolGradient the fill gradient of the AnimSymbol
     * @param ballShineGradient the gradient of the ball's shine
     */
    public DebugSymbol(Symbol symbol, GradientPaint symbolGradient, GradientPaint ballShineGradient)
    {
        this(symbol, symbolGradient, ballShineGradient, 0, 0, null);
    }

    /**
     * Constructor that initializes all the basic parameters of this class.
     *
     * @param symbol the symbol this class represents
     * @param symbolGradient the fill gradient of the AnimSymbol
     * @param ballShineGradient the gradient of the ball's shine
     * @param shadeTransX the X offset of the shadow against the symbol
     * @param shadeTransY the Y offset of the shadow against the symbol
     * @param shadeColor the shadow color
     */
    public DebugSymbol(Symbol symbol, GradientPaint symbolGradient, GradientPaint ballShineGradient,
            double shadeTransX, double shadeTransY, Color shadeColor)
    {
        this.symbol = symbol;
        this.symbolGradient = symbolGradient;
        this.shadeTransX = shadeTransX;
        this.shadeTransY = shadeTransY;
        this.shadeColor = shadeColor;
    }

    /**
     * Returns the shadow color of this AnimSymbol.
     *
     * @return the shadow color of this AnimSymbol
     */
    public Color getShadeColor()
    {
        return shadeColor;
    }

    /**
     * Returns the gradient of this AnimSymbol.
     *
     * @return the gradient of this AnimSymbol
     */
    public GradientPaint getSymbolGradient()
    {
        return symbolGradient;
    }

    /**
     * Returns the gradient of the ball's shine that reaches this symbol.
     *
     * @return the gradient of the ball's shine
     */
    public RadialGradientPaint getBallShineGradient()
    {
        return ballShineGradient;
    }

    /**
     * Returns the X offset of the shadow against the symbol
     *
     * @return the X offset of the shadow against the symbol
     */
    public double getShadeTransX()
    {
        return shadeTransX;
    }

    /**
     * Returns the Y offset of the shadow against the symbol
     *
     * @return the Y offset of the shadow against the symbol
     */
    public double getShadeTransY()
    {
        return shadeTransY;
    }

    /**
     * Returns the Symbol instance that this AnimSymbol represents
     *
     * @return the Symbol instance that this AnimSymbol represents
     */
    public Symbol getSymbol()
    {
        return symbol;
    }

    /**
     * Returns the fill color of this AnimSymbol
     *
     * @return the fill color of this AnimSymbol
     */
    public Color getSymbolColor()
    {
        return symbolColor;
    }

    /**
     * Returns the TextLayout instance with the text describing the processed
     * symbol function.
     *
     * @return the TextLayout instance with the text describing the
     * processed symbol function
     */
    public TextLayout getProgressDesc()
    {
        return progressDesc;
    }

    /**
     * Returns the position of the text describing the processed symbol function.
     *
     * @return the position of the text describing the processed symbol function
     */
    public Point2D getProgressDescPoint()
    {
        return progressDescPoint;
    }

    /**
     * Returns the text describing the processed symbol function.
     *
     * @return the text describing the processed symbol function
     */
    public String getProgressString()
    {
        return progressString;
    }

    /**
     * Sets the text describing the processed symbol function. This text
     * serves archiving purposes - nothing checks that it matches the text of
     * the TextLayout instance.
     *
     * @param progressString the text describing the processed symbol function
     */
    public void setProgressString(String progressString)
    {
        this.progressString = progressString;
    }

    /**
     * Sets the shadow color of this AnimSymbol.
     *
     * @param shadeColor the shadow color of this AnimSymbol
     */
    public void setShadeColor(Color shadeColor)
    {
        this.shadeColor = shadeColor;
    }

    /**
     * Sets the fill gradient of this AnimSymbol.
     *
     * @param symbolGradient the fill gradient
     */
    public void setSymbolGradient(GradientPaint symbolGradient)
    {
        this.symbolGradient = symbolGradient;
    }

    /**
     * Sets the gradient of the ball's shine that affects the fill of this symbol.
     *
     * @param ballShineGradient the gradient of the ball's shine
     */
    public void setBallShineGradient(RadialGradientPaint ballShineGradient)
    {
        this.ballShineGradient = ballShineGradient;
    }

    /**
     * Sets the X offset of the shadow against the symbol
     *
     * @param shadeTransX the X offset of the shadow against the symbol
     */
    public void setShadeTransX(double shadeTransX)
    {
        this.shadeTransX = shadeTransX;
    }

    /**
     * Sets the Y offset of the shadow against the symbol
     *
     * @param shadeTransY the Y offset of the shadow against the symbol
     */
    public void setShadeTransY(double shadeTransY)
    {
        this.shadeTransY = shadeTransY;
    }

    /**
     * Sets the fill color of the symbol.
     *
     * @param symbolColor the fill color of the symbol
     */
    public void setSymbolColor(Color symbolColor)
    {
        this.symbolColor = symbolColor;
    }

    /**
     * Sets the TextLayout with the text describing the processed symbol
     * function. Its position is generated automatically as well.
     *
     * @param progressDesc the TextLayout with the text describing the processed symbol function
     */
    public void setProgressDesc(TextLayout progressDesc)
    {
        this.progressDesc = progressDesc;
        if (progressDesc != null) {
            Rectangle2D bounds = progressDesc.getBounds();
            progressDescPoint = new Point2D.Double(symbol.getCenterX() - bounds.getCenterX(),
                    symbol.getY() - bounds.getMaxY() - 1); // -1 pixel so the text doesn't merge with the symbol border
        } else {
            progressDescPoint = null;
        }
    }

}
