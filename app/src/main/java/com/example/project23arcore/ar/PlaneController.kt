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
    private fun configurePlaneRendering(sceneView: ArSceneView) {
        sceneView.planeRenderer.isShadowReceiver = true
        sceneView.planeRenderer.isVisible = true
        // Düzlemlerin her zaman görünür olmasını sağla (tracking dışında bile)
        sceneView.planeRenderer.isEnabled = true
    }

    /**
     * Düzlem renderer'ı etkinleştirip sahne referansını alıyor.
     */
    fun bind(sceneView: ArSceneView) {
        configurePlaneRendering(sceneView)
    }

    /**
     * Her frame çağrılır; düzlem sayısını, tracking durumunu vb. UI'da göstermek için kullanılabilir.
     */
    fun onFrame(frame: Frame) {
        // Could update UI with plane count or tracking feedback.
    }
}

