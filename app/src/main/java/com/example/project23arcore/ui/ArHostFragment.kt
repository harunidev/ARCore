package com.example.project23arcore.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import com.example.project23arcore.databinding.FragmentArHostBinding
import com.example.project23arcore.ar.CloudAnchorManager
import com.example.project23arcore.ar.FurniturePlacementController
import com.example.project23arcore.ar.MeasurementController
import com.example.project23arcore.ar.NavigationController
import com.example.project23arcore.ar.PlaneController
import com.example.project23arcore.ar.RenderableManager
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.sceneform.ArSceneView
import com.google.ar.sceneform.ux.ArFragment

class ArHostFragment : ArFragment() {

    private var _binding: FragmentArHostBinding? = null
    private val binding get() = _binding!!

    private lateinit var planeController: PlaneController
    private lateinit var renderableManager: RenderableManager
    private lateinit var measurementController: MeasurementController
    private lateinit var furnitureController: FurniturePlacementController
    private lateinit var cloudAnchorManager: CloudAnchorManager
    private lateinit var navigationController: NavigationController

    override fun handleSessionException(sessionException: Exception?) {
        super.handleSessionException(sessionException)
        binding.trackingStatus.text = sessionException?.localizedMessage ?: "Tracking error"
        binding.trackingStatus.isVisible = true
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentArHostBinding.inflate(inflater, container, false)
        val arView = super.onCreateView(inflater, container, savedInstanceState)
        binding.arContainer.addView(arView)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        planeController = PlaneController(requireContext())
        renderableManager = RenderableManager(requireContext())
        measurementController = MeasurementController(binding.measurementOverlay)
        furnitureController = FurniturePlacementController(
            requireContext(),
            binding.furnitureOverlay,
            renderableManager
        )
        cloudAnchorManager = CloudAnchorManager(requireContext(), binding.cloudAnchorOverlay)
        navigationController = NavigationController(binding.navigationOverlay)

        setupScene(arSceneView)
        setupUi()

        setOnTapArPlaneListener { hitResult, _, _ ->
            when {
                measurementController.onTap(hitResult) -> Unit
                navigationController.onTap(hitResult) -> Unit
                cloudAnchorManager.onTap(hitResult) -> Unit
                else -> furnitureController.onTap(hitResult)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun getSessionConfiguration(session: Session?): Config {
        val config = super.getSessionConfiguration(session)
        config.lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
        config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
        config.focusMode = Config.FocusMode.AUTO
        config.depthMode = Config.DepthMode.AUTOMATIC
        planeController.configurePlaneRendering(arSceneView)
        cloudAnchorManager.configureCloudAnchors(session, config)
        return config
    }

    private fun setupScene(sceneView: ArSceneView) {
        planeController.bind(sceneView)
        measurementController.bind(sceneView)
        furnitureController.bind(sceneView, transformationSystem)
        cloudAnchorManager.bind(sceneView)
        navigationController.bind(sceneView)

        sceneView.scene.addOnUpdateListener {
            val frame = sceneView.arFrame ?: return@addOnUpdateListener
            planeController.onFrame(frame)
            renderableManager.onFrame(frame)
            measurementController.onFrame(frame)
            furnitureController.onFrame(frame)
            cloudAnchorManager.onFrame(frame)
            navigationController.onFrame(frame)
            binding.trackingStatus.isVisible = frame.camera.trackingState != com.google.ar.core.TrackingState.TRACKING
        }
    }

    private fun setupUi() {
        binding.measureButton.setOnClickListener {
            measurementController.toggleMeasurementMode()
        }
        binding.catalogButton.setOnClickListener {
            furnitureController.showCatalog()
        }
        binding.cloudAnchorButton.setOnClickListener {
            cloudAnchorManager.toggleSharing()
        }
        binding.navigationButton.setOnClickListener {
            navigationController.toggleNavigationMode()
        }
    }

    companion object {
        const val TAG = "ArHostFragment"

        fun newInstance() = ArHostFragment()
    }
}

