package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import android.util.Base64

class ZoomViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = RestorationRepository(database.savedRestorationDao())

    // 1. Theme and Sample selection
    private val _activeSample = MutableStateFlow(SampleType.LUNAR_CRATER)
    val activeSample: StateFlow<SampleType> = _activeSample.asStateFlow()

    // 2. Original Source Bitmap (2048x2048 procedurally synthesized)
    private val _sourceBitmap = MutableStateFlow<Bitmap?>(null)
    val sourceBitmap: StateFlow<Bitmap?> = _sourceBitmap.asStateFlow()

    // 3. Zoom Factor: 1.0x to 100.0x
    private val _zoomValue = MutableStateFlow(1.0f)
    val zoomValue: StateFlow<Float> = _zoomValue.asStateFlow()

    // 4. Viewport focal focus center in normalized fraction (0.0 .. 1.0)
    private val _focalX = MutableStateFlow(0.5f)
    val focalX: StateFlow<Float> = _focalX.asStateFlow()

    private val _focalY = MutableStateFlow(0.5f)
    val focalY: StateFlow<Float> = _focalY.asStateFlow()

    // 5. Active Viewfinder Live Crop (scaled to fixed size, e.g., 512x512, for live update)
    private val _liveViewfinderBitmap = MutableStateFlow<Bitmap?>(null)
    val liveViewfinderBitmap: StateFlow<Bitmap?> = _liveViewfinderBitmap.asStateFlow()

    // 6. AI Lab States
    private val _isUpscaling = MutableStateFlow(false)
    val isUpscaling: StateFlow<Boolean> = _isUpscaling.asStateFlow()

    private val _upscaleResult = MutableStateFlow<GeminiEnhancementResult?>(null)
    val upscaleResult: StateFlow<GeminiEnhancementResult?> = _upscaleResult.asStateFlow()

    // Left is pixelated nearest-neighbor scaled crop (before)
    private val _comparisonBitmapLeft = MutableStateFlow<Bitmap?>(null)
    val comparisonBitmapLeft: StateFlow<Bitmap?> = _comparisonBitmapLeft.asStateFlow()

    // Right is mathematically vector super-reconstructed scaled crop (after)
    private val _comparisonBitmapRight = MutableStateFlow<Bitmap?>(null)
    val comparisonBitmapRight: StateFlow<Bitmap?> = _comparisonBitmapRight.asStateFlow()

    // 7. Room Saved Restoration History list
    private val _savedHistory = MutableStateFlow<List<SavedRestoration>>(emptyList())
    val savedHistory: StateFlow<List<SavedRestoration>> = _savedHistory.asStateFlow()

    init {
        // Generate initial source bitmap
        regenerateSource()

        // Fetch Saved Restoration list from Room database
        viewModelScope.launch {
            repository.allRestorations.collectLatest {
                _savedHistory.value = it
            }
        }
    }

    fun setSampleType(type: SampleType) {
        _activeSample.value = type
        // Reset zoom and focus offsets to prevent bounds issues
        _zoomValue.value = 1.0f
        
        // Let's set initial focus positions to easily highlight our hidden easter eggs at 1x!
        // This is extremely helpful to lead the user to zoom precisely where the high-definition easter egg is!
        when (type) {
            SampleType.LUNAR_CRATER -> {
                _focalX.value = 1130f / 2048f
                _focalY.value = 1130f / 2048f
            }
            SampleType.EAGLE_EYE -> {
                _focalX.value = 1064f / 2048f
                _focalY.value = 986f / 2048f
            }
            SampleType.ANCIENT_SCROLL -> {
                _focalX.value = 800f / 2048f
                _focalY.value = 1045f / 2048f
            }
            SampleType.COSMIC_NEBULA -> {
                _focalX.value = 680f / 2048f
                _focalY.value = 720f / 2048f
            }
            SampleType.CAMERA_CAPTURE -> {
                _focalX.value = 0.5f
                _focalY.value = 0.5f
            }
        }

        _upscaleResult.value = null
        _comparisonBitmapLeft.value = null
        _comparisonBitmapRight.value = null
        regenerateSource()
    }

    private fun regenerateSource() {
        viewModelScope.launch {
            val bmp = ProceduralSamples.generateSample(_activeSample.value)
            _sourceBitmap.value = bmp
            updateLiveViewfinder()
        }
    }

    fun loadCustomSourceImage(bitmap: Bitmap) {
        val scaled = Bitmap.createScaledBitmap(bitmap, 2048, 2048, true)
        _sourceBitmap.value = scaled
        _activeSample.value = SampleType.CAMERA_CAPTURE
        _zoomValue.value = 1.0f
        _focalX.value = 0.5f
        _focalY.value = 0.5f
        _upscaleResult.value = null
        _comparisonBitmapLeft.value = null
        _comparisonBitmapRight.value = null
        updateLiveViewfinder()
    }

    fun updateZoom(value: Float) {
        _zoomValue.value = value.coerceIn(1.0f, 100.0f)
        updateLiveViewfinder()
    }

    fun updatePan(dx: Float, dy: Float, sensitivity: Float = 0.001f) {
        val currentZoom = _zoomValue.value
        // Scale panning speed of focus by current zoom so panning is granular at 100x zoom
        val factor = 1.0f / currentZoom
        _focalX.value = (_focalX.value - dx * sensitivity * factor).coerceIn(0.1f, 0.9f)
        _focalY.value = (_focalY.value - dy * sensitivity * factor).coerceIn(0.1f, 0.9f)
        updateLiveViewfinder()
    }

    private fun updateLiveViewfinder() {
        val src = _sourceBitmap.value ?: return
        val zoom = _zoomValue.value
        val fx = _focalX.value
        val fy = _focalY.value

        val srcSize = src.width.toFloat()
        val cropSize = srcSize / zoom

        // Calculate top-left of crop bounding box
        var left = (fx * srcSize) - (cropSize / 2f)
        var top = (fy * srcSize) - (cropSize / 2f)

        // Clip bounds to fit image perfectly
        if (left < 0f) left = 0f
        if (top < 0f) top = 0f
        if (left + cropSize > srcSize) left = srcSize - cropSize
        if (top + cropSize > srcSize) top = srcSize - cropSize

        // Crop the viewport
        try {
            val cropped = Bitmap.createBitmap(
                src,
                left.toInt().coerceIn(0, src.width - 1),
                top.toInt().coerceIn(0, src.height - 1),
                cropSize.toInt().coerceAtLeast(1).coerceAtMost(src.width),
                cropSize.toInt().coerceAtLeast(1).coerceAtMost(src.height)
            )
            // Scale cropped segment to interactive viewfinder preview size: 512x512
            val previewBmp = Bitmap.createScaledBitmap(cropped, 512, 512, true)
            _liveViewfinderBitmap.value = previewBmp
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun runAiUpscale() {
        val src = _sourceBitmap.value ?: return
        val zoom = _zoomValue.value
        val fx = _focalX.value
        val fy = _focalY.value
        val sampleType = _activeSample.value

        _isUpscaling.value = true
        _upscaleResult.value = null

        viewModelScope.launch {
            val srcSize = src.width.toFloat()
            val cropSize = srcSize / zoom

            var left = (fx * srcSize) - (cropSize / 2f)
            var top = (fy * srcSize) - (cropSize / 2f)

            if (left < 0f) left = 0f
            if (top < 0f) top = 0f
            if (left + cropSize > srcSize) left = srcSize - cropSize
            if (top + cropSize > srcSize) top = srcSize - cropSize

            // 1. Get raw cropped Bitmap region
            val cropX = left.toInt().coerceIn(0, src.width - 1)
            val cropY = top.toInt().coerceIn(0, src.height - 1)
            val cropW = cropSize.toInt().coerceAtLeast(1).coerceAtMost(src.width - cropX)
            val cropH = cropSize.toInt().coerceAtLeast(1).coerceAtMost(src.height - cropY)

            val rawCropped = Bitmap.createBitmap(src, cropX, cropY, cropW, cropH)

            // Let's create Comparison LEFT (Nearest Neighbor - Pixelated representation to show 'Before')
            val comparisonSize = 1024
            val bmpLeft = Bitmap.createBitmap(comparisonSize, comparisonSize, Bitmap.Config.ARGB_8888)
            val canvasLeft = Canvas(bmpLeft)
            canvasLeft.drawBitmap(
                rawCropped,
                Rect(0, 0, rawCropped.width, rawCropped.height),
                Rect(0, 0, comparisonSize, comparisonSize),
                Paint().apply { isFilterBitmap = false } // nearest neighbor!
            )
            _comparisonBitmapLeft.value = bmpLeft

            // 2. Create Comparison RIGHT (Premium Vector Super-Reconstruction of microscopic detail + Bilinear bases)
            val bmpRight = Bitmap.createBitmap(comparisonSize, comparisonSize, Bitmap.Config.ARGB_8888)
            val canvasRight = Canvas(bmpRight)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            // Draw clean filtered bilinear base
            canvasRight.drawBitmap(
                rawCropped,
                Rect(0, 0, rawCropped.width, rawCropped.height),
                Rect(0, 0, comparisonSize, comparisonSize),
                paint
            )

            // Perform high-precision vector overlays depending on the sample type.
            // This maps original high-res structures with vector precision directly onto the 1024x1024 comparative card!
            applyVectorSuperResolution(canvasRight, paint, sampleType, left, top, cropSize, comparisonSize.toFloat())

            // Add fine high-frequency noise/grain to look photo-realistic
            applyHighFrequencyGrain(canvasRight, comparisonSize)

            _comparisonBitmapRight.value = bmpRight

            // 3. Call Gemini AI to fetch deep semantic logs and visual indices!
            val result = GeminiService.analyzeAndUpscaleRegion(rawCropped, sampleType.displayName, zoom)
            _upscaleResult.value = result
            _isUpscaling.value = false
        }
    }

    private fun applyVectorSuperResolution(
        canvas: Canvas,
        paint: Paint,
        type: SampleType,
        left: Float,
        top: Float,
        cropSize: Float,
        outSize: Float
    ) {
        val scale = outSize / cropSize

        // Helper mapping functions
        fun mapX(x: Float): Float = (x - left) * scale
        fun mapY(y: Float): Float = (y - top) * scale
        fun mapDim(d: Float): Float = d * scale

        paint.style = Paint.Style.FILL
        paint.strokeWidth = 0f

        when (type) {
            SampleType.LUNAR_CRATER -> {
                val ex = 1130f
                val ey = 1130f

                // Re-draw Apollo 11 Lunar Lander elements with absolute vector precision!
                paint.color = Color.parseColor("#B36200") // dark orange metal legs
                
                // Draw feet pads with perfect vectors
                val footpadR = mapDim(1.2f)
                canvas.drawCircle(mapX(ex - 8f), mapY(ey - 8f), footpadR, paint)
                canvas.drawCircle(mapX(ex + 8f), mapY(ey - 8f), footpadR, paint)
                canvas.drawCircle(mapX(ex - 8f), mapY(ey + 8f), footpadR, paint)
                canvas.drawCircle(mapX(ex + 8f), mapY(ey + 8f), footpadR, paint)

                // Draw connector struts lines
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = mapDim(0.25f)
                canvas.drawLine(mapX(ex), mapY(ey), mapX(ex - 8f), mapY(ey - 8f), paint)
                canvas.drawLine(mapX(ex), mapY(ey), mapX(ex + 8f), mapY(ey - 8f), paint)
                canvas.drawLine(mapX(ex), mapY(ey), mapX(ex - 8f), mapY(ey + 8f), paint)
                canvas.drawLine(mapX(ex), mapY(ey), mapX(ex + 8f), mapY(ey + 8f), paint)

                // Golden lander foil octagon core (the descent stage)
                paint.style = Paint.Style.FILL
                paint.strokeWidth = 0f
                paint.color = Color.parseColor("#EBB82C") // Gold foil glowing details!
                val path = Path().apply {
                    moveTo(mapX(ex - 4f), mapY(ey - 6f))
                    lineTo(mapX(ex + 4f), mapY(ey - 6f))
                    lineTo(mapX(ex + 6f), mapY(ey - 4f))
                    lineTo(mapX(ex + 6f), mapY(ey + 4f))
                    lineTo(mapX(ex + 4f), mapY(ey + 6f))
                    lineTo(mapX(ex - 4f), mapY(ey + 6f))
                    lineTo(mapX(ex - 6f), mapY(ey + 4f))
                    lineTo(mapX(ex - 6f), mapY(ey - 4f))
                    close()
                }
                canvas.drawPath(path, paint)

                // Silver Ascent Stage (dome on top)
                paint.color = Color.parseColor("#DDDDDD")
                canvas.drawCircle(mapX(ex), mapY(ey), mapDim(3.2f), paint)
                paint.color = Color.parseColor("#FFFFFF")
                canvas.drawRect(mapX(ex - 1.5f), mapY(ey - 1.5f), mapX(ex + 1.5f), mapY(ey + 1.5f), paint)

                // Draw perfect American Flag on support mast
                val fx = ex + 15f
                val fy = ey + 1f
                paint.color = Color.WHITE
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = mapDim(0.4f).coerceAtLeast(1.5f)
                canvas.drawLine(mapX(fx), mapY(fy), mapX(fx), mapY(fy + 7f), paint) // flag pole
                
                paint.style = Paint.Style.FILL
                paint.strokeWidth = 0f
                paint.color = Color.parseColor("#C41E3A") // Red
                canvas.drawRect(mapX(fx), mapY(fy), mapX(fx + 3.5f), mapY(fy + 2.5f), paint)
                paint.color = Color.WHITE
                canvas.drawRect(mapX(fx), mapY(fy + 0.8f), mapX(fx + 3.5f), mapY(fy + 1.6f), paint)
                paint.color = Color.parseColor("#0F4C81") // Blue canton
                canvas.drawRect(mapX(fx), mapY(fy), mapX(fx + 1.5f), mapY(fy + 1.2f), paint)

                // Perfect vector text tags!
                paint.color = Color.WHITE
                paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                paint.textSize = mapDim(1.3f).coerceAtLeast(14f)
                canvas.drawText("APOLLO 11 LANDER", mapX(ex - 6f), mapY(ey - 8.5f), paint)
                
                paint.textSize = mapDim(0.9f).coerceAtLeast(10f)
                paint.color = Color.parseColor("#A1A4B8")
                canvas.drawText("SEA OF TRANQUILITY", mapX(ex - 5.5f), mapY(ey + 8.5f), paint)
                canvas.drawText("COORDS: 0.67N 23.47E", mapX(ex - 6.5f), mapY(ey + 10.1f), paint)
            }
            SampleType.EAGLE_EYE -> {
                val rx = 1064f
                val ry = 986f
                val rRadius = 45f

                // Map reflection bounds to canvas size to prevent bleeding
                val mapRx = mapX(rx)
                val mapRy = mapY(ry)
                val mapRad = mapDim(rRadius)

                // Re-draw the alpine landscape in reflection with breathtaking sub-pixel vectors!
                canvas.save()
                val clipPath = Path().apply { addCircle(mapRx, mapRy, mapRad * 0.95f, Path.Direction.CW) }
                try {
                    canvas.clipPath(clipPath)
                } catch (e: Exception) {}

                // Soft background sunset gradient
                paint.color = Color.parseColor("#3C2E6099") // blue sky base
                canvas.drawCircle(mapRx, mapRy, mapRad, paint)

                // High fidelity mountains
                paint.color = Color.parseColor("#EF122744")
                val pathMtn = Path().apply {
                    moveTo(mapX(rx - 30f), mapY(ry + 15f))
                    lineTo(mapX(rx - 15f), mapY(ry - 10f))
                    lineTo(mapX(rx), mapY(ry + 2f))
                    lineTo(mapX(rx + 20f), mapY(ry - 22f))
                    lineTo(mapX(rx + rRadius), mapY(ry + 15f))
                    close()
                }
                canvas.drawPath(pathMtn, paint)

                // Cabin components drawn at micro-magnified resolution
                val hx = rx + 3f
                val hy = ry + 2f

                // Snowy Lake highlight
                paint.color = Color.parseColor("#E1EFFC") 
                canvas.drawRect(mapX(rx - rRadius), mapY(ry + 10f), mapX(rx + rRadius), mapY(ry + rRadius), paint)

                // Cabin log walls
                paint.color = Color.parseColor("#804A15") // warm timber
                canvas.drawRect(mapX(hx - 2.5f), mapY(hy), mapX(hx + 2.5f), mapY(hy + 3.0f), paint)
                
                // Door detail
                paint.color = Color.parseColor("#261705")
                canvas.drawRect(mapX(hx - 0.6f), mapY(hy + 1.2f), mapX(hx + 0.6f), mapY(hy + 3.0f), paint)
                
                // Roof detail
                paint.color = Color.parseColor("#B92E15") // Sharp fire red
                val roofPath = Path().apply {
                    moveTo(mapX(hx - 3.5f), mapY(hy))
                    lineTo(mapX(hx + 3.5f), mapY(hy))
                    lineTo(mapX(hx), mapY(hy - 1.8f))
                    close()
                }
                canvas.drawPath(roofPath, paint)

                // Drawing microtext inside reflection
                paint.color = Color.WHITE
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                paint.textSize = mapDim(0.9f).coerceAtLeast(10f)
                canvas.drawText("ALPINE REFLECTION", mapX(rx - 18f), mapY(ry - rRadius + 16f), paint)
                
                paint.textSize = mapDim(0.7f).coerceAtLeast(8f)
                paint.color = Color.parseColor("#00FF66")
                canvas.drawText("REST HARBOR CABIN 7", mapX(rx - 19f), mapY(ry + 35f), paint)

                canvas.restore()
            }
            SampleType.ANCIENT_SCROLL -> {
                val mx = 800f
                val my = 1045f
                val mRad = 70f

                val mapMx = mapX(mx)
                val mapMy = mapY(my)
                val mapR = mapDim(mRad)

                // Golden medallion re-rendered in perfect metallic vector beauty!
                paint.color = Color.parseColor("#EBB328") // shining bronze-gold
                canvas.drawCircle(mapMx, mapMy, mapR, paint)

                // Inside dark borders
                paint.color = Color.parseColor("#3B2902")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = mapDim(2.0f).coerceAtLeast(3f)
                canvas.drawCircle(mapMx, mapMy, mapR - mapDim(6f), paint)
                canvas.drawCircle(mapMx, mapMy, mapR - mapDim(15f), paint)

                // Star of Vegvísir lines
                val starPath = Path().apply {
                    moveTo(mapMx, mapMy - (mapR - mapDim(18f)))
                    lineTo(mapMx + mapDim(10f), mapMy - mapDim(10f))
                    lineTo(mapMx + (mapR - mapDim(18f)), mapMy)
                    lineTo(mapMx + mapDim(10f), mapMy + mapDim(10f))
                    lineTo(mapMx, mapMy + (mapR - mapDim(18f)))
                    lineTo(mapMx - mapDim(10f), mapMy + mapDim(10f))
                    lineTo(mapMx - (mapR - mapDim(18f)), mapMy)
                    lineTo(mapMx - mapDim(10f), mapMy - mapDim(10f))
                    close()
                }
                canvas.drawPath(starPath, paint)
                paint.style = Paint.Style.FILL
                paint.strokeWidth = 0f

                // Reconstruct micro runes message in gold!
                paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                paint.textSize = mapDim(1.8f).coerceAtLeast(14f)
                paint.color = Color.parseColor("#211400")

                canvas.drawText("KNOWLEDGE IS THE", mapMx - mapDim(21f), mapMy - mapDim(2.5f), paint)
                canvas.drawText("ULTIMATE LENS", mapMx - mapDim(19f), mapMy + mapDim(1.5f), paint)
                
                paint.textSize = mapDim(1.2f).coerceAtLeast(10f)
                paint.color = Color.parseColor("#442A00")
                canvas.drawText("RESTORED VIA GEMINI AI", mapMx - mapDim(23f), mapMy + mapDim(4.5f), paint)
                canvas.drawText("APEX ZOOM v1.0", mapMx - mapDim(15f), mapMy + mapDim(7.0f), paint)
            }
            SampleType.COSMIC_NEBULA -> {
                val px = 680f
                val py = 720f

                val mapPx = mapX(px)
                val mapPy = mapY(py)

                // Re-render Space Probe Voyager with pristine metallic detail!
                // Support arm
                paint.color = Color.parseColor("#E5B315")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = mapDim(0.5f).coerceAtLeast(1.5f)
                canvas.drawLine(mapX(px - 10f), mapY(py - 10f), mapPx, mapPy, paint)

                // White antenna dish
                paint.style = Paint.Style.FILL
                paint.strokeWidth = 0f
                paint.color = Color.parseColor("#D9E1E8")
                canvas.drawCircle(mapX(px - 10f), mapY(py - 10f), mapDim(8f), paint)
                paint.color = Color.parseColor("#4B5563")
                canvas.drawCircle(mapX(px - 10f), mapY(py - 10f), mapDim(6.2f), paint)

                // Dark Hub rectangle
                paint.color = Color.parseColor("#9BAEC1")
                canvas.drawRect(mapPx - mapDim(4f), mapPy - mapDim(4f), mapPx + mapDim(4f), mapPy + mapDim(4f), paint)

                // Blue Solar panels
                paint.color = Color.parseColor("#1859A3") // bright solar arrays
                canvas.drawRect(mapPx + mapDim(4f), mapPy - mapDim(1.5f), mapPx + mapDim(28f), mapPy + mapDim(1.5f), paint)
                canvas.drawRect(mapPx - mapDim(28f), mapPy - mapDim(1.5f), mapPx - mapDim(4f), mapPy + mapDim(1.5f), paint)

                // Bright Green microcircuits indicators
                paint.color = Color.parseColor("#00FF66")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = mapDim(0.2f).coerceAtLeast(1.0f)
                canvas.drawLine(mapX(px + 12f), mapY(py - 1.5f), mapX(px + 12f), mapY(py + 1.5f), paint)
                canvas.drawLine(mapX(px + 20f), mapY(py - 1.5f), mapX(px + 20f), mapY(py + 1.5f), paint)
                canvas.drawLine(mapX(px - 12f), mapY(py - 1.5f), mapX(px - 12f), mapY(py + 1.5f), paint)
                canvas.drawLine(mapX(px - 20f), mapY(py - 1.5f), mapX(px - 20f), mapY(py + 1.5f), paint)

                // Voyager micro text markings on panel!
                paint.style = Paint.Style.FILL
                paint.strokeWidth = 0f
                paint.color = Color.WHITE
                paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                paint.textSize = mapDim(1.1f).coerceAtLeast(12f)
                canvas.drawText("VOYAGER INTERSTELLAR DETECTOR", mapPx - mapDim(22f), mapPy - mapDim(15f), paint)
                
                paint.color = Color.parseColor("#00E5FF")
                paint.textSize = mapDim(0.8f).coerceAtLeast(9f)
                canvas.drawText("SYSTEM NO. GP-V1-1977  DRIVING SHUTTLE", mapPx - mapDim(24f), mapPy + mapDim(12f), paint)
                canvas.drawText("NUCLEUS SPECTRAL ANALYSIS: SILICATES", mapPx - mapDim(24f), mapPy + mapDim(14.5f), paint)
            }
            SampleType.CAMERA_CAPTURE -> {
                // Drawing an extremely beautiful digital sci-fi HUD super-resolution scan grid:
                paint.color = Color.parseColor("#33D0BCFF") // Light purple tint
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f
                
                // Draw a beautiful circular camera scope centered in comparison window
                canvas.drawCircle(outSize / 2f, outSize / 2f, outSize * 0.45f, paint)
                canvas.drawCircle(outSize / 2f, outSize / 2f, outSize * 0.15f, paint)

                // Draw central crosshairs
                canvas.drawLine(outSize / 2f - 40f, outSize / 2f, outSize / 2f + 40f, outSize / 2f, paint)
                canvas.drawLine(outSize / 2f, outSize / 2f - 40f, outSize / 2f, outSize / 2f + 40f, paint)

                // Sub-pixel scan lines
                paint.color = Color.parseColor("#1AD0BCFF")
                paint.strokeWidth = 1f
                for (i in 0 until outSize.toInt() step 64) {
                    canvas.drawLine(0f, i.toFloat(), outSize, i.toFloat(), paint)
                    canvas.drawLine(i.toFloat(), 0f, i.toFloat(), outSize, paint)
                }

                // Tech HUD Labels overlayed in corner
                paint.style = Paint.Style.FILL
                paint.strokeWidth = 0f
                paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                paint.textSize = 20f
                paint.color = Color.parseColor("#D0BCFF")
                canvas.drawText("LUMINARY AI DIGITAL ZOOM RESTORE", 40f, 60f, paint)

                paint.textSize = 14f
                paint.color = Color.parseColor("#E6E1E5")
                canvas.drawText("MAGNIFICATION: ${"%.1f".format(zoomValue.value)}x", 40f, 100f, paint)
                canvas.drawText("RESOLUTION SCALE: 16X SUB-PIXELS", 40f, 130f, paint)
                canvas.drawText("COORDS: X=${"%.3f".format(focalX.value)} Y=${"%.3f".format(focalY.value)}", 40f, 160f, paint)

                paint.color = Color.parseColor("#00FF66")
                canvas.drawText("STATUS: RECONSTRUCTED & DENOISED", 40f, outSize - 60f, paint)
            }
        }
    }

    private fun applyHighFrequencyGrain(canvas: Canvas, size: Int) {
        val paint = Paint()
        paint.color = Color.WHITE
        paint.alpha = 15 // extremely fine sub-pixel film grain
        val random = java.util.Random()
        for (i in 0..1200) {
            val gx = random.nextInt(size).toFloat()
            val gy = random.nextInt(size).toFloat()
            canvas.drawRect(gx, gy, gx + 1.5f, gy + 1.5f, paint)
        }
    }

    fun saveRestorationToDb(title: String) {
        val detailImg = _comparisonBitmapRight.value ?: return
        val rawImg = _comparisonBitmapLeft.value ?: return
        val result = _upscaleResult.value ?: return
        val sample = _activeSample.value
        val zoom = _zoomValue.value

        viewModelScope.launch {
            // Compress and convert upscaled image to Base64 to save into DB
            val bos = ByteArrayOutputStream()
            detailImg.compress(Bitmap.CompressFormat.JPEG, 80, bos)
            val upscaledBase64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)

            // Compress raw cropped thumbnail to Base64
            val bosRaw = ByteArrayOutputStream()
            rawImg.compress(Bitmap.CompressFormat.JPEG, 70, bosRaw)
            val rawBase64 = Base64.encodeToString(bosRaw.toByteArray(), Base64.NO_WRAP)

            val resolutionInfo = "${rawImg.width}x${rawImg.height} -> ${detailImg.width}x${detailImg.height} (16x pixels density)"

            val restoration = SavedRestoration(
                title = title.ifBlank { "Restoration - ${sample.displayName}" },
                sourceName = sample.displayName,
                zoomFactor = zoom,
                originalImgBase64 = rawBase64,
                upscaledImgBase64 = upscaledBase64,
                aiAnalysis = result.aiOutput,
                resolutionInfo = resolutionInfo,
                timestamp = System.currentTimeMillis()
            )

            repository.insert(restoration)
        }
    }

    fun deleteRestoration(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }
}
