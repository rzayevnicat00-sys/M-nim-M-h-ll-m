package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.geo.AzerbaijanGeography
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.MapProviderType
import com.example.data.model.CivicReport
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.ReportUrgency
import com.example.ui.components.EmptyCivicIllustrationCard
import com.example.ui.components.ReportSummaryCard
import com.example.ui.components.categoryIcon
import com.example.ui.components.urgencyColor
import com.example.ui.viewmodel.UiState
import kotlin.math.roundToInt

@Composable
fun MapScreen(
  reportsState: UiState<List<CivicReport>>,
  language: AppLanguage,
  mapProvider: MapProviderType,
  onSelectMapProvider: (MapProviderType) -> Unit,
  onOpenReport: (String) -> Unit,
  onCreateReportHere: () -> Unit,
  onUpvoteReport: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val allReports = (reportsState as? UiState.Success)?.data.orEmpty()

  var isListMode by remember { mutableStateOf(false) }
  var selectedCategory by remember { mutableStateOf<ReportCategory?>(null) }
  var selectedStatus by remember { mutableStateOf<ReportStatus?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedReport by remember { mutableStateOf<CivicReport?>(null) }
  var showProviderMenu by remember { mutableStateOf(false) }

  val filtered =
    remember(allReports, selectedCategory, selectedStatus, searchQuery) {
      allReports.filter { r ->
        (selectedCategory == null || r.category == selectedCategory!!.name) &&
          (selectedStatus == null || r.status == selectedStatus!!.name) &&
          (searchQuery.isBlank() ||
            r.title.contains(searchQuery, true) ||
            r.neighborhood.contains(searchQuery, true) ||
            r.city.contains(searchQuery, true) ||
            r.district.contains(searchQuery, true))
      }
    }

  Column(modifier = Modifier.fillMaxSize().testTag("map_screen")) {
    // Top Controls: Search + Map/List Toggle + Hybrid Provider Selector
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text(strings.searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).testTag("map_search_input"),
        )
        IconButton(
          onClick = { showProviderMenu = !showProviderMenu },
          modifier = Modifier.testTag("map_provider_btn"),
        ) {
          Icon(Icons.Filled.Layers, contentDescription = mapProvider.label)
        }
      }

      if (showProviderMenu) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(MapProviderType.entries) { provider ->
            FilterChip(
              selected = provider == mapProvider,
              onClick = {
                onSelectMapProvider(provider)
                showProviderMenu = false
              },
              label = { Text(provider.label) },
            )
          }
        }
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = !isListMode,
          onClick = { isListMode = false },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
          icon = { Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("map_mode_tab"),
        ) {
          Text(strings.mapViewMode)
        }
        SegmentedButton(
          selected = isListMode,
          onClick = { isListMode = true },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
          icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("list_mode_tab"),
        ) {
          Text("${strings.listViewMode} (${filtered.size})")
        }
      }

      // Category filter chips
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text(strings.filterAll) },
          )
        }
        items(ReportCategory.entries) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
            label = { Text(cat.label(language)) },
          )
        }
      }

      // Status filter chips
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedStatus == null,
            onClick = { selectedStatus = null },
            label = { Text(strings.filterStatus) },
          )
        }
        items(ReportStatus.entries) { st ->
          FilterChip(
            selected = selectedStatus == st,
            onClick = { selectedStatus = if (selectedStatus == st) null else st },
            label = { Text(st.label(language)) },
          )
        }
      }
    }

    if (isListMode) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (filtered.isEmpty()) {
          item {
            EmptyCivicIllustrationCard(
              title = strings.emptyReportsTip,
              actionLabel = strings.newReportCta,
              onAction = onCreateReportHere,
            )
          }
        } else {
          items(filtered, key = { it.id }) { report ->
            ReportSummaryCard(
              report = report,
              lang = language,
              onClick = { onOpenReport(report.id) },
              onUpvote = { onUpvoteReport(report.id) },
            )
          }
        }
        item { Spacer(Modifier.height(72.dp)) }
      }
    } else {
      InteractiveAzerbaijanSmartMap(
        reports = filtered,
        language = language,
        mapProvider = mapProvider,
        selectedReport = selectedReport,
        onSelectReport = { selectedReport = it },
        onOpenReport = onOpenReport,
        onCreateReportHere = onCreateReportHere,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
private fun InteractiveAzerbaijanSmartMap(
  reports: List<CivicReport>,
  language: AppLanguage,
  mapProvider: MapProviderType,
  selectedReport: CivicReport?,
  onSelectReport: (CivicReport?) -> Unit,
  onOpenReport: (String) -> Unit,
  onCreateReportHere: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var zoom by remember { mutableFloatStateOf(1f) }
  var panX by remember { mutableFloatStateOf(0f) }
  var panY by remember { mutableFloatStateOf(0f) }
  var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

  // Default bounding box centered on Greater Baku / Absheron or dynamically encompassing Azerbaijan
  val minLat = 38.6
  val maxLat = 41.5
  val minLon = 45.2
  val maxLon = 50.3

  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
  val roadColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
  val seaColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
  val nodeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
  val bgColor =
    when (mapProvider) {
      MapProviderType.OPEN_STREET_MAP -> MaterialTheme.colorScheme.background
      MapProviderType.GOOGLE_MAPS -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
      MapProviderType.MAPBOX -> MaterialTheme.colorScheme.surface
    }

  fun project(lat: Double, lon: Double, width: Float, height: Float): Offset {
    val normX = ((lon - minLon) / (maxLon - minLon)).toFloat().coerceIn(0.05f, 0.95f)
    val normY = (1f - ((lat - minLat) / (maxLat - minLat)).toFloat()).coerceIn(0.05f, 0.95f)
    val cx = width / 2f
    val cy = height / 2f
    val px = cx + (normX * width - cx) * zoom + panX
    val py = cy + (normY * height - cy) * zoom + panY
    return Offset(px, py)
  }

  Box(
    modifier =
      modifier
        .background(bgColor)
        .onSizeChanged { canvasSize = it }
        .pointerInput(Unit) {
          detectTransformGestures { _, pan, gestureZoom, _ ->
            zoom = (zoom * gestureZoom).coerceIn(0.8f, 6f)
            panX = (panX + pan.x).coerceIn(-1200f, 1200f)
            panY = (panY + pan.y).coerceIn(-1200f, 1200f)
          }
        }
        .clickable { onSelectReport(null) }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // Smart city coordinate grid
      val step = 64.dp.toPx()
      var gx = (panX % step)
      while (gx < w) {
        drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.dp.toPx())
        gx += step
      }
      var gy = (panY % step)
      while (gy < h) {
        drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
        gy += step
      }

      // Caspian coastline contour
      val coast =
        Path().apply {
          val p1 = project(41.4, 49.0, w, h)
          val p2 = project(40.5, 49.85, w, h)
          val p3 = project(40.35, 50.25, w, h)
          val p4 = project(39.4, 49.5, w, h)
          val p5 = project(38.6, 48.95, w, h)
          moveTo(p1.x, p1.y)
          lineTo(p2.x, p2.y)
          lineTo(p3.x, p3.y)
          lineTo(p4.x, p4.y)
          lineTo(p5.x, p5.y)
          lineTo(w, h)
          lineTo(w, 0f)
          close()
        }
      drawPath(coast, color = seaColor)

      // Arterial smart-city corridors between regional hubs
      val hubs = AzerbaijanGeography.neighborhoods
      for (i in 0 until hubs.size - 1) {
        val a = project(hubs[i].latitude, hubs[i].longitude, w, h)
        val b = project(hubs[i + 1].latitude, hubs[i + 1].longitude, w, h)
        drawLine(roadColor, a, b, strokeWidth = 1.5.dp.toPx())
      }

      // Neighborhood anchor nodes
      hubs.forEach { node ->
        val pt = project(node.latitude, node.longitude, w, h)
        drawCircle(nodeColor, radius = 4.dp.toPx(), center = pt)
        drawCircle(nodeColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = pt, style = Stroke(1.dp.toPx()))
      }
    }

    // Interactive Report Markers
    reports.forEach { report ->
      val pt =
        project(
          report.latitude,
          report.longitude,
          canvasSize.width.toFloat(),
          canvasSize.height.toFloat(),
        )
      val urgency = ReportUrgency.safe(report.urgency)
      val cat = ReportCategory.safe(report.category)
      val markerColor = urgencyColor(urgency)
      val isSelected = selectedReport?.id == report.id

      Box(
        modifier =
          Modifier.offset {
              IntOffset(
                (pt.x - 24.dp.toPx()).roundToInt(),
                (pt.y - 24.dp.toPx()).roundToInt(),
              )
            }
            .size(48.dp)
            .clip(CircleShape)
            .clickable { onSelectReport(report) }
            .testTag("map_pin_${report.id}"),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = if (isSelected) MaterialTheme.colorScheme.primary else markerColor,
          shape = CircleShape,
          shadowElevation = if (isSelected) 8.dp else 3.dp,
          border = BorderStroke(2.dp, Color.White),
          modifier = Modifier.size(if (isSelected) 38.dp else 32.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = categoryIcon(cat),
              contentDescription = report.title,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // Top-left provider badge + zoom controls
    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
    ) {
      Text(
        text = "${mapProvider.label} • ${reports.size} nöqtə",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      )
    }

    Column(
      modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
      ) {
        IconButton(onClick = { zoom = (zoom * 1.4f).coerceAtMost(6f) }) {
          Icon(Icons.Filled.Add, contentDescription = "Zoom in")
        }
      }
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
      ) {
        IconButton(
          onClick = {
            // Focus on Greater Baku / Absheron
            zoom = 3.2f
            panX = -320f
            panY = 80f
          }
        ) {
          Icon(Icons.Filled.MyLocation, contentDescription = "Center Baku")
        }
      }
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
      ) {
        IconButton(
          onClick = {
            zoom = 1f
            panX = 0f
            panY = 0f
          }
        ) {
          Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset zoom")
        }
      }
    }

    // Selected Marker Preview Sheet
    if (selectedReport != null) {
      Card(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 84.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = selectedReport.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text =
              "${selectedReport.city} • ${selectedReport.neighborhood} • " +
                if (selectedReport.approximateLocation) "~Təxmini koordinat" else "Dəqiq GPS",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onOpenReport(selectedReport.id) },
              modifier = Modifier.weight(1f),
            ) {
              Text(strings.navReports)
            }
            OutlinedButton(onClick = { onSelectReport(null) }) {
              Text(strings.closeLabel)
            }
          }
        }
      }
    } else if (reports.isEmpty()) {
      Card(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 84.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.emptyReportsTip,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(8.dp))
          Button(onClick = onCreateReportHere) { Text("+") }
        }
      }
    }
  }
}
