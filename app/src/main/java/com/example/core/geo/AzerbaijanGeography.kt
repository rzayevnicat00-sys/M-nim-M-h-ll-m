package com.example.core.geo

import com.example.data.model.CivicReport
import com.example.data.model.ReportCategory
import com.example.data.model.ReportUrgency
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

data class NeighborhoodNode(
  val city: String,
  val district: String,
  val settlement: String,
  val neighborhood: String,
  val latitude: Double,
  val longitude: Double,
)

data class RoutingDecision(
  val agencyId: String,
  val agencyName: String,
  val priorityNote: String,
)

object AzerbaijanGeography {
  val neighborhoods: List<NeighborhoodNode> =
    listOf(
      NeighborhoodNode("Bakı", "Yasamal", "Yasamal qəsəbəsi", "Yeni Yasamal", 40.3882, 49.8015),
      NeighborhoodNode("Bakı", "Yasamal", "Yasamal qəsəbəsi", "İnşaatçılar", 40.3894, 49.8142),
      NeighborhoodNode("Bakı", "Yasamal", "Mərkəz", "Statistika", 40.3788, 49.8266),
      NeighborhoodNode("Bakı", "Nəsimi", "Mərkəz", "28 May", 40.3792, 49.8485),
      NeighborhoodNode("Bakı", "Nəsimi", "3-cü mikrorayon", "Memar Əcəmi", 40.4111, 49.8152),
      NeighborhoodNode("Bakı", "Səbail", "Mərkəz", "İçərişəhər", 40.3661, 49.8352),
      NeighborhoodNode("Bakı", "Səbail", "Badamdar qəsəbəsi", "Badamdar 1-ci massiv", 40.3422, 49.8054),
      NeighborhoodNode("Bakı", "Nərimanov", "Montin qəsəbəsi", "Gənclik", 40.4003, 49.8527),
      NeighborhoodNode("Bakı", "Xətai", "Ağ Şəhər", "Ağ Şəhər Bulvar", 40.3795, 49.8842),
      NeighborhoodNode("Bakı", "Xətai", "Əhmədli qəsəbəsi", "Həzi Aslanov", 40.3736, 49.9531),
      NeighborhoodNode("Bakı", "Binəqədi", "Biləcəri qəsəbəsi", "Biləcəri Mərkəz", 40.4227, 49.8049),
      NeighborhoodNode("Bakı", "Nizami", "8-ci kilometr", "Neftçilər", 40.4112, 49.9422),
      NeighborhoodNode("Sumqayıt", "Mərkəz", "Şəhər ərazisi", "10-cu mikrorayon", 40.5855, 49.6417),
      NeighborhoodNode("Abşeron", "Xırdalan", "Xırdalan şəhəri", "AAAFF Park Məhəlləsi", 40.4481, 49.7549),
      NeighborhoodNode("Abşeron", "Masazır", "Masazır qəsəbəsi", "Qurtuluş-93", 40.4706, 49.7405),
      NeighborhoodNode("Gəncə", "Kəpəz", "Mərkəz", "Bağmanlar", 40.6828, 46.3606),
      NeighborhoodNode("Mingəçevir", "Mərkəz", "Kür sahili", "Energetiklər", 40.7639, 47.0595),
      NeighborhoodNode("Şəki", "Mərkəz", "Yuxarı Baş", "Qala Məhəlləsi", 41.1919, 47.1706),
      NeighborhoodNode("Lənkəran", "Mərkəz", "Sahil", "Böyük Bazar", 38.7543, 48.8506),
      NeighborhoodNode("Quba", "Mərkəz", "Qırmızı Qəsəbə", "Mərkəz", 41.3611, 48.5134),
      NeighborhoodNode("Şuşa", "Mərkəz", "Tarixi Mərkəz", "Yuxarı Gövhər Ağa", 39.7575, 46.7495),
      NeighborhoodNode("Naxçıvan", "Mərkəz", "Əcəmi", "Əliqulu Qəmküsar", 39.2089, 45.4122),
    )

  val cities: List<String> = neighborhoods.map { it.city }.distinct()

  fun districtsFor(city: String): List<String> =
    neighborhoods.filter { it.city == city }.map { it.district }.distinct()

  fun nodesFor(city: String, district: String): List<NeighborhoodNode> =
    neighborhoods.filter { it.city == city && it.district == district }

  fun defaultNode(): NeighborhoodNode = neighborhoods.first()

  fun findNearest(latitude: Double, longitude: Double): NeighborhoodNode =
    neighborhoods.minByOrNull { haversineMeters(latitude, longitude, it.latitude, it.longitude) }
      ?: defaultNode()

  fun applyPrivacyPrecision(lat: Double, lon: Double, approximate: Boolean): Pair<Double, Double> {
    if (!approximate) return lat to lon
    // Round to ~450m grid for resident privacy when requested
    val rLat = round(lat * 250.0) / 250.0
    val rLon = round(lon * 250.0) / 250.0
    return rLat to rLon
  }

  fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadius = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadius * c
  }
}

object AutoRouter {
  fun route(
    category: ReportCategory,
    city: String,
    district: String,
    urgency: ReportUrgency,
  ): RoutingDecision {
    val (agencyId, agencyName) =
      when (category) {
        ReportCategory.ROAD -> "agency_aayda" to "AAYDA — Avtomobil Yolları Dövlət Agentliyi"
        ReportCategory.LIGHTING -> "agency_lighting" to "$city Şəhər İşıqlandırma İdarəsi"
        ReportCategory.WATER, ReportCategory.SEWAGE -> "agency_azersu" to "İri Şəhərlərin Birləşmiş Su Təchizatı Xidməti"
        ReportCategory.ELECTRICITY -> "agency_azerishiq" to "Azərişıq ASC"
        ReportCategory.GAS -> "agency_azeriqaz" to "Azəriqaz İstehsalat Birliyi"
        ReportCategory.INTERNET -> "agency_rik" to "Rəqəmsal İnkişaf və Rabitə Nəzarəti"
        ReportCategory.WASTE -> "agency_temiz" to "$district Mənzil-Kommunal Təsərrüfatı"
        ReportCategory.TRANSIT -> "agency_ayna" to "AYNA — Yerüstü Nəqliyyat Agentliyi"
        ReportCategory.PARKS -> "agency_parks" to "$city Yaşıllaşdırma Təsərrüfatı Birliyi"
        ReportCategory.HAZARD -> "agency_fhn" to "Ərazi Təhlükəsizlik və Fövqəladə Nəzarət"
        ReportCategory.OTHER -> "agency_icra" to "$district Rayon İcra Hakimiyyəti"
      }
    val priorityNote =
      when (urgency) {
        ReportUrgency.CRITICAL -> "Təcili prioritet (< 2 saat reaksiya)"
        ReportUrgency.HIGH -> "Yüksək prioritet (< 24 saat)"
        ReportUrgency.MEDIUM -> "Standart prioritet (3 iş günü)"
        ReportUrgency.LOW -> "Planlı baxış (7 iş günü)"
      }
    return RoutingDecision(agencyId = agencyId, agencyName = agencyName, priorityNote = priorityNote)
  }
}

object DuplicateDetector {
  fun findPotentialDuplicate(
    reports: List<CivicReport>,
    category: ReportCategory,
    latitude: Double,
    longitude: Double,
    title: String,
  ): CivicReport? {
    val normalizedTitle = title.trim().lowercase()
    return reports.firstOrNull { existing ->
      existing.category == category.name &&
        existing.status != "RESOLVED" &&
        existing.status != "REJECTED" &&
        (AzerbaijanGeography.haversineMeters(
          latitude,
          longitude,
          existing.latitude,
          existing.longitude,
        ) <= 250.0 ||
          (normalizedTitle.length >= 6 &&
            existing.title.lowercase().contains(normalizedTitle.take(8))))
    }
  }
}
