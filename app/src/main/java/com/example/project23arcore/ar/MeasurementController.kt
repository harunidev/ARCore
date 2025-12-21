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
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.ArSceneView
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ShapeFactory
import com.google.ar.sceneform.rendering.ViewRenderable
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
    
    // Nodes for 3D visualization
    private var startNode: AnchorNode? = null
    private var endNode: AnchorNode? = null
    private var lineNode: Node? = null
    private var labelNode: Node? = null
    private var isSaved = false  // When true, don't clear visualization on mode toggle

    // Scene references
    private var sceneView: ArSceneView? = null

    fun bind(sceneView: ArSceneView) {
        this.sceneView = sceneView
        saveButton.setOnClickListener {
            val distance = currentDistanceMeters() ?: return@setOnClickListener
            store.persistMeasurement(distance)
            isSaved = true  // Mark as saved so it won't be cleared
            android.widget.Toast.makeText(
                overlayView.context,
                "Ölçüm kaydedildi: ${String.format("%.2f", distance)} m",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun toggleMeasurementMode() {
        isActive = !isActive
        overlayView.isVisible = isActive
        // Only clear if not saved
        if (!isActive && !isSaved) {
            clearMeasurement()
        }
    }

    fun onTap(hitResult: HitResult): Boolean {
        if (!isActive || sceneView == null) return false

        val anchor = hitResult.createAnchor()

        if (startNode == null) {
            // Place first point
            startNode = AnchorNode(anchor).apply {
                setParent(sceneView!!.scene)
            }
            addSphere(startNode!!)
            valueView.text = overlayView.context.getString(R.string.measurement_first_point)
        } else if (endNode == null) {
            // Place second point
            endNode = AnchorNode(anchor).apply {
                setParent(sceneView!!.scene)
            }
            addSphere(endNode!!)
            drawLine()
            updateMeasurementText()
        } else {
            // Reset for new measurement
            clearMeasurement()
            startNode = AnchorNode(anchor).apply {
                setParent(sceneView!!.scene)
            }
            addSphere(startNode!!)
            valueView.text = overlayView.context.getString(R.string.measurement_first_point)
        }
        return true
    }

    fun onFrame(frame: Frame) {
        // Dynamic updates if needed, currently static after placement
    }

    private fun addSphere(parent: AnchorNode) {
        MaterialFactory.makeOpaqueWithColor(overlayView.context, com.google.ar.sceneform.rendering.Color(android.graphics.Color.CYAN))
            .thenAccept { material ->
                val sphere = ShapeFactory.makeSphere(0.015f, Vector3.zero(), material)
                Node().apply {
                    setParent(parent)
                    renderable = sphere
                }
            }
    }

    private fun drawLine() {
        val start = startNode ?: return
        val end = endNode ?: return
        val scene = sceneView?.scene ?: return

        // Calculate difference vector
        val point1 = start.worldPosition
        val point2 = end.worldPosition
        val difference = Vector3.subtract(point2, point1)
        val length = difference.length()
        if (length <= 0f) return

        val midpoint = Vector3.add(point1, point2).scaled(0.5f)
        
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

        MaterialFactory.makeOpaqueWithColor(overlayView.context, com.google.ar.sceneform.rendering.Color(android.graphics.Color.CYAN))
            .thenAccept { material ->
                val cylinder = ShapeFactory.makeCylinder(0.005f, length, Vector3.zero(), material)
                lineNode = Node().apply {
                    setParent(scene)
                    renderable = cylinder
                    worldPosition = midpoint
                    worldRotation = rotation
                }
            }
    }

    private fun addDistanceLabel(distanceMeters: Float?) {
        val dist = distanceMeters ?: return
        val lineCenter = lineNode?.worldPosition ?: return

        ViewRenderable.builder()
            .setView(overlayView.context, R.layout.item_measurement_label) // Need to create this
            .build()
            .thenAccept { renderable ->
                val textView = renderable.view as TextView
                textView.text = String.format("%.2f m", dist)
                
                labelNode = Node().apply {
                    setParent(sceneView!!.scene)
                    this.renderable = renderable
                    worldPosition = Vector3(lineCenter.x, lineCenter.y + 0.1f, lineCenter.z)
                    // Make text face camera
                    sceneView?.scene?.camera?.let { camera ->
                        val direction = Vector3.subtract(camera.worldPosition, worldPosition)
                        direction.y = 0f
                        worldRotation = Quaternion.lookRotation(direction, Vector3.up())
                    }
                }
            }
    }

    private fun updateMeasurementText(): Float? {
        val distanceMeters = currentDistanceMeters() ?: return null
        valueView.text = overlayView.context.getString(R.string.measurement_value, distanceMeters)
        return distanceMeters
    }

    private fun currentDistanceMeters(): Float? {
        val start = startNode ?: return null
        val end = endNode ?: return null
        
        val dx = start.worldPosition.x - end.worldPosition.x
        val dy = start.worldPosition.y - end.worldPosition.y
        val dz = start.worldPosition.z - end.worldPosition.z
        
        val distance = Math.sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
        return ((distance * 100f).roundToInt() / 100f)
    }

    private fun clearMeasurement() {
        startNode?.let { sceneView?.scene?.removeChild(it); it.anchor?.detach() }
        endNode?.let { sceneView?.scene?.removeChild(it); it.anchor?.detach() }
        lineNode?.let { it.setParent(null) } // Attached to scene or startNode
        labelNode?.let { sceneView?.scene?.removeChild(it) }

        startNode = null
        endNode = null
        lineNode = null
        labelNode = null
        
        valueView.text = overlayView.context.getString(R.string.measurement_placeholder)
    }
}

