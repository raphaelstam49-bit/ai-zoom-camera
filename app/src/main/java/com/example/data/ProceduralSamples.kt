package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface

enum class SampleType(val displayName: String, val category: String) {
    LUNAR_CRATER("Lunar Crater Explorer", "Astronomy"),
    EAGLE_EYE("Majestic Eagle Eye", "Macro Wildlife"),
    ANCIENT_SCROLL("Ancient Scroll of Runes", "Historical Archive"),
    COSMIC_NEBULA("Viper Nebula Core", "Deep Space"),
    CAMERA_CAPTURE("Live Camera / Gallery", "Custom Photo")
}

object ProceduralSamples {

    fun generateSample(type: SampleType): Bitmap {
        val size = 2048
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (type) {
            SampleType.LUNAR_CRATER -> drawLunarCrater(canvas, paint, size)
            SampleType.EAGLE_EYE -> drawEagleEye(canvas, paint, size)
            SampleType.ANCIENT_SCROLL -> drawAncientScroll(canvas, paint, size)
            SampleType.COSMIC_NEBULA -> drawCosmicNebula(canvas, paint, size)
            SampleType.CAMERA_CAPTURE -> drawCameraPlaceholder(canvas, paint, size)
        }

        return bitmap
    }

    private fun drawLunarCrater(canvas: Canvas, paint: Paint, size: Int) {
        val fSize = size.toFloat()
        
        // 1. Deep Space Background
        canvas.drawColor(Color.parseColor("#060608"))

        // Add stars to deep space
        paint.color = Color.WHITE
        val random = java.util.Random(12345)
        for (i in 0..150) {
            val sx = random.nextFloat() * fSize
            val sy = random.nextFloat() * fSize
            val r = random.nextFloat() * 1.5f + 0.5f
            paint.alpha = random.nextInt(150) + 100
            canvas.drawCircle(sx, sy, r, paint)
        }
        paint.alpha = 255

        // 2. Main Moon Body Surface
        paint.color = Color.parseColor("#1B1C22")
        canvas.drawCircle(fSize / 2, fSize / 2, fSize * 0.45f, paint)

        // Draw craters on moon surface
        val craterPositions = listOf(
            Pair(600f, 600f) to 180f,
            Pair(1400f, 700f) to 140f,
            Pair(800f, 1300f) to 250f,
            Pair(1024f, 1024f) to 380f,  // Main center crater
            Pair(500f, 1400f) to 100f,
            Pair(1500f, 1300f) to 120f
        )

        for ((pos, r) in craterPositions) {
            val (cx, cy) = pos
            // Rim shadow gradient
            val grad = RadialGradient(
                cx - r * 0.2f, cy - r * 0.2f, r,
                intArrayOf(Color.parseColor("#383944"), Color.parseColor("#131418")),
                floatArrayOf(0.1f, 1.0f),
                Shader.TileMode.CLAMP
            )
            paint.shader = grad
            canvas.drawCircle(cx, cy, r, paint)
            paint.shader = null

            // Inner crater floor shadow (black depth)
            paint.color = Color.parseColor("#090A0C")
            canvas.drawCircle(cx + r * 0.15f, cy + r * 0.15f, r * 0.85f, paint)

            // Inner rim highlights
            paint.color = Color.parseColor("#535565")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = r * 0.05f
            canvas.drawCircle(cx, cy, r, paint)
            paint.style = Paint.Style.FILL
            paint.strokeWidth = 0f
        }

        // Draw lunar surface texturing (boulders, ridges)
        paint.color = Color.parseColor("#18191E")
        for (i in 0..400) {
            val bx = random.nextFloat() * fSize
            val by = random.nextFloat() * fSize
            val br = random.nextFloat() * 8f + 2f
            if (Math.hypot((bx - fSize / 2).toDouble(), (by - fSize / 2).toDouble()) < fSize * 0.43f) {
                canvas.drawCircle(bx, by, br, paint)
            }
        }

        // --- THE 100X ZOOM EASTER EGG IN CENTER CRATER ---
        // Center Crater is at (1024, 1024) with radius 380f.
        // We embed a detailed Apollo Lunar Lander at bottom right sector inside the center crater: (1150, 1180)
        val ex = 1130f
        val ey = 1130f

        // Let's add a small flat rectangular landing pad / dust clearing
        paint.color = Color.parseColor("#1C1E24")
        canvas.drawCircle(ex, ey, 24f, paint)

        // Outer dust ripples (micrometeorite patterns)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.5f
        paint.color = Color.parseColor("#3A3E4B")
        canvas.drawCircle(ex, ey, 20f, paint)
        canvas.drawCircle(ex, ey, 15f, paint)
        canvas.drawCircle(ex, ey, 90f, paint) // high radius ripple

        // Draw Landing Lander Legs in gold color (Yellow/Orange)
        paint.style = Paint.Style.FILL
        paint.strokeWidth = 0f
        paint.color = Color.parseColor("#B36200") // dark orange metal
        
        // Footpads (Tiny Circles)
        val footpadRadius = 1.2f
        canvas.drawCircle(ex - 8f, ey - 8f, footpadRadius, paint)
        canvas.drawCircle(ex + 8f, ey - 8f, footpadRadius, paint)
        canvas.drawCircle(ex - 8f, ey + 8f, footpadRadius, paint)
        canvas.drawCircle(ex + 8f, ey + 8f, footpadRadius, paint)

        // Golden lander foil octagon core (the descent stage)
        paint.color = Color.parseColor("#D4AF37") // Gold!
        val path = Path().apply {
            moveTo(ex - 4f, ey - 6f)
            lineTo(ex + 4f, ey - 6f)
            lineTo(ex + 6f, ey - 4f)
            lineTo(ex + 6f, ey + 4f)
            lineTo(ex + 4f, ey + 6f)
            lineTo(ex - 4f, ey + 6f)
            lineTo(ex - 6f, ey + 4f)
            lineTo(ex - 6f, ey - 4f)
            close()
        }
        canvas.drawPath(path, paint)

        // Silver Ascent Stage (tiny silver polygon on top)
        paint.color = Color.parseColor("#CCCCCC")
        canvas.drawCircle(ex, ey, 3.2f, paint)
        paint.color = Color.parseColor("#E5E5E5")
        canvas.drawRect(ex - 1.5f, ey - 1.5f, ex + 1.5f, ey + 1.5f, paint)

        // Draw the American Flag (Ultra-microscopic vector)
        val fx = ex + 15f
        val fy = ey + 1f
        paint.color = Color.WHITE
        paint.strokeWidth = 0.4f
        canvas.drawLine(fx, fy, fx, fy + 7f, paint) // flag pole
        paint.strokeWidth = 0f
        
        // Red and Blue flag colors
        paint.color = Color.parseColor("#C41E3A") // Red
        canvas.drawRect(fx, fy, fx + 3.5f, fy + 2.5f, paint)
        paint.color = Color.WHITE
        canvas.drawRect(fx, fy + 0.8f, fx + 3.5f, fy + 1.6f, paint)
        paint.color = Color.parseColor("#0F4C81") // Blue canton
        canvas.drawRect(fx, fy, fx + 1.5f, fy + 1.2f, paint)

        // Astronaut footprint trail leading to flag!
        paint.color = Color.parseColor("#0F1012") // footprint prints (compressed dust)
        val prints = listOf(
            Pair(ex + 2f, ey + 4f),
            Pair(ex + 4f, ey + 6f),
            Pair(ex + 6f, ey + 5f),
            Pair(ex + 8f, ey + 4f),
            Pair(ex + 10f, ey + 3f),
            Pair(ex + 12f, ey + 2f)
        )
        for ((px, py) in prints) {
            // Tiny boot impressions
            canvas.drawRect(px - 0.4f, py - 0.7f, px + 0.4f, py + 0.7f, paint)
        }

        // MICRO TEXT ENGINE (Text is size 2.1f! Sub-pixel precision at normal viewing)
        paint.color = Color.WHITE
        paint.textSize = 1.3f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        canvas.drawText("APOLLO 11 LANDER", ex - 6f, ey - 8.5f, paint)
        
        paint.textSize = 0.9f
        paint.color = Color.parseColor("#8E91A1")
        canvas.drawText("SEA OF TRANQUILITY", ex - 5.5f, ey + 8.5f, paint)
        canvas.drawText("COORDS: 0.67N 23.47E", ex - 6.5f, ey + 10f, paint)
    }

    private fun drawEagleEye(canvas: Canvas, paint: Paint, size: Int) {
        val fSize = size.toFloat()
        val cx = fSize / 2f
        val cy = fSize / 2f

        // 1. Sleek Feathers Overlay (Dark Charcoal Background with soft texture)
        canvas.drawColor(Color.parseColor("#141518"))

        // Render soft white / cream head feathers curving down
        paint.color = Color.parseColor("#EAE7DF")
        val random = java.util.Random(42)
        for (i in 0..180) {
            val fx = random.nextFloat() * fSize * 0.7f
            val fy = random.nextFloat() * fSize
            val length = random.nextFloat() * 120f + 80f
            val stroke = random.nextFloat() * 6f + 2f
            paint.strokeWidth = stroke
            paint.color = Color.parseColor(if (random.nextBoolean()) "#E6E2D8" else "#FAF8F5")
            paint.alpha = random.nextInt(100) + 50
            canvas.drawLine(fx, fy, fx + length, fy + length * 0.3f, paint)
        }
        paint.alpha = 255
        paint.strokeWidth = 0f

        // 2. Eagle Beak Ring / Skin (Golden-Yellow surrounding eye)
        paint.color = Color.parseColor("#CCA01A")
        canvas.drawCircle(cx, cy, 320f, paint)

        paint.color = Color.parseColor("#E6B822")
        canvas.drawCircle(cx - 10f, cy, 305f, paint)

        // 3. Golden Yellow Iris
        val irisGrad = RadialGradient(
            cx - 50f, cy - 50f, 260f,
            intArrayOf(Color.parseColor("#FFEAA0"), Color.parseColor("#EBC01E"), Color.parseColor("#A87200")),
            floatArrayOf(0.1f, 0.6f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.shader = irisGrad
        canvas.drawCircle(cx, cy, 260f, paint)
        paint.shader = null

        // Iris fibers (high frequency strokes radiates out)
        paint.color = Color.parseColor("#FFA600")
        paint.strokeWidth = 1.0f
        for (angle in 0..360 step 2) {
            val rad = angle * (Math.PI / 180f)
            val shadowFactor = random.nextFloat() * 40f + 20f
            val rx1 = cx + Math.cos(rad).toFloat() * (120f + shadowFactor)
            val ry1 = cy + Math.sin(rad).toFloat() * (120f + shadowFactor)
            val rx2 = cx + Math.cos(rad).toFloat() * 258f
            val ry2 = cy + Math.sin(rad).toFloat() * 258f
            canvas.drawLine(rx1, ry1, rx2, ry2, paint)
        }
        paint.strokeWidth = 0f

        // 4. Dark Sclera Border & Pupil
        paint.color = Color.parseColor("#150F02")
        canvas.drawCircle(cx, cy, 126f, paint)

        // Deep Black Pure Pupil
        paint.color = Color.parseColor("#030303")
        canvas.drawCircle(cx, cy, 118f, paint)

        // 5. --- THE 100x REfLECTED MICRO-ENVIRONMENT ---
        // Inside the right-top sector of the dark pupil, we paint an ultra-fine landscape reflection (mountain + lake + cabin)
        val rx = cx + 38f
        val ry = cy - 38f
        val rRadius = 45f

        // Highlight/Reflection Oval base
        val refGrad = RadialGradient(
            rx - 10f, ry - 10f, rRadius,
            intArrayOf(Color.parseColor("#80FFFFFF"), Color.parseColor("#2000E5FF"), Color.parseColor("#00000000")),
            floatArrayOf(0.1f, 0.7f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.shader = refGrad
        canvas.drawCircle(rx, ry, rRadius, paint)
        paint.shader = null

        // Reflected Blue Sky and Cyan Mountain
        paint.color = Color.parseColor("#3C2E6099") // highly translucent blue
        canvas.drawCircle(rx, ry, rRadius * 0.9f, paint)

        // Drawing mountains in the reflection
        paint.color = Color.parseColor("#CC122744") // reflection mountain color
        val pathMtn = Path().apply {
            moveTo(rx - 30f, ry + 15f)
            lineTo(rx - 15f, ry - 10f)
            lineTo(rx, ry + 2f)
            lineTo(rx + 20f, ry - 22f)
            lineTo(rx + rRadius, ry + 15f)
            close()
        }
        canvas.clipPath(Path().apply { addCircle(rx, ry, rRadius * 0.95f, Path.Direction.CW) })
        canvas.drawPath(pathMtn, paint)

        // Draw a miniature red-roof cabin at (rx + 2f, ry + 4f)
        val hx = rx + 3f
        val hy = ry + 2f
        paint.color = Color.parseColor("#D4EAF7") // snowy lake below cabin
        canvas.drawRect(rx - rRadius, ry + 10f, rx + rRadius, ry + rRadius, paint)

        // Cabin wall
        paint.color = Color.parseColor("#8B5A2B") // Brown logs
        canvas.drawRect(hx - 2.5f, hy, hx + 2.5f, hy + 3f, paint)
        // Cabin Door
        paint.color = Color.parseColor("#301E0A")
        canvas.drawRect(hx - 0.6f, hy + 1.2f, hx + 0.6f, hy + 3f, paint)
        // Red Roof
        paint.color = Color.parseColor("#C13B22") // Firetruck roof
        val roofPath = Path().apply {
            moveTo(hx - 3.5f, hy)
            lineTo(hx + 3.5f, hy)
            lineTo(hx, hy - 1.8f)
            close()
        }
        canvas.drawPath(roofPath, paint)

        // Microtext inside the reflection (Size is 0.8f. Absolute micro detail!)
        paint.color = Color.WHITE
        paint.textSize = 0.9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("ALPINE REFLECTION", rx - 18f, ry - rRadius + 16f, paint)
        
        paint.textSize = 0.7f
        paint.color = Color.parseColor("#00FF66") // neon tech label indicator style
        canvas.drawText("REST HARBOR CABIN 7", rx - 19f, ry + 35f, paint)
    }

    private fun drawAncientScroll(canvas: Canvas, paint: Paint, size: Int) {
        val fSize = size.toFloat()
        
        // 1. Dark wood workstation background
        canvas.drawColor(Color.parseColor("#1F150F"))

        // Scroll shadow
        paint.color = Color.parseColor("#000000")
        paint.alpha = 180
        canvas.drawRect(180f, 180f, fSize - 180f, fSize - 180f, paint)
        paint.alpha = 255

        // 2. Parched Brown Ancient Scroll Canvas
        paint.color = Color.parseColor("#D2B48C") // Tan base
        canvas.drawRect(200f, 200f, fSize - 200f, fSize - 200f, paint)

        // Aged paper texture grids
        val random = java.util.Random(999)
        paint.color = Color.parseColor("#C39B6F")
        for (i in 0..80) {
            paint.strokeWidth = random.nextFloat() * 3f + 1f
            // horizontal fibers
            val ly = 200f + random.nextFloat() * (fSize - 400f)
            canvas.drawLine(200f, ly, fSize - 200f, ly + random.nextFloat() * 10f, paint)
            // vertical fibers
            val lx = 200f + random.nextFloat() * (fSize - 400f)
            canvas.drawLine(lx, 200f, lx + random.nextFloat() * 10f, fSize - 200f, paint)
        }
        paint.strokeWidth = 0f

        // Paper vintage borders of burnt brown
        paint.color = Color.parseColor("#5C4033")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 8f
        canvas.drawRect(205f, 205f, fSize - 205f, fSize - 205f, paint)
        paint.style = Paint.Style.FILL
        paint.strokeWidth = 0f

        // 3. Hieroglyphics and runes rows
        paint.color = Color.parseColor("#2A1E14")
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        paint.textSize = 28f
        
        // Draw 15 lines of horizontal fake runic glyph script
        for (lineIndex in 1..15) {
            val ly = 280f + lineIndex * 85f
            if (lineIndex == 9) continue // Skip line 9 to leave spacer for medallion!
            
            // Draw rows of rune symbols
            val scriptBuilder = StringBuilder()
            val glyphCount = 35
            for (g in 0..glyphCount) {
                val rVal = random.nextInt(60) + 931 // Viking Runic / greek glyph block simulation
                scriptBuilder.append(rVal.toChar()).append("  ")
            }
            canvas.drawText(scriptBuilder.toString(), 250f, ly, paint)
        }

        // 4. --- THE GOLDEN MEDALLION EMBED ---
        // Set up coordinates for medallion: (800, 1024)
        val mx = 800f
        val my = 1045f
        val mRad = 70f

        // Medallion shadow
        paint.color = Color.parseColor("#15110E")
        canvas.drawCircle(mx + 4f, my + 4f, mRad, paint)

        // Gold bronze gradient
        val goldGrad = RadialGradient(
            mx - 15f, my - 15f, mRad,
            intArrayOf(Color.parseColor("#FFF3A8"), Color.parseColor("#D4AF37"), Color.parseColor("#805A00")),
            floatArrayOf(0.1f, 0.7f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.shader = goldGrad
        canvas.drawCircle(mx, my, mRad, paint)
        paint.shader = null

        // Geometric engraving details
        paint.color = Color.parseColor("#4A3403")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.0f
        canvas.drawCircle(mx, my, mRad - 6f, paint)
        canvas.drawCircle(mx, my, mRad - 15f, paint)

        // Engraved Norse Star inside
        val starPath = Path().apply {
            moveTo(mx, my - (mRad - 18f))
            lineTo(mx + 10f, my - 10f)
            lineTo(mx + (mRad - 18f), my)
            lineTo(mx + 10f, my + 10f)
            lineTo(mx, my + (mRad - 18f))
            lineTo(mx - 10f, my + 10f)
            lineTo(mx - (mRad - 18f), my)
            lineTo(mx - 10f, my - 10f)
            close()
        }
        canvas.drawPath(starPath, paint)
        paint.style = Paint.Style.FILL

        // 5. MICRO-TEXT AT CENTER (Size 1.8f. Extremely fine, secret Nordic Wisdom text)
        paint.color = Color.parseColor("#1A1100")
        paint.textSize = 1.8f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        
        val wisdomLine1 = "KNOWLEDGE IS THE"
        val wisdomLine2 = "ULTIMATE LENS"
        val wisdomLine3 = "RESTORED VIA GEMINI AI"
        val wisdomLine4 = "APEX ZOOM v1.0"

        canvas.drawText(wisdomLine1, mx - 22f, my - 2.5f, paint)
        canvas.drawText(wisdomLine2, mx - 20f, my + 1.5f, paint)
        
        paint.textSize = 1.2f
        paint.color = Color.parseColor("#382300")
        canvas.drawText(wisdomLine3, mx - 24f, my + 4.5f, paint)
        canvas.drawText(wisdomLine4, mx - 16f, my + 7f, paint)
    }

    private fun drawCosmicNebula(canvas: Canvas, paint: Paint, size: Int) {
        val fSize = size.toFloat()

        // 1. Cosmic Void Black
        canvas.drawColor(Color.parseColor("#020204"))

        // Millions of background glowing stardust nodes
        val random = java.util.Random(777)
        for (i in 0..600) {
            val sx = random.nextFloat() * fSize
            val sy = random.nextFloat() * fSize
            val r = random.nextFloat() * 1.8f + 0.2f
            paint.color = when (random.nextInt(4)) {
                0 -> Color.parseColor("#80D4F7") // Ice blue
                1 -> Color.parseColor("#FFC0E4") // Soft pink
                2 -> Color.parseColor("#FFFFAA") // Light gold
                else -> Color.WHITE
            }
            paint.alpha = random.nextInt(180) + 75
            canvas.drawCircle(sx, sy, r, paint)
        }
        paint.alpha = 255

        // 2. Cosmic Gas swirls (Glow gradients layer-stacked)
        // Violet/Pink Gas Left-Bottom
        val radGas1 = RadialGradient(
            400f, 1500f, 900f,
            intArrayOf(Color.parseColor("#33FF00A0"), Color.parseColor("#15AA0070"), Color.parseColor("#00000000")),
            floatArrayOf(0.0f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.shader = radGas1
        canvas.drawCircle(400f, 1500f, 900f, paint)

        // Electric Blue Swirl Right-Top
        val radGas2 = RadialGradient(
            1500f, 500f, 1100f,
            intArrayOf(Color.parseColor("#4000E5FF"), Color.parseColor("#18005FFF"), Color.parseColor("#00000000")),
            floatArrayOf(0.0f, 0.4f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.shader = radGas2
        canvas.drawCircle(1500f, 500f, 1100f, paint)
        paint.shader = null

        // Vibrant Central Energy Core (Supernova cluster)
        val cx = 1100f
        val cy = 900f
        val energyGrad = RadialGradient(
            cx, cy, 320f,
            intArrayOf(Color.parseColor("#FFFFFFFF"), Color.parseColor("#50FFD700"), Color.parseColor("#102DF3FF"), Color.parseColor("#00000000")),
            floatArrayOf(0.0f, 0.2f, 0.6f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.shader = energyGrad
        canvas.drawCircle(cx, cy, 320f, paint)
        paint.shader = null

        // 3. --- THE lost SPACE PROBE ---
        // Hidden space probe floating in the starry area at (x=680, y=720)
        val px = 680f
        val py = 720f

        // Antenna Dish in white-grey
        paint.color = Color.parseColor("#929AA5")
        canvas.drawCircle(px - 10f, py - 10f, 8f, paint)
        paint.color = Color.parseColor("#3D4550")
        canvas.drawCircle(px - 10f, py - 10f, 6.2f, paint)

        // Probe Main Hub rectangle
        paint.color = Color.parseColor("#B1BCC6")
        canvas.drawRect(px - 4f, py - 4f, px + 4f, py + 4f, paint)

        // Support golden stem connecting dish
        paint.color = Color.parseColor("#D4AF37")
        paint.strokeWidth = 0.5f
        canvas.drawLine(px - 10f, py - 10f, px, py, paint)

        // Massive Solar panels wings left and right
        paint.color = Color.parseColor("#0B315A") // Deep solar blue
        canvas.drawRect(px + 4f, py - 1.5f, px + 28f, py + 1.5f, paint)
        canvas.drawRect(px - 28f, py - 1.5f, px - 4f, py + 1.5f, paint)

        // Micro solar grids lines (Very crisp details on zoom)
        paint.color = Color.parseColor("#00FF66") // neon tech circuits indices
        paint.strokeWidth = 0.2f
        canvas.drawLine(px + 12f, py - 1.5f, px + 12f, py + 1.5f, paint)
        canvas.drawLine(px + 20f, py - 1.5f, px + 20f, py + 1.5f, paint)
        canvas.drawLine(px - 12f, py - 1.5f, px - 12f, py + 1.5f, paint)
        canvas.drawLine(px - 20f, py - 1.5f, px - 20f, py + 1.5f, paint)
        paint.strokeWidth = 0f

        // 4. MICRO TEXT MARKERS IN DEEP SPACE (Voyager details at Size 1.1f!)
        paint.color = Color.WHITE
        paint.textSize = 1.1f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        canvas.drawText("VOYAGER INTERSTELLAR DETECTOR", px - 22f, py - 15f, paint)
        
        paint.color = Color.parseColor("#00E5FF")
        paint.textSize = 0.8f
        canvas.drawText("SYSTEM NO. GP-V1-1977  DRIVING SHUTTLE", px - 24f, py + 12f, paint)
        canvas.drawText("NUCLEUS SPECTRAL ANALYSIS: SILICATES", px - 24f, py + 14.5f, paint)
    }

    private fun drawCameraPlaceholder(canvas: Canvas, paint: Paint, size: Int) {
        val fSize = size.toFloat()
        val cx = fSize / 2f
        val cy = fSize / 2f

        // Dark digital tech layout
        canvas.drawColor(Color.parseColor("#151417"))

        // Render circular tech radar grid lines / lens rings
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f

        // Outer ring
        paint.color = Color.parseColor("#342E46")
        canvas.drawCircle(cx, cy, 600f, paint)

        // Middle ring
        paint.color = Color.parseColor("#49454F")
        canvas.drawCircle(cx, cy, 400f, paint)

        // Inner camera lens circle
        paint.color = Color.parseColor("#D0BCFF")
        paint.alpha = 100
        canvas.drawCircle(cx, cy, 220f, paint)
        paint.alpha = 255

        // Lens blades (aperture vector)
        paint.color = Color.parseColor("#CAC4D0")
        paint.strokeWidth = 4f
        for (i in 0 until 6) {
            val angle = i * (Math.PI / 3f)
            val startX = cx + Math.cos(angle).toFloat() * 100f
            val startY = cy + Math.sin(angle).toFloat() * 100f
            val endX = cx + Math.cos(angle + 0.4f).toFloat() * 400f
            val endY = cy + Math.sin(angle + 0.4f).toFloat() * 400f
            canvas.drawRect(startX, startY, startX + 10f, startY + 10f, paint)
            canvas.drawLine(startX, startY, endX, endY, paint)
        }

        // Center optical target
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#381E72")
        canvas.drawCircle(cx, cy, 60f, paint)
        paint.color = Color.parseColor("#D0BCFF")
        canvas.drawCircle(cx, cy, 15f, paint)

        // Tech markings around center
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.parseColor("#CAC4D0")
        canvas.drawRect(cx - 240f, cy - 240f, cx + 240f, cy + 240f, paint)

        // Main text prompt at the top
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 52f
        paint.color = Color.parseColor("#E6E1E5")
        canvas.drawText("LUMINARY AI CAM v1.2", cx - 340f, cy - 500f, paint)

        paint.textSize = 34f
        paint.color = Color.parseColor("#D0BCFF")
        canvas.drawText("APERTURE: f/1.2 • HYBRID LENS READY", cx - 340f, cy - 440f, paint)

        // Guide instructions at bottom
        paint.color = Color.parseColor("#CAC4D0")
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("No photographic source loaded yet.", cx - 240f, cy + 460f, paint)
        
        paint.color = Color.parseColor("#D0BCFF")
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("TAP 'CAMERA' OR 'GALLERY' IN THE LAB CONTROLS", cx - 360f, cy + 520f, paint)
        canvas.drawText("TO CAPTURE OR CHOOSE A REAL-WORLD PHOTO", cx - 340f, cy + 570f, paint)
    }
}
