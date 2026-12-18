package com.example.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.geo.AutoRouter
import com.example.core.geo.AzerbaijanGeography
import com.example.core.geo.DuplicateDetector
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.location.GpsCoordinates
import com.example.data.local.DraftReportEntity
import com.example.data.local.UserSettingsSnapshot
import com.example.data.model.CivicReport
import com.example.data.model.ReportCategory
import com.example.data.model.ReportHistoryItem
import com.example.data.model.ReportStatus
import com.example.data.model.ReportUrgency
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.EmptyCivicIllustrationCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ReportSummaryCard
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.statusColors
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun ReportsListScreen(
  publicReportsState: UiState<List<CivicReport>>,
  myReportsState: UiState<List<CivicReport>>,
  drafts: List<DraftReportEntity>,
  language: AppLanguage,
  onOpenReport: (String) -> Unit,
  onOpenCreateReport: () -> Unit,
  onUpvoteReport: (String) -> Unit,
  onDeleteDraft: (Long) -> Unit,
  onSyncDrafts: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedCategory by remember { mutableStateOf<ReportCategory?>(null) }

  Column(modifier = Modifier.fillMaxSize().testTag("reports_list_screen")) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          shape = SegmentedButtonDefaults.itemShape(0, 3),
        ) {
          Text(strings.filterAll, maxLines = 1)
        }
        SegmentedButton(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          shape = SegmentedButtonDefaults.itemShape(1, 3),
        ) {
          Text("Mənim", maxLines = 1)
        }
        SegmentedButton(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          shape = SegmentedButtonDefaults.itemShape(2, 3),
        ) {
          Text("Qaralama (${drafts.size})", maxLines = 1)
        }
      }

      if (selectedTab != 2) {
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
      }
    }

    if (selectedTab == 2) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (drafts.isNotEmpty()) {
          item {
            OutlinedButton(onClick = onSyncDrafts, modifier = Modifier.fillMaxWidth()) {
              Text(strings.syncNow)
            }
          }
          items(drafts, key = { it.localId }) { draft ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(draft.title, style = MaterialTheme.typography.titleSmall)
                  Text(
                    "${draft.city} • ${draft.neighborhood} • ${if (draft.pendingSync) "Gözləyir" else "Qaralama"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (!draft.lastSyncError.isNullOrBlank()) {
                    Text(
                      draft.lastSyncError,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
                IconButton(onClick = { onDeleteDraft(draft.localId) }) {
                  Icon(Icons.Filled.Delete, contentDescription = strings.deleteLabel)
                }
              }
            }
          }
        } else {
          item {
            EmptyCivicIllustrationCard(
              title = strings.emptyReportsTip,
              actionLabel = strings.newReportCta,
              onAction = onOpenCreateReport,
            )
          }
        }
        item { Spacer(Modifier.height(72.dp)) }
      }
    } else {
      val state = if (selectedTab == 0) publicReportsState else myReportsState
      when (state) {
        is UiState.Loading -> {
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Box(Modifier.padding(16.dp)) { ErrorStateCard(state.message) }
        }
        is UiState.Success -> {
          val filtered =
            state.data.filter { selectedCategory == null || it.category == selectedCategory!!.name }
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
                  onAction = onOpenCreateReport,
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
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReportScreen(
  existingReports: List<CivicReport>,
  settings: UserSettingsSnapshot,
  onDetectGps: suspend () -> Result<GpsCoordinates>,
  onSubmit: (
    title: String,
    description: String,
    category: ReportCategory,
    urgency: ReportUrgency,
    city: String,
    district: String,
    settlement: String,
    neighborhood: String,
    streetAddress: String,
    latitude: Double,
    longitude: Double,
    approximateLocation: Boolean,
    anonymous: Boolean,
    photoUri: String?,
    saveAsDraftOnly: Boolean,
    onDone: (Boolean, String?) -> Unit,
  ) -> Unit,
  onOpenExistingReport: (String) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val scope = rememberCoroutineScope()

  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(ReportCategory.ROAD) }
  var urgency by remember { mutableStateOf(ReportUrgency.MEDIUM) }
  var selectedNode by remember {
    mutableStateOf(
      AzerbaijanGeography.neighborhoods.firstOrNull {
        it.city == settings.selectedCity && it.neighborhood == settings.selectedNeighborhood
      } ?: AzerbaijanGeography.defaultNode()
    )
  }
  var streetAddress by remember { mutableStateOf("") }
  var latitude by remember { mutableDoubleStateOf(selectedNode.latitude) }
  var longitude by remember { mutableDoubleStateOf(selectedNode.longitude) }
  var approximateLocation by remember { mutableStateOf(false) }
  var anonymous by remember { mutableStateOf(false) }
  var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
  var gpsMessage by remember { mutableStateOf<String?>(null) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isSubmitting by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) selectedPhotoUri = uri
    }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
      val granted =
        grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        scope.launch {
          onDetectGps()
            .onSuccess { coords ->
              latitude = coords.latitude
              longitude = coords.longitude
              selectedNode = AzerbaijanGeography.findNearest(coords.latitude, coords.longitude)
              gpsMessage = "${selectedNode.city}, ${selectedNode.neighborhood} (${"%.4f".format(latitude)}, ${"%.4f".format(longitude)})"
            }
            .onFailure {
              gpsMessage = "GPS siqnalı alınmadı — seçilmiş məhəllə koordinatı istifadə edilir."
            }
        }
      } else {
        gpsMessage = "Məkan icazəsi verilmədi — ərazini əl ilə seçə bilərsiniz."
      }
    }

  val routingPreview =
    remember(category, selectedNode, urgency) {
      AutoRouter.route(category, selectedNode.city, selectedNode.district, urgency)
    }

  val potentialDuplicate =
    remember(existingReports, category, latitude, longitude, title) {
      DuplicateDetector.findPotentialDuplicate(existingReports, category, latitude, longitude, title)
    }

  Column(modifier = Modifier.fillMaxSize().testTag("create_report_screen")) {
    TopAppBar(
      title = { Text(strings.newReportCta) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelLabel)
        }
      },
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.reportTitleLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("report_title_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(strings.reportDescLabel) },
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth().testTag("report_desc_input"),
      )

      Text(strings.reportCategoryLabel, style = MaterialTheme.typography.titleSmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ReportCategory.entries) { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat.label(settings.language)) },
          )
        }
      }

      Text(strings.reportUrgencyLabel, style = MaterialTheme.typography.titleSmall)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportUrgency.entries.forEach { urg ->
          FilterChip(
            selected = urgency == urg,
            onClick = { urgency = urg },
            label = { Text(urg.label(settings.language)) },
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Live Auto-Admin Routing Preview
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(strings.autoRoutedTo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(routingPreview.agencyName, style = MaterialTheme.typography.titleSmall)
            Text(routingPreview.priorityNote, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      // Duplicate detection warning
      if (potentialDuplicate != null) {
        Card(
          colors = CardDefaults.cardColors(containerColor = StatusWarningBg),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusWarning)
              Text(strings.duplicateWarning, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
            }
            OutlinedButton(onClick = { onOpenExistingReport(potentialDuplicate.id) }) {
              Text(potentialDuplicate.title)
            }
          }
        }
      }

      // GPS & Territory Picker
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = {
            locationPermissionLauncher.launch(
              arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
              )
            )
          },
          modifier = Modifier.weight(1f).testTag("gps_detect_btn"),
        ) {
          Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.reportLocationGps, maxLines = 1)
        }
      }
      if (gpsMessage != null) {
        Text(gpsMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
      }

      Text(strings.reportManualTerritory, style = MaterialTheme.typography.titleSmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(AzerbaijanGeography.neighborhoods) { node ->
          FilterChip(
            selected = node == selectedNode,
            onClick = {
              selectedNode = node
              latitude = node.latitude
              longitude = node.longitude
            },
            label = { Text("${node.city} • ${node.neighborhood}") },
          )
        }
      }

      OutlinedTextField(
        value = streetAddress,
        onValueChange = { streetAddress = it },
        label = { Text(strings.streetLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      // Privacy & Anonymous switches
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(strings.reportApproxLocation, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = approximateLocation, onCheckedChange = { approximateLocation = it })
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(strings.reportAnonymous, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = anonymous, onCheckedChange = { anonymous = it })
      }

      // Zero-permission Photo Picker
      OutlinedButton(
        onClick = {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(strings.reportAttachPhoto)
      }
      if (selectedPhotoUri != null) {
        AsyncImage(
          model = selectedPhotoUri,
          contentDescription = strings.reportAttachPhoto,
          modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp)),
          contentScale = ContentScale.Crop,
        )
      }

      if (errorMsg != null) {
        ErrorStateCard(errorMsg!!)
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = {
            if (title.trim().length < 3 || description.trim().length < 5) {
              errorMsg = "Başlıq ən az 3, təsvir ən az 5 simvol olmalıdır."
              return@OutlinedButton
            }
            isSubmitting = true
            onSubmit(
              title,
              description,
              category,
              urgency,
              selectedNode.city,
              selectedNode.district,
              selectedNode.settlement,
              selectedNode.neighborhood,
              streetAddress,
              latitude,
              longitude,
              approximateLocation,
              anonymous,
              selectedPhotoUri?.toString(),
              true,
            ) { ok, err ->
              isSubmitting = false
              if (ok) onBack() else errorMsg = err
            }
          },
          enabled = !isSubmitting,
          modifier = Modifier.weight(1f).height(50.dp),
        ) {
          Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.reportSaveDraft, maxLines = 1)
        }

        Button(
          onClick = {
            if (title.trim().length < 3 || description.trim().length < 5) {
              errorMsg = "Başlıq ən az 3, təsvir ən az 5 simvol olmalıdır."
              return@Button
            }
            errorMsg = null
            isSubmitting = true
            onSubmit(
              title,
              description,
              category,
              urgency,
              selectedNode.city,
              selectedNode.district,
              selectedNode.settlement,
              selectedNode.neighborhood,
              streetAddress,
              latitude,
              longitude,
              approximateLocation,
              anonymous,
              selectedPhotoUri?.toString(),
              false,
            ) { ok, err ->
              isSubmitting = false
              if (ok) onBack() else errorMsg = err
            }
          },
          enabled = !isSubmitting,
          modifier = Modifier.weight(1f).height(50.dp).testTag("submit_report_btn"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.reportSubmit, maxLines = 1)
          }
        }
      }
      Spacer(Modifier.height(32.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
  report: CivicReport?,
  currentUserId: String,
  profile: UserProfile?,
  language: AppLanguage,
  historyFlow: Flow<List<ReportHistoryItem>>,
  onUpvote: (String) -> Unit,
  onConfirmResolution: (String, Boolean) -> Unit,
  onAdminChangeStatus: (String, String, ReportStatus, String) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val history by historyFlow.collectAsStateWithLifecycle(initialValue = emptyList())
  var statusNote by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize().testTag("report_detail_screen")) {
    TopAppBar(
      title = { Text(strings.navReports) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeLabel)
        }
      },
    )

    if (report == null) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(strings.emptyReportsTip)
      }
      return
    }

    val status = ReportStatus.safe(report.status)
    val cat = ReportCategory.safe(report.category)
    val (statusFg, statusBg) = statusColors(status)
    val isAuthor = report.userId == currentUserId
    val canModerate =
      UserRole.safe(profile?.role) != UserRole.RESIDENT

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(cat.label(language), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
              Surface(color = statusBg, shape = RoundedCornerShape(16.dp)) {
                Text(
                  text = status.label(language),
                  color = statusFg,
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
            Text(report.title, style = MaterialTheme.typography.headlineSmall)
            Text(report.description, style = MaterialTheme.typography.bodyLarge)
            Text(
              "${report.city} • ${report.district} • ${report.neighborhood}" +
                (report.streetAddress?.let { " • $it" } ?: ""),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              "${strings.autoRoutedTo} ${report.assignedAgencyName}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text =
                if (report.anonymous) "Anonim Sakin"
                else report.authorDisplayName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!report.photoUri.isNullOrBlank()) {
              AsyncImage(
                model = report.photoUri,
                contentDescription = report.title,
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
              )
            }

            if (status != ReportStatus.RESOLVED && status != ReportStatus.REJECTED) {
              Button(onClick = { onUpvote(report.id) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Bolt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("${strings.upvoteSupport} (${report.upvotesCount})")
              }
            }

            if (isAuthor && status == ReportStatus.RESOLVED) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { onConfirmResolution(report.id, true) },
                  enabled = !report.resolutionConfirmedByAuthor,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(strings.confirmResolution)
                }
                OutlinedButton(
                  onClick = { onConfirmResolution(report.id, false) },
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(strings.reopenAppeal)
                }
              }
            }
          }
        }
      }

      if (canModerate) {
        item {
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Status İdarəetməsi", style = MaterialTheme.typography.titleSmall)
              OutlinedTextField(
                value = statusNote,
                onValueChange = { statusNote = it },
                label = { Text("Qeyd") },
                modifier = Modifier.fillMaxWidth(),
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportStatus.entries) { next ->
                  FilterChip(
                    selected = next == status,
                    onClick = {
                      onAdminChangeStatus(
                        report.id,
                        report.status,
                        next,
                        statusNote.ifBlank { next.label(language) },
                      )
                    },
                    label = { Text(next.label(language)) },
                  )
                }
              }
            }
          }
        }
      } else {
        item {
          Text(
            text = strings.adminAccessRequired,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        Text(strings.statusHistoryTitle, style = MaterialTheme.typography.titleMedium)
      }

      items(history, key = { it.id }) { item ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                "${ReportStatus.safe(item.fromStatus).label(language)} → ${ReportStatus.safe(item.toStatus).label(language)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                formatTimestampShort(item.createdAt?.seconds),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (item.note.isNotBlank()) {
              Text(item.note, style = MaterialTheme.typography.bodySmall)
            }
            Text(
              item.actorName,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}
