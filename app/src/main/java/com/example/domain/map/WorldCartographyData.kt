package com.example.domain.map

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoRegionDefinition(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val isHistorical: Boolean = false,
    val centerLat: Float,
    val centerLon: Float,
    val rings: List<List<Pair<Float, Float>>> // lat, lon pairs
)

data class GeoCityEntry(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val countryBn: String,
    val lat: Float,
    val lon: Float
)

data class EvaluatedMapCamera(
    val centerLat: Float,
    val centerLon: Float,
    val zoom: Float,
    val rotationDeg: Float,
    val tiltDeg: Float
)

data class ProjectedScreenPoint(
    val x: Float,
    val y: Float,
    val visible: Boolean,
    val depthZ: Float = 1f
)

object WorldCartographyData {

    /**
     * Base World Continents & Major Islands (lat, lon) simplified high-accuracy polygons
     * so both 2D Equirectangular and 3D Orthographic Globe render authentic geography.
     */
    val continentPolygons: List<List<Pair<Float, Float>>> = listOf(
        // North America + Central America
        listOf(
            70f to -162f, 71f to -156f, 70f to -140f, 69f to -125f, 72f to -95f,
            68f to -82f, 62f to -76f, 59f to -64f, 52f to -55f, 47f to -53f,
            44f to -66f, 41f to -70f, 35f to -75f, 30f to -81f, 25f to -80f,
            29f to -85f, 29f to -94f, 26f to -97f, 21f to -97f, 21f to -87f,
            18f to -88f, 15f to -83f, 11f to -83f, 9f to -79f, 8f to -82f,
            14f to -92f, 16f to -98f, 20f to -105f, 24f to -107f, 31f to -114f,
            23f to -110f, 32f to -117f, 37f to -122f, 42f to -124f, 48f to -125f,
            54f to -130f, 59f to -140f, 60f to -150f, 55f to -162f, 62f to -166f,
            66f to -168f
        ),
        // Greenland
        listOf(
            60f to -44f, 66f to -36f, 74f to -20f, 82f to -28f, 82f to -55f,
            77f to -70f, 69f to -54f
        ),
        // South America
        listOf(
            12f to -72f, 10f to -62f, 6f to -52f, 0f to -49f, -5f to -35f,
            -13f to -38f, -23f to -42f, -33f to -53f, -41f to -63f, -52f to -68f,
            -55f to -67f, -53f to -74f, -44f to -74f, -35f to -72f, -20f to -70f,
            -12f to -77f, -5f to -81f, 2f to -79f, 8f to -77f
        ),
        // Europe (excluding Scandinavia peninsula tip merged cleanly)
        listOf(
            36f to -9f, 43f to -9f, 44f to -2f, 48f to -5f, 51f to 2f,
            54f to 8f, 57f to 8f, 55f to 13f, 60f to 5f, 65f to 12f,
            71f to 25f, 70f to 31f, 66f to 40f, 69f to 60f, 55f to 60f,
            48f to 44f, 44f to 39f, 46f to 31f, 42f to 28f, 40f to 26f,
            37f to 23f, 40f to 19f, 44f to 13f, 40f to 18f, 38f to 16f,
            41f to 12f, 44f to 8f, 41f to 2f, 37f to -2f
        ),
        // Great Britain & Ireland
        listOf(
            50f to -5f, 52f to -5f, 55f to -5f, 58f to -6f, 58f to -2f,
            53f to 0f, 51f to 1f
        ),
        // Africa
        listOf(
            36f to -6f, 37f to 10f, 32f to 15f, 31f to 32f, 27f to 34f,
            18f to 38f, 12f to 44f, 11f to 51f, 2f to 45f, -5f to 39f,
            -14f to 40f, -25f to 35f, -34f to 26f, -34f to 18f, -22f to 14f,
            -12f to 13f, -2f to 9f, 4f to 8f, 5f to -4f, 8f to -13f,
            15f to -17f, 23f to -16f, 31f to -10f
        ),
        // Madagascar
        listOf(-12f to 49f, -18f to 50f, -25f to 47f, -25f to 44f, -16f to 45f),
        // Asia (Mainland + Arabia + India + SE Asia + Siberia)
        listOf(
            31f to 32f, 36f to 36f, 41f to 29f, 42f to 41f, 46f to 48f,
            55f to 60f, 69f to 60f, 73f to 80f, 76f to 105f, 72f to 135f,
            67f to 176f, 60f to 166f, 53f to 156f, 56f to 140f, 46f to 138f,
            40f to 129f, 35f to 129f, 37f to 126f, 40f to 122f, 35f to 119f,
            31f to 122f, 23f to 117f, 21f to 108f, 16f to 108f, 10f to 105f,
            13f to 101f, 4f to 103f, 2f to 104f, 7f to 99f, 15f to 97f,
            21f to 92f, 22f to 89f, 16f to 81f, 8f to 77f, 15f to 74f,
            23f to 69f, 25f to 62f, 26f to 56f, 29f to 49f, 24f to 52f,
            22f to 59f, 13f to 45f, 20f to 40f, 28f to 35f
        ),
        // Japan
        listOf(31f to 130f, 35f to 136f, 40f to 141f, 45f to 144f, 42f to 140f, 34f to 131f),
        // Sri Lanka
        listOf(9.7f to 80.1f, 7.6f to 81.8f, 6.0f to 80.5f, 7.8f to 79.8f),
        // Sumatra / Java / Borneo / Philippines islands
        listOf(5f to 95f, -5f to 105f, -8f to 114f, -8f to 106f, 2f to 98f),
        listOf(6f to 116f, 1f to 118f, -3f to 115f, -2f to 109f, 3f to 112f),
        listOf(18f to 121f, 11f to 126f, 6f to 125f, 13f to 120f),
        // Australia
        listOf(
            -12f to 131f, -12f to 136f, -15f to 136f, -11f to 142f, -19f to 148f,
            -27f to 153f, -37f to 150f, -38f to 141f, -33f to 134f, -32f to 125f,
            -35f to 116f, -26f to 113f, -20f to 118f, -15f to 125f
        ),
        // New Zealand
        listOf(-35f to 173f, -39f to 178f, -46f to 168f, -44f to 166f),
        // New Guinea
        listOf(-1.5f to 131f, -3f to 141f, -9f to 148f, -8f to 138f, -4f to 132f),
        // Iceland
        listOf(66.5f to -23.5f, 66.2f to -14.5f, 64f to -14.5f, 63.8f to -22.5f),
        // Cuba
        listOf(23.1f to -84f, 22.2f to -78f, 20.1f to -74.2f, 19.9f to -77.5f, 22f to -83.5f),
        // Taiwan
        listOf(25.2f to 121.5f, 24.0f to 121.6f, 21.9f to 120.8f, 23.5f to 120.1f)
    )

    val selectableRegions: List<GeoRegionDefinition> = WorldAtlasCountries.allRegions

    val searchableCities: List<GeoCityEntry> = WorldCitiesDatabase.cities

    fun evaluateCameraAt(config: UniversalMapConfig, rawTimeFrac: Float): EvaluatedMapCamera {
        val kfs = config.keyframes.sortedBy { it.timeFraction }
        if (kfs.isEmpty()) {
            return EvaluatedMapCamera(23.81f, 90.41f, 1.8f, 0f, 0f)
        }
        val t = rawTimeFrac.coerceIn(0f, 1f)
        if (t <= kfs.first().timeFraction || kfs.size == 1) {
            val k = kfs.first()
            return EvaluatedMapCamera(k.centerLat, k.centerLon, k.zoom, k.rotationDeg, k.tiltDeg)
        }
        if (t >= kfs.last().timeFraction) {
            val k = kfs.last()
            return EvaluatedMapCamera(k.centerLat, k.centerLon, k.zoom, k.rotationDeg, k.tiltDeg)
        }
        val idx = kfs.indexOfLast { it.timeFraction <= t }.coerceIn(0, kfs.lastIndex - 1)
        val a = kfs[idx]
        val b = kfs[idx + 1]
        val span = (b.timeFraction - a.timeFraction).coerceAtLeast(0.0001f)
        val rawFrac = ((t - a.timeFraction) / span).coerceIn(0f, 1f)
        val eased = when (b.easing) {
            MapCameraEasing.LINEAR -> rawFrac
            MapCameraEasing.EASE_IN_OUT -> {
                if (rawFrac < 0.5f) 4f * rawFrac * rawFrac * rawFrac
                else 1f - (-2f * rawFrac + 2f).pow(3f) / 2f
            }
            MapCameraEasing.CINEMA_FLIGHT -> {
                1f - (1f - rawFrac).pow(3f)
            }
        }
        val baseLat = a.centerLat + (b.centerLat - a.centerLat) * eased
        // Shortest longitudinal wrap (-180..180)
        var dLon = b.centerLon - a.centerLon
        if (dLon > 180f) dLon -= 360f
        if (dLon < -180f) dLon += 360f
        val baseLon = normalizeLon(a.centerLon + dLon * eased)
        var zoom = a.zoom + (b.zoom - a.zoom) * eased
        if (b.easing == MapCameraEasing.CINEMA_FLIGHT) {
            // Smooth parabolic zoom-out mid-flight arc like Google Earth / cinema flyover
            val arc = sin(rawFrac * PI).toFloat()
            val distDeg = sqrt((b.centerLat - a.centerLat).pow(2) + dLon.pow(2))
            val dipFactor = (distDeg / 140f).coerceIn(0.12f, 0.52f)
            zoom *= (1f - arc * dipFactor)
        }
        val rot = a.rotationDeg + (b.rotationDeg - a.rotationDeg) * eased
        val tilt = a.tiltDeg + (b.tiltDeg - a.tiltDeg) * eased
        return EvaluatedMapCamera(
            centerLat = baseLat.coerceIn(-85f, 85f),
            centerLon = baseLon,
            zoom = zoom.coerceIn(0.6f, 18f),
            rotationDeg = rot,
            tiltDeg = tilt.coerceIn(0f, 65f)
        )
    }

    fun normalizeLon(lon: Float): Float {
        var r = ((lon + 180f) % 360f)
        if (r < 0f) r += 360f
        return r - 180f
    }

    /**
     * Converts screen-space drag pan (dx, dy in px) into updated (lat, lon) camera center,
     * accurately accounting for map rotation, 2D tilt compression, and 3D globe spherical foreshortening.
     */
    fun applyCameraPanDelta(
        centerLat: Float,
        centerLon: Float,
        panX: Float,
        panY: Float,
        zoom: Float,
        rotationDeg: Float,
        tiltDeg: Float,
        mode: MapProjectionMode,
        viewportW: Float,
        viewportH: Float
    ): MapLatLon {
        var ux = panX
        var uy = panY
        if (abs(rotationDeg) > 0.05f) {
            val rad = Math.toRadians((-rotationDeg).toDouble())
            val cr = cos(rad).toFloat()
            val sr = sin(rad).toFloat()
            ux = panX * cr - panY * sr
            uy = panX * sr + panY * cr
        }
        val minDim = minOf(viewportW, viewportH).coerceAtLeast(1f)
        val safeZoom = zoom.coerceIn(0.6f, 18f)
        return when (mode) {
            MapProjectionMode.WORLD_2D -> {
                val scale = (minDim / 155f) * safeZoom
                val tiltVert = (1f - (tiltDeg.coerceIn(0f, 65f) / 140f)).coerceAtLeast(0.35f)
                val dLon = -ux / scale.coerceAtLeast(0.01f)
                val dLat = uy / (scale * tiltVert).coerceAtLeast(0.01f)
                MapLatLon(
                    lat = (centerLat + dLat).coerceIn(-82f, 82f),
                    lon = normalizeLon(centerLon + dLon)
                )
            }
            MapProjectionMode.GLOBE_3D -> {
                val radiusPx = minDim * 0.38f * (0.72f + (safeZoom - 1f) * 0.42f).coerceIn(0.65f, 5.2f)
                val radPerPx = 1f / radiusPx.coerceAtLeast(1f)
                val cosLat = cos(Math.toRadians(centerLat.toDouble())).toFloat().coerceAtLeast(0.25f)
                val dLat = Math.toDegrees((uy * radPerPx).toDouble()).toFloat()
                val dLon = -Math.toDegrees(((ux * radPerPx) / cosLat).toDouble()).toFloat()
                MapLatLon(
                    lat = (centerLat + dLat).coerceIn(-82f, 82f),
                    lon = normalizeLon(centerLon + dLon)
                )
            }
        }
    }

    fun projectLatLon(
        lat: Float,
        lon: Float,
        camera: EvaluatedMapCamera,
        mode: MapProjectionMode,
        width: Float,
        height: Float
    ): ProjectedScreenPoint {
        val cx = width * 0.5f
        val cy = height * 0.5f
        return when (mode) {
            MapProjectionMode.WORLD_2D -> {
                val scale = (minOf(width, height) / 155f) * camera.zoom
                var dLon = lon - camera.centerLon
                if (dLon > 180f) dLon -= 360f
                if (dLon < -180f) dLon += 360f
                val dLat = camera.centerLat - lat
                var px = dLon * scale
                var py = dLat * scale * (1f - (camera.tiltDeg.coerceIn(0f, 65f) / 140f))
                if (abs(camera.rotationDeg) > 0.05f) {
                    val rad = Math.toRadians(camera.rotationDeg.toDouble())
                    val cr = cos(rad).toFloat()
                    val sr = sin(rad).toFloat()
                    val rx = px * cr - py * sr
                    val ry = px * sr + py * cr
                    px = rx
                    py = ry
                }
                // Perspective keystone subtle compression when tilted in 2D map mode
                val tiltFactor = camera.tiltDeg.coerceIn(0f, 65f) / 65f
                if (tiltFactor > 0.02f) {
                    val depthScale = (1f + (py / height) * 0.38f * tiltFactor).coerceIn(0.55f, 1.45f)
                    px *= depthScale
                }
                ProjectedScreenPoint(cx + px, cy + py, visible = true, depthZ = 1f)
            }
            MapProjectionMode.GLOBE_3D -> {
                val baseRadius = minOf(width, height) * 0.38f * (0.72f + (camera.zoom - 1f) * 0.42f).coerceIn(0.65f, 5.2f)
                val latR = Math.toRadians(lat.toDouble())
                val lonR = Math.toRadians(lon.toDouble())
                val effCenterLat = (camera.centerLat - camera.tiltDeg * 0.35f).coerceIn(-85f, 85f)
                val lat0 = Math.toRadians(effCenterLat.toDouble())
                val lon0 = Math.toRadians(camera.centerLon.toDouble())

                val cosC = sin(lat0) * sin(latR) + cos(lat0) * cos(latR) * cos(lonR - lon0)
                val xNorm = (cos(latR) * sin(lonR - lon0)).toFloat()
                val yNorm = -(cos(lat0) * sin(latR) - sin(lat0) * cos(latR) * cos(lonR - lon0)).toFloat()

                var px = xNorm * baseRadius
                var py = yNorm * baseRadius
                if (abs(camera.rotationDeg) > 0.05f) {
                    val rad = Math.toRadians(camera.rotationDeg.toDouble())
                    val cr = cos(rad).toFloat()
                    val sr = sin(rad).toFloat()
                    val rx = px * cr - py * sr
                    val ry = px * sr + py * cr
                    px = rx
                    py = ry
                }
                ProjectedScreenPoint(
                    x = cx + px,
                    y = cy + py,
                    visible = cosC >= -0.02,
                    depthZ = cosC.toFloat()
                )
            }
        }
    }

    /**
     * Converts a user tap or drag screen offset (x, y) back into exact geographic (Lat, Lon),
     * supporting both rotated/tilted 2D World Map and 3D Orthographic Globe.
     */
    fun unprojectScreenPoint(
        screenX: Float,
        screenY: Float,
        camera: EvaluatedMapCamera,
        mode: MapProjectionMode,
        width: Float,
        height: Float
    ): MapLatLon? {
        if (width <= 0f || height <= 0f) return null
        var px = screenX - width * 0.5f
        var py = screenY - height * 0.5f

        if (abs(camera.rotationDeg) > 0.05f) {
            val rad = Math.toRadians((-camera.rotationDeg).toDouble())
            val cr = cos(rad).toFloat()
            val sr = sin(rad).toFloat()
            val rx = px * cr - py * sr
            val ry = px * sr + py * cr
            px = rx
            py = ry
        }

        return when (mode) {
            MapProjectionMode.WORLD_2D -> {
                val scale = (minOf(width, height) / 155f) * camera.zoom
                val tiltFactor = camera.tiltDeg.coerceIn(0f, 65f) / 65f
                if (tiltFactor > 0.02f) {
                    val depthScale = (1f + (py / height) * 0.38f * tiltFactor).coerceIn(0.55f, 1.45f)
                    px /= depthScale
                }
                val dLon = px / scale.coerceAtLeast(0.01f)
                val dLat = py / (scale * (1f - (camera.tiltDeg.coerceIn(0f, 65f) / 140f))).coerceAtLeast(0.01f)
                MapLatLon(
                    lat = (camera.centerLat - dLat).coerceIn(-85f, 85f),
                    lon = normalizeLon(camera.centerLon + dLon)
                )
            }
            MapProjectionMode.GLOBE_3D -> {
                val baseRadius = minOf(width, height) * 0.38f * (0.72f + (camera.zoom - 1f) * 0.42f).coerceIn(0.65f, 5.2f)
                val xNorm = (px / baseRadius).toDouble()
                val yNorm = -(py / baseRadius).toDouble()
                val rho = sqrt(xNorm * xNorm + yNorm * yNorm)
                if (rho > 1.0) return null
                if (rho < 1e-5) {
                    val effCenterLat = (camera.centerLat - camera.tiltDeg * 0.35f).coerceIn(-85f, 85f)
                    return MapLatLon(effCenterLat, camera.centerLon)
                }
                val c = asin(rho.coerceIn(-1.0, 1.0))
                val effCenterLat = (camera.centerLat - camera.tiltDeg * 0.35f).coerceIn(-85f, 85f)
                val lat0 = Math.toRadians(effCenterLat.toDouble())
                val lon0 = Math.toRadians(camera.centerLon.toDouble())
                val sinC = sin(c)
                val cosC = cos(c)
                val latR = asin((cosC * sin(lat0) + (yNorm * sinC * cos(lat0)) / rho).coerceIn(-1.0, 1.0))
                val lonR = lon0 + atan2(
                    xNorm * sinC,
                    rho * cos(lat0) * cosC - yNorm * sin(lat0) * sinC
                )
                MapLatLon(
                    lat = Math.toDegrees(latR).toFloat().coerceIn(-85f, 85f),
                    lon = normalizeLon(Math.toDegrees(lonR).toFloat())
                )
            }
        }
    }

    /**
     * Generates smooth spherical great-circle (or curved geodesic) intermediate points between A and B.
     */
    fun interpolateGeodesic(a: MapLatLon, b: MapLatLon, steps: Int = 24): List<MapLatLon> {
        val lat1 = Math.toRadians(a.lat.toDouble())
        val lon1 = Math.toRadians(a.lon.toDouble())
        val lat2 = Math.toRadians(b.lat.toDouble())
        val lon2 = Math.toRadians(b.lon.toDouble())

        val x1 = cos(lat1) * cos(lon1)
        val y1 = cos(lat1) * sin(lon1)
        val z1 = sin(lat1)

        val x2 = cos(lat2) * cos(lon2)
        val y2 = cos(lat2) * sin(lon2)
        val z2 = sin(lat2)

        val dot = (x1 * x2 + y1 * y2 + z1 * z2).coerceIn(-1.0, 1.0)
        val omega = kotlin.math.acos(dot)
        if (omega < 0.002) {
            return (0..steps).map { i ->
                val f = i.toFloat() / steps
                MapLatLon(a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f)
            }
        }
        val sinOmega = sin(omega)
        return (0..steps).map { i ->
            val t = i.toDouble() / steps
            val s1 = sin((1.0 - t) * omega) / sinOmega
            val s2 = sin(t * omega) / sinOmega
            val x = s1 * x1 + s2 * x2
            val y = s1 * y1 + s2 * y2
            val z = s1 * z1 + s2 * z2
            val latOut = Math.toDegrees(atan2(z, sqrt(x * x + y * y))).toFloat()
            val lonOut = Math.toDegrees(atan2(y, x)).toFloat()
            MapLatLon(latOut, lonOut)
        }
    }
}
