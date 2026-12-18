package jp.voicechat

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.InvertedLuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.util.EnumMap
import kotlin.math.abs
import kotlin.math.max

/**
 * AnythingLLMの連携用QRコードを読み取る画面。
 * 読み取り結果（URL文字列）は呼び出し側へ返し、検証と登録はそちらで行う。
 * カメラ映像は端末内でのみ処理し、保存も送信もしない。
 */
class QrScanActivity : Activity() {

    private lateinit var textureView: TextureView
    private lateinit var guideView: TextView
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewSize: Size = Size(1280, 720)
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null

    @Volatile private var found = false
    @Volatile private var opening = false
    @Volatile private var decoding = false
    @Volatile private var lastDecodeAt = 0L
    @Volatile private var manualRequested = false
    private var frameCount = 0

    private val reader = MultiFormatReader().apply {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java)
        hints[DecodeHintType.POSSIBLE_FORMATS] = listOf(BarcodeFormat.QR_CODE)
        hints[DecodeHintType.TRY_HARDER] = true
        setHints(hints)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        textureView = TextureView(this).apply {
            // プレビュー（横長映像を縦向き表示）が伸びないよう、
            // 9:16の比率で画面いっぱいに広げ、はみ出しは切り取る
            val metrics = resources.displayMetrics
            val targetW = metrics.heightPixels * 9 / 16
            layoutParams = if (targetW > metrics.widthPixels) {
                FrameLayout.LayoutParams(
                    targetW, ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER
                )
            } else {
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    metrics.widthPixels * 16 / 9,
                    Gravity.CENTER
                )
            }
        }
        root.addView(textureView)
        guideView = TextView(this).apply {
            text = tr("qr_scan_guide")
            textSize = 17f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#AA000000"))
            setPadding(32, 28, 32, 28)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        }
        root.addView(guideView)
        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            ).apply {
                leftMargin = 32
                rightMargin = 32
                bottomMargin = 32
            }
        }
        val cancelBtn = Button(this).apply {
            text = tr("cancel")
            textSize = 16f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#616161"))
            layoutParams = LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
            )
            setOnClickListener {
                setResult(RESULT_CANCELED)
                finish()
            }
        }
        val captureBtn = Button(this).apply {
            text = tr("qr_scan_btn")
            textSize = 16f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1565C0"))
            layoutParams = LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
            ).apply { leftMargin = 24 }
            setOnClickListener {
                manualRequested = true
                guideView.text = tr("qr_scanning_guide")
            }
        }
        buttonRow.addView(cancelBtn)
        buttonRow.addView(captureBtn)
        root.addView(buttonRow)
        setContentView(root)

        textureView.surfaceTextureListener =
            object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(
                    surface: SurfaceTexture, width: Int, height: Int
                ) {
                    openCamera(width, height)
                }

                override fun onSurfaceTextureSizeChanged(
                    surface: SurfaceTexture, width: Int, height: Int
                ) {
                    configureTransform(width, height)
                }

                override fun onSurfaceTextureDestroyed(
                    surface: SurfaceTexture
                ): Boolean {
                    closeCamera()
                    return true
                }

                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
            }
    }

    override fun onResume() {
        super.onResume()
        startBackgroundThread()
        if (textureView.isAvailable) {
            openCamera(textureView.width, textureView.height)
        }
    }

    override fun onPause() {
        closeCamera()
        stopBackgroundThread()
        super.onPause()
    }

    private fun startBackgroundThread() {
        if (backgroundThread != null) return
        val thread = HandlerThread("qr-scan").also { it.start() }
        backgroundThread = thread
        backgroundHandler = Handler(thread.looper)
    }

    private fun stopBackgroundThread() {
        backgroundThread?.quitSafely()
        try {
            backgroundThread?.join(500)
        } catch (e: InterruptedException) {
            // 終了待ちが割り込まれても画面を閉じる処理は続ける
        }
        backgroundThread = null
        backgroundHandler = null
    }

    private fun chooseSize(sizes: Array<Size>, maxW: Int, maxH: Int): Size {
        val candidates = sizes.filter { it.width <= maxW && it.height <= maxH }
            .ifEmpty { sizes.toList() }
        // 16:9に近く、解像度が高いものを優先する
        return candidates.minWithOrNull(
            compareBy<Size> {
                abs(it.width.toFloat() / it.height.toFloat() - 16f / 9f)
            }.thenByDescending { it.width.toLong() * it.height.toLong() }
        ) ?: Size(1280, 720)
    }

    private fun openCamera(viewWidth: Int, viewHeight: Int) {
        if (cameraDevice != null || opening || found) return
        opening = true
        if (checkSelfPermission(Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            opening = false
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        try {
            val manager = getSystemService(CAMERA_SERVICE) as CameraManager
            var cameraId: String? = null
            var characteristics: CameraCharacteristics? = null
            for (id in manager.cameraIdList) {
                val c = manager.getCameraCharacteristics(id)
                if (c.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                ) {
                    cameraId = id
                    characteristics = c
                    break
                }
                if (cameraId == null) {
                    cameraId = id
                    characteristics = c
                }
            }
            val id = cameraId ?: run {
                opening = false
                setResult(RESULT_CANCELED)
                finish()
                return
            }
            val map = characteristics?.get(
                CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP
            )
            val previewSizes = map?.getOutputSizes(SurfaceTexture::class.java)
            if (!previewSizes.isNullOrEmpty()) {
                previewSize = chooseSize(previewSizes, 1280, 720)
            }
            val yuvSizes = map?.getOutputSizes(ImageFormat.YUV_420_888)
            val readerSize = if (!yuvSizes.isNullOrEmpty()) {
                chooseSize(yuvSizes, 1280, 720)
            } else {
                previewSize
            }
            imageReader = ImageReader.newInstance(
                readerSize.width, readerSize.height,
                ImageFormat.YUV_420_888, 2
            ).apply {
                setOnImageAvailableListener(
                    { reader -> decodeImage(reader) },
                    backgroundHandler
                )
            }
            configureTransform(viewWidth, viewHeight)
            manager.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    opening = false
                    cameraDevice = camera
                    createCaptureSession()
                }

                override fun onDisconnected(camera: CameraDevice) {
                    opening = false
                    camera.close()
                    cameraDevice = null
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    opening = false
                    camera.close()
                    cameraDevice = null
                    runOnUiThread {
                        setResult(RESULT_CANCELED)
                        finish()
                    }
                }
            }, backgroundHandler)
        } catch (e: Exception) {
            opening = false
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    private fun createCaptureSession() {
        val camera = cameraDevice ?: return
        val texture = textureView.surfaceTexture ?: return
        texture.setDefaultBufferSize(previewSize.width, previewSize.height)
        val previewSurface = Surface(texture)
        val readerSurface = imageReader?.surface ?: return
        try {
            val request = camera.createCaptureRequest(
                CameraDevice.TEMPLATE_PREVIEW
            ).apply {
                addTarget(previewSurface)
                addTarget(readerSurface)
                set(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                )
                set(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON
                )
            }
            @Suppress("DEPRECATION")
            camera.createCaptureSession(
                listOf(previewSurface, readerSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        try {
                            session.setRepeatingRequest(
                                request.build(), null, backgroundHandler
                            )
                        } catch (e: Exception) {
                            // 画面を閉じる途中などは無視する
                        }
                    }

                    override fun onConfigureFailed(
                        session: CameraCaptureSession
                    ) {
                        runOnUiThread {
                            setResult(RESULT_CANCELED)
                            finish()
                        }
                    }
                },
                backgroundHandler
            )
        } catch (e: Exception) {
            runOnUiThread {
                setResult(RESULT_CANCELED)
                finish()
            }
        }
    }

    private fun closeCamera() {
        opening = false
        try { captureSession?.close() } catch (e: Exception) { /* 閉じるだけ */ }
        captureSession = null
        try { cameraDevice?.close() } catch (e: Exception) { /* 閉じるだけ */ }
        cameraDevice = null
        try { imageReader?.close() } catch (e: Exception) { /* 閉じるだけ */ }
        imageReader = null
    }

    // 1フレームを複数方式で解析する。自動時は通常方式＋回替わりの追加方式、
    // 手動「読み取る」時は全方式を試す（反転・中央切り取り・回転・別二値化）。
    private fun tryDecode(
        data: ByteArray, width: Int, height: Int, manual: Boolean
    ): String? {
        fun attempt(source: com.google.zxing.LuminanceSource,
                    global: Boolean = false): String? {
            val bitmap = BinaryBitmap(
                if (global) GlobalHistogramBinarizer(source)
                else HybridBinarizer(source)
            )
            return try {
                reader.decodeWithState(bitmap)?.text?.trim()
                    ?.takeIf { it.isNotEmpty() }
            } catch (e: Exception) {
                null
            } finally {
                reader.reset()
            }
        }
        fun normal() = PlanarYUVLuminanceSource(
            data, width, height, 0, 0, width, height, false
        )
        fun crop(): PlanarYUVLuminanceSource {
            val side = minOf(width, height) * 7 / 10
            return PlanarYUVLuminanceSource(
                data, width, height,
                (width - side) / 2, (height - side) / 2,
                side, side, false
            )
        }
        fun rotated(clockwise: Boolean): PlanarYUVLuminanceSource {
            val out = ByteArray(width * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    if (clockwise) {
                        out[x * height + (height - 1 - y)] =
                            data[y * width + x]
                    } else {
                        out[(width - 1 - x) * height + y] =
                            data[y * width + x]
                    }
                }
            }
            return PlanarYUVLuminanceSource(
                out, height, width, 0, 0, height, width, false
            )
        }
        frameCount++
        attempt(normal())?.let { return it }
        if (manual) {
            attempt(InvertedLuminanceSource(normal()))?.let { return it }
            attempt(crop())?.let { return it }
            attempt(InvertedLuminanceSource(crop()))?.let { return it }
            attempt(rotated(true))?.let { return it }
            attempt(rotated(false))?.let { return it }
            attempt(normal(), global = true)?.let { return it }
            attempt(crop(), global = true)?.let { return it }
        } else {
            when (frameCount % 3) {
                0 -> attempt(InvertedLuminanceSource(normal()))
                    ?.let { return it }
                1 -> attempt(crop())?.let { return it }
                else -> attempt(rotated(true))?.let { return it }
            }
        }
        return null
    }

    private fun decodeImage(reader: ImageReader) {
        val image = try {
            reader.acquireLatestImage()
        } catch (e: Exception) {
            null
        } ?: return
        try {
            val now = System.currentTimeMillis()
            val manual = manualRequested
            if (found || decoding) return
            if (!manual && now - lastDecodeAt < 120) return
            decoding = true
            lastDecodeAt = now
            if (manual) manualRequested = false
            val plane = image.planes[0]
            val buffer = plane.buffer
            val width = image.width
            val height = image.height
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val data = ByteArray(width * height)
            if (pixelStride == 1 && rowStride == width) {
                buffer.position(0)
                buffer.get(data, 0, minOf(data.size, buffer.remaining()))
            } else {
                val row = ByteArray(rowStride)
                for (y in 0 until height) {
                    buffer.position(y * rowStride)
                    buffer.get(row, 0, minOf(rowStride, buffer.remaining()))
                    if (pixelStride == 1) {
                        System.arraycopy(row, 0, data, y * width, width)
                    } else {
                        for (x in 0 until width) {
                            data[y * width + x] = row[x * pixelStride]
                        }
                    }
                }
            }
            val text = tryDecode(data, width, height, manual).orEmpty()
            if (text.isNotEmpty() && !found) {
                found = true
                runOnUiThread {
                    guideView.text = tr("qr_scanned")
                    setResult(
                        RESULT_OK,
                        Intent().putExtra("qrText", text)
                    )
                    finish()
                }
            } else if (manual && !found) {
                runOnUiThread {
                    guideView.text = tr("qr_scan_fail")
                }
            }
        } catch (e: Exception) {
            // 1フレームの失敗は次のフレームで再試行する
        } finally {
            decoding = false
            image.close()
        }
    }

    // プレビューが伸び縮みしないよう中心で切り取る変換
    private fun configureTransform(viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val rotation = windowManager.defaultDisplay.rotation
        val matrix = Matrix()
        val viewRect = RectF(
            0f, 0f, viewWidth.toFloat(), viewHeight.toFloat()
        )
        val bufferRect = RectF(
            0f, 0f,
            previewSize.height.toFloat(), previewSize.width.toFloat()
        )
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()
        if (rotation == Surface.ROTATION_90 ||
            rotation == Surface.ROTATION_270
        ) {
            bufferRect.offset(
                centerX - bufferRect.centerX(),
                centerY - bufferRect.centerY()
            )
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
            val scale = max(
                viewHeight.toFloat() / previewSize.height.toFloat(),
                viewWidth.toFloat() / previewSize.width.toFloat()
            )
            matrix.postScale(scale, scale, centerX, centerY)
            matrix.postRotate(
                (90 * (rotation - 2)).toFloat(), centerX, centerY
            )
        } else if (rotation == Surface.ROTATION_180) {
            matrix.postRotate(180f, centerX, centerY)
        }
        textureView.setTransform(matrix)
    }
}
