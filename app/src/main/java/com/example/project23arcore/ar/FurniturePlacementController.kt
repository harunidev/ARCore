package com.example.project23arcore.ar

import android.content.Context
import android.net.Uri
import android.view.View
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project23arcore.R
import com.example.project23arcore.furniture.FurnitureAdapter
import com.example.project23arcore.furniture.FurnitureCatalog
import com.example.project23arcore.furniture.FurnitureItem
import com.google.ar.core.Anchor
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.sceneform.ArSceneView
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.ux.TransformationSystem
import com.google.ar.sceneform.ux.TransformableNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope

/**
 * 3) 3D object placement & manipulation
 *
 * Mobilya kataloğundan seçilen 3B modeli, kullanıcı düzleme dokunduğunda
 * o noktaya Anchor üzerinden yerleştirir ve TransformableNode ile taşıma/döndürme/ölçekleme imkânı verir.
 */
class FurniturePlacementController(
    private val context: Context,
    private val overlayRoot: View,
    private val renderableManager: RenderableManager
) {
    private val recyclerView: RecyclerView = overlayRoot.findViewById(R.id.furnitureRecyclerView)
    private val scope: CoroutineScope = MainScope()
    private var selectedItem: FurnitureItem? = null
    private var transformationSystem: TransformationSystem? = null
    private var sceneView: ArSceneView? = null
    private var isCatalogVisible = false

    init {
        // Yatay bir RecyclerView içinde mobilya kataloğunu hazırlıyoruz.
        recyclerView.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        recyclerView.adapter = FurnitureAdapter(FurnitureCatalog.items) { item ->
            selectedItem = item
            toggleCatalog(false)
        }
    }

    /**
     * ArHostFragment.setupScene içinde sahne ve TransformationSystem ile bağlanır.
     */
    fun bind(sceneView: ArSceneView, transformationSystem: TransformationSystem) {
        this.sceneView = sceneView
        this.transformationSystem = transformationSystem
    }

    /**
     * Kataloğu açıp kapatmak için kullanılır (UI butonundan tetiklenir).
     */
    fun toggleCatalog(force: Boolean? = null) {
        isCatalogVisible = force ?: !isCatalogVisible
        overlayRoot.isVisible = isCatalogVisible
    }

    fun showCatalog() = toggleCatalog(true)

    fun onFrame(frame: Frame) {
        // İleride çevresel ışık/occlusion gibi iyileştirmeler için frame kullanılabilir.
    }

    /**
     * Kullanıcı AR düzlemine dokunduğunda çağrılır.
     * Seçilmiş bir mobilya varsa, dokunulan noktaya Anchor oluşturup modeli yerleştirir.
     */
    fun onTap(hitResult: HitResult): Boolean {
        val item = selectedItem ?: return false
        val anchor = hitResult.createAnchor()
        placeFurniture(anchor, item)
        return true
    }

    /**
     * Verilen Anchor konumuna seçilen mobilya modelini yerleştirir.
     * Ölçek sınırlarını ayarlayıp TransformableNode ile manipülasyon sağlar.
     */
    private fun placeFurniture(anchor: Anchor, item: FurnitureItem) {
        val scene = sceneView?.scene ?: return
        val transformationSystem = transformationSystem ?: return
        val anchorNode = AnchorNode(anchor).apply {
            setParent(scene)
        }

        renderableManager.loadModel(scope, item.id, Uri.parse(item.assetPath)) { renderable ->
            renderable.isShadowReceiver = true
            renderable.isShadowCaster = true
            TransformableNode(transformationSystem).apply {
                scaleController.minScale = item.scaleMeters * 0.5f
                scaleController.maxScale = item.scaleMeters * 1.5f
                localScale = Vector3(item.scaleMeters, item.scaleMeters, item.scaleMeters)
                this.renderable = renderable
                setParent(anchorNode)
                select()
            }
            addShadowQuad(anchorNode)
        }
    }

    /**
     * Objelerin altına hafif koyu bir disk ekleyerek sahneye daha gerçekçi bir gölge hissi verir.
     */
    private fun addShadowQuad(parent: AnchorNode) {
        MaterialFactory.makeOpaqueWithColor(
            context,
            com.google.ar.sceneform.rendering.Color(0f, 0f, 0f, 0.12f)
        )
            .thenAccept { material ->
                val disk = com.google.ar.sceneform.rendering.ShapeFactory.makeCylinder(
                    0.35f,
                    0.01f,
                    Vector3.zero(),
                    material
                )
                com.google.ar.sceneform.Node().apply {
                    renderable = disk
                    setParent(parent)
                }
            }
    }
}

