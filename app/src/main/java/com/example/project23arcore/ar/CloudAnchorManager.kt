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

class CloudAnchorManager(
    private val context: Context,
    private val overlay: View
) {

    private val statusView: TextView = overlay.findViewById(R.id.cloudAnchorStatus)
    private val inputView: EditText = overlay.findViewById(R.id.cloudAnchorInput)
    private val publishButton: Button = overlay.findViewById(R.id.publishAnchorButton)
    private val resolveButton: Button = overlay.findViewById(R.id.resolveAnchorButton)

    private var sceneView: ArSceneView? = null
    private var pendingAnchor: Anchor? = null
    private var hostedAnchor: Anchor? = null
    private var resolvedAnchor: Anchor? = null
    private var resolvedIndicatorShown = false
    private var resolvingId: String? = null

    init {
        overlay.isVisible = false
    }

    fun configureCloudAnchors(session: Session?, config: Config) {
        config.cloudAnchorMode = Config.CloudAnchorMode.ENABLED
    }

    fun bind(sceneView: ArSceneView) {
        this.sceneView = sceneView
        publishButton.setOnClickListener { publishPendingAnchor() }
        resolveButton.setOnClickListener { resolveAnchorById() }
    }

    fun toggleSharing() {
        overlay.isVisible = !overlay.isVisible
        statusView.text = if (overlay.isVisible) {
            context.getString(R.string.cloud_anchor_select_plane)
        } else {
            context.getString(R.string.cloud_anchor_idle)
        }
    }

    fun onTap(hitResult: com.google.ar.core.HitResult): Boolean {
        if (!overlay.isVisible) return false
        pendingAnchor?.detach()
        pendingAnchor = hitResult.createAnchor()
        statusView.text = context.getString(R.string.cloud_anchor_ready_to_publish)
        return true
    }

    fun onFrame(frame: Frame) {
        hostedAnchor?.let { anchor ->
            when (anchor.cloudAnchorState) {
                Anchor.CloudAnchorState.SUCCESS -> {
                    statusView.text = context.getString(
                        R.string.cloud_anchor_hosted,
                        anchor.cloudAnchorId
                    )
                }

                Anchor.CloudAnchorState.ERROR_INTERNAL,
                Anchor.CloudAnchorState.ERROR_NOT_AUTHORIZED,
                Anchor.CloudAnchorState.ERROR_SERVICE_UNAVAILABLE,
                Anchor.CloudAnchorState.ERROR_RESOURCE_EXHAUSTED,
                Anchor.CloudAnchorState.ERROR_API_NOT_AVAILABLE,
                Anchor.CloudAnchorState.ERROR_DATA_INSUFFICIENT,
                Anchor.CloudAnchorState.ERROR_CLOUD_ID_NOT_FOUND,
                Anchor.CloudAnchorState.ERROR_RESOLVING_SDK_VERSION_TOO_NEW,
                Anchor.CloudAnchorState.ERROR_RESOLVING_SDK_VERSION_TOO_OLD,
                Anchor.CloudAnchorState.ERROR_HOSTING_DATASET_PROCESSING_FAILED,
                Anchor.CloudAnchorState.ERROR_CLOUD_ID_NOT_FOUND_YET,
                Anchor.CloudAnchorState.TASK_IN_PROGRESS -> {
                    statusView.text = anchor.cloudAnchorState.toString()
                }

                else -> Unit
            }
        }

        resolvedAnchor?.let { anchor ->
            when (anchor.cloudAnchorState) {
                Anchor.CloudAnchorState.SUCCESS -> {
                    if (!resolvedIndicatorShown) {
                        placeIndicator(anchor)
                        resolvedIndicatorShown = true
                    }
                    statusView.text = context.getString(
                        R.string.cloud_anchor_resolved,
                        anchor.cloudAnchorId.orEmpty()
                    )
                }
                Anchor.CloudAnchorState.TASK_IN_PROGRESS -> {
                    statusView.text = context.getString(
                        R.string.cloud_anchor_resolving,
                        resolvingId.orEmpty()
                    )
                }
                else -> Unit
            }
        }
    }

    private fun publishPendingAnchor() {
        val session = sceneView?.session ?: return
        val anchor = pendingAnchor ?: return
        hostedAnchor?.detach()
        hostedAnchor = session.hostCloudAnchor(anchor)
        statusView.text = context.getString(R.string.cloud_anchor_publishing)
        placeIndicator(hostedAnchor!!)
    }

    private fun resolveAnchorById() {
        val session = sceneView?.session ?: return
        val cloudId = inputView.text?.toString().orEmpty()
        if (cloudId.isBlank()) return
        resolvedAnchor?.detach()
        resolvedAnchor = session.resolveCloudAnchor(cloudId)
        statusView.text = context.getString(R.string.cloud_anchor_resolving, cloudId)
        resolvedIndicatorShown = false
        resolvingId = cloudId
    }

    private fun placeIndicator(anchor: Anchor) {
        val scene = sceneView?.scene ?: return
        val node = AnchorNode(anchor).apply { setParent(scene) }

        MaterialFactory.makeOpaqueWithColor(
            context,
            com.google.ar.sceneform.rendering.Color(0.2f, 0.6f, 1f, 0.9f)
        ).thenAccept { material ->
            val sphere = ShapeFactory.makeSphere(0.05f, Vector3.zero(), material)
            com.google.ar.sceneform.Node().apply {
                renderable = sphere
                setParent(node)
            }
        }
    }
}

