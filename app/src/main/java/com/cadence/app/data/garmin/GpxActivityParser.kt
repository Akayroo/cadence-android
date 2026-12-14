package com.cadence.app.data.garmin

import com.cadence.app.core.model.SessionType
import com.cadence.app.domain.model.ImportedActivity
import java.io.InputStream
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.w3c.dom.Element
import org.w3c.dom.Node

/** Pure-Kotlin GPX parser extracting track duration, Haversine distance, elevation gain and HR. */
class GpxActivityParser @Inject constructor() {

    fun parse(
        inputStream: InputStream,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Result<ImportedActivity> = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val document = factory.newDocumentBuilder().parse(inputStream)
        val root = document.documentElement
        require(root.localName == "gpx" || root.tagName == "gpx") { "Not a valid GPX file" }

        val trkNodes = root.getElementsByTagNameNS("*", "trk")
            .takeIf { it.length > 0 }
            ?: root.getElementsByTagName("trk")
        require(trkNodes.length > 0) { "No track (<trk>) found in GPX" }

        val trk = trkNodes.item(0) as Element
        val trackName = findChildText(trk, "name") ?: "Activité GPX"
        val rawType = findChildText(trk, "type").orEmpty().lowercase()

        val trkptNodes = trk.getElementsByTagNameNS("*", "trkpt")
            .takeIf { it.length > 0 }
            ?: trk.getElementsByTagName("trkpt")
        require(trkptNodes.length > 0) { "No track points (<trkpt>) found in GPX" }

        var totalDistanceMeters = 0.0
        var elevationGainMeters = 0.0
        var prevLat: Double? = null
        var prevLon: Double? = null
        var prevEle: Double? = null
        var firstTime: Instant? = null
        var lastTime: Instant? = null
        val heartRates = mutableListOf<Int>()

        for (i in 0 until trkptNodes.length) {
            val pt = trkptNodes.item(i) as? Element ?: continue
            val lat = pt.getAttribute("lat").toDoubleOrNull()
            val lon = pt.getAttribute("lon").toDoubleOrNull()
            if (lat != null && lon != null) {
                if (prevLat != null && prevLon != null) {
                    totalDistanceMeters += haversineMeters(prevLat, prevLon, lat, lon)
                }
                prevLat = lat
                prevLon = lon
            }

            findChildText(pt, "ele")?.toDoubleOrNull()?.let { ele ->
                if (prevEle != null && ele > prevEle!!) {
                    elevationGainMeters += (ele - prevEle!!)
                }
                prevEle = ele
            }

            findChildText(pt, "time")?.let { rawTime ->
                runCatching { Instant.parse(rawTime) }.getOrNull()?.let { instant ->
                    if (firstTime == null || instant.isBefore(firstTime)) firstTime = instant
                    if (lastTime == null || instant.isAfter(lastTime)) lastTime = instant
                }
            }

            findDescendantText(pt, "hr")?.toIntOrNull()?.takeIf { it in 30..240 }?.let { hr ->
                heartRates += hr
            }
        }

        val startedAt = firstTime ?: Instant.now()
        val endedAt = lastTime ?: startedAt
        val durationSeconds = Duration.between(startedAt, endedAt).seconds.toInt().coerceAtLeast(1)
        val sessionType = mapType(rawType, trackName)

        ImportedActivity(
            externalSource = SOURCE_GARMIN_GPX,
            externalId = "gpx-${startedAt.epochSecond}-${trackName.hashCode()}",
            title = trackName,
            sessionType = sessionType,
            date = startedAt.atZone(zoneId).toLocalDate(),
            startedAt = startedAt,
            endedAt = endedAt,
            durationSeconds = durationSeconds,
            distanceMeters = totalDistanceMeters.takeIf { it > 0.0 },
            elevationGainMeters = elevationGainMeters.takeIf { it > 0.5 },
            avgHeartRate = if (heartRates.isNotEmpty()) heartRates.average().toInt() else null,
            maxHeartRate = heartRates.maxOrNull(),
        )
    }

    private fun findChildText(parent: Element, localName: String): String? {
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE) {
                val el = node as Element
                if (el.localName == localName || el.tagName == localName) {
                    return el.textContent?.trim()?.takeIf { it.isNotEmpty() }
                }
            }
        }
        return null
    }

    private fun findDescendantText(parent: Element, localName: String): String? {
        val list = parent.getElementsByTagNameNS("*", localName)
        if (list.length > 0) {
            return list.item(0).textContent?.trim()?.takeIf { it.isNotEmpty() }
        }
        val fallback = parent.getElementsByTagName(localName)
        if (fallback.length > 0) {
            return fallback.item(0).textContent?.trim()?.takeIf { it.isNotEmpty() }
        }
        return null
    }

    private fun mapType(rawType: String, name: String): SessionType {
        val combined = "$rawType $name".lowercase()
        return when {
            "swim" in combined || "natation" in combined || "crawl" in combined -> SessionType.SWIMMING
            "cycl" in combined || "bik" in combined || "vélo" in combined || "velo" in combined -> SessionType.CYCLING
            "run" in combined || "course" in combined || "trail" in combined -> SessionType.RUNNING
            "strength" in combined || "muscu" in combined -> SessionType.STRENGTH
            else -> SessionType.ENDURANCE
        }
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    companion object {
        const val SOURCE_GARMIN_GPX = "GARMIN_GPX"
    }
}
