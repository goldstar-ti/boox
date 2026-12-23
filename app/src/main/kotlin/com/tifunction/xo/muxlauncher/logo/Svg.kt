package com.tifunction.xo.muxlauncher.logo

import java.util.Locale

// The logo's background is a handful of SVG elements on the 64 grid. This file reads SVG text
// into a small tree, keeps only what μx's editor allows, writes the tree back, and turns it
// into outlines with colours for drawing.
//
// It reads the XML with its own short tokenizer instead of Android's XML parsers, for two
// reasons: those parsers do not run in a plain unit test, and a hand reader that only knows
// elements, attributes and text cannot be led into fetching a DTD or expanding entities from
// an imported file.

/** One element: its name, its attributes in order, its child elements, and its text (kept only for title and desc). */
data class SvgEl(
    val name: String,
    val attrs: Map<String, String> = emptyMap(),
    val children: List<SvgEl> = emptyList(),
    val text: String = "",
) {
    fun attr(key: String): String? = attrs[key]
    fun num(key: String, default: Double = 0.0): Double = attrs[key]?.trim()?.removeSuffix("px")?.toDoubleOrNull() ?: default
    fun with(key: String, value: String?): SvgEl =
        copy(attrs = LinkedHashMap(attrs).also { if (value == null) it.remove(key) else it[key] = value })
}

object SvgAllow {
    /** The elements μx's editor keeps. Anything else is dropped with everything inside it. */
    val ELEMENTS = setOf(
        "svg", "g", "path", "rect", "circle", "ellipse", "polygon", "polyline", "line",
        "defs", "clipPath", "filter", "feDropShadow", "title", "desc",
    )

    /** The attributes μx's editor keeps. style and class are on μx's list but it drops them as it cleans, and so does this. */
    val ATTRIBUTES = setOf(
        "xmlns", "viewBox", "width", "height", "role", "aria-label", "aria-hidden", "id", "data-brand-mode",
        "d", "x", "y", "rx", "ry", "cx", "cy", "r", "x1", "y1", "x2", "y2", "points", "transform",
        "fill", "fill-opacity", "fill-rule", "stroke", "stroke-width", "stroke-opacity", "stroke-linecap",
        "stroke-linejoin", "stroke-dasharray", "opacity", "display", "clip-path", "clipPathUnits", "filter",
        "dx", "dy", "stdDeviation", "flood-color", "flood-opacity",
    )

    private val URL_REF = Regex("^url\\(#[A-Za-z0-9_-]{1,64}\\)$")
    private val LONG_DECIMAL = Regex("-?\\d*\\.\\d{3,}")

    /**
     * [el] with only the allowed elements and attributes: no script, no links out of the file,
     * no style or class. A url() value may only point at an id in the same file. Numbers with
     * more than two decimals are rounded to two, as μx stores them. Null when [el] itself is
     * not allowed.
     */
    fun clean(el: SvgEl): SvgEl? {
        if (el.name !in ELEMENTS) return null
        val attrs = LinkedHashMap<String, String>()
        for ((k, v) in el.attrs) {
            if (k !in ATTRIBUTES) continue
            if (v.lowercase(Locale.ROOT).contains("javascript:")) continue
            if (v.contains("url(") && !URL_REF.matches(v.trim())) continue
            attrs[k] = if (k == "id" || k == "aria-label") v else roundNumbers(v)
        }
        val keepText = el.name == "title" || el.name == "desc"
        return SvgEl(el.name, attrs, el.children.mapNotNull { clean(it) }, if (keepText) el.text else "")
    }

    /** Every number in [value] with three or more decimals, rounded to two. */
    fun roundNumbers(value: String): String =
        LONG_DECIMAL.replace(value) { m -> m.value.toDoubleOrNull()?.let { num2(it) } ?: m.value }

    /** The tree with any id that nothing refers to taken out, as μx's dropIdle does. */
    fun dropIdleIds(nodes: List<SvgEl>): List<SvgEl> {
        val used = mutableSetOf<String>()
        fun collect(el: SvgEl) {
            for (v in el.attrs.values) Regex("url\\(#([A-Za-z0-9_-]+)\\)").findAll(v).forEach { used += it.groupValues[1] }
            el.children.forEach(::collect)
        }
        nodes.forEach(::collect)
        fun drop(el: SvgEl): SvgEl {
            val id = el.attrs["id"]
            val base = if (id != null && id !in used) el.with("id", null) else el
            return base.copy(children = base.children.map(::drop))
        }
        return nodes.map(::drop)
    }
}

object Svg {

    /** Reads SVG or XML text into its top elements. Comments, the XML declaration and a DOCTYPE are skipped. Throws on text it cannot read. */
    fun parse(text: String): List<SvgEl> = Reader(text).document()

    /** The background's stored text (elements with no svg around them) as elements. Unreadable text gives none. */
    fun parseFragment(text: String): List<SvgEl> =
        if (text.isBlank()) emptyList() else runCatching { parse("<g>$text</g>").first().children }.getOrDefault(emptyList())

    /** Elements back to text. */
    fun write(nodes: List<SvgEl>): String = buildString { nodes.forEach { writeEl(this, it) } }

    private fun writeEl(sb: StringBuilder, el: SvgEl) {
        sb.append('<').append(el.name)
        for ((k, v) in el.attrs) sb.append(' ').append(k).append("=\"").append(escape(v)).append('"')
        if (el.children.isEmpty() && el.text.isEmpty()) {
            sb.append("/>")
            return
        }
        sb.append('>')
        if (el.text.isNotEmpty()) sb.append(escape(el.text))
        el.children.forEach { writeEl(sb, it) }
        sb.append("</").append(el.name).append('>')
    }

    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /**
     * An SVG file to background elements: only an svg root is accepted, it is cleaned by the
     * allow-list, and its drawing is scaled to fit the 64 grid and centred, as μx's import does.
     * Null when the file is not an SVG this can read or is larger than [maxBytes].
     */
    fun importFile(text: String, maxBytes: Int): List<SvgEl>? {
        if (text.toByteArray().size > maxBytes) return null
        val root = runCatching { parse(text) }.getOrNull()?.singleOrNull() ?: return null
        if (root.name != "svg") return null
        val clean = SvgAllow.clean(root) ?: return null
        val box = viewBox(root) ?: return null
        val (vx, vy, vw, vh) = box
        if (vw <= 0 || vh <= 0) return null
        val s = 64 / maxOf(vw, vh)
        val tx = (64 - vw * s) / 2 - vx * s
        val ty = (64 - vh * s) / 2 - vy * s
        val children = SvgAllow.dropIdleIds(clean.children)
        if (children.isEmpty()) return emptyList()
        val fits = same2(s, 1.0) && same2(tx, 0.0) && same2(ty, 0.0)
        return if (fits) children else listOf(SvgEl("g", mapOf("transform" to Affine(a = s, d = s, e = tx, f = ty).svg()), children))
    }

    private fun viewBox(root: SvgEl): List<Double>? {
        val vb = root.attr("viewBox")?.split(Regex("[\\s,]+"))?.filter { it.isNotEmpty() }?.mapNotNull { it.toDoubleOrNull() }
        if (vb != null && vb.size == 4) return vb
        val w = root.num("width", -1.0)
        val h = root.num("height", -1.0)
        return if (w > 0 && h > 0) listOf(0.0, 0.0, w, h) else listOf(0.0, 0.0, 64.0, 64.0)
    }

    private class Reader(private val s: String) {
        private var i = 0

        fun document(): List<SvgEl> {
            val out = mutableListOf<SvgEl>()
            while (true) {
                skipMisc()
                if (i >= s.length) break
                if (s[i] != '<') { i++; continue }
                out += element()
            }
            return out
        }

        // Whitespace, comments, <?...?>, <!DOCTYPE ...> (with an internal subset skipped whole).
        private fun skipMisc() {
            while (i < s.length) {
                when {
                    s[i].isWhitespace() -> i++
                    s.startsWith("<!--", i) -> i = end("-->", i + 4)
                    s.startsWith("<?", i) -> i = end("?>", i + 2)
                    s.startsWith("<!", i) && !s.startsWith("<![CDATA[", i) -> {
                        val bracket = s.indexOf('[', i)
                        val close = s.indexOf('>', i)
                        i = if (bracket in 0 until close) end("]>", bracket) else end(">", i)
                    }
                    else -> return
                }
            }
        }

        private fun end(marker: String, from: Int): Int {
            val k = s.indexOf(marker, from)
            require(k >= 0) { "unclosed $marker" }
            return k + marker.length
        }

        private fun name(): String {
            val start = i
            while (i < s.length && (s[i].isLetterOrDigit() || s[i] in ":_-.")) i++
            require(i > start) { "name expected at $start" }
            return s.substring(start, i)
        }

        private fun element(): SvgEl {
            require(s[i] == '<')
            i++
            val tag = name()
            val attrs = LinkedHashMap<String, String>()
            while (true) {
                while (i < s.length && s[i].isWhitespace()) i++
                require(i < s.length) { "unclosed <$tag" }
                if (s.startsWith("/>", i)) { i += 2; return SvgEl(tag, attrs) }
                if (s[i] == '>') { i++; break }
                val key = name()
                while (i < s.length && s[i].isWhitespace()) i++
                require(i < s.length && s[i] == '=') { "= expected after $key" }
                i++
                while (i < s.length && s[i].isWhitespace()) i++
                val quote = s[i]
                require(quote == '"' || quote == '\'') { "quote expected" }
                val close = s.indexOf(quote, i + 1)
                require(close > 0) { "unclosed value" }
                attrs[key] = decode(s.substring(i + 1, close))
                i = close + 1
            }
            val children = mutableListOf<SvgEl>()
            val text = StringBuilder()
            while (true) {
                require(i < s.length) { "unclosed <$tag>" }
                when {
                    s.startsWith("</", i) -> {
                        i += 2
                        val closing = name()
                        require(closing == tag) { "</$closing> does not close <$tag>" }
                        i = end(">", i)
                        return SvgEl(tag, attrs, children, text.toString().trim())
                    }
                    s.startsWith("<!--", i) -> i = end("-->", i + 4)
                    s.startsWith("<![CDATA[", i) -> {
                        val k = end("]]>", i + 9)
                        text.append(s, i + 9, k - 3)
                        i = k
                    }
                    s.startsWith("<?", i) -> i = end("?>", i + 2)
                    s[i] == '<' -> children += element()
                    else -> {
                        val k = s.indexOf('<', i).let { if (it < 0) s.length else it }
                        text.append(decode(s.substring(i, k)))
                        i = k
                    }
                }
            }
        }

        // Only the five XML entities and numeric ones. Any other entity is left as written.
        private fun decode(v: String): String {
            if (!v.contains('&')) return v
            return Regex("&(lt|gt|amp|quot|apos|#\\d+|#x[0-9a-fA-F]+);").replace(v) { m ->
                when (val e = m.groupValues[1]) {
                    "lt" -> "<"; "gt" -> ">"; "amp" -> "&"; "quot" -> "\""; "apos" -> "'"
                    else -> {
                        val code = if (e.startsWith("#x")) e.drop(2).toIntOrNull(16) else e.drop(1).toIntOrNull()
                        code?.takeIf { it in 1..0x10FFFF }?.let { String(Character.toChars(it)) } ?: ""
                    }
                }
            }
        }
    }
}

/** One outline of the background, ready to draw: colours are "#RRGGBB" or null for none. */
data class SvgShape(
    val segs: List<Seg>,
    val fill: String?,
    val fillOpacity: Double,
    val stroke: String?,
    val strokeOpacity: Double,
    val strokeWidth: Double,
    val cap: String,
    val join: String,
    val evenOdd: Boolean,
    /** Which top element of the background it comes from, for picking it on the stage. */
    val top: Int,
)

/** The styles an element passes to its children, as SVG inherits them. */
private data class Style(
    val fill: String? = "#000000",
    val fillOpacity: Double = 1.0,
    val stroke: String? = null,
    val strokeOpacity: Double = 1.0,
    val strokeWidth: Double = 1.0,
    val cap: String = "butt",
    val join: String = "miter",
    val evenOdd: Boolean = false,
    val opacity: Double = 1.0,
    val m: Affine = Affine.IDENTITY,
)

object SvgRender {

    /** The background elements as outlines to draw, in drawing order. */
    fun shapes(nodes: List<SvgEl>): List<SvgShape> {
        val out = mutableListOf<SvgShape>()
        nodes.forEachIndexed { index, el -> walk(el, Style(), index, out) }
        return out
    }

    /** One element's outline in its own coordinates (no transform), or empty when it is not a shape. */
    fun outline(el: SvgEl): List<Seg> = when (el.name) {
        "path" -> PathData.parse(el.attr("d") ?: "")
        "rect" -> rectSegs(el.num("x"), el.num("y"), el.num("width"), el.num("height"), el.num("rx"), el.num("ry"))
        "circle" -> ellipseSegs(el.num("cx"), el.num("cy"), el.num("r"), el.num("r"))
        "ellipse" -> ellipseSegs(el.num("cx"), el.num("cy"), el.num("rx"), el.num("ry"))
        "line" -> listOf(Seg.MoveTo(Pt(el.num("x1"), el.num("y1"))), Seg.LineTo(Pt(el.num("x2"), el.num("y2"))))
        "polygon" -> polySegs(parsePoints(el.attr("points") ?: ""), true)
        "polyline" -> polySegs(parsePoints(el.attr("points") ?: ""), false)
        else -> emptyList()
    }

    /** The box around an element as drawn, transforms and half its line width included. */
    fun bounds(el: SvgEl): Box? {
        val shapes = shapes(listOf(el))
        var box: Box? = null
        for (s in shapes) {
            val pad = if (s.stroke != null) s.strokeWidth / 2 else 0.0
            val b = bounds(s.segs, pad) ?: continue
            box = box?.union(b) ?: b
        }
        return box
    }

    private fun walk(el: SvgEl, parent: Style, top: Int, out: MutableList<SvgShape>) {
        if (el.name in setOf("defs", "clipPath", "filter", "title", "desc", "feDropShadow")) return
        if (el.attr("display")?.trim() == "none") return
        val m = parent.m * parseTransform(el.attr("transform"))
        val style = parent.copy(
            fill = el.attr("fill")?.let { colour(it) } ?: parent.fill,
            fillOpacity = el.attr("fill-opacity")?.toDoubleOrNull() ?: parent.fillOpacity,
            stroke = el.attr("stroke")?.let { colour(it) } ?: parent.stroke,
            strokeOpacity = el.attr("stroke-opacity")?.toDoubleOrNull() ?: parent.strokeOpacity,
            strokeWidth = el.attr("stroke-width")?.toDoubleOrNull() ?: parent.strokeWidth,
            cap = el.attr("stroke-linecap") ?: parent.cap,
            join = el.attr("stroke-linejoin") ?: parent.join,
            evenOdd = el.attr("fill-rule")?.let { it.trim() == "evenodd" } ?: parent.evenOdd,
            opacity = parent.opacity * (el.attr("opacity")?.toDoubleOrNull() ?: 1.0),
            m = m,
        )
        // A missing fill or stroke inherits; "none" is stored as the empty string and means none.
        val fill = style.fill?.takeIf { it.isNotEmpty() }
        val stroke = style.stroke?.takeIf { it.isNotEmpty() }
        if (el.name == "svg" || el.name == "g") {
            el.children.forEach { walk(it, style, top, out) }
            return
        }
        val segs = outline(el)
        if (segs.isEmpty()) return
        val lineOnly = el.name == "line" || el.name == "polyline"
        out += SvgShape(
            segs = segs.transformed(m),
            fill = if (lineOnly) null else fill,
            fillOpacity = (style.fillOpacity * style.opacity).coerceIn(0.0, 1.0),
            stroke = stroke,
            strokeOpacity = (style.strokeOpacity * style.opacity).coerceIn(0.0, 1.0),
            strokeWidth = style.strokeWidth * m.scale,
            cap = style.cap,
            join = style.join,
            evenOdd = style.evenOdd,
            top = top,
        )
    }

    /**
     * An SVG colour as "#RRGGBB", or "" for none. A reference to a gradient or pattern draws as
     * none here, since the allow-list keeps none of those. A name the editor does not know
     * draws black, as SVG's default fill does.
     */
    fun colour(value: String): String {
        val v = value.trim().lowercase(Locale.ROOT)
        return when {
            v == "none" || v == "transparent" || v.startsWith("url(") -> ""
            v.matches(Regex("#[0-9a-f]{6}")) -> v.uppercase(Locale.ROOT)
            v.matches(Regex("#[0-9a-f]{3}")) -> "#" + v.drop(1).map { "$it$it" }.joinToString("").uppercase(Locale.ROOT)
            v == "white" -> "#FFFFFF"
            else -> "#000000"
        }
    }
}
