package com.calisthenics.ai.ui.components.anatomy

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.calisthenics.ai.domain.model.BodyView
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.InputStream
import java.io.StringReader
import java.util.concurrent.ConcurrentHashMap
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class SvgPoint(
    val x: Float,
    val y: Float
)

data class ParsedSvgPath(
    val id: String,
    val d: String,
    val path: Path,
    val bounds: Rect,
    val polygons: List<List<SvgPoint>>
)

data class ParsedMuscleShape(
    val muscle: CanonicalMuscleId,
    val elementIds: List<String>,
    val paths: List<ParsedSvgPath>,
    val combinedBounds: Rect
)

data class ParsedAnatomySvg(
    val viewBoxMinX: Float = 0f,
    val viewBoxMinY: Float = 0f,
    val viewBoxWidth: Float = DefaultAnatomyPaths.VIEW_BOX_WIDTH,
    val viewBoxHeight: Float = DefaultAnatomyPaths.VIEW_BOX_HEIGHT,
    val bodyOutline: ParsedSvgPath? = null,
    val anatomicalGuides: ParsedSvgPath? = null,
    val muscles: Map<CanonicalMuscleId, ParsedMuscleShape> = emptyMap()
)

sealed interface AnatomySvgLoadState {
    data object Loading : AnatomySvgLoadState
    data class Loaded(
        val svg: ParsedAnatomySvg,
        val isFallback: Boolean = false,
        val fallbackReason: String? = null
    ) : AnatomySvgLoadState

    data class Error(
        val message: String,
        val fallbackSvg: ParsedAnatomySvg
    ) : AnatomySvgLoadState
}

class AnatomySvgParseException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

/**
 * Parses anterior/posterior SVG anatomy assets into cached Compose [Path] geometry,
 * pure-Kotlin bounding rects, and flattened hit-test polygons.
 */
object AnatomySvgParser {
    const val FRONT_ASSET_PATH = "anatomy/anatomy_front.svg"
    const val BACK_ASSET_PATH = "anatomy/anatomy_back.svg"

    private val defaultCache = ConcurrentHashMap<BodyView, ParsedAnatomySvg>()
    private val assetCache = ConcurrentHashMap<BodyView, AnatomySvgLoadState.Loaded>()
    private val stringCache = ConcurrentHashMap<String, ParsedAnatomySvg>()

    fun assetPathFor(view: BodyView): String = when (view) {
        BodyView.FRONT -> FRONT_ASSET_PATH
        BodyView.BACK -> BACK_ASSET_PATH
    }

    fun parseDefault(view: BodyView): ParsedAnatomySvg =
        defaultCache.getOrPut(view) {
            parseSvgString(DefaultAnatomyPaths.svgFor(view))
        }

    fun parseSvgStream(inputStream: InputStream): ParsedAnatomySvg {
        val xml = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseSvgString(xml)
    }

    fun parseSvgString(svgXml: String): ParsedAnatomySvg {
        val trimmed = svgXml.trim()
        if (trimmed.isEmpty()) {
            throw AnatomySvgParseException("SVG XML content is empty.")
        }

        stringCache[trimmed]?.let { return it }

        val document = try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                runCatching { setExpandEntityReferences(false) }
            }
            factory.newDocumentBuilder().parse(InputSource(StringReader(trimmed)))
        } catch (e: Exception) {
            throw AnatomySvgParseException("Failed to parse SVG XML: ${e.message}", e)
        }

        val root = document.documentElement
            ?: throw AnatomySvgParseException("Missing XML root element.")
        if (!root.tagName.equals("svg", ignoreCase = true) &&
            !root.tagName.endsWith(":svg", ignoreCase = true)
        ) {
            throw AnatomySvgParseException("Expected <svg> root element, found <${root.tagName}>.")
        }

        val (vbX, vbY, vbW, vbH) = parseViewBox(root.getAttribute("viewBox"))

        var bodyOutline: ParsedSvgPath? = null
        var anatomicalGuides: ParsedSvgPath? = null
        val musclePathAccumulator = linkedMapOf<CanonicalMuscleId, MutableList<ParsedSvgPath>>()

        val pathNodes = document.getElementsByTagName("path")
        for (index in 0 until pathNodes.length) {
            val element = pathNodes.item(index) as? Element ?: continue
            val d = element.getAttribute("d")?.trim().orEmpty()
            if (d.isEmpty()) continue

            val id = element.getAttribute("id")?.trim().orEmpty()
            val dataMuscleId = element.getAttribute("data-muscle-id")?.trim().orEmpty()

            val parsedPath = parsePathElement(id = id, d = d) ?: continue

            when {
                id.equals("body_outline", ignoreCase = true) ||
                    id.equals("outline", ignoreCase = true) -> {
                    bodyOutline = parsedPath
                }
                id.equals("anatomical_guides", ignoreCase = true) ||
                    id.equals("guides", ignoreCase = true) -> {
                    anatomicalGuides = parsedPath
                }
                else -> {
                    val canonicalMuscle = CanonicalMuscleId.fromId(dataMuscleId)
                        ?: CanonicalMuscleId.fromSvgElementId(id)
                    if (canonicalMuscle != null) {
                        musclePathAccumulator
                            .getOrPut(canonicalMuscle) { mutableListOf() }
                            .add(parsedPath)
                    }
                }
            }
        }

        val muscles = musclePathAccumulator.mapValues { (muscle, paths) ->
            ParsedMuscleShape(
                muscle = muscle,
                elementIds = paths.map { it.id },
                paths = paths,
                combinedBounds = combineBounds(paths.map { it.bounds })
            )
        }

        val parsed = ParsedAnatomySvg(
            viewBoxMinX = vbX,
            viewBoxMinY = vbY,
            viewBoxWidth = vbW,
            viewBoxHeight = vbH,
            bodyOutline = bodyOutline,
            anatomicalGuides = anatomicalGuides,
            muscles = muscles
        )

        if (stringCache.size >= 16) {
            stringCache.clear()
        }
        stringCache[trimmed] = parsed
        return parsed
    }

    fun parseSvgStringOrFallback(
        svgXml: String?,
        fallbackView: BodyView,
        exposeErrorOnFailure: Boolean = false
    ): AnatomySvgLoadState {
        val fallback = parseDefault(fallbackView)
        if (svgXml.isNullOrBlank()) {
            val reason = "SVG content is blank; using built-in anatomy paths."
            return if (exposeErrorOnFailure) {
                AnatomySvgLoadState.Error(reason, fallback)
            } else {
                AnatomySvgLoadState.Loaded(fallback, isFallback = true, fallbackReason = reason)
            }
        }

        return try {
            val parsed = parseSvgString(svgXml)
            if (parsed.muscles.isEmpty()) {
                val reason = "No canonical muscles found in SVG; using built-in anatomy paths."
                if (exposeErrorOnFailure) {
                    AnatomySvgLoadState.Error(reason, fallback)
                } else {
                    AnatomySvgLoadState.Loaded(fallback, isFallback = true, fallbackReason = reason)
                }
            } else {
                AnatomySvgLoadState.Loaded(parsed, isFallback = false)
            }
        } catch (t: Throwable) {
            val reason = t.message ?: "Malformed SVG XML"
            if (exposeErrorOnFailure) {
                AnatomySvgLoadState.Error(reason, fallback)
            } else {
                AnatomySvgLoadState.Loaded(fallback, isFallback = true, fallbackReason = reason)
            }
        }
    }

    /**
     * Loads the anatomy SVG for [view] from Android assets (`anatomy/anatomy_front.svg` /
     * `anatomy/anatomy_back.svg`), falling back gracefully to [DefaultAnatomyPaths] on missing
     * assets or parse errors without ever crashing.
     */
    fun loadFromAssets(
        context: Context,
        view: BodyView,
        exposeErrorOnFailure: Boolean = false
    ): AnatomySvgLoadState {
        if (!exposeErrorOnFailure) {
            assetCache[view]?.let { return it }
        }

        val fallback = parseDefault(view)
        return try {
            val assetPath = assetPathFor(view)
            val parsed = context.assets.open(assetPath).use { stream ->
                parseSvgStream(stream)
            }
            if (parsed.muscles.isEmpty()) {
                val reason = "Asset $assetPath contained no canonical muscle paths."
                if (exposeErrorOnFailure) {
                    AnatomySvgLoadState.Error(reason, fallback)
                } else {
                    AnatomySvgLoadState.Loaded(fallback, isFallback = true, fallbackReason = reason)
                        .also { assetCache[view] = it }
                }
            } else {
                AnatomySvgLoadState.Loaded(parsed, isFallback = false)
                    .also { assetCache[view] = it }
            }
        } catch (t: Throwable) {
            val reason = t.message ?: "Unable to load anatomy asset for ${view.name}"
            if (exposeErrorOnFailure) {
                AnatomySvgLoadState.Error(reason, fallback)
            } else {
                AnatomySvgLoadState.Loaded(fallback, isFallback = true, fallbackReason = reason)
                    .also { assetCache[view] = it }
            }
        }
    }

    internal fun clearCacheForTesting() {
        defaultCache.clear()
        assetCache.clear()
        stringCache.clear()
    }

    private fun parseViewBox(rawViewBox: String?): FloatArray {
        val parts = rawViewBox
            ?.trim()
            ?.split(Regex("[\\s,]+"))
            ?.mapNotNull { it.toFloatOrNull() }
        if (parts != null && parts.size == 4 && parts[2] > 0f && parts[3] > 0f) {
            return floatArrayOf(parts[0], parts[1], parts[2], parts[3])
        }
        return floatArrayOf(0f, 0f, DefaultAnatomyPaths.VIEW_BOX_WIDTH, DefaultAnatomyPaths.VIEW_BOX_HEIGHT)
    }

    private fun parsePathElement(id: String, d: String): ParsedSvgPath? {
        val pathParser = try {
            PathParser().parsePathString(d)
        } catch (_: Throwable) {
            return null
        }

        val nodes = pathParser.toNodes()
        if (nodes.isEmpty()) return null

        val composePath = runCatching { pathParser.toPath() }.getOrElse { Path() }
        val polygons = flattenPathNodes(nodes)
        val bounds = computeBounds(polygons, composePath)

        return ParsedSvgPath(
            id = id,
            d = d,
            path = composePath,
            bounds = bounds,
            polygons = polygons
        )
    }

    private fun computeBounds(polygons: List<List<SvgPoint>>, fallbackPath: Path): Rect {
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var hasPoint = false

        for (poly in polygons) {
            for (pt in poly) {
                hasPoint = true
                if (pt.x < minX) minX = pt.x
                if (pt.y < minY) minY = pt.y
                if (pt.x > maxX) maxX = pt.x
                if (pt.y > maxY) maxY = pt.y
            }
        }

        if (hasPoint) {
            return Rect(minX, minY, maxX, maxY)
        }

        return runCatching { fallbackPath.getBounds() }.getOrElse { Rect.Zero }
    }

    private fun combineBounds(rects: List<Rect>): Rect {
        if (rects.isEmpty()) return Rect.Zero
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        for (rect in rects) {
            left = min(left, rect.left)
            top = min(top, rect.top)
            right = max(right, rect.right)
            bottom = max(bottom, rect.bottom)
        }
        return if (left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite()) {
            Rect(left, top, right, bottom)
        } else {
            Rect.Zero
        }
    }

    internal fun flattenPathNodes(nodes: List<PathNode>): List<List<SvgPoint>> {
        val polygons = mutableListOf<List<SvgPoint>>()
        var currentPoly = mutableListOf<SvgPoint>()

        var curX = 0f
        var curY = 0f
        var startX = 0f
        var startY = 0f
        var lastCubicCtrlX = 0f
        var lastCubicCtrlY = 0f
        var lastQuadCtrlX = 0f
        var lastQuadCtrlY = 0f
        var prevNodeWasCubic = false
        var prevNodeWasQuad = false

        fun startNewSubpath(x: Float, y: Float) {
            if (currentPoly.size >= 2) {
                polygons += currentPoly
            }
            currentPoly = mutableListOf(SvgPoint(x, y))
            curX = x
            curY = y
            startX = x
            startY = y
        }

        fun appendCubic(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val steps = 10
            val p0x = curX
            val p0y = curY
            for (step in 1..steps) {
                val t = step / steps.toFloat()
                val inv = 1f - t
                val inv2 = inv * inv
                val t2 = t * t
                val px = inv2 * inv * p0x +
                    3f * inv2 * t * x1 +
                    3f * inv * t2 * x2 +
                    t2 * t * x3
                val py = inv2 * inv * p0y +
                    3f * inv2 * t * y1 +
                    3f * inv * t2 * y2 +
                    t2 * t * y3
                currentPoly += SvgPoint(px, py)
            }
            curX = x3
            curY = y3
            lastCubicCtrlX = x2
            lastCubicCtrlY = y2
        }

        fun appendQuad(x1: Float, y1: Float, x2: Float, y2: Float) {
            val steps = 8
            val p0x = curX
            val p0y = curY
            for (step in 1..steps) {
                val t = step / steps.toFloat()
                val inv = 1f - t
                val px = inv * inv * p0x + 2f * inv * t * x1 + t * t * x2
                val py = inv * inv * p0y + 2f * inv * t * y1 + t * t * y2
                currentPoly += SvgPoint(px, py)
            }
            curX = x2
            curY = y2
            lastQuadCtrlX = x1
            lastQuadCtrlY = y1
        }

        for (node in nodes) {
            when (node) {
                is PathNode.MoveTo -> {
                    startNewSubpath(node.x, node.y)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.RelativeMoveTo -> {
                    startNewSubpath(curX + node.dx, curY + node.dy)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.LineTo -> {
                    curX = node.x
                    curY = node.y
                    currentPoly += SvgPoint(curX, curY)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.RelativeLineTo -> {
                    curX += node.dx
                    curY += node.dy
                    currentPoly += SvgPoint(curX, curY)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.HorizontalTo -> {
                    curX = node.x
                    currentPoly += SvgPoint(curX, curY)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.RelativeHorizontalTo -> {
                    curX += node.dx
                    currentPoly += SvgPoint(curX, curY)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.VerticalTo -> {
                    curY = node.y
                    currentPoly += SvgPoint(curX, curY)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.RelativeVerticalTo -> {
                    curY += node.dy
                    currentPoly += SvgPoint(curX, curY)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.CurveTo -> {
                    appendCubic(node.x1, node.y1, node.x2, node.y2, node.x3, node.y3)
                    prevNodeWasCubic = true
                    prevNodeWasQuad = false
                }
                is PathNode.RelativeCurveTo -> {
                    appendCubic(
                        curX + node.dx1,
                        curY + node.dy1,
                        curX + node.dx2,
                        curY + node.dy2,
                        curX + node.dx3,
                        curY + node.dy3
                    )
                    prevNodeWasCubic = true
                    prevNodeWasQuad = false
                }
                is PathNode.ReflectiveCurveTo -> {
                    val c1x = if (prevNodeWasCubic) 2f * curX - lastCubicCtrlX else curX
                    val c1y = if (prevNodeWasCubic) 2f * curY - lastCubicCtrlY else curY
                    appendCubic(c1x, c1y, node.x1, node.y1, node.x2, node.y2)
                    prevNodeWasCubic = true
                    prevNodeWasQuad = false
                }
                is PathNode.RelativeReflectiveCurveTo -> {
                    val c1x = if (prevNodeWasCubic) 2f * curX - lastCubicCtrlX else curX
                    val c1y = if (prevNodeWasCubic) 2f * curY - lastCubicCtrlY else curY
                    appendCubic(c1x, c1y, curX + node.dx1, curY + node.dy1, curX + node.dx2, curY + node.dy2)
                    prevNodeWasCubic = true
                    prevNodeWasQuad = false
                }
                is PathNode.QuadTo -> {
                    appendQuad(node.x1, node.y1, node.x2, node.y2)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = true
                }
                is PathNode.RelativeQuadTo -> {
                    appendQuad(curX + node.dx1, curY + node.dy1, curX + node.dx2, curY + node.dy2)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = true
                }
                is PathNode.ReflectiveQuadTo -> {
                    val c1x = if (prevNodeWasQuad) 2f * curX - lastQuadCtrlX else curX
                    val c1y = if (prevNodeWasQuad) 2f * curY - lastQuadCtrlY else curY
                    appendQuad(c1x, c1y, node.x, node.y)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = true
                }
                is PathNode.RelativeReflectiveQuadTo -> {
                    val c1x = if (prevNodeWasQuad) 2f * curX - lastQuadCtrlX else curX
                    val c1y = if (prevNodeWasQuad) 2f * curY - lastQuadCtrlY else curY
                    appendQuad(c1x, c1y, curX + node.dx, curY + node.dy)
                    prevNodeWasCubic = false
                    prevNodeWasQuad = true
                }
                is PathNode.ArcTo -> {
                    appendArc(
                        currentPoly = currentPoly,
                        x0 = curX,
                        y0 = curY,
                        rx = node.horizontalEllipseRadius,
                        ry = node.verticalEllipseRadius,
                        theta = node.theta,
                        isMoreThanHalf = node.isMoreThanHalf,
                        isPositiveArc = node.isPositiveArc,
                        x = node.arcStartX,
                        y = node.arcStartY
                    )
                    curX = node.arcStartX
                    curY = node.arcStartY
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                is PathNode.RelativeArcTo -> {
                    val targetX = curX + node.arcStartDx
                    val targetY = curY + node.arcStartDy
                    appendArc(
                        currentPoly = currentPoly,
                        x0 = curX,
                        y0 = curY,
                        rx = node.horizontalEllipseRadius,
                        ry = node.verticalEllipseRadius,
                        theta = node.theta,
                        isMoreThanHalf = node.isMoreThanHalf,
                        isPositiveArc = node.isPositiveArc,
                        x = targetX,
                        y = targetY
                    )
                    curX = targetX
                    curY = targetY
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
                PathNode.Close -> {
                    if (currentPoly.isNotEmpty()) {
                        curX = startX
                        curY = startY
                        if (currentPoly.size >= 2) {
                            polygons += currentPoly
                        }
                        currentPoly = mutableListOf(SvgPoint(startX, startY))
                    }
                    prevNodeWasCubic = false
                    prevNodeWasQuad = false
                }
            }
        }

        if (currentPoly.size >= 2) {
            polygons += currentPoly
        }
        return polygons
    }

    private fun appendArc(
        currentPoly: MutableList<SvgPoint>,
        x0: Float,
        y0: Float,
        rx: Float,
        ry: Float,
        theta: Float,
        isMoreThanHalf: Boolean,
        isPositiveArc: Boolean,
        x: Float,
        y: Float
    ) {
        if ((x0 == x && y0 == y) || rx == 0f || ry == 0f) {
            currentPoly += SvgPoint(x, y)
            return
        }

        val thetaRad = Math.toRadians(theta.toDouble())
        val cosTheta = cos(thetaRad)
        val sinTheta = sin(thetaRad)
        val dx2 = (x0 - x) / 2.0
        val dy2 = (y0 - y) / 2.0
        val x1p = cosTheta * dx2 + sinTheta * dy2
        val y1p = -sinTheta * dx2 + cosTheta * dy2

        var rxx = abs(rx.toDouble())
        var ryy = abs(ry.toDouble())
        val lambda = (x1p * x1p) / (rxx * rxx) + (y1p * y1p) / (ryy * ryy)
        if (lambda > 1.0) {
            val scale = sqrt(lambda)
            rxx *= scale
            ryy *= scale
        }

        val rx2 = rxx * rxx
        val ry2 = ryy * ryy
        val x1p2 = x1p * x1p
        val y1p2 = y1p * y1p
        val denom = rx2 * y1p2 + ry2 * x1p2
        if (denom <= 1e-12) {
            currentPoly += SvgPoint(x, y)
            return
        }

        val sign = if (isMoreThanHalf == isPositiveArc) -1.0 else 1.0
        val num = max(0.0, rx2 * ry2 - denom)
        val factor = sign * sqrt(num / denom)
        val cxp = factor * (rxx * y1p / ryy)
        val cyp = factor * -(ryy * x1p / rxx)

        val cx = cosTheta * cxp - sinTheta * cyp + (x0 + x) / 2.0
        val cy = sinTheta * cxp + cosTheta * cyp + (y0 + y) / 2.0

        fun vectorAngle(ux: Double, uy: Double, vx: Double, vy: Double): Double {
            val dot = ux * vx + uy * vy
            val len = sqrt(ux * ux + uy * uy) * sqrt(vx * vx + vy * vy)
            if (len <= 1e-12) return 0.0
            val cosVal = (dot / len).coerceIn(-1.0, 1.0)
            val ang = acos(cosVal)
            return if (ux * vy - uy * vx < 0.0) -ang else ang
        }

        val ux = (x1p - cxp) / rxx
        val uy = (y1p - cyp) / ryy
        val vx = (-x1p - cxp) / rxx
        val vy = (-y1p - cyp) / ryy

        val startAngle = vectorAngle(1.0, 0.0, ux, uy)
        var deltaAngle = vectorAngle(ux, uy, vx, vy)
        if (!isPositiveArc && deltaAngle > 0.0) {
            deltaAngle -= 2.0 * Math.PI
        } else if (isPositiveArc && deltaAngle < 0.0) {
            deltaAngle += 2.0 * Math.PI
        }

        val steps = 10
        for (i in 1..steps) {
            val ang = startAngle + deltaAngle * (i / steps.toDouble())
            val px = cx + cosTheta * rxx * cos(ang) - sinTheta * ryy * sin(ang)
            val py = cy + sinTheta * rxx * cos(ang) + cosTheta * ryy * sin(ang)
            currentPoly += SvgPoint(px.toFloat(), py.toFloat())
        }
    }
}

@Composable
fun rememberAnatomySvg(
    bodyView: BodyView,
    exposeErrorOnFailure: Boolean = false
): State<AnatomySvgLoadState> {
    val isInspection = LocalInspectionMode.current
    val context = LocalContext.current

    if (isInspection) {
        return remember(bodyView) {
            androidx.compose.runtime.mutableStateOf(
                AnatomySvgLoadState.Loaded(
                    svg = AnatomySvgParser.parseDefault(bodyView),
                    isFallback = true
                )
            )
        }
    }

    return produceState<AnatomySvgLoadState>(
        initialValue = AnatomySvgLoadState.Loading,
        key1 = context,
        key2 = bodyView,
        key3 = exposeErrorOnFailure
    ) {
        value = withContext(Dispatchers.IO) {
            AnatomySvgParser.loadFromAssets(
                context = context,
                view = bodyView,
                exposeErrorOnFailure = exposeErrorOnFailure
            )
        }
    }
}
