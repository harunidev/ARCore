package com.example.project23arcore.ar

import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.project23arcore.R
import com.example.project23arcore.storage.MeasurementStore
import com.google.ar.core.Anchor
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.sceneform.ArSceneView
import kotlin.math.roundToInt

/**
 * 5) Environmental understanding – mesafe ölçümü
 *
 * Kullanıcının sahnede iki nokta seçmesine izin verir ve bu noktalar arasındaki
 * gerçek dünya mesafesini (metre cinsinden) hesaplayıp gösterir.
 */
class MeasurementController(private val overlayView: View) {

    private val valueView: TextView = overlayView.findViewById(R.id.measurementValue)
    private val saveButton: Button = overlayView.findViewById(R.id.saveMeasurementButton)
    private val store = MeasurementStore(overlayView.context)

    private var isActive = false
    private var firstAnchor: Anchor? = null
    private var secondAnchor: Anchor? = null

    /**
     * ArHostFragment.setupScene içinde sahne ile bağlanır,
     * kaydetme butonu tıklandığında ölçümü local storage'a yazmak için kullanılır.
     */
    fun bind(sceneView: ArSceneView) {
        saveButton.setOnClickListener {
            val distance = currentDistanceMeters() ?: return@setOnClickListener
            store.persistMeasurement(distance)
        }
    }

    /**
     * Ölçüm modunu açıp kapar; açıkken overlay görünür ve kullanıcı iki nokta seçebilir.
     */
    fun toggleMeasurementMode() {
        isActive = !isActive
        overlayView.isVisible = isActive
        if (!isActive) {
            clearAnchors()
        }
    }

    /**
     * Ölçüm modu aktifken, ilk dokunuşta birinci anchor'ı,
     * ikinci dokunuşta ikinci anchor'ı oluşturur ve aradaki mesafeyi hesaplar.
     */
    fun onTap(hitResult: HitResult): Boolean {
        if (!isActive) return false

        val newAnchor = hitResult.createAnchor()
        if (firstAnchor == null) {
            firstAnchor = newAnchor
            valueView.text = overlayView.context.getString(R.string.measurement_first_point)
            return true
        }

        secondAnchor = newAnchor
        updateMeasurementText()
        return true
    }

    /**
     * İkinci nokta seçildikten sonra her frame'de mesafeyi yeniden hesaplayıp UI'ı günceller.
     */
    fun onFrame(frame: Frame) {
        if (!isActive || secondAnchor == null) return
        updateMeasurementText()
    }

    /**
     * Hesaplanan mesafeyi TextView üzerinde (ör. 1.23 m) gösterir.
     */
    private fun updateMeasurementText() {
        val distanceMeters = currentDistanceMeters() ?: return
        valueView.text = overlayView.context.getString(
            R.string.measurement_value,
            distanceMeters
        )
    }

    /**
     * İki Anchor'ın pose'larından 3B öklid mesafeyi metre cinsinden hesaplar
     * ve iki ondalık basamağa yuvarlar.
     */
    private fun currentDistanceMeters(): Float? {
        val firstPose = firstAnchor?.pose ?: return null
        val secondPose = secondAnchor?.pose ?: return null
        val dx = secondPose.tx() - firstPose.tx()
        val dy = secondPose.ty() - firstPose.ty()
        val dz = secondPose.tz() - firstPose.tz()
        val distance = Math.sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
        return ((distance * 100f).roundToInt() / 100f)
    }

    /**
     * Ölçüm modundan çıkarken anchor'ları serbest bırakır ve UI metnini sıfırlar.
     */
    private fun clearAnchors() {
        firstAnchor?.detach()
        secondAnchor?.detach()
        firstAnchor = null
        secondAnchor = null
        valueView.text = overlayView.context.getString(R.string.measurement_placeholder)
    }
}

