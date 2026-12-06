<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0"
                xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <!-- the section headings in the UI language, set by CondenserToHTMLConverter -->
    <xsl:param name="features"/>
    <xsl:param name="enhancements"/>
    <xsl:param name="extensions"/>
    <xsl:param name="changes"/>
    <xsl:param name="fixes"/>
    <xsl:param name="others"/>

    <!-- suppress nodes that are not matched -->
    <xsl:template match="text() | @*">
        <xsl:apply-templates select="text() | @*"/>
    </xsl:template>

    <xsl:template match="/">
        <html>
            <head>
                <style type="text/css">
                    body { background-color:D6D9DF; }
                    h2 { font-size: 19;
                    margin: 0;
                    margin-left: 2;
                    margin-top: 5;
                    padding: 0;  }
                    ul { margin-left: 30;
                    margin-bottom: 10; }
                    li { margin-bottom: 2; }
                </style>
            </head>
            <body>
                <xsl:apply-templates/>
            </body>
        </html>
    </xsl:template>

    <xsl:template match="/versionsinfo/features[version[entry]]"><!--match for 'features' that have version children that have entry children -->
        <h2><xsl:value-of select="$features"/></h2>
        <ul>
            <xsl:for-each select="version/entry">
                <li>
                    <xsl:value-of select="normalize-space(.)" disable-output-escaping="yes" />
                    <!--<xsl:copy-of select="child::node()"/>-->
                </li>
            </xsl:for-each>
        </ul>
    </xsl:template>

    <xsl:template match="/versionsinfo/enhancements[version[entry]]">
        <h2><xsl:value-of select="$enhancements"/></h2>
        <ul>
            <xsl:for-each select="version/entry">
                <li>
                    <xsl:value-of select="normalize-space(.)" disable-output-escaping="yes" />
                </li>
            </xsl:for-each>
        </ul>
    </xsl:template>

    <xsl:template match="/versionsinfo/extensions[version[entry]]">
        <h2><xsl:value-of select="$extensions"/></h2>
        <ul>
            <xsl:for-each select="version/entry">
                <li>
                    <xsl:value-of select="normalize-space(.)" disable-output-escaping="yes" />
                </li>
            </xsl:for-each>
        </ul>
    </xsl:template>

    <xsl:template match="/versionsinfo/changes[version[entry]]">
        <h2><xsl:value-of select="$changes"/></h2>
        <ul>
            <xsl:for-each select="version/entry">
                <li>
                    <xsl:value-of select="normalize-space(.)" disable-output-escaping="yes" />
                </li>
            </xsl:for-each>
        </ul>
    </xsl:template>

    <xsl:template match="/versionsinfo/fixes[version[entry]]">
        <h2><xsl:value-of select="$fixes"/></h2>
        <ul>
            <xsl:for-each select="version/entry">
                <li>
                    <xsl:value-of select="normalize-space(.)" disable-output-escaping="yes" />
                </li>
            </xsl:for-each>
        </ul>
    </xsl:template>

    <xsl:template match="/versionsinfo/others[version[entry]]">
        <h2><xsl:value-of select="$others"/></h2>
        <ul>
            <xsl:for-each select="version/entry">
                <li>
                    <xsl:value-of select="normalize-space(.)" disable-output-escaping="yes" />
                </li>
            </xsl:for-each>
        </ul>
    </xsl:template>

</xsl:stylesheet>