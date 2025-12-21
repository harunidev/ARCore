package com.example.project23arcore.ar

import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.google.ar.core.Frame
import com.google.ar.sceneform.rendering.ModelRenderable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * 3) 3D object management
 *
 * GLTF modelleri asenkron olarak yükler, cache'ler ve tekrar kullanır.
 * Böylece mobilya yerleştirme sırasında performans artışı ve bellek yönetimi sağlar.
 */
class RenderableManager(private val context: Context) {

    private val cache = ConcurrentHashMap<String, ModelRenderable>()

    /**
     * Verilen anahtar (id) için ModelRenderable'ı cache'ten getirir veya
     * yoksa GLTF dosyasını yükleyip cache'e yazar.
     */
    fun loadModel(scope: CoroutineScope, key: String, uri: Uri, onReady: (ModelRenderable) -> Unit) {
        cache[key]?.let(onReady) ?: scope.launch(Dispatchers.Main) {
            try {
                // For assets, we need to use setSource with the asset path string
                val assetPath = uri.toString()
                ModelRenderable.builder()
                    .setSource(context, Uri.parse("file:///android_asset/$assetPath"))
                    .build()
                    .thenAccept { renderable ->
                        cache[key] = renderable
                        onReady(renderable)
                    }
                    .exceptionally { throwable ->
                        throwable.printStackTrace()
                        android.util.Log.e("RenderableManager", "Model load failed: ${throwable.message}")
                        Toast.makeText(context, context.getString(com.example.project23arcore.R.string.renderable_failed), Toast.LENGTH_SHORT).show()
                        null
                    }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, context.getString(com.example.project23arcore.R.string.renderable_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Her frame çağrılabilir; ileride LOD (Level of Detail) veya ışık optimizasyonu
     * gibi işlemler yapmak için iskelet hazırdır.
     */
    fun onFrame(frame: Frame) {
        // For future LOD management or lighting tweaks per frame.
    }
}

