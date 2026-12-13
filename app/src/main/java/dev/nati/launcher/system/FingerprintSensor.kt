package dev.nati.launcher.system

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.view.WindowManager
import java.io.File

/** An under-display fingerprint sensor: centre and radius in current screen pixels. */
data class SensorSpot(val x: Float, val y: Float, val radius: Float)

/**
 * Finds an under-display fingerprint sensor so the lock screen can mark it and keep it clear. Returns null when
 * there is no fingerprint unlock set up, or the sensor is on the side / back (nothing to draw then).
 *
 * There is no public API for the position, so this reads what the platform publishes for its own UI:
 * AOSP's `config_udfps_sensor_props` (Pixel and most AOSP-based phones) and Samsung's sysfs geometry.
 */
object FingerprintSensor {
    fun locate(context: Context): SensorSpot? {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) return null
        // No fingerprint unlock set up: nothing to show (older Android can't tell, so assume it is).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            if (bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) != BiometricManager.BIOMETRIC_SUCCESS) return null
        }
        return fromAosp(context) ?: fromSamsung(context)
    }

    /** [x, y, radius] in the panel's native pixels; scaled when the user runs a lower resolution. */
    private fun fromAosp(context: Context): SensorSpot? = runCatching {
        val res = Resources.getSystem()
        val id = res.getIdentifier("config_udfps_sensor_props", "array", "android")
        if (id == 0) return null
        val p = res.getIntArray(id)
        if (p.size < 3 || p[2] <= 0) return null
        val f = nativeScale(context)
        SensorSpot(p[0] * f, p[1] * f, p[2] * f)
    }.getOrNull()

    /**
     * Samsung: comma-separated millimetres, first the distance from the bottom edge to the sensor centre,
     * then its horizontal offset from centre and, further on, its width.
     */
    private fun fromSamsung(context: Context): SensorSpot? = runCatching {
        val raw = File("/sys/class/fingerprint/fingerprint/position").readText().trim()
        val mm = raw.split(',').mapNotNull { it.trim().toFloatOrNull() }
        if (mm.size < 3 || mm[0] <= 0f) return null
        val dm = context.resources.displayMetrics
        val pxPerMm = dm.ydpi / 25.4f
        val (w, h) = screenPx(context)
        SensorSpot(w / 2f + mm[1] * pxPerMm, h - mm[0] * pxPerMm, (mm.getOrElse(2) { 8f } / 2f) * pxPerMm)
    }.getOrNull()

    private fun screenPx(context: Context): Pair<Int, Int> {
        val b = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        return b.width() to b.height()
    }

    private fun nativeScale(context: Context): Float {
        val display = context.display ?: return 1f
        val native = display.supportedModes.maxOf { it.physicalWidth }
        return screenPx(context).first.toFloat() / native
    }
}
