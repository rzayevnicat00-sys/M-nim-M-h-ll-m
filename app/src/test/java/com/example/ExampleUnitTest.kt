package com.example

import com.example.core.geo.AutoRouter
import com.example.core.geo.AzerbaijanGeography
import com.example.core.geo.DuplicateDetector
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.model.CivicReport
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.ReportUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun autoRouter_routesCategoriesToExpectedAgencies() {
    val road = AutoRouter.route(ReportCategory.ROAD, "Bakı", "Yasamal", ReportUrgency.CRITICAL)
    assertEquals("agency_aayda", road.agencyId)
    assertTrue(road.priorityNote.contains("2 saat"))

    val water = AutoRouter.route(ReportCategory.WATER, "Bakı", "Nəsimi", ReportUrgency.HIGH)
    assertEquals("agency_azersu", water.agencyId)

    val sewage = AutoRouter.route(ReportCategory.SEWAGE, "Sumqayıt", "Mərkəz", ReportUrgency.MEDIUM)
    assertEquals("agency_azersu", sewage.agencyId)

    val power = AutoRouter.route(ReportCategory.ELECTRICITY, "Gəncə", "Kəpəz", ReportUrgency.LOW)
    assertEquals("agency_azerishiq", power.agencyId)

    val gas = AutoRouter.route(ReportCategory.GAS, "Bakı", "Xətai", ReportUrgency.HIGH)
    assertEquals("agency_azeriqaz", gas.agencyId)

    val other = AutoRouter.route(ReportCategory.OTHER, "Bakı", "Səbail", ReportUrgency.MEDIUM)
    assertEquals("agency_icra", other.agencyId)
    assertTrue(other.agencyName.contains("Səbail"))
  }

  @Test
  fun duplicateDetector_findsNearbyActiveSameCategoryAndIgnoresResolved() {
    val existingActive =
      CivicReport(
        id = "r1",
        title = "Yeni Yasamal küçəsində işıq dirəyi sönüb",
        category = ReportCategory.LIGHTING.name,
        status = ReportStatus.ROUTED.name,
        latitude = 40.3882,
        longitude = 49.8015,
      )
    val existingResolved =
      CivicReport(
        id = "r2",
        title = "Su borusu sızması",
        category = ReportCategory.WATER.name,
        status = ReportStatus.RESOLVED.name,
        latitude = 40.3882,
        longitude = 49.8015,
      )

    val matchByDistance =
      DuplicateDetector.findPotentialDuplicate(
        reports = listOf(existingActive, existingResolved),
        category = ReportCategory.LIGHTING,
        latitude = 40.3885,
        longitude = 49.8017,
        title = "Fərqli başlıq",
      )
    assertNotNull(matchByDistance)
    assertEquals("r1", matchByDistance?.id)

    val noMatchResolved =
      DuplicateDetector.findPotentialDuplicate(
        reports = listOf(existingActive, existingResolved),
        category = ReportCategory.WATER,
        latitude = 40.3882,
        longitude = 49.8015,
        title = "Su borusu sızması",
      )
    assertNull(noMatchResolved)

    val noMatchDifferentCategory =
      DuplicateDetector.findPotentialDuplicate(
        reports = listOf(existingActive),
        category = ReportCategory.ROAD,
        latitude = 40.3882,
        longitude = 49.8015,
        title = "Asfalt çöküb",
      )
    assertNull(noMatchDifferentCategory)
  }

  @Test
  fun geography_privacyPrecisionAndNearestLookup() {
    val exact = AzerbaijanGeography.applyPrivacyPrecision(40.388234, 49.801567, approximate = false)
    assertEquals(40.388234, exact.first, 0.000001)
    assertEquals(49.801567, exact.second, 0.000001)

    val approx = AzerbaijanGeography.applyPrivacyPrecision(40.388234, 49.801567, approximate = true)
    assertTrue(kotlin.math.abs(approx.first - 40.388234) <= 0.004)
    assertTrue(kotlin.math.abs(approx.second - 49.801567) <= 0.004)

    val nearest = AzerbaijanGeography.findNearest(40.3661, 49.8352)
    assertEquals("İçərişəhər", nearest.neighborhood)

    val bakuDistricts = AzerbaijanGeography.districtsFor("Bakı")
    assertTrue(bakuDistricts.contains("Yasamal"))
    assertTrue(bakuDistricts.contains("Səbail"))
  }

  @Test
  fun localization_providesAllThreeLanguages() {
    val az = AppStrings.forLanguage(AppLanguage.AZ)
    val ru = AppStrings.forLanguage(AppLanguage.RU)
    val en = AppStrings.forLanguage(AppLanguage.EN)

    assertEquals("Mənim Məhəlləm", az.appName)
    assertEquals("Mənim Məhəlləm", ru.appName)
    assertEquals("Mənim Məhəlləm", en.appName)

    assertEquals("Ana səhifə", az.navHome)
    assertEquals("Главная", ru.navHome)
    assertEquals("Home", en.navHome)
  }
}
