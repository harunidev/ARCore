package com.example.project23arcore.furniture

object FurnitureCatalog {
    val items = listOf(
        FurnitureItem(
            id = "chair_modern",
            name = "Modern Chair",
            assetPath = "models/chair.glb",
            scaleMeters = 0.8f
        ),
        FurnitureItem(
            id = "sofa_mid",
            name = "Mid Sofa",
            assetPath = "models/sofa.glb",
            scaleMeters = 1.2f
        ),
        FurnitureItem(
            id = "table_low",
            name = "Coffee Table",
            assetPath = "models/table.glb",
            scaleMeters = 1.0f
        )
    )
}

