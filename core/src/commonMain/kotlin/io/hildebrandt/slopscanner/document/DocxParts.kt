package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.page.PageFormat
import kotlin.math.roundToInt

private const val XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
private const val WORD = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
private const val RELATIONSHIPS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
private const val PACKAGE = "http://schemas.openxmlformats.org/package/2006"
private const val WORD_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml"

/** Word measures in twentieths of a point. */
private const val TWIPS_PER_MILLIMETER = 1440 / 25.4

/** The margin as a share of the page width: 2 cm on A4. */
private const val MARGIN = 0.095

/** Heading font sizes for level 1 to 6 in half points. */
private val headingSizes = listOf(36, 30, 26, 24, 22, 22)

/** The borders belong to the table itself, because not every program supports table styles. */
internal val tablePropertiesXml = buildString {
    append("""<w:tblPr><w:tblW w:w="0" w:type="auto"/><w:tblBorders>""")
    for (edge in listOf("top", "left", "bottom", "right", "insideH", "insideV")) {
        append("""<w:$edge w:val="single" w:sz="4" w:space="0" w:color="999999"/>""")
    }
    append("""</w:tblBorders><w:tblCellMar><w:left w:w="108" w:type="dxa"/><w:right w:w="108" w:type="dxa"/></w:tblCellMar></w:tblPr>""")
}

internal val contentTypesXml = """
    $XML<Types xmlns="$PACKAGE/content-types">
    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
    <Default Extension="xml" ContentType="application/xml"/>
    <Override PartName="/word/document.xml" ContentType="$WORD_TYPE.document.main+xml"/>
    <Override PartName="/word/styles.xml" ContentType="$WORD_TYPE.styles+xml"/>
    <Override PartName="/word/numbering.xml" ContentType="$WORD_TYPE.numbering+xml"/>
    </Types>
""".trimIndent()

internal val packageRelationshipsXml = """
    $XML<Relationships xmlns="$PACKAGE/relationships">
    <Relationship Id="rId1" Type="$RELATIONSHIPS/officeDocument" Target="word/document.xml"/>
    </Relationships>
""".trimIndent()

internal val documentRelationshipsXml = """
    $XML<Relationships xmlns="$PACKAGE/relationships">
    <Relationship Id="rId1" Type="$RELATIONSHIPS/styles" Target="styles.xml"/>
    <Relationship Id="rId2" Type="$RELATIONSHIPS/numbering" Target="numbering.xml"/>
    </Relationships>
""".trimIndent()

internal val stylesXml = buildString {
    append("""$XML<w:styles xmlns:w="$WORD"><w:docDefaults><w:rPrDefault><w:rPr>""")
    append("""<w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/><w:sz w:val="22"/>""")
    append("""</w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after="120"/></w:pPr></w:pPrDefault></w:docDefaults>""")
    append("""<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>""")
    headingSizes.forEachIndexed { index, size -> append(headingStyle(level = index + 1, size = size)) }
    append(paragraphStyle("Quote", """<w:ind w:left="567"/>""", """<w:i/><w:color w:val="555555"/>"""))
    append(paragraphStyle("Code", "", """<w:rFonts w:ascii="Courier New" w:hAnsi="Courier New" w:cs="Courier New"/>"""))
    append("</w:styles>")
}

/** Smaller formats have smaller margins, so that enough space for the text remains. */
internal fun documentXml(body: String, format: PageFormat): String {
    val width = (format.width * TWIPS_PER_MILLIMETER).roundToInt()
    val height = (format.height * TWIPS_PER_MILLIMETER).roundToInt()
    val margin = (width * MARGIN).roundToInt()
    return """$XML<w:document xmlns:w="$WORD"><w:body>$body<w:sectPr>""" +
        """<w:pgSz w:w="$width" w:h="$height"/>""" +
        """<w:pgMar w:top="$margin" w:right="$margin" w:bottom="$margin" w:left="$margin" w:header="709" w:footer="709" w:gutter="0"/>""" +
        """</w:sectPr></w:body></w:document>"""
}

/** Gives every list its own numbering instance, so that separate ordered lists restart counting. */
internal fun numberingXml(lists: List<ListNumbering>) = buildString {
    append("""$XML<w:numbering xmlns:w="$WORD">""")
    append(abstractNumbering(BULLET_ID, format = "bullet") { "•" })
    append(abstractNumbering(DECIMAL_ID, format = "decimal") { level -> "%${level + 1}." })
    lists.forEach { append(numberingInstance(it)) }
    append("</w:numbering>")
}

private const val BULLET_ID = 0
private const val DECIMAL_ID = 1

private fun abstractNumbering(id: Int, format: String, marker: (Int) -> String) = buildString {
    append("""<w:abstractNum w:abstractNumId="$id"><w:multiLevelType w:val="hybridMultilevel"/>""")
    for (level in 0..MAX_LIST_LEVEL) {
        append("""<w:lvl w:ilvl="$level"><w:start w:val="1"/><w:numFmt w:val="$format"/>""")
        append("""<w:lvlText w:val="${marker(level)}"/><w:lvlJc w:val="left"/>""")
        append("""<w:pPr><w:ind w:left="${(level + 1) * LIST_INDENT}" w:hanging="360"/></w:pPr></w:lvl>""")
    }
    append("</w:abstractNum>")
}

private fun numberingInstance(list: ListNumbering) = buildString {
    val abstractId = if (list.start == null) BULLET_ID else DECIMAL_ID
    append("""<w:num w:numId="${list.id}"><w:abstractNumId w:val="$abstractId"/>""")
    if (list.start != null) {
        for (level in 0..MAX_LIST_LEVEL) {
            append("""<w:lvlOverride w:ilvl="$level"><w:startOverride w:val="${list.start}"/></w:lvlOverride>""")
        }
    }
    append("</w:num>")
}

private fun headingStyle(level: Int, size: Int) =
    """<w:style w:type="paragraph" w:styleId="Heading$level"><w:name w:val="heading $level"/>""" +
        """<w:basedOn w:val="Normal"/><w:next w:val="Normal"/><w:qFormat/>""" +
        """<w:pPr><w:keepNext/><w:spacing w:before="240" w:after="80"/><w:outlineLvl w:val="${level - 1}"/></w:pPr>""" +
        """<w:rPr><w:b/><w:sz w:val="$size"/></w:rPr></w:style>"""

private fun paragraphStyle(name: String, paragraph: String, run: String) =
    """<w:style w:type="paragraph" w:styleId="$name"><w:name w:val="$name"/><w:basedOn w:val="Normal"/>""" +
        """<w:pPr>$paragraph</w:pPr><w:rPr>$run</w:rPr></w:style>"""
