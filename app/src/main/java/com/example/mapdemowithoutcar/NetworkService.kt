package com.example.mapdemowithoutcar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

data class RoutePoint(val lat: Double, val lng: Double)

class NetworkService(private val apiKey: String) {

    private val routeCache = mutableMapOf<String, List<RoutePoint>>()
    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(true)
        .build()

    private fun buildUrl(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double
    ): String {
        return "https://api.tomtom.com/routing/1/calculateRoute/" +
                "$startLat,$startLng:$endLat,$endLng/json" +
                "?key=$apiKey" +
                "&routeType=fastest" +
                "&traffic=false" +
                "&avoid=unpavedRoads"
    }

    suspend fun getRoute(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double
    ): List<RoutePoint>? = withContext(Dispatchers.IO) {

        val key = cacheKey(startLat, startLng, endLat, endLng)
        // 1. Return cached route if available
        routeCache[key]?.let {
            cached -> return@withContext cached
        }

        val url = buildUrl(startLat, startLng, endLat, endLng)

        val request = Request.Builder()
            .url(url)
            .build()

        try {
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext null

            val points = parsePolyline(body)
            // 3. Save to cache
            routeCache[key] = points
            return@withContext points

        } catch (e: IOException) {
            e.printStackTrace()
            return@withContext null
        }
    }

    private fun cacheKey( startLat: Double, startLng: Double, endLat: Double, endLng: Double ): String
    {
        return "$startLat,$startLng->$endLat,$endLng"
    }
    private fun parsePolyline(json: String): List<RoutePoint> {
        val root = JSONObject(json)
        val routes = root.getJSONArray("routes")
        val firstRoute = routes.getJSONObject(0)
        val legs = firstRoute.getJSONArray("legs")
        val firstLeg = legs.getJSONObject(0)
        val points = firstLeg.getJSONArray("points")

        val result = mutableListOf<RoutePoint>()

        for (i in 0 until points.length()) {
            val p = points.getJSONObject(i)
            result.add(
                RoutePoint(
                    lat = p.getDouble("latitude"),
                    lng = p.getDouble("longitude")
                )
            )
        }

        return result
    }
}