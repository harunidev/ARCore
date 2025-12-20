package com.example.project23arcore.ar

import android.content.Context
import com.google.ar.core.Frame
import com.google.ar.sceneform.ArSceneView

/**
 * 2) Plane detection & visualization
 *
 * Bu sınıf, Sceneform'un düzlem renderer'ını konfigure ederek
 * ARCore'un bulduğu düzlemleri kullanıcıya görsel olarak gösterir.
 */
class PlaneController(private val context: Context) {

    /**
     * Düzlemlerin sahnede nasıl görüneceğini ayarlıyoruz.
     * ArHostFragment.getSessionConfiguration içindeki planeFindingMode ile birlikte çalışır.
     */
    fun configurePlaneRendering(sceneView: ArSceneView) {
        sceneView.planeRenderer.isShadowReceiver = true
        sceneView.planeRenderer.isVisible = true
    }

    /**
     * Gerekirse ileride lifecycle / listener bağlamak için sahne referansını alabilir.
     */
    fun bind(sceneView: ArSceneView) {
        // Placeholder for future lifecycle bindings.
    }

    /**
     * Her frame çağrılır; düzlem sayısını, tracking durumunu vb. UI'da göstermek için kullanılabilir.
     */
    fun onFrame(frame: Frame) {
        // Could update UI with plane count or tracking feedback.
    }
}

