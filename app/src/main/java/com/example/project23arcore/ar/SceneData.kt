package com.example.project23arcore.ar

import org.json.JSONArray
import org.json.JSONObject

/**
 * AR sahnesinin kaydedilebilir verilerini temsil eden data class'lar.
 */
data class WaypointData(
    val x: Float,
    val y: Float,
    val z: Float
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("x", x)
        put("y", y)
        put("z", z)
    }
    
    companion object {
        fun fromJson(json: JSONObject): WaypointData = WaypointData(
            json.getDouble("x").toFloat(),
            json.getDouble("y").toFloat(),
            json.getDouble("z").toFloat()
        )
    }
}

data class FurnitureData(
    val itemId: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotX: Float,
    val rotY: Float,
    val rotZ: Float,
    val rotW: Float,
    val scale: Float
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("itemId", itemId)
        put("x", x)
        put("y", y)
        put("z", z)
        put("rotX", rotX)
        put("rotY", rotY)
        put("rotZ", rotZ)
        put("rotW", rotW)
        put("scale", scale)
    }
    
    companion object {
        fun fromJson(json: JSONObject): FurnitureData = FurnitureData(
            json.getString("itemId"),
            json.getDouble("x").toFloat(),
            json.getDouble("y").toFloat(),
            json.getDouble("z").toFloat(),
            json.getDouble("rotX").toFloat(),
            json.getDouble("rotY").toFloat(),
            json.getDouble("rotZ").toFloat(),
            json.getDouble("rotW").toFloat(),
            json.getDouble("scale").toFloat()
        )
    }
}

data class MeasurementData(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("startX", startX)
        put("startY", startY)
        put("startZ", startZ)
        put("endX", endX)
        put("endY", endY)
        put("endZ", endZ)
    }
    
    companion object {
        fun fromJson(json: JSONObject): MeasurementData = MeasurementData(
            json.getDouble("startX").toFloat(),
            json.getDouble("startY").toFloat(),
            json.getDouble("startZ").toFloat(),
            json.getDouble("endX").toFloat(),
            json.getDouble("endY").toFloat(),
            json.getDouble("endZ").toFloat()
        )
    }
}

/**
 * Tüm AR sahnesinin verilerini içeren ana class.
 */
data class SceneData(
    val waypoints: List<WaypointData> = emptyList(),
    val furniture: List<FurnitureData> = emptyList(),
    val measurements: List<MeasurementData> = emptyList()
) {
    fun toJson(): String {
        val json = JSONObject()
        
        val waypointsArray = JSONArray()
        waypoints.forEach { waypointsArray.put(it.toJson()) }
        json.put("waypoints", waypointsArray)
        
        val furnitureArray = JSONArray()
        furniture.forEach { furnitureArray.put(it.toJson()) }
        json.put("furniture", furnitureArray)
        
        val measurementsArray = JSONArray()
        measurements.forEach { measurementsArray.put(it.toJson()) }
        json.put("measurements", measurementsArray)
        
        return json.toString()
    }
    
    companion object {
        fun fromJson(jsonString: String): SceneData {
            val json = JSONObject(jsonString)
            
            val waypoints = mutableListOf<WaypointData>()
            if (json.has("waypoints")) {
                val arr = json.getJSONArray("waypoints")
                for (i in 0 until arr.length()) {
                    waypoints.add(WaypointData.fromJson(arr.getJSONObject(i)))
                }
            }
            
            val furniture = mutableListOf<FurnitureData>()
            if (json.has("furniture")) {
                val arr = json.getJSONArray("furniture")
                for (i in 0 until arr.length()) {
                    furniture.add(FurnitureData.fromJson(arr.getJSONObject(i)))
                }
            }
            
            val measurements = mutableListOf<MeasurementData>()
            if (json.has("measurements")) {
                val arr = json.getJSONArray("measurements")
                for (i in 0 until arr.length()) {
                    measurements.add(MeasurementData.fromJson(arr.getJSONObject(i)))
                }
            }
            
            return SceneData(waypoints, furniture, measurements)
        }
    }
}
