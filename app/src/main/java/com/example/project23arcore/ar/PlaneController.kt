package com.example.project23arcore.ar

import android.content.Context
import com.google.ar.core.Frame
import com.google.ar.sceneform.ArSceneView

class PlaneController(private val context: Context) {

    fun configurePlaneRendering(sceneView: ArSceneView) {
        sceneView.planeRenderer.isShadowReceiver = true
        sceneView.planeRenderer.isVisible = true
    }

    fun bind(sceneView: ArSceneView) {
        // Placeholder for future lifecycle bindings.
    }

    fun onFrame(frame: Frame) {
        // Could update UI with plane count or tracking feedback.
    }
}

