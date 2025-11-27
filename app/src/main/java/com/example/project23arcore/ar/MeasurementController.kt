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

class MeasurementController(private val overlayView: View) {

    private val valueView: TextView = overlayView.findViewById(R.id.measurementValue)
    private val saveButton: Button = overlayView.findViewById(R.id.saveMeasurementButton)
    private val store = MeasurementStore(overlayView.context)

    private var isActive = false
    private var firstAnchor: Anchor? = null
    private var secondAnchor: Anchor? = null

    fun bind(sceneView: ArSceneView) {
        saveButton.setOnClickListener {
            val distance = currentDistanceMeters() ?: return@setOnClickListener
            store.persistMeasurement(distance)
        }
    }

    fun toggleMeasurementMode() {
        isActive = !isActive
        overlayView.isVisible = isActive
        if (!isActive) {
            clearAnchors()
        }
    }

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

    fun onFrame(frame: Frame) {
        if (!isActive || secondAnchor == null) return
        updateMeasurementText()
    }

    private fun updateMeasurementText() {
        val distanceMeters = currentDistanceMeters() ?: return
        valueView.text = overlayView.context.getString(
            R.string.measurement_value,
            distanceMeters
        )
    }

    private fun currentDistanceMeters(): Float? {
        val firstPose = firstAnchor?.pose ?: return null
        val secondPose = secondAnchor?.pose ?: return null
        val dx = secondPose.tx() - firstPose.tx()
        val dy = secondPose.ty() - firstPose.ty()
        val dz = secondPose.tz() - firstPose.tz()
        val distance = Math.sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
        return ((distance * 100f).roundToInt() / 100f)
    }

    private fun clearAnchors() {
        firstAnchor?.detach()
        secondAnchor?.detach()
        firstAnchor = null
        secondAnchor = null
        valueView.text = overlayView.context.getString(R.string.measurement_placeholder)
    }
}

