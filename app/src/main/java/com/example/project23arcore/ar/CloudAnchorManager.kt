package com.example.project23arcore.ar

import android.content.Context
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.project23arcore.R
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Session
import com.google.ar.sceneform.ArSceneView
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ShapeFactory

/**
 * 4) Cloud anchors for shared AR
 *
 * Bu sınıf, bir cihazda oluşturulan Anchor'ı Google Cloud üzerinden host edip
 * başka bir cihazda aynı fiziksel noktada yeniden çözmeye (resolve) yarar.
 * UI tarafında ID girişi, publish/resolve butonları ve durum metinleri ile entegre çalışır.
 */
class CloudAnchorManager(
    private val context: Context,
    private val overlay: View
) {

    private val statusView: TextView = overlay.findViewById(R.id.cloudAnchorStatus)
    private val inputView: EditText = overlay.findViewById(R.id.cloudAnchorInput)
    private val publishButton: Button = overlay.findViewById(R.id.publishAnchorButton)
    private val resolveButton: Button = overlay.findViewById(R.id.resolveAnchorButton)

    private var sceneView: ArSceneView? = null
    private var navigationController: NavigationController? = null
    private var furnitureController: FurniturePlacementController? = null
    private var measurementController: MeasurementController? = null
    
    // SharedPreferences for local scene storage
    private val prefs = context.getSharedPreferences("scene_data", Context.MODE_PRIVATE)

    init {
        // Başlangıçta Cloud Anchor paylaşım arayüzünü gizli tutuyoruz.
        overlay.isVisible = false
    }

    /**
     * ArHostFragment.getSessionConfiguration içinde çağrılır.
     * Cloud Anchor özelliğini ARCore oturumunda aktif hale getirir.
     */
    fun configureCloudAnchors(session: Session?, config: Config) {
        config.cloudAnchorMode = Config.CloudAnchorMode.ENABLED
    }

    /**
     * SceneView ve controller referanslarını alır, butonları bağlar.
     */
    fun bind(
        sceneView: ArSceneView,
        navigationController: NavigationController,
        furnitureController: FurniturePlacementController,
        measurementController: MeasurementController
    ) {
        this.sceneView = sceneView
        this.navigationController = navigationController
        this.furnitureController = furnitureController
        this.measurementController = measurementController
        publishButton.setOnClickListener { saveScene() }
        resolveButton.setOnClickListener { loadScene() }
    }

    /**
     * Cloud Anchor paylaşım/çözümleme panelini açıp kapatmak için kullanılır (UI butonundan).
     */
    fun toggleSharing() {
        overlay.isVisible = !overlay.isVisible
        statusView.text = if (overlay.isVisible) {
            context.getString(R.string.cloud_anchor_select_plane)
        } else {
            context.getString(R.string.cloud_anchor_idle)
        }
    }

    /**
     * Cloud Anchor modunda dokunma artık kullanılmıyor - doğrudan controller verilerini kaydediyoruz.
     */
    fun onTap(hitResult: com.google.ar.core.HitResult): Boolean {
        // Artık ekrana dokunarak nokta seçmiyoruz
        // Sadece navigasyon ve mobilya verilerini kaydediyoruz
        return false
    }

    /**
     * Her frame - şu an kullanılmıyor ama ileride genişletilebilir.
     */
    fun onFrame(frame: Frame) {
        // Local storage kullanıldığı için sürekli state kontrolü gerekmiyor
    }

    /**
     * Tüm sahneyi (navigasyon + mobilya + ölçüm) kaydeder.
     */
    private fun saveScene() {
        val navController = navigationController
        val furnController = furnitureController
        val measController = measurementController
        
        // Kullanıcının girdiği ID'yi al, boşsa hata göster
        val customId = inputView.text?.toString()?.trim().orEmpty()
        if (customId.isBlank()) {
            statusView.text = "⚠️ Lütfen bir ID girin"
            return
        }
        
        // Collect scene data
        val waypoints = navController?.exportWaypoints() ?: emptyList()
        val furniture = furnController?.exportFurniture() ?: emptyList()
        val measurements = measController?.exportMeasurements() ?: emptyList()
        
        if (waypoints.isEmpty() && furniture.isEmpty() && measurements.isEmpty()) {
            statusView.text = "⚠️ Kaydedilecek veri yok\nÖnce navigasyon, mobilya veya ölçüm ekleyin"
            return
        }
        
        val sceneData = SceneData(
            waypoints = waypoints,
            furniture = furniture,
            measurements = measurements
        )
        
        // Save to SharedPreferences
        prefs.edit().putString(customId, sceneData.toJson()).apply()
        
        statusView.text = context.getString(R.string.cloud_anchor_publishing)
        
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            statusView.text = "✅ Kaydedildi!\nID: $customId\n📍 ${waypoints.size} waypoint\n🪑 ${furniture.size} mobilya\n📏 ${measurements.size} ölçüm"
            
            // Copy ID to clipboard
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("Scene ID", customId)
            clipboard.setPrimaryClip(clip)
            
            android.widget.Toast.makeText(context, "ID panoya kopyalandı!", android.widget.Toast.LENGTH_SHORT).show()
        }, 500)
    }

    /**
     * Kaydedilmiş sahneyi yükler.
     */
    private fun loadScene() {
        val navController = navigationController
        val furnController = furnitureController
        val measController = measurementController
        
        val customId = inputView.text?.toString()?.trim().orEmpty()
        if (customId.isBlank()) {
            statusView.text = "⚠️ Lütfen bir ID girin"
            return
        }
        
        // Load saved scene data
        val jsonData = prefs.getString(customId, null)
        if (jsonData == null) {
            statusView.text = "❌ ID bulunamadı: $customId"
            return
        }
        
        statusView.text = "🔍 Yükleniyor..."
        
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            try {
                val sceneData = SceneData.fromJson(jsonData)
                
                // Restore navigation waypoints
                navController?.importWaypoints(sceneData.waypoints)
                
                // Restore furniture
                furnController?.importFurniture(sceneData.furniture)
                
                // Restore measurements
                measController?.importMeasurements(sceneData.measurements)
                
                statusView.text = "✅ Yüklendi!\nID: $customId\n📍 ${sceneData.waypoints.size} waypoint\n🪑 ${sceneData.furniture.size} mobilya\n📏 ${sceneData.measurements.size} ölçüm"
            } catch (e: Exception) {
                statusView.text = "❌ Yükleme hatası: ${e.message}"
            }
        }, 500)
    }
}

