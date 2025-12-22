package com.example.project23arcore.ar

import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.project23arcore.R
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.sceneform.ArSceneView
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ShapeFactory

/**
 * 5) Environmental understanding – AR içi navigasyon
 *
 * Kullanıcıya sahne içinde waypoint'ler yerleştirerek bir rota oluşturma imkânı verir.
 * AnchorNode'lar arasında çizilen silindirik çizgiler, gerçek dünyada takip edilecek yolu temsil eder.
 */
class NavigationController(
    private val overlay: View
) {

    private val statusView: TextView = overlay.findViewById(R.id.navigationStatus)
    private val addWaypointButton: Button = overlay.findViewById(R.id.addWaypointButton)

    private val anchorNodes = mutableListOf<AnchorNode>()
    private val lineNodes = mutableListOf<com.google.ar.sceneform.Node>()
    private var waitingForTap = false
    private var sceneView: ArSceneView? = null

    init {
        // Navigasyon overlay'i başlangıçta kapalıdır.
        overlay.isVisible = false
    }

    /**
     * ArHostFragment.setupScene içinde sahne ile bağlanır ve
     * "Add waypoint" butonunun davranışını tanımlar.
     */
    fun bind(sceneView: ArSceneView) {
        this.sceneView = sceneView
        addWaypointButton.setOnClickListener {
            waitingForTap = true
            statusView.text = overlay.context.getString(R.string.navigation_tap_waypoint)
        }
    }

    /**
     * Navigasyon modunu açıp kapar; açıkken kullanıcı waypoint ekleyebilir.
     */
    fun toggleNavigationMode() {
        overlay.isVisible = !overlay.isVisible
        statusView.text = if (overlay.isVisible) {
            overlay.context.getString(R.string.navigation_ready)
        } else {
            overlay.context.getString(R.string.navigation_idle)
        }
    }

    /**
     * Kullanıcı, "Add waypoint" tıklandıktan sonra düzleme dokunursa
     * o noktaya bir Anchor oluşturup waypoint olarak ekler ve gerekiyorsa
     * bir önceki noktayla arasına çizgi çizer.
     */
    fun onTap(hitResult: HitResult): Boolean {
        if (!overlay.isVisible) return false
        val anchor = hitResult.createAnchor()
        val scene = sceneView?.scene ?: return false

        val node = AnchorNode(anchor).apply {
            setParent(scene)
        }
        anchorNodes.add(node)
        statusView.text = overlay.context.getString(R.string.navigation_waypoint_added, anchorNodes.size)

        addMarker(node)
        if (anchorNodes.size >= 2) {
            drawSegment(anchorNodes[anchorNodes.size - 2], node)
        }
        return true
    }

    fun onFrame(frame: Frame) {
        // Future: update path guidance relative to camera pose.
    }

    /**
     * Her waypoint için sahnede küçük turuncu bir küre oluşturur.
     */
    private fun addMarker(node: AnchorNode) {
        MaterialFactory.makeOpaqueWithColor(
            overlay.context,
            com.google.ar.sceneform.rendering.Color(1f, 0.6f, 0f, 0.9f)
        ).thenAccept { material ->
            val sphere = ShapeFactory.makeSphere(0.02f, Vector3.zero(), material)
            com.google.ar.sceneform.Node().apply {
                renderable = sphere
                setParent(node)
            }
        }
    }

    /**
     * İki waypoint arasında, uzunluğu aradaki mesafeye göre ayarlanmış
     * ince bir silindir çizerek rota segmentini görselleştirir.
     */
    private fun drawSegment(from: AnchorNode, to: AnchorNode) {
        val scene = sceneView?.scene ?: return
        val start = from.worldPosition
        val end = to.worldPosition
        val difference = Vector3.subtract(end, start)
        val length = difference.length()
        if (length <= 0f) return

        val midpoint = Vector3.add(start, end).scaled(0.5f)
        
        // Calculate rotation to align cylinder with the line between points
        // Cylinder is created along Y-axis, so we need to rotate it to point along the direction
        val direction = difference.normalized()
        val up = Vector3.up()
        
        // Use cross product to find rotation axis and angle
        val rotationAxis = Vector3.cross(up, direction)
        val dot = Vector3.dot(up, direction)
        val angle = Math.acos(dot.toDouble()).toFloat()
        
        val rotation = if (rotationAxis.length() > 0.001f) {
            Quaternion.axisAngle(rotationAxis.normalized(), Math.toDegrees(angle.toDouble()).toFloat())
        } else {
            Quaternion.identity()
        }

        MaterialFactory.makeOpaqueWithColor(
            overlay.context,
            com.google.ar.sceneform.rendering.Color(0f, 0.7f, 1f, 0.8f)
        ).thenAccept { material ->
            val cylinder = ShapeFactory.makeCylinder(0.01f, length, Vector3.zero(), material)
            com.google.ar.sceneform.Node().apply {
                renderable = cylinder
                worldPosition = midpoint
                worldRotation = rotation
                setParent(scene)
                lineNodes.add(this)
            }
        }
    }

    /**
     * Mevcut waypoint'leri dışa aktarır.
     */
    fun exportWaypoints(): List<WaypointData> {
        return anchorNodes.map { node ->
            val pos = node.worldPosition
            WaypointData(pos.x, pos.y, pos.z)
        }
    }

    /**
     * Waypoint'leri geri yükler ve aralarına çizgi çizer.
     */
    fun importWaypoints(waypoints: List<WaypointData>) {
        val scene = sceneView?.scene ?: return
        
        // Önce mevcut waypoint'leri temizle
        anchorNodes.forEach { it.setParent(null) }
        anchorNodes.clear()
        lineNodes.forEach { it.setParent(null) }
        lineNodes.clear()
        
        // Waypoint'leri yeniden oluştur
        waypoints.forEachIndexed { index, wp ->
            val node = com.google.ar.sceneform.Node().apply {
                worldPosition = Vector3(wp.x, wp.y, wp.z)
                setParent(scene)
            }
            
            // Marker ekle
            MaterialFactory.makeOpaqueWithColor(
                overlay.context,
                com.google.ar.sceneform.rendering.Color(0f, 1f, 0.5f, 1f)
            ).thenAccept { material ->
                val sphere = ShapeFactory.makeSphere(0.02f, Vector3.zero(), material)
                com.google.ar.sceneform.Node().apply {
                    renderable = sphere
                    setParent(node)
                }
            }
            
            // Çizgi çiz (önceki ile arasında)
            if (index > 0) {
                val prevPos = Vector3(waypoints[index - 1].x, waypoints[index - 1].y, waypoints[index - 1].z)
                val currPos = Vector3(wp.x, wp.y, wp.z)
                drawRestoredSegment(prevPos, currPos)
            }
        }
        
        statusView.text = overlay.context.getString(R.string.navigation_waypoint_added, waypoints.size)
    }

    /**
     * Yüklenen waypoint'ler arasında çizgi çizer.
     */
    private fun drawRestoredSegment(start: Vector3, end: Vector3) {
        val scene = sceneView?.scene ?: return
        val difference = Vector3.subtract(end, start)
        val length = difference.length()
        if (length <= 0f) return

        val midpoint = Vector3.add(start, end).scaled(0.5f)
        val direction = difference.normalized()
        val up = Vector3.up()
        val rotationAxis = Vector3.cross(up, direction)
        val dot = Vector3.dot(up, direction)
        val angle = Math.acos(dot.toDouble()).toFloat()
        
        val rotation = if (rotationAxis.length() > 0.001f) {
            Quaternion.axisAngle(rotationAxis.normalized(), Math.toDegrees(angle.toDouble()).toFloat())
        } else {
            Quaternion.identity()
        }

        MaterialFactory.makeOpaqueWithColor(
            overlay.context,
            com.google.ar.sceneform.rendering.Color(0f, 0.7f, 1f, 0.8f)
        ).thenAccept { material ->
            val cylinder = ShapeFactory.makeCylinder(0.01f, length, Vector3.zero(), material)
            com.google.ar.sceneform.Node().apply {
                renderable = cylinder
                worldPosition = midpoint
                worldRotation = rotation
                setParent(scene)
                lineNodes.add(this)
            }
        }
    }
}

