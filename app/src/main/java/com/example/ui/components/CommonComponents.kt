package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.model.CivicReport
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.ReportUrgency
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusCriticalBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun categoryIcon(cat: ReportCategory): ImageVector =
  when (cat) {
    ReportCategory.ROAD -> Icons.Filled.Route
    ReportCategory.LIGHTING -> Icons.Filled.Lightbulb
    ReportCategory.WATER -> Icons.Filled.WaterDrop
    ReportCategory.ELECTRICITY -> Icons.Filled.ElectricBolt
    ReportCategory.GAS -> Icons.Filled.LocalFireDepartment
    ReportCategory.INTERNET -> Icons.Filled.Wifi
    ReportCategory.WASTE -> Icons.Filled.DeleteOutline
    ReportCategory.SEWAGE -> Icons.Filled.Build
    ReportCategory.TRANSIT -> Icons.Filled.DirectionsBus
    ReportCategory.PARKS -> Icons.Filled.Park
    ReportCategory.HAZARD -> Icons.Filled.ReportProblem
    ReportCategory.OTHER -> Icons.Filled.AddLocationAlt
  }

fun statusColors(status: ReportStatus): Pair<Color, Color> =
  when (status) {
    ReportStatus.RESOLVED -> StatusSuccess to StatusSuccessBg
    ReportStatus.REJECTED -> StatusCritical to StatusCriticalBg
    ReportStatus.IN_PROGRESS, ReportStatus.INVESTIGATING -> StatusWarning to StatusWarningBg
    else -> StatusInfo to StatusInfoBg
  }

fun urgencyColor(urgency: ReportUrgency): Color =
  when (urgency) {
    ReportUrgency.CRITICAL -> StatusCritical
    ReportUrgency.HIGH -> StatusWarning
    ReportUrgency.MEDIUM -> StatusInfo
    ReportUrgency.LOW -> StatusSuccess
  }

fun formatTimestampShort(seconds: Long?): String {
  if (seconds == null || seconds <= 0L) return "—"
  val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
  return fmt.format(Date(seconds * 1000L))
}

@Composable
fun ConnectivitySyncBanner(
  isOnline: Boolean,
  pendingCount: Int,
  isSyncing: Boolean,
  onSyncNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val bg =
    if (isOnline) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    else StatusWarningBg
  val fg = if (isOnline) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF78350F)

  Surface(
    color = bg,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier.fillMaxWidth().testTag("connectivity_banner"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(
          imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
          contentDescription = if (isOnline) strings.onlineStatus else strings.offlineStatus,
          tint = fg,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column {
          Text(
            text = if (isOnline) strings.onlineStatus else strings.offlineStatus,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (pendingCount > 0) {
            Text(
              text = "$pendingCount ${strings.pendingSyncCount}",
              style = MaterialTheme.typography.labelSmall,
              color = fg.copy(alpha = 0.85f),
            )
          }
        }
      }
      if (pendingCount > 0 && isOnline) {
        TextButton(
          onClick = onSyncNow,
          enabled = !isSyncing,
          modifier = Modifier.testTag("sync_now_button"),
        ) {
          Icon(Icons.Filled.Sync, contentDescription = strings.syncNow, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.syncNow)
        }
      }
    }
  }
}

@Composable
fun ReportSummaryCard(
  report: CivicReport,
  lang: AppLanguage,
  onClick: () -> Unit,
  onUpvote: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val cat = ReportCategory.safe(report.category)
  val status = ReportStatus.safe(report.status)
  val urgency = ReportUrgency.safe(report.urgency)
  val (statusFg, statusBg) = statusColors(status)

  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("report_card_${report.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = categoryIcon(cat),
              contentDescription = cat.label(lang),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = cat.label(lang),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${report.city} • ${report.neighborhood}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(color = statusBg, shape = RoundedCornerShape(20.dp)) {
          Text(
            text = status.label(lang),
            style = MaterialTheme.typography.labelSmall,
            color = statusFg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = report.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Text(
        text = report.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier.size(8.dp).clip(CircleShape).background(urgencyColor(urgency))
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "${urgency.label(lang)} • ${report.assignedAgencyName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (onUpvote != null && status != ReportStatus.RESOLVED && status != ReportStatus.REJECTED) {
          OutlinedButton(
            onClick = onUpvote,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("upvote_btn_${report.id}"),
          ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("${report.upvotesCount}")
          }
        }
      }
    }
  }
}

@Composable
fun EmptyCivicIllustrationCard(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_civic_1797597708095),
        contentDescription = title,
        modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)),
        contentScale = ContentScale.Crop,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Button(onClick = onAction, modifier = Modifier.testTag("empty_state_cta")) {
          Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun ErrorStateCard(
  message: String,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = StatusCriticalBg),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = StatusCritical,
      )
      if (onRetry != null) {
        OutlinedButton(onClick = onRetry) { Text(strings.retryLabel) }
      }
    }
  }
}
