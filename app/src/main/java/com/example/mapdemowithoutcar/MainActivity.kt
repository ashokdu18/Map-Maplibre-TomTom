package com.example.mapdemowithoutcar

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.lifecycleScope
import com.example.mapdemowithoutcar.ui.theme.MapDemowithoutcarTheme
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.utils.ColorUtils
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point


class MainActivity : ComponentActivity() {

    private lateinit var mapView: MapView
    private lateinit var map: MapLibreMap

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val apikey = "CzlbUbBVG5A8gSwaC1U7oYbzulYvuGln"

        // Init MapLibre
        MapLibre.getInstance(this)

        // Init layout view
        val inflater = LayoutInflater.from(this)
        val rootView = inflater.inflate(R.layout.activity_main, null)
        setContentView(rootView)

        // Init the MapView
        mapView = rootView.findViewById(R.id.mapView)
        mapView.getMapAsync { map ->
            //map.setStyle("https://demotiles.maplibre.org/style.json")
            map.cameraPosition = CameraPosition.Builder().target(LatLng(0.0, 0.0)).zoom(1.0).build()
            map.setStyle(Style.Builder().fromUri("https://api.tomtom.com/style/1/style/22.2.1-9?key=CzlbUbBVG5A8gSwaC1U7oYbzulYvuGln&map=basic_main&traffic_incidents=incidents_day&traffic_flow=flow_relative0&poi=poi_main")) { style ->
                val latStart = 52.418434319
                val longStart = 10.789696054
                val latEnd = 52.407352453
                val longEnd = 10.789821449

                val googleLatLngStart = LatLng(latStart, longStart)
                val googleLatLngEnd = LatLng(latEnd, longEnd)
                val start = Point.fromLngLat(longStart,latStart )
                val end = Point.fromLngLat(longEnd, latEnd)

                startMarkerSimulation(start,style)
                endMarkerSimulation(end,style)
                moveCameraToRoute(googleLatLngStart,googleLatLngEnd,map,style)

                drawLine(latStart,longStart,latEnd,longEnd,apikey,style)

            }
        }

        enableEdgeToEdge()
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()

    }

    fun drawLine(startLat : Double,startLng: Double,endLat : Double,endLng : Double,apikey : String,style : Style) {

        //val url = "https://api.tomtom.com/routing/1/calculateRoute/" + "${startLat},${startLon}:${endLat},${endLon}/json" + "?key=$API_KEY&routeRepresentation=polyline"
        val routingService = NetworkService(apikey)
        lifecycleScope.launch {
            val route = routingService.getRoute( startLat, startLng , endLat, endLng )

            if (route != null) {
                // Draw on MapLibre
                drawPolyline(route, style)
            }
        }
    }

    fun drawPolyline(points: List<RoutePoint> , style : Style) {
        val lineString = LineString.fromLngLats(
            points.map { Point.fromLngLat(it.lng, it.lat) }
        )

        val routeSource = GeoJsonSource(
            "route-source",
            Feature.fromGeometry(lineString)
        )

        style.addSource(routeSource)

//        style.addLayer(
//            LineLayer("route-layer", "route-source").apply {
//                lineColor(ColorUtils.colorToRgbaString(Color.BLUE))
//                lineWidth(10f)
//            }
//        )
        // 2. Create the layer
        val routeLayer = LineLayer("route-layer", "route-source").apply {
            setProperties(
            lineColor(ColorUtils.colorToRgbaString(Color.BLUE)),
            lineWidth(10f),
            lineCap("round"),
            lineJoin("round"))
        }
        style.addLayer(routeLayer)
    }

    private fun startMarkerSimulation(start : Point,style: Style) {

        val markerSource = GeoJsonSource(
            "marker-source",
            Feature.fromGeometry(start)
        )

        style.addSource(markerSource)

        val inner = CircleLayer(
            "location-inner", "marker-source")
            .withProperties(
                circleColor(Color.BLUE),
                circleRadius(6f), circleOpacity(1f) )
        style.addLayer(inner)

        val outer = CircleLayer("location-outer", "marker-source")
            .withProperties( circleColor(Color.BLUE),
                circleRadius(12f), circleOpacity(0.4f) )
        style.addLayerBelow(outer, "location-inner")

        startPulseAnimation(style)
    }

    private fun endMarkerSimulation(end : Point,style: Style) {

        val endMarkerSource = GeoJsonSource(
            "end-marker-source",
            Feature.fromGeometry(end)
        )

        style.addSource(endMarkerSource)

        val inner = CircleLayer(
            "endlocation-inner", "end-marker-source")
            .withProperties(
                circleColor(Color.BLUE),
                circleRadius(6f), circleOpacity(1f) )
        style.addLayer(inner)

        val outer = CircleLayer("endlocation-outer", "end-marker-source")
            .withProperties( circleColor(Color.BLUE),
                circleRadius(12f), circleOpacity(0.4f) )
        style.addLayerBelow(outer, "endlocation-inner")

        startPulseAnimation(style)
    }
    private fun startPulseAnimation(style: Style) {
        val handler = Handler(Looper.getMainLooper())
        var t = 0f
        val runnable = object : Runnable {
            override fun run() {
                t += 0.03f
                if (t > 1f) t = 0f
                val radius = 12f + (t * 20f)
                //grows outward
                val opacity = 0.4f * (1f - t)
                style.getLayer("location-outer")?.setProperties(
                circleRadius(radius), circleOpacity(opacity)
                )
                handler.postDelayed(this, 16) // ~60fps
            }
        }
        handler.post(runnable)
    }


    private fun moveCameraToRoute(start : LatLng, end : LatLng, map : MapLibreMap,style: Style) {
        val bounds = LatLngBounds.Builder()
            .include(start)  // start
            .include(end)  // end
            .build()

            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(bounds, 100)
            )

    }
    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }

}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MapDemowithoutcarTheme {
        Greeting("MapPreview")
    }
}