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
    
    // Track placed furniture for export
    private data class PlacedFurniture(
        val node: AnchorNode,
        val item: FurnitureItem
    )
    private val placedFurnitureList = mutableListOf<PlacedFurniture>()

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

        // Try to load GLB model, fallback to placeholder shape if not found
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
        
        // Create realistic primitive furniture shape
        createFurnitureShape(anchorNode, item, transformationSystem)
        
        // Track for export
        placedFurnitureList.add(PlacedFurniture(anchorNode, item))
    }
    
    /**
     * Creates furniture using primitive shapes based on item type
     */
    private fun createFurnitureShape(anchorNode: AnchorNode, item: FurnitureItem, transformationSystem: TransformationSystem) {
        when (item.id) {
            "chair_modern" -> createChair(anchorNode, transformationSystem, item.scaleMeters)
            "sofa_mid" -> createSofa(anchorNode, transformationSystem, item.scaleMeters)
            "table_low" -> createTable(anchorNode, transformationSystem, item.scaleMeters)
            else -> createGenericCube(anchorNode, transformationSystem, item.scaleMeters)
        }
    }
    
    /**
     * Chair: 4 legs + seat + backrest
     */
    private fun createChair(parent: AnchorNode, ts: TransformationSystem, scale: Float) {
        val woodColor = com.google.ar.sceneform.rendering.Color(0.55f, 0.35f, 0.15f, 1f)
        val cushionColor = com.google.ar.sceneform.rendering.Color(0.8f, 0.2f, 0.2f, 1f)
        
        MaterialFactory.makeOpaqueWithColor(context, woodColor).thenAccept { woodMat ->
            MaterialFactory.makeOpaqueWithColor(context, cushionColor).thenAccept { cushionMat ->
                val chairNode = TransformableNode(ts).apply {
                    scaleController.minScale = scale * 0.5f
                    scaleController.maxScale = scale * 1.5f
                    localScale = Vector3(scale, scale, scale)
                    setParent(parent)
                    select()
                }
                
                // 4 Legs
                val legHeight = 0.2f
                val legRadius = 0.015f
                val legPositions = listOf(
                    Vector3(-0.08f, legHeight/2, -0.08f),
                    Vector3(0.08f, legHeight/2, -0.08f),
                    Vector3(-0.08f, legHeight/2, 0.08f),
                    Vector3(0.08f, legHeight/2, 0.08f)
                )
                legPositions.forEach { pos ->
                    val leg = com.google.ar.sceneform.rendering.ShapeFactory.makeCylinder(legRadius, legHeight, Vector3.zero(), woodMat)
                    com.google.ar.sceneform.Node().apply {
                        renderable = leg
                        localPosition = pos
                        setParent(chairNode)
                    }
                }
                
                // Seat
                val seat = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.2f, 0.03f, 0.2f), Vector3.zero(), cushionMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = seat
                    localPosition = Vector3(0f, legHeight + 0.015f, 0f)
                    setParent(chairNode)
                }
                
                // Backrest
                val back = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.2f, 0.15f, 0.02f), Vector3.zero(), woodMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = back
                    localPosition = Vector3(0f, legHeight + 0.1f, -0.09f)
                    setParent(chairNode)
                }
            }
        }
    }
    
    /**
     * Sofa: base + 2 cushions + armrests
     */
    private fun createSofa(parent: AnchorNode, ts: TransformationSystem, scale: Float) {
        val frameColor = com.google.ar.sceneform.rendering.Color(0.3f, 0.25f, 0.2f, 1f)
        val cushionColor = com.google.ar.sceneform.rendering.Color(0.2f, 0.4f, 0.7f, 1f)
        
        MaterialFactory.makeOpaqueWithColor(context, frameColor).thenAccept { frameMat ->
            MaterialFactory.makeOpaqueWithColor(context, cushionColor).thenAccept { cushionMat ->
                val sofaNode = TransformableNode(ts).apply {
                    scaleController.minScale = scale * 0.5f
                    scaleController.maxScale = scale * 1.5f
                    localScale = Vector3(scale, scale, scale)
                    setParent(parent)
                    select()
                }
                
                // Base
                val base = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.5f, 0.08f, 0.25f), Vector3.zero(), frameMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = base
                    localPosition = Vector3(0f, 0.04f, 0f)
                    setParent(sofaNode)
                }
                
                // Seat cushions
                val cushion1 = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.22f, 0.06f, 0.2f), Vector3.zero(), cushionMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = cushion1
                    localPosition = Vector3(-0.12f, 0.11f, 0.02f)
                    setParent(sofaNode)
                }
                val cushion2 = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.22f, 0.06f, 0.2f), Vector3.zero(), cushionMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = cushion2
                    localPosition = Vector3(0.12f, 0.11f, 0.02f)
                    setParent(sofaNode)
                }
                
                // Backrest
                val backrest = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.5f, 0.15f, 0.05f), Vector3.zero(), cushionMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = backrest
                    localPosition = Vector3(0f, 0.155f, -0.1f)
                    setParent(sofaNode)
                }
                
                // Armrests
                val armL = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.04f, 0.1f, 0.2f), Vector3.zero(), frameMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = armL
                    localPosition = Vector3(-0.27f, 0.13f, 0f)
                    setParent(sofaNode)
                }
                val armR = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.04f, 0.1f, 0.2f), Vector3.zero(), frameMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = armR
                    localPosition = Vector3(0.27f, 0.13f, 0f)
                    setParent(sofaNode)
                }
            }
        }
    }
    
    /**
     * Table: 4 legs + top surface
     */
    private fun createTable(parent: AnchorNode, ts: TransformationSystem, scale: Float) {
        val woodColor = com.google.ar.sceneform.rendering.Color(0.4f, 0.28f, 0.15f, 1f)
        
        MaterialFactory.makeOpaqueWithColor(context, woodColor).thenAccept { mat ->
            val tableNode = TransformableNode(ts).apply {
                scaleController.minScale = scale * 0.5f
                scaleController.maxScale = scale * 1.5f
                localScale = Vector3(scale, scale, scale)
                setParent(parent)
                select()
            }
            
            val legHeight = 0.18f
            val legRadius = 0.012f
            
            // 4 Legs
            val legPositions = listOf(
                Vector3(-0.18f, legHeight/2, -0.1f),
                Vector3(0.18f, legHeight/2, -0.1f),
                Vector3(-0.18f, legHeight/2, 0.1f),
                Vector3(0.18f, legHeight/2, 0.1f)
            )
            legPositions.forEach { pos ->
                val leg = com.google.ar.sceneform.rendering.ShapeFactory.makeCylinder(legRadius, legHeight, Vector3.zero(), mat)
                com.google.ar.sceneform.Node().apply {
                    renderable = leg
                    localPosition = pos
                    setParent(tableNode)
                }
            }
            
            // Table top
            val top = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.45f, 0.025f, 0.28f), Vector3.zero(), mat)
            com.google.ar.sceneform.Node().apply {
                renderable = top
                localPosition = Vector3(0f, legHeight + 0.0125f, 0f)
                setParent(tableNode)
            }
        }
    }
    
    private fun createGenericCube(parent: AnchorNode, ts: TransformationSystem, scale: Float) {
        val color = com.google.ar.sceneform.rendering.Color(0.5f, 0.5f, 0.5f, 1f)
        MaterialFactory.makeOpaqueWithColor(context, color).thenAccept { mat ->
            val cube = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.2f, 0.2f, 0.2f), Vector3.zero(), mat)
            TransformableNode(ts).apply {
                scaleController.minScale = scale * 0.5f
                scaleController.maxScale = scale * 1.5f
                localScale = Vector3(scale, scale, scale)
                this.renderable = cube
                setParent(parent)
                select()
            }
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

    /**
     * Yerleştirilmiş mobilyaları dışa aktarır.
     */
    fun exportFurniture(): List<FurnitureData> {
        return placedFurnitureList.map { placed ->
            val pos = placed.node.worldPosition
            val rot = placed.node.worldRotation
            val scale = placed.node.localScale.x
            FurnitureData(
                itemId = placed.item.id,
                x = pos.x, y = pos.y, z = pos.z,
                rotX = rot.x, rotY = rot.y, rotZ = rot.z, rotW = rot.w,
                scale = scale
            )
        }
    }

    /**
     * Mobilyaları geri yükler.
     */
    fun importFurniture(furnitureList: List<FurnitureData>) {
        val scene = sceneView?.scene ?: return
        val ts = transformationSystem ?: return
        
        furnitureList.forEach { data ->
            val item = FurnitureCatalog.items.find { it.id == data.itemId } ?: return@forEach
            
            // Create node at saved position
            val node = com.google.ar.sceneform.Node().apply {
                worldPosition = Vector3(data.x, data.y, data.z)
                worldRotation = com.google.ar.sceneform.math.Quaternion(data.rotX, data.rotY, data.rotZ, data.rotW)
                setParent(scene)
            }
            
            // Create furniture shape
            when (item.id) {
                "chair_modern" -> createRestoredChair(node, data.scale)
                "sofa_mid" -> createRestoredSofa(node, data.scale)
                "table_low" -> createRestoredTable(node, data.scale)
                else -> createRestoredCube(node, data.scale)
            }
        }
    }
    
    private fun createRestoredChair(parent: com.google.ar.sceneform.Node, scale: Float) {
        val woodColor = com.google.ar.sceneform.rendering.Color(0.55f, 0.35f, 0.15f, 1f)
        val cushionColor = com.google.ar.sceneform.rendering.Color(0.8f, 0.2f, 0.2f, 1f)
        
        MaterialFactory.makeOpaqueWithColor(context, woodColor).thenAccept { woodMat ->
            MaterialFactory.makeOpaqueWithColor(context, cushionColor).thenAccept { cushionMat ->
                val chairNode = com.google.ar.sceneform.Node().apply {
                    localScale = Vector3(scale, scale, scale)
                    setParent(parent)
                }
                
                val legHeight = 0.2f
                val legRadius = 0.015f
                val legPositions = listOf(
                    Vector3(-0.08f, legHeight/2, -0.08f),
                    Vector3(0.08f, legHeight/2, -0.08f),
                    Vector3(-0.08f, legHeight/2, 0.08f),
                    Vector3(0.08f, legHeight/2, 0.08f)
                )
                legPositions.forEach { pos ->
                    val leg = com.google.ar.sceneform.rendering.ShapeFactory.makeCylinder(legRadius, legHeight, Vector3.zero(), woodMat)
                    com.google.ar.sceneform.Node().apply {
                        renderable = leg
                        localPosition = pos
                        setParent(chairNode)
                    }
                }
                
                val seat = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.2f, 0.03f, 0.2f), Vector3.zero(), cushionMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = seat
                    localPosition = Vector3(0f, legHeight + 0.015f, 0f)
                    setParent(chairNode)
                }
                
                val back = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.2f, 0.15f, 0.02f), Vector3.zero(), woodMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = back
                    localPosition = Vector3(0f, legHeight + 0.1f, -0.09f)
                    setParent(chairNode)
                }
            }
        }
    }
    
    private fun createRestoredSofa(parent: com.google.ar.sceneform.Node, scale: Float) {
        val frameColor = com.google.ar.sceneform.rendering.Color(0.3f, 0.25f, 0.2f, 1f)
        val cushionColor = com.google.ar.sceneform.rendering.Color(0.2f, 0.4f, 0.7f, 1f)
        
        MaterialFactory.makeOpaqueWithColor(context, frameColor).thenAccept { frameMat ->
            MaterialFactory.makeOpaqueWithColor(context, cushionColor).thenAccept { cushionMat ->
                val sofaNode = com.google.ar.sceneform.Node().apply {
                    localScale = Vector3(scale, scale, scale)
                    setParent(parent)
                }
                
                val base = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.6f, 0.08f, 0.25f), Vector3.zero(), frameMat)
                com.google.ar.sceneform.Node().apply {
                    renderable = base
                    localPosition = Vector3(0f, 0.04f, 0f)
                    setParent(sofaNode)
                }
                
                listOf(-0.14f, 0.14f).forEach { x ->
                    val cushion = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.25f, 0.08f, 0.22f), Vector3.zero(), cushionMat)
                    com.google.ar.sceneform.Node().apply {
                        renderable = cushion
                        localPosition = Vector3(x, 0.12f, 0f)
                        setParent(sofaNode)
                    }
                }
            }
        }
    }
    
    private fun createRestoredTable(parent: com.google.ar.sceneform.Node, scale: Float) {
        val woodColor = com.google.ar.sceneform.rendering.Color(0.6f, 0.4f, 0.2f, 1f)
        
        MaterialFactory.makeOpaqueWithColor(context, woodColor).thenAccept { mat ->
            val tableNode = com.google.ar.sceneform.Node().apply {
                localScale = Vector3(scale, scale, scale)
                setParent(parent)
            }
            
            val legHeight = 0.18f
            val legRadius = 0.012f
            val legPositions = listOf(
                Vector3(-0.2f, legHeight/2, -0.12f),
                Vector3(0.2f, legHeight/2, -0.12f),
                Vector3(-0.2f, legHeight/2, 0.12f),
                Vector3(0.2f, legHeight/2, 0.12f)
            )
            legPositions.forEach { pos ->
                val leg = com.google.ar.sceneform.rendering.ShapeFactory.makeCylinder(legRadius, legHeight, Vector3.zero(), mat)
                com.google.ar.sceneform.Node().apply {
                    renderable = leg
                    localPosition = pos
                    setParent(tableNode)
                }
            }
            
            val top = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(Vector3(0.5f, 0.025f, 0.3f), Vector3.zero(), mat)
            com.google.ar.sceneform.Node().apply {
                renderable = top
                localPosition = Vector3(0f, legHeight + 0.0125f, 0f)
                setParent(tableNode)
            }
        }
    }
    
    private fun createRestoredCube(parent: com.google.ar.sceneform.Node, scale: Float) {
        MaterialFactory.makeOpaqueWithColor(
            context,
            com.google.ar.sceneform.rendering.Color(0.5f, 0.5f, 0.5f, 1f)
        ).thenAccept { material ->
            val cube = com.google.ar.sceneform.rendering.ShapeFactory.makeCube(
                Vector3(0.2f, 0.2f, 0.2f),
                Vector3.zero(),
                material
            )
            com.google.ar.sceneform.Node().apply {
                renderable = cube
                localScale = Vector3(scale, scale, scale)
                setParent(parent)
            }
        }
    }
}

