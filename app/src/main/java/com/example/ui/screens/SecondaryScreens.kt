package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.model.AuditLogEntry
import com.example.data.model.CivicReport
import com.example.data.model.CommunityPost
import com.example.data.model.OfficialAgency
import com.example.data.model.PrivateUserInfo
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.UserNotification
import com.example.ui.components.EmptyCivicIllustrationCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ReportSummaryCard
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UiState

@Composable
fun NotificationsScreen(
  notificationsState: UiState<List<UserNotification>>,
  privateInfoState: UiState<PrivateUserInfo?>,
  onMarkRead: (String) -> Unit,
  onMarkAllRead: (List<String>) -> Unit,
  onUpdateChannelPrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit,
) {
  val strings = LocalAppStrings.current
  val privateInfo = (privateInfoState as? UiState.Success)?.data
  var pushEnabled by remember(privateInfo) { mutableStateOf(privateInfo?.pushEnabled ?: true) }
  var smsEnabled by remember(privateInfo) { mutableStateOf(privateInfo?.smsEnabled ?: false) }
  var emailEnabled by remember(privateInfo) { mutableStateOf(privateInfo?.emailNotifEnabled ?: true) }
  var inAppEnabled by remember(privateInfo) { mutableStateOf(privateInfo?.inAppEnabled ?: true) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("notifications_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(strings.notifChannelsTitle, style = MaterialTheme.typography.titleMedium)
          Text(
            strings.notifChannelDisclaimer,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          ChannelSwitchRow("In-App Real-Time", inAppEnabled) {
            inAppEnabled = it
            onUpdateChannelPrefs(pushEnabled, smsEnabled, emailEnabled, inAppEnabled)
          }
          ChannelSwitchRow("Push (FCM — xarici açar tələb edir)", pushEnabled) {
            pushEnabled = it
            onUpdateChannelPrefs(pushEnabled, smsEnabled, emailEnabled, inAppEnabled)
          }
          ChannelSwitchRow("SMS (xarici provayder tələb edir)", smsEnabled) {
            smsEnabled = it
            onUpdateChannelPrefs(pushEnabled, smsEnabled, emailEnabled, inAppEnabled)
          }
          ChannelSwitchRow("E-mail (xarici provayder tələb edir)", emailEnabled) {
            emailEnabled = it
            onUpdateChannelPrefs(pushEnabled, smsEnabled, emailEnabled, inAppEnabled)
          }
        }
      }
    }

    when (notificationsState) {
      is UiState.Loading -> {
        item {
          Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorStateCard(notificationsState.message) }
      }
      is UiState.Success -> {
        val list = notificationsState.data
        val unreadIds = list.filter { !it.read }.map { it.id }
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("${strings.navNotifications} (${list.size})", style = MaterialTheme.typography.titleMedium)
            if (unreadIds.isNotEmpty()) {
              TextButton(onClick = { onMarkAllRead(unreadIds) }) {
                Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.markAllRead)
              }
            }
          }
        }
        if (list.isEmpty()) {
          item { EmptyCivicIllustrationCard(title = strings.emptyNotificationsTip) }
        } else {
          items(list, key = { it.id }) { notif ->
            Card(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(MaterialTheme.shapes.medium)
                  .clickable { if (!notif.read) onMarkRead(notif.id) },
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    if (notif.read) MaterialTheme.colorScheme.surface
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  Icons.Filled.Notifications,
                  contentDescription = null,
                  tint = if (notif.read) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text(notif.body, style = MaterialTheme.typography.bodySmall)
                  Text(
                    "${notif.category} • ${formatTimestampShort(notif.createdAt?.seconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(72.dp)) }
  }
}

@Composable
private fun ChannelSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgenciesScreen(
  agenciesState: UiState<List<OfficialAgency>>,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val firestoreAgencies = (agenciesState as? UiState.Success)?.data.orEmpty()
  val directory =
    remember(firestoreAgencies) {
      if (firestoreAgencies.isNotEmpty()) firestoreAgencies
      else defaultAzerbaijanAgencies()
    }

  Column(modifier = Modifier.fillMaxSize().testTag("agencies_screen")) {
    TopAppBar(
      title = { Text(strings.officialAgenciesTitle) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeLabel)
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(directory, key = { it.code }) { agency ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(agency.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              }
              if (agency.verified) {
                Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = StatusSuccess, modifier = Modifier.size(18.dp))
              }
            }
            Text(agency.coverageAreas, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Əlaqə: ${agency.contactPhone} • ${agency.contactEmail}", style = MaterialTheme.typography.bodySmall)
            Surface(color = StatusInfoBg, shape = RoundedCornerShape(12.dp)) {
              Text(
                text =
                  if (agency.integrationMode == "OFFICIAL_API_ACTIVE") strings.officialApiBadge
                  else strings.internalRoutingBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

private fun defaultAzerbaijanAgencies(): List<OfficialAgency> =
  listOf(
    OfficialAgency(
      id = "agency_aayda",
      name = "AAYDA — Avtomobil Yolları Dövlət Agentliyi",
      code = "AAYDA",
      category = "ROAD",
      coverageAreas = "Azərbaycan üzrə avtomobil yolları və asfalt örtüyü",
      contactPhone = "1800",
      contactEmail = "info@aayda.gov.az",
      integrationMode = "INTERNAL_ROUTING",
    ),
    OfficialAgency(
      id = "agency_azerishiq",
      name = "Azərişıq ASC",
      code = "AZERISHIQ",
      category = "ELECTRICITY",
      coverageAreas = "Ölkə üzrə elektrik enerjisi təchizatı",
      contactPhone = "199",
      contactEmail = "info@azerishiq.az",
      integrationMode = "INTERNAL_ROUTING",
    ),
    OfficialAgency(
      id = "agency_azersu",
      name = "İri Şəhərlərin Birləşmiş Su Təchizatı Xidməti",
      code = "AZERSU",
      category = "WATER",
      coverageAreas = "Su təchizatı və kanalizasiya şəbəkələri",
      contactPhone = "955",
      contactEmail = "office@azersu.az",
      integrationMode = "INTERNAL_ROUTING",
    ),
    OfficialAgency(
      id = "agency_azeriqaz",
      name = "Azəriqaz İstehsalat Birliyi",
      code = "AZERIQAZ",
      category = "GAS",
      coverageAreas = "Ölkə üzrə qaz təchizatı şəbəkəsi",
      contactPhone = "104",
      contactEmail = "info@azeriqaz.az",
      integrationMode = "INTERNAL_ROUTING",
    ),
    OfficialAgency(
      id = "agency_ayna",
      name = "AYNA — Azərbaycan Yerüstü Nəqliyyat Agentliyi",
      code = "AYNA",
      category = "TRANSIT",
      coverageAreas = "İctimai nəqliyyat, dayanacaqlar və yol nişanları",
      contactPhone = "141",
      contactEmail = "info@ayna.gov.az",
      integrationMode = "INTERNAL_ROUTING",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
  reports: List<CivicReport>,
  posts: List<CommunityPost>,
  language: AppLanguage,
  onOpenReport: (String) -> Unit,
  onOpenPost: (String) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var query by remember { mutableStateOf("") }

  val matchedReports =
    remember(reports, query) {
      if (query.isBlank()) reports.take(5)
      else reports.filter {
        it.title.contains(query, true) ||
          it.description.contains(query, true) ||
          it.neighborhood.contains(query, true) ||
          it.city.contains(query, true)
      }
    }
  val matchedPosts =
    remember(posts, query) {
      if (query.isBlank()) posts.take(5)
      else posts.filter {
        it.title.contains(query, true) ||
          it.body.contains(query, true) ||
          it.neighborhood.contains(query, true)
      }
    }

  Column(modifier = Modifier.fillMaxSize().testTag("search_screen")) {
    TopAppBar(
      title = { Text(strings.navSearch) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeLabel)
        }
      },
    )

    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      placeholder = { Text(strings.searchPlaceholder) },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("global_search_input"),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text("${strings.navReports} (${matchedReports.size})", style = MaterialTheme.typography.titleMedium)
      }
      items(matchedReports, key = { "rep_${it.id}" }) { r ->
        ReportSummaryCard(report = r, lang = language, onClick = { onOpenReport(r.id) })
      }
      item {
        Text("${strings.navCommunity} (${matchedPosts.size})", style = MaterialTheme.typography.titleMedium)
      }
      items(matchedPosts, key = { "post_${it.id}" }) { p ->
        CommunityPostCard(
          post = p,
          language = language,
          onClick = { onOpenPost(p.id) },
          onLike = {},
          onVotePoll = {},
          onShare = {},
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
  reports: List<CivicReport>,
  posts: List<CommunityPost>,
  auditLogs: List<AuditLogEntry>,
  language: AppLanguage,
  onOpenReport: (String) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  val totalReports = reports.size
  val resolvedCount = reports.count { it.status == ReportStatus.RESOLVED.name }
  val pendingCount = reports.count { it.status != ReportStatus.RESOLVED.name && it.status != ReportStatus.REJECTED.name }

  val categoryCounts =
    remember(reports) {
      ReportCategory.entries
        .map { cat -> cat to reports.count { it.category == cat.name } }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
    }

  val districtCounts =
    remember(reports) {
      reports.groupBy { "${it.city} • ${it.district}" }.mapValues { it.value.size }.toList().sortedByDescending { it.second }
    }

  Column(modifier = Modifier.fillMaxSize().testTag("admin_panel_screen")) {
    TopAppBar(
      title = { Text(strings.analyticsAdminTitle) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeLabel)
        }
      },
      actions = {
        IconButton(
          onClick = {
            val summary =
              "Mənim Məhəlləm — Analitika\nÜmumi müraciət: $totalReports\nHəll edilib: $resolvedCount\nGözləyən: $pendingCount\nİcma paylaşımları: ${posts.size}"
            val intent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, summary)
              }
            context.startActivity(Intent.createChooser(intent, strings.exportSummary))
          }
        ) {
          Icon(Icons.Filled.Share, contentDescription = strings.exportSummary)
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AnalyticsStatBox("Ümumi Müraciət", totalReports.toString(), Modifier.weight(1f))
          AnalyticsStatBox("Həll Edilib", resolvedCount.toString(), Modifier.weight(1f))
          AnalyticsStatBox("Gözləyən", pendingCount.toString(), Modifier.weight(1f))
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Kateqoriyalar üzrə real göstəricilər", style = MaterialTheme.typography.titleMedium)
            if (categoryCounts.isEmpty()) {
              Text("Real məlumatlar hələ toplanmayıb (0 müraciət).", style = MaterialTheme.typography.bodySmall)
            } else {
              val maxVal = categoryCounts.maxOf { it.second }.coerceAtLeast(1)
              val barColor = MaterialTheme.colorScheme.primary
              val trackColor = MaterialTheme.colorScheme.surfaceVariant
              categoryCounts.forEach { (cat, count) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cat.label(language), style = MaterialTheme.typography.bodySmall)
                    Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                  }
                  Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                    drawRect(color = trackColor, size = Size(size.width, size.height))
                    drawRect(
                      color = barColor,
                      topLeft = Offset.Zero,
                      size = Size(size.width * (count.toFloat() / maxVal), size.height),
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (districtCounts.isNotEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Ərazilər üzrə aktivlik", style = MaterialTheme.typography.titleMedium)
              districtCounts.forEach { (area, count) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(area, style = MaterialTheme.typography.bodyMedium)
                  Text("$count müraciət", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
              }
            }
          }
        }
      }

      item {
        Text(strings.auditLogTitle, style = MaterialTheme.typography.titleMedium)
      }

      if (auditLogs.isEmpty()) {
        item {
          Text("Audit qeydi hələ yoxdur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      } else {
        items(auditLogs.take(15), key = { it.id }) { log ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(formatTimestampShort(log.createdAt?.seconds), style = MaterialTheme.typography.labelSmall)
              }
              Text("${log.actorName} • ${log.targetPath}", style = MaterialTheme.typography.bodySmall)
              if (log.details.isNotBlank()) {
                Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }

      if (reports.isNotEmpty()) {
        item {
          Text(strings.navReports, style = MaterialTheme.typography.titleMedium)
        }
        items(reports.take(5), key = { "adm_${it.id}" }) { r ->
          OutlinedButton(onClick = { onOpenReport(r.id) }, modifier = Modifier.fillMaxWidth()) {
            Text("${r.title} (${ReportStatus.safe(r.status).label(language)})")
          }
        }
      }
    }
  }
}

@Composable
private fun AnalyticsStatBox(label: String, value: String, modifier: Modifier = Modifier) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
