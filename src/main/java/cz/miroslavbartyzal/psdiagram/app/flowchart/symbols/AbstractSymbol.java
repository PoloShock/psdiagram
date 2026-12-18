package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.xmlAdapters.LinkedHashMapAdapter;
import java.awt.Color;
import java.awt.Font;
import java.awt.Shape;
import java.awt.font.TextLayout;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Objects;
import jakarta.xml.bind.Unmarshaller;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

/**
 * This abstract class provides the basic implementation of the Symbol interface.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlAccessorType(XmlAccessType.NONE)
public abstract class AbstractSymbol implements Symbol
{

    @XmlElement(name = "borderColor")
    private Color borderColor = Color.BLACK;
    @XmlElement(name = "shapeUpColor")
    private Color shapeUpColor = Color.WHITE;
    //private Color shapeUpColor = null; // = transparent background
    @XmlElement(name = "shapeDownColor")
    private Color shapeDownColor = new Color(230, 230, 230);
    //private Color shapeDownColor = Color.WHITE;
    @XmlElement(name = "hasShadow")
    private boolean hasShadow = true;
    private final Color errorBorderColor = new Color(137, 20, 20);
    private final Color errorShapeUpColor = Color.WHITE;
    private final Color errorShapeDownColor = new Color(205, 143, 144);
    private double minWidth;
    private double minHeight;
    private Shape shape;
    private String value = null;
    @XmlElement(name = "customValue")
    private String customValue = null;
    @XmlElement(name = "defaultValue")
    private String defaultValue = null; // on one line, without the breaks of the DefaultTextWrapper
    private volatile String[] wrappedDefaultValue = null; // a default value and the same one with line breaks, null until it is needed
    private String lastFilledDefaultValue = null; // the default value before the function became incomplete; a custom value that follows it waits for the next one
    private String[] defaultSegmentDescriptions = new String[0];
    private boolean hasElseSegment = false;
    private int innerOutsCount = 0;
    private boolean overHang = false; // marks whether the symbol has a protruding arrow (for loop), which connects to the next symbol from the side (TBLR layout)
    private boolean hasPairSymbol = false; // marks that the symbol has another paired symbol, in the order after this symbol (loop)
    private boolean padded = false; // marks that the symbol must be "in the middle of three points that together form a line segment"
    private final int textPadding = 6;
    private final int textLeading = 4;
    private ArrayList<TextLayout> textLayoutLines = new ArrayList<>();
    private ArrayList<Point2D> textLayoutOrigins = new ArrayList<>();
    @XmlElement(name = "commands")
    @XmlJavaTypeAdapter(LinkedHashMapAdapter.class)
    private LinkedHashMap<String, String> commands = null;
    @XmlElement(name = "commandsValid", defaultValue = "true")
    private boolean commandsValid = true;

    AbstractSymbol()
    {
    }

    AbstractSymbol(double minWidth, double minHeight)
    {//, EnumSymbol enumSymbolForFunctionJPanel) {
        this.minWidth = minWidth;
        this.minHeight = minHeight;
        //this.enumSymbolForFunctionJPanel = enumSymbolForFunctionJPanel;
    }

    /**
     * Only for marshalling. A default text is saved without its automatic line breaks, because they depend on the font
     * and on the settings. A custom text stays as the user wrote it, even when it has the same line breaks.
     */
    private String getValueAndSize()
    {
        if (defaultValue != null && value != null && value.equals(getDefaultValue()) && !value.equals(customValue)) {
            return defaultValue;
        }
        return value;
    }

    /**
     * Called by JAXB when the symbol is loaded: gives a default text its automatic line breaks.
     */
    void afterUnmarshal(Unmarshaller unmarshaller, Object parent)
    {
        if (defaultValue != null && defaultValue.equals(value) && !defaultValue.equals(customValue)) {
            setValueAndSize(getDefaultValue());
        }
    }

    @Override
    public void resetFontStyle(int style)
    {
        if (!textLayoutLines.isEmpty()) {
            Font font = (style & Font.BOLD) != 0 ? SettingsHolder.BOLD_CODEFONT : SettingsHolder.CODEFONT;
            textLayoutLines = createTextLayoutLines(value, font);
        }
    }

    /**
     * @param value the text, not empty
     * @param font the font of the text; a line with a character that only CODEFONT has (the bundled bold font lacks
     * e.g. the box-drawing ones) is in CODEFONT
     * @return the lines of the text; an empty line is replaced with a space, because a TextLayout can't be empty
     */
    static ArrayList<TextLayout> createTextLayoutLines(String value, Font font)
    {
        ArrayList<TextLayout> textLayouts = new ArrayList<>();
        for (String line : value.split("\\n")) {
            boolean fontLacksCharacter = line.codePoints().anyMatch(
                    c -> !font.canDisplay(c) && SettingsHolder.CODEFONT.canDisplay(c));
            textLayouts.add(new TextLayout(line.equals("") ? " " : line,
                    fontLacksCharacter ? SettingsHolder.CODEFONT : font, SettingsHolder.FONTRENDERCONTEXT));
        }
        return textLayouts;
    }

    /**
     * Sets the text inside the symbol to the
     * requested value. The required size of the symbol is recalculated as well,
     * keeping its aspect ratio.<br />
     * The text of the symbol is placed line by line, which gives
     * the most precise size of the symbol for its inner
     * text.
     *
     * @param value the requested text inside the symbol
     */
    @XmlElement(name = "value")
    @Override
    public void setValueAndSize(String value)
    {
        textLayoutLines.clear();
        textLayoutOrigins.clear();
        if (value == null) {
            value = "";
        }
        this.value = value;

        if (value.equals("") || shape.getBounds2D().getWidth() < minWidth) {  // 2nd part of the condition: the symbol hasn't been initialized yet
            reposResizeSymbol(shape.getBounds2D().getCenterX() - minWidth / 2,
                    shape.getBounds2D().getCenterY() - minHeight / 2, minWidth, minHeight); // to the minimum values
            if (value.equals("")) {
                return;
            }
        }

        textLayoutLines.addAll(createTextLayoutLines(value, SettingsHolder.CODEFONT));
        double textsHeigt = textPadding;
        for (TextLayout textLayout : textLayoutLines) {
            textsHeigt += textLayout.getBounds().getHeight() + textLeading;
        }
        textsHeigt += textPadding - textLeading; // correction - the last textlayout shouldn't have contained textLeading...

        if (textsHeigt != shape.getBounds2D().getHeight()) {
            if (textsHeigt > minHeight) {
                double width = getWidthByHeightRatio(textsHeigt);
                reposResizeSymbol(shape.getBounds2D().getX(), shape.getBounds2D().getY(), width,
                        textsHeigt); // adjust the height to match the height of the texts - important for the following calculation of the width increase
                textsHeigt = textPadding;
            } else {
                reposResizeSymbol(shape.getBounds2D().getX(), shape.getBounds2D().getY(), minWidth,
                        minHeight); // minimum values
                textsHeigt = (shape.getBounds2D().getHeight() - textsHeigt + 2 * textPadding) / 2;
            }
        } else {
            textsHeigt = textPadding;
        }

        double maxWith = 0;
        for (int i = 0; i < textLayoutLines.size(); i++) { // this can't be done in the first loop, because the height of the symbol has to be adjusted first to match
            TextLayout textLayout = textLayoutLines.get(i);
            double boundsWidth = textLayout.getBounds().getWidth() + 2 * textPadding;
            double boundsHeight = textLayout.getBounds().getHeight();
            double boundsX = getMyCenterX() - boundsWidth / 2;
            double boundsMaxX = getMyCenterX() + boundsWidth / 2;
            double boundsY = shape.getBounds2D().getY() + textsHeigt;
            double boundsMaxY = boundsY + boundsHeight;

            try {
                double possibleWidth = 0;
                double overLapRatio;
                Point2D p1 = getShapeIntersectionPoint(boundsX, boundsY, getMyCenterX(), boundsY);
                Point2D p2 = getShapeIntersectionPoint(boundsMaxX, boundsY, getMyCenterX(), boundsY);
                Point2D p3 = getShapeIntersectionPoint(boundsX, boundsMaxY, getMyCenterX(),
                        boundsMaxY);
                Point2D p4 = getShapeIntersectionPoint(boundsMaxX, boundsMaxY, getMyCenterX(),
                        boundsMaxY);

                double leftWidth1 = getMyCenterX() - p1.getX();
                double rightWidth1 = p2.getX() - getMyCenterX();
                double leftWidth2 = getMyCenterX() - p3.getX();
                double rightWidth2 = p4.getX() - getMyCenterX();

                if (leftWidth1 > rightWidth1 + 1 || leftWidth1 < rightWidth1 - 1 || leftWidth2 > rightWidth2 + 1 || leftWidth2 < rightWidth2 - 1) { // asymmetric symbol - a different approach
                    overLapRatio = (boundsWidth + p2.getX() - p4.getX()) / (p2.getX() - p1.getX());
                    double overLapRatio2 = (boundsWidth + p1.getX() - p3.getX()) / (p4.getX() - p3.getX());
                    if (overLapRatio2 > overLapRatio) {
                        overLapRatio = overLapRatio2;
                    }
                    if (overLapRatio > 1) {
                        possibleWidth = shape.getBounds2D().getWidth() * overLapRatio;
                    }

                    double additionalMove = p4.getX() - boundsMaxX;
                    additionalMove += p1.getX() - boundsX;
                    additionalMove /= 2;
                    textLayoutOrigins.add(new Point2D.Double(
                            boundsX + additionalMove + textPadding - textLayout.getBounds().getX(),
                            boundsY - textLayout.getBounds().getY()));
                } else {
                    textLayoutOrigins.add(new Point2D.Double(
                            boundsX + textPadding - textLayout.getBounds().getX(),
                            boundsY - textLayout.getBounds().getY()));
                    possibleWidth = shape.getBounds2D().getWidth() + boundsWidth - (p2.getX() - p1.getX());
                    double possibleWidth2 = shape.getBounds2D().getWidth() + boundsWidth - (p4.getX() - p3.getX());
                    if (possibleWidth2 > possibleWidth) {
                        possibleWidth = possibleWidth2;
                    }
                }

                if (possibleWidth > maxWith) {
                    maxWith = possibleWidth;
                }
            } catch (NullPointerException e) { // in case of an empty string
                textLayoutOrigins.add(new Point2D.Double(getMyCenterX(),
                        shape.getBounds2D().getCenterY()));
            }
            textsHeigt += boundsHeight + textLeading;
        }
        maxWith = getSymbolSpecificWidthEdit(maxWith);
        if (maxWith > shape.getBounds2D().getWidth()) { // now only enlarging - shrinking isn't possible any more, because the height is set optimally..
            double height = getHeightByWidthRatio(maxWith);
            reposResizeSymbol(shape.getBounds2D().getX(), shape.getBounds2D().getY(), maxWith,
                    height);
        }
    }

    /**
     * Adds the automatic line breaks to a default text. The size is measured on another symbol of the same type, because
     * the crash recovery calls this from its own thread while the user edits this one.
     */
    private String wrapDefaultValue(String text)
    {
        if (text == null) {
            return null;
        }
        Symbol measured = EnumSymbol.getEnumSymbol(getClass()).getInstance("");
        return DefaultTextWrapper.wrap(text, line -> {
            measured.setValueAndSize(line);
            Rectangle2D bounds = measured.getShape().getBounds2D();
            return Math.sqrt(bounds.getWidth() * bounds.getHeight());
        });
    }

    /**
     * Used by the SubRoutine symbol.
     * Meant to be overridden
     *
     * @param width the intended width of the symbol
     * @return the optionally adjusted width
     */
    double getSymbolSpecificWidthEdit(double width)
    {
        return width;
    }

    void reposResizeSymbol(double x, double y, double width, double height)
    {
        for (Point2D p : textLayoutOrigins) {
            p.setLocation(
                    p.getX() - shape.getBounds2D().getX() + x + (width - shape.getBounds2D().getWidth()) / 2,
                    p.getY() - shape.getBounds2D().getY() + y + (height - shape.getBounds2D().getHeight()) / 2);
        }
        setRect(x, y, width, height);
    }

    // the position of the text lines has to change too
    abstract void setRect(double x, double y, double width, double height);

    double getWidthByHeightRatio(double height)
    {
        return height / minHeight * minWidth;
    }

    double getHeightByWidthRatio(double width)
    {
        return width / minWidth * minHeight;
    }

    /**
     * Sets the position of the symbol to the requested X coordinate of the
     * center of the symbol.
     *
     * @param x the requested X coordinate of the center of the symbol
     */
    @Override
    public void setCenterX(double x)
    {
        reposResizeSymbol(x - shape.getBounds2D().getWidth() / 2, shape.getBounds2D().getY(),
                shape.getBounds2D().getWidth(), shape.getBounds2D().getHeight());
    }

    /**
     * Sets the position of the symbol to the requested Y coordinate of the
     * center of the symbol.
     *
     * @param y the requested Y coordinate of the center of the symbol
     */
    @Override
    public void setCenterY(double y)
    {
        reposResizeSymbol(shape.getBounds2D().getX(), y - shape.getBounds2D().getHeight() / 2,
                shape.getBounds2D().getWidth(), shape.getBounds2D().getHeight());
    }

    /**
     * Returns the text inside the symbol line by line, as
     * TextLayout instances.
     *
     * @return the text inside the symbol line by line, as TextLayout instances
     */
    @Override
    public ArrayList<TextLayout> getTextLayoutLines()
    {
        return textLayoutLines;
    }

    /**
     * Returns the points that give the positions of the text lines of the symbol.
     *
     * @return a collection of the points that give the positions of the text lines
     */
    @Override
    public ArrayList<Point2D> getTextLayoutOrigins()
    {
        return textLayoutOrigins;
    }

    void setTextLayoutLines(ArrayList<TextLayout> textLayoutLines)
    {
        this.textLayoutLines = textLayoutLines;
    }

    void setTextLayoutOrigins(ArrayList<Point2D> textLayoutOrigins)
    {
        this.textLayoutOrigins = textLayoutOrigins;
    }

    /**
     * Returns the X coordinate of the center of the symbol.
     *
     * @return the X coordinate of the center of the symbol
     */
    @Override
    public double getCenterX()
    {
        return shape.getBounds2D().getCenterX();
    }

    /**
     * Returns the Y coordinate of the center of the symbol.
     *
     * @return the Y coordinate of the center of the symbol
     */
    @Override
    public double getCenterY()
    {
        return shape.getBounds2D().getCenterY();
    }

    /**
     * Returns the X coordinate of the symbol.
     *
     * @return the X coordinate of the symbol
     */
    @Override
    public double getX()
    {
        return shape.getBounds2D().getX();
    }

    /**
     * Returns the Y coordinate of the symbol.
     *
     * @return the Y coordinate of the symbol
     */
    @Override
    public double getY()
    {
        return shape.getBounds2D().getY();
    }

    /**
     * Returns the point where the border of the symbol meets the ray given by
     * the input coordinates and the center of the symbol.
     *
     * @param sourcePointX the X coordinate of the start point of the ray
     * @param sourcePointY the Y coordinate of the start point of the ray
     * @return the point where the border of the symbol meets the ray given by the input
     * coordinates and the center of the symbol
     */
    @Override
    public Point2D getIntersectionPoint(double sourcePointX, double sourcePointY)
    {
        if (sourcePointX == shape.getBounds2D().getCenterX()) {
            if (sourcePointY > shape.getBounds2D().getCenterY()) {
                return new Point2D.Double(shape.getBounds2D().getCenterX(),
                        shape.getBounds2D().getMaxY());
            } else if (sourcePointY < shape.getBounds2D().getCenterY()) {
                return new Point2D.Double(shape.getBounds2D().getCenterX(),
                        shape.getBounds2D().getY());
            } else {
                return new Point2D.Double(shape.getBounds2D().getCenterX(),
                        shape.getBounds2D().getCenterY());
            }
        } else if (sourcePointY == shape.getBounds2D().getCenterY()) {
            if (sourcePointX > shape.getBounds2D().getCenterX()) {
                return new Point2D.Double(shape.getBounds2D().getMaxX(),
                        shape.getBounds2D().getCenterY());
            } else if (sourcePointX < shape.getBounds2D().getCenterX()) {
                return new Point2D.Double(shape.getBounds2D().getX(),
                        shape.getBounds2D().getCenterY());
            } else {
                return new Point2D.Double(shape.getBounds2D().getCenterX(),
                        shape.getBounds2D().getCenterY());
            }
        } else {
            return getShapeIntersectionPoint(sourcePointX, sourcePointY);
        }
    }

    Point2D getShapeIntersectionPoint(double sourcePointX, double sourcePointY)
    {
        return getShapeIntersectionPoint(sourcePointX, sourcePointY,
                shape.getBounds2D().getCenterX(), shape.getBounds2D().getCenterY());
    }

    Point2D getShapeIntersectionPoint(double sourcePointX, double sourcePointY, double symbolPointX,
            double symbolPointY)
    {
        PathIterator pathIterator = shape.getPathIterator(null, 1);
        double[] firstCoordinates = new double[2];
        if (!pathIterator.isDone()) {
            if (pathIterator.currentSegment(firstCoordinates) != PathIterator.SEG_MOVETO) {
                throw new Error("Unexpected currentSegment!");
            }
        }
        pathIterator.next();
        int quadrant = getPointQuadrant(sourcePointX, sourcePointY);
        while (!pathIterator.isDone()) {
            double[] secondCoordinates = new double[6];
            int type = pathIterator.currentSegment(secondCoordinates);
            if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO) {
                if (type == PathIterator.SEG_LINETO) {
                    if (isInSameQuadrant(quadrant, firstCoordinates[0], firstCoordinates[1]) || isInSameQuadrant(
                            quadrant, secondCoordinates[0], secondCoordinates[1])) {
                        double[] vEdge = new double[]{secondCoordinates[0] - firstCoordinates[0],
                            secondCoordinates[1] - firstCoordinates[1]};
                        double[] nVSegment = new double[]{-(symbolPointY - sourcePointY),
                            symbolPointX - sourcePointX};
                        double h = ((sourcePointX - firstCoordinates[0]) * nVSegment[0] + (sourcePointY - firstCoordinates[1]) * nVSegment[1]) / (vEdge[0] * nVSegment[0] + vEdge[1] * nVSegment[1]);
                        if (h >= 0 && h <= 1) {
                            Point2D p = new Point2D.Double(firstCoordinates[0] + vEdge[0] * h,
                                    firstCoordinates[1] + vEdge[1] * h);
                            if (isInSameQuadrant(quadrant, p.getX(), p.getY())) {
                                return p;
                            }
                        }
                    }
                }
                firstCoordinates = secondCoordinates;
            } else if (type != PathIterator.SEG_CLOSE) {
                throw new Error("Unexpected currentSegment! (Curves are not supported)");
            }
            pathIterator.next();
        }
        return null;
    }

    private int getPointQuadrant(double x, double y)
    {
        // here the double gets in the way (because of fraction inaccuracies), so round to 4 decimal places
        double myCenterX = Math.rint(getMyCenterX() * 10000.0d) / 10000.0d;
        double myCenterY = Math.rint(shape.getBounds2D().getCenterY() * 10000.0d) / 10000.0d;
        x = Math.rint(x * 10000.0d) / 10000.0d;
        y = Math.rint(y * 10000.0d) / 10000.0d;

        if (x < myCenterX) {
            if (y < myCenterY) {
                return 2;
            } else if (y > myCenterY) {
                return 3;
            } else {
                return 23;
            }
        } else if (x > myCenterX) {
            if (y < myCenterY) {
                return 1;
            } else if (y > myCenterY) {
                return 4;
            } else {
                return 14;
            }
        } else {
            if (y < myCenterY) {
                return 12;
            } else if (y > myCenterY) {
                return 34;
            } else {
                return 1234;
            }
        }
    }

    private boolean isInSameQuadrant(int quadrant, double x, double y)
    {
        int result = getPointQuadrant(x, y);
        if (quadrant == result || result == 1234 || quadrant == result % 10 || quadrant % 10 == result % 10 || quadrant % 10 == result) {
            return true;
        } else if (result > 10) {
            while (result % 10 != 0) {
                result--;
            }
            while (quadrant > 10 && quadrant % 10 != 0) {
                quadrant--;
            }
            if (quadrant == result || quadrant == result / 10) {
                return true;
            }
        }
        return false;
    }
    // some symbols can handle contains in a special way -> this is there so they can override it

    /**
     * Returns true when the given point is inside the shape of the symbol.
     *
     * @param p the point to evaluate
     * @return true when the given point is inside the shape of the symbol
     */
    @Override
    public boolean contains(Point2D p)
    {
        return getShape().contains(p);
    }

    /**
     * Sets the border color of the symbol.
     *
     * @param borderColor the requested border color of the symbol
     */
    @Override
    public void setBorderColor(Color borderColor)
    {
        this.borderColor = borderColor;
    }

    /**
     * Sets the top color of the fill gradient of the symbol.<br />
     * If null is set, the symbol isn't filled with any color.<br />
     * If the bottom fill color isn't set, the symbol isn't filled with a
     * gradient.
     *
     * @param shapeUpColor the requested top fill color of the symbol
     */
    @Override
    public void setShapeUpColor(Color shapeUpColor)
    {
        this.shapeUpColor = shapeUpColor;
    }

    /**
     * Sets the bottom color of the fill gradient of the symbol. If null is
     * given, the symbol isn't filled with a gradient, and the top color
     * of the symbol is used.
     *
     * @param shapeDownColor the requested bottom fill color of the symbol
     */
    @Override
    public void setShapeDownColor(Color shapeDownColor)
    {
        this.shapeDownColor = shapeDownColor;
    }

    void setShape(Shape shape)
    {
        this.shape = shape;
    }

    /*
     * void setValue(String value) {
     * this.value = value;
     * }
     */
    void setInnerOutsCount(int innerOutsCount)
    {
        this.innerOutsCount = innerOutsCount;
    }

    void setHasElseSegment(boolean hasElseSegment)
    {
        if (overHang) {
            throw new Error("Unsoperted combination!");
        }
        this.hasElseSegment = hasElseSegment;
    }

    /**
     * Sets whether the symbol should be drawn with its
     * shadow.
     *
     * @param hasShadow whether the symbol has a shadow
     */
    @Override
    public void setHasShadow(boolean hasShadow)
    {
        this.hasShadow = hasShadow;
    }

    /**
     * Sets whether this symbol has a paired symbol.
     *
     * @param hasPairSymbol whether this symbol has a paired symbol
     */
    @Override
    public void setHasPairSymbol(boolean hasPairSymbol)
    {
        this.hasPairSymbol = hasPairSymbol;
    }

    void setOverHang(boolean overHang)
    {
        if (hasElseSegment) {
            throw new Error("Unsoperted combination!");
        }
        this.overHang = overHang;
        setPadded(overHang); // an overhang symbol natively has to be padded too
    }

    void setPadded(boolean padded)
    {
        this.padded = padded;
    }

    /**
     * Returns the current height of the symbol.
     *
     * @return the current height of the symbol
     */
    @Override
    public double getHeight()
    {
        return shape.getBounds().getHeight();
    }

    /**
     * Returns the current width of the symbol.
     *
     * @return the current width of the symbol
     */
    @Override
    public double getWidth()
    {
        return shape.getBounds().getWidth();
    }

    /**
     * Some symbols (GotoLabel) have different public and internal dimensions.
     * For example, the position of the text outside GotoLabel has to be calculated from the
     * internal centerX value, while another value is used from outside.
     *
     * Meant to be overridden if needed...
     *
     * @return the internal x coordinate of the center of the symbol
     */
    double getMyCenterX()
    {
        return getCenterX();
    }

    void setValue(String value)
    {
        this.value = value;
    }

    int getTextLeading()
    {
        return textLeading;
    }

    int getTextPadding()
    {
        return textPadding;
    }

    /**
     * Returns the custom text value inside the symbol.
     *
     * @return the custom text value inside the symbol
     */
    @Override
    public String getCustomValue()
    {
        return customValue;
    }

    /**
     * Sets the custom text value inside the symbol. This
     * text is usually written by the user, unlike the default one.
     *
     * @param customValue the requested custom text value inside the symbol
     */
    @Override
    public void setCustomValue(String customValue)
    {
        this.customValue = customValue;
    }

    /**
     * Returns the default text value inside the symbol. A long one has line breaks, see {@link DefaultTextWrapper}.
     *
     * @return the default text value inside the symbol
     */
    @Override
    public String getDefaultValue()
    {
        if (!DefaultTextWrapper.isEnabled()) {
            return defaultValue;
        }
        String text = defaultValue;
        String[] wrapped = wrappedDefaultValue;
        if (wrapped == null || !Objects.equals(wrapped[0], text)) { // another thread can store an older text
            wrapped = new String[]{text, wrapDefaultValue(text)};
            wrappedDefaultValue = wrapped;
        }
        return wrapped[1];
    }

    /**
     * Sets the default text value inside the symbol. This text
     * is usually generated automatically, unlike the user's one. A custom text that differs from the default one only
     * by whitespace is updated as well, see {@link CustomTextFollower}.
     *
     * @param defaultValue the requested default text value inside the symbol
     */
    @Override
    public void setDefaultValue(String defaultValue)
    {
        if (this.defaultValue != null && !this.defaultValue.isEmpty()) {
            lastFilledDefaultValue = this.defaultValue;
        }
        String followingValue = CustomTextFollower.follow(lastFilledDefaultValue, customValue, defaultValue);
        boolean customValueShown = followingValue != null && customValue.equals(value);

        this.defaultValue = defaultValue;
        if (followingValue != null) {
            customValue = followingValue;
            if (customValueShown) {
                setValueAndSize(followingValue);
            }
        }
    }

    /**
     * Returns the current text value inside the symbol.
     *
     * @return the current text value inside the symbol
     */
    @Override
    public String getValue()
    {
        return value;
    }

    /**
     * Returns the possible number of inner segments of the symbol.<br />
     * 0 - the symbol can't have any inner segments
     * -1 - the symbol can have any number of inner segments
     * x - the symbol has exactly x inner segments
     *
     * @return the possible number of inner segments of the symbol
     */
    @Override
    public int getInnerOutsCount()
    {
        return innerOutsCount;
    }

    /**
     * Returns the minimum height of the symbol.
     *
     * @return the minimum height of the symbol
     */
    @Override
    public double getMinHeight()
    {
        return minHeight;
    }

    /**
     * Returns the minimum width of the symbol.
     *
     * @return the minimum width of the symbol
     */
    @Override
    public double getMinWidth()
    {
        return minWidth;
    }

    /**
     * Returns the definition of the shape of the symbol through the Shape interface.
     *
     * @return the shape of the symbol
     */
    @Override
    public Shape getShape()
    {
        return shape;
    }

    /**
     * Returns the border color of the symbol
     *
     * @return the border color of the symbol
     */
    @Override
    public Color getBorderColor()
    {
        return borderColor;
    }

    /**
     * Returns the top color of the fill gradient of the symbol.
     *
     * @return the top fill color of the symbol
     */
    @Override
    public Color getShapeUpColor()
    {
        return shapeUpColor;
    }

    /**
     * Returns the bottom color of the fill gradient of the symbol.
     *
     * @return the bottom fill color of the symbol
     */
    @Override
    public Color getShapeDownColor()
    {
        return shapeDownColor;
    }

    /**
     * Returns whether the symbol should be drawn with its shadow.
     *
     * @return true when the symbol should be drawn with its own shadow
     */
    @Override
    public boolean hasShadow()
    {
        return hasShadow;
    }

    /**
     * Returns whether the symbol has an else branch.
     *
     * @return true when the symbol has an else branch
     */
    @Override
    public boolean hasElseSegment()
    {
        return hasElseSegment;
    }

    /**
     * Returns whether the symbol has its paired symbol.
     *
     * @return true when the symbol has its paired symbol
     */
    @Override
    public boolean hasPairSymbol()
    {
        return hasPairSymbol;
    }

    /**
     * Returns whether the symbol should be drawn with a side
     * arrow.
     *
     * @return true when the symbol should be drawn with a side arrow
     */
    @Override
    public boolean isOverHang()
    {
        return overHang;
    }

    /**
     * Returns whether the symbol should be indented.
     *
     * @return true when the symbol should be indented
     */
    @Override
    public boolean isPadded()
    {
        return padded;
    }

    /**
     * Returns the default description texts of the inner segments of the
     * symbol (for example the Decision symbol with its "Ano", "Ne" (Yes, No)).<br />
     * These default descriptions concern only the branches that don't get any
     * default value from the symbol function.
     *
     * @return the default description texts of the inner segments of the symbol
     */
    @Override
    public String[] getDefaultSegmentDescriptions()
    {
        return defaultSegmentDescriptions;
    }

    void setDefaultSegmentDescriptions(String[] defaultSegmentDescriptions)
    {
        this.defaultSegmentDescriptions = defaultSegmentDescriptions;
    }

    /**
     * Returns the symbol function. The symbol functions are returned as a
     * map, where the key is the command identifier and the value is the command value.
     *
     * @return the symbol function
     */
    @Override
    public LinkedHashMap<String, String> getCommands()
    {
        return commands;
    }

    /**
     * Sets the symbol function.
     *
     * @param commands the map that defines the symbol functions
     */
    @Override
    public void setCommands(LinkedHashMap<String, String> commands)
    {
        this.commands = commands;
    }

    @Override
    public boolean areCommandsValid()
    {
        return commandsValid;
    }

    @Override
    public void setCommandsValid(boolean commandsValid)
    {
        this.commandsValid = commandsValid;
    }

    @Override
    public Color getErrorBorderColor()
    {
        return errorBorderColor;
    }

    @Override
    public Color getErrorShapeUpColor()
    {
        return errorShapeUpColor;
    }

    @Override
    public Color getErrorShapeDownColor()
    {
        return errorShapeDownColor;
    }

}
