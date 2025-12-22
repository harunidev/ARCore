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
    
    // Nodes for 3D visualization of the CURRENT active measurement
    private var startNode: AnchorNode? = null
    private var endNode: AnchorNode? = null
    private var lineNode: Node? = null
    
    // Store completed measurements
    private data class CompletedMeasurement(
        val startNode: Node,
        val endNode: Node,
        val lineNode: Node,
        val labelNode: Node,
        val distance: Float
    )
    private val completedMeasurements = mutableListOf<CompletedMeasurement>()

    // Scene references
    private var sceneView: ArSceneView? = null

    fun bind(sceneView: ArSceneView) {
        this.sceneView = sceneView
        saveButton.setOnClickListener {
            saveCurrentMeasurement()
        }
    }

    private fun saveCurrentMeasurement() {
        val start = startNode ?: return
        val end = endNode ?: return
        val line = lineNode ?: return
        val distance = currentDistanceMeters() ?: return
        
        // Add permanent label
        addPersistentLabel(distance, line.worldPosition, line.worldRotation) { labelNode ->
             // Add to list
            val completed = CompletedMeasurement(start, end, line, labelNode, distance)
            completedMeasurements.add(completed)
            
            // Clear current references so they aren't removed by clearActiveMeasurement
            startNode = null
            endNode = null
            lineNode = null
            
            // Reset UI for next measurement
            valueView.text = overlayView.context.getString(R.string.measurement_placeholder)
            
            store.persistMeasurement(distance)
            
            android.widget.Toast.makeText(
                overlayView.context,
                "Ölçüm kaydedildi: ${String.format("%.2f", distance)} m",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun addPersistentLabel(distance: Float, position: Vector3, rotation: Quaternion, onComplete: (Node) -> Unit) {
        ViewRenderable.builder()
            .setView(overlayView.context, R.layout.view_measurement_label)
            .build()
            .thenAccept { renderable ->
                val textView = renderable.view as TextView
                textView.text = String.format("%.2f m", distance)
                
                val labelNode = Node().apply {
                    setParent(sceneView!!.scene)
                    this.renderable = renderable
                    worldPosition = Vector3(position.x, position.y + 0.05f, position.z)
                    worldRotation = rotation // Align with line? Or custom implementation below
                }
                
                // Make text face camera (billboard effect)
                sceneView?.scene?.addOnUpdateListener {
                    sceneView?.scene?.camera?.let { camera ->
                        val direction = Vector3.subtract(camera.worldPosition, labelNode.worldPosition)
                        direction.y = 0f
                        if (direction.length() > 0.001f) {
                            labelNode.worldRotation = Quaternion.lookRotation(direction, Vector3.up())
                        }
                    }
                }
                onComplete(labelNode)
            }
    }

    fun toggleMeasurementMode() {
        isActive = !isActive
        overlayView.isVisible = isActive
        if (!isActive) {
            clearActiveMeasurement()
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
            valueView.append("\n(Kaydetmek için butona basın)")
        } else {
            // Start new measurement (clear UN-SAVED active nodes first)
            clearActiveMeasurement()
            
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

    private fun clearActiveMeasurement() {
        startNode?.let { sceneView?.scene?.removeChild(it); it.anchor?.detach() }
        endNode?.let { sceneView?.scene?.removeChild(it); it.anchor?.detach() }
        lineNode?.let { it.setParent(null) } 

        startNode = null
        endNode = null
        lineNode = null
        
        valueView.text = overlayView.context.getString(R.string.measurement_placeholder)
    }
    
    // Optional: method to clear everything if needed
    fun clearAll() {
        clearActiveMeasurement()
        completedMeasurements.forEach { 
             it.startNode.setParent(null)
             it.endNode.setParent(null)
             it.lineNode.setParent(null)
             it.labelNode.setParent(null)
        }
        completedMeasurements.clear()
    }

    /**
     * Mevcut ölçümü dışa aktarır.
     */
    fun exportMeasurements(): List<MeasurementData> {
        // Export completed measurements
        return completedMeasurements.map { measurement ->
            val start = measurement.startNode.worldPosition
            val end = measurement.endNode.worldPosition
            MeasurementData(
                startX = start.x, startY = start.y, startZ = start.z,
                endX = end.x, endY = end.y, endZ = end.z
            )
        }
    }

    fun importMeasurements(measurements: List<MeasurementData>) {
        val scene = sceneView?.scene ?: return
        
        // Clear existing including completed ones
        clearAll()
        
        measurements.forEach { data ->
            val startPos = Vector3(data.startX, data.startY, data.startZ)
            val endPos = Vector3(data.endX, data.endY, data.endZ)
            
            // Create nodes
            val sNode = Node().apply { worldPosition = startPos; setParent(scene) }
            val eNode = Node().apply { worldPosition = endPos; setParent(scene) }
            
            // Add Spheres
            MaterialFactory.makeOpaqueWithColor(
                overlayView.context,
                com.google.ar.sceneform.rendering.Color(1f, 0.3f, 0.3f, 1f)
            ).thenAccept { material ->
                val sphere = ShapeFactory.makeSphere(0.015f, Vector3.zero(), material)
                Node().apply { renderable = sphere; setParent(sNode) }
                Node().apply { renderable = sphere; setParent(eNode) }
            }
            
            // Draw line
            drawRestoredLine(startPos, endPos, scene) { lineNode, distance, midpoint, rotation -> 
                 // Create label
                 addPersistentLabel(distance, midpoint, rotation) { labelNode ->
                      completedMeasurements.add(CompletedMeasurement(sNode, eNode, lineNode, labelNode, distance))
                 }
            }
        }
    }
    
    // Updated helper to return line node for storage
    private fun drawRestoredLine(point1: Vector3, point2: Vector3, scene: com.google.ar.sceneform.Scene, onComplete: (Node, Float, Vector3, Quaternion) -> Unit) {
        val difference = Vector3.subtract(point2, point1)
        val length = difference.length()
        if (length <= 0f) return

        val midpoint = Vector3.add(point1, point2).scaled(0.5f)
        val direction = difference.normalized()
        val up = Vector3.up()
        val rotationAxis = Vector3.cross(up, direction)
        val angle = Math.acos(Vector3.dot(up, direction).toDouble()).toFloat()
        
        val rotation = if (rotationAxis.length() > 0.001f) {
            Quaternion.axisAngle(rotationAxis.normalized(), Math.toDegrees(angle.toDouble()).toFloat())
        } else {
            Quaternion.identity()
        }

        MaterialFactory.makeOpaqueWithColor(
            overlayView.context,
            com.google.ar.sceneform.rendering.Color(1f, 0.8f, 0f, 1f)
        ).thenAccept { material ->
            val cylinder = ShapeFactory.makeCylinder(0.005f, length, Vector3.zero(), material)
            val lNode = Node().apply {
                renderable = cylinder
                worldPosition = midpoint
                worldRotation = rotation
                setParent(scene)
            }
            onComplete(lNode, length, midpoint, rotation)
        }
    }

    /**
     * Yüklenen ölçüm noktaları arasında çizgi çizer.
     */
    private fun drawRestoredLine(point1: Vector3, point2: Vector3, scene: com.google.ar.sceneform.Scene) {
        val difference = Vector3.subtract(point2, point1)
        val length = difference.length()
        if (length <= 0f) return

        val midpoint = Vector3.add(point1, point2).scaled(0.5f)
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
            overlayView.context,
            com.google.ar.sceneform.rendering.Color(1f, 0.8f, 0f, 1f)
        ).thenAccept { material ->
            val cylinder = ShapeFactory.makeCylinder(0.005f, length, Vector3.zero(), material)
            Node().apply {
                renderable = cylinder
                worldPosition = midpoint
                worldRotation = rotation
                setParent(scene)
            }
        }
    }
}

