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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentArHostBinding.inflate(inflater, container, false)
        val arView = super.onCreateView(inflater, container, savedInstanceState)
        // ArFragment'in oluşturduğu AR görüntüsünü kendi layout içindeki container'a ekliyoruz.
        binding.arContainer.addView(arView)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        planeController = PlaneController(requireContext())
        renderableManager = RenderableManager(requireContext())
        // Ölçüm, mobilya yerleştirme, cloud anchor ve navigasyon için yardımcı controller'ları oluşturuyoruz.
        measurementController = MeasurementController(binding.measurementOverlay.root)
        furnitureController = FurniturePlacementController(
            requireContext(),
            binding.furnitureOverlay.root,
            renderableManager
        )
        cloudAnchorManager = CloudAnchorManager(requireContext(), binding.cloudAnchorOverlay.root)
        navigationController = NavigationController(binding.navigationOverlay.root)

        // AR sahnesini ve UI butonlarını hazırlıyoruz.
        setupScene(arSceneView)
        setupUi()

        // Kullanıcı AR düzlemine dokunduğunda sırasıyla ilgili modlara olayı iletiyoruz.
        // Sıra: ölçüm -> navigasyon -> cloud anchor -> mobilya yerleştirme.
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

    override fun onResume() {
        super.onResume()
        // Reconfigure session with CloudAnchorMode every time session resumes
        arSceneView.session?.let { configureSession(it) }
    }

    // Configure session with Cloud Anchor mode enabled
    private fun configureSession(session: Session) {
        val config = session.config
        config.lightEstimationMode = Config.LightEstimationMode.DISABLED
        config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
        config.focusMode = Config.FocusMode.AUTO
        config.cloudAnchorMode = Config.CloudAnchorMode.ENABLED
        // DepthMode may not be supported on older devices, wrap in try-catch
        try {
            config.depthMode = Config.DepthMode.AUTOMATIC
        } catch (e: Exception) {
            // Depth not supported on this device
        }
        session.configure(config)
    }

    private fun setupScene(sceneView: ArSceneView) {
        // Configure session with Cloud Anchor mode
        sceneView.session?.let { configureSession(it) }
        
        // Controller'ları AR sahnesi ile ilişkilendiriyoruz.
        planeController.bind(sceneView)
        measurementController.bind(sceneView)
        furnitureController.bind(sceneView, transformationSystem)
        navigationController.bind(sceneView)
        cloudAnchorManager.bind(sceneView, navigationController, furnitureController, measurementController)

        // Her frame güncellendiğinde AR kareyi alıp tüm controller'lara iletiyoruz.
        sceneView.scene.addOnUpdateListener {
            val frame = sceneView.arFrame ?: return@addOnUpdateListener
            // 2) PlaneController: düzlem takibini/geri bildirimini yönetmek için.
            planeController.onFrame(frame)
            // 3) RenderableManager: gelecekte model/ışık optimizasyonu için frame bilgisi alıyor.
            renderableManager.onFrame(frame)
            // 5) MeasurementController: iki anchor arasındaki mesafeyi sürekli güncelliyor.
            measurementController.onFrame(frame)
            // 3) FurniturePlacementController: ileride çevresel efektler için frame'i kullanabilir.
            furnitureController.onFrame(frame)
            // 4) CloudAnchorManager: Cloud Anchor state değişimlerini takip ediyor.
            cloudAnchorManager.onFrame(frame)
            // 5) NavigationController: ileride kamera pozisyonuna göre yolu güncellemek için temel iskelet.
            navigationController.onFrame(frame)
            // Tracking durumu bozulduğunda ekranda uyarı yazısını gösteriyoruz.
            binding.trackingStatus.isVisible = frame.camera.trackingState != com.google.ar.core.TrackingState.TRACKING
        }
    }

    private fun setupUi() {
        // Ölçüm modu butonu: iki nokta seçip aradaki mesafeyi ölçer.
        binding.measureButton.setOnClickListener {
            measurementController.toggleMeasurementMode()
        }
        // Mobilya kataloğunu açıp 3B model seçmemizi sağlar.
        binding.catalogButton.setOnClickListener {
            furnitureController.showCatalog()
        }
        // Cloud Anchor paylaşım/çözümleme arayüzünü açar.
        binding.cloudAnchorButton.setOnClickListener {
            cloudAnchorManager.toggleSharing()
        }
        // Navigasyon (waypoint) modunu açar; kullanıcıya AR sahnesinde rota oluşturtur.
        binding.navigationButton.setOnClickListener {
            navigationController.toggleNavigationMode()
        }
    }

    companion object {
        const val TAG = "ArHostFragment"

        fun newInstance() = ArHostFragment()
    }
}

