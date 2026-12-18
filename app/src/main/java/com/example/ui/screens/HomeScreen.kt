package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.DraftReportEntity
import com.example.data.local.PendingActionEntity
import com.example.data.local.UserSettingsSnapshot
import com.example.data.model.CivicReport
import com.example.data.model.CommunityPost
import com.example.data.model.ReportStatus
import com.example.data.model.UserProfile
import com.example.ui.components.ConnectivitySyncBanner
import com.example.ui.components.EmptyCivicIllustrationCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ReportSummaryCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SmartNavy
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UiState

@Composable
fun HomeScreen(
  profileState: UiState<UserProfile?>,
  reportsState: UiState<List<CivicReport>>,
  postsState: UiState<List<CommunityPost>>,
  drafts: List<DraftReportEntity>,
  pendingActions: List<PendingActionEntity>,
  settings: UserSettingsSnapshot,
  isOnline: Boolean,
  isSyncing: Boolean,
  onSyncNow: () -> Unit,
  onOpenReport: (String) -> Unit,
  onOpenCreateReport: () -> Unit,
  onOpenLostAndFound: () -> Unit,
  onOpenEvents: () -> Unit,
  onOpenAgencies: () -> Unit,
  onOpenAdmin: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenLocationPicker: () -> Unit,
  onUpvoteReport: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val profile = (profileState as? UiState.Success)?.data
  val reports = (reportsState as? UiState.Success)?.data.orEmpty()
  val posts = (postsState as? UiState.Success)?.data.orEmpty()

  val city = profile?.city ?: settings.selectedCity
  val district = profile?.district ?: settings.selectedDistrict
  val neighborhood = profile?.neighborhood ?: settings.selectedNeighborhood
  val trustScore = profile?.trustScore ?: 100L

  val activeCount = reports.count { it.status != ReportStatus.RESOLVED.name && it.status != ReportStatus.REJECTED.name }
  val resolvedCount = reports.count { it.status == ReportStatus.RESOLVED.name }
  val pendingCount = drafts.count { it.pendingSync } + pendingActions.size

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("home_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      ConnectivitySyncBanner(
        isOnline = isOnline,
        pendingCount = pendingCount,
        isSyncing = isSyncing,
        onSyncNow = onSyncNow,
      )
    }

    // Smart City Hero Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      ) {
        Box(modifier = Modifier.fillMaxWidth().height(206.dp)) {
          Image(
            painter = painterResource(id = R.drawable.img_hero_smart_city_1797597707107),
            contentDescription = strings.dashboardHeroTitle,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    listOf(
                      SmartNavy.copy(alpha = 0.25f),
                      SmartNavy.copy(alpha = 0.88f),
                    )
                  )
                )
          )
          Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = Color.White.copy(alpha = 0.92f),
                shape = RoundedCornerShape(20.dp),
                modifier =
                  Modifier.clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenLocationPicker)
                    .testTag("home_territory_chip"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = strings.locationSelect,
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "$city • $district • $neighborhood",
                    style = MaterialTheme.typography.labelMedium,
                    color = SmartNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Surface(
                color = Color.White.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_search_btn"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.Filled.Search, contentDescription = strings.navSearch, tint = SmartNavy)
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = strings.dashboardHeroTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.slogan,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
              )
            }
          }
        }
      }
    }

    // Live Metrics Grid (computed strictly from real Firestore docs)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DashboardMetricTile(
          label = strings.activeReportsLabel,
          value = activeCount.toString(),
          icon = Icons.Filled.PendingActions,
          accent = StatusWarning,
          modifier = Modifier.weight(1f),
        )
        DashboardMetricTile(
          label = strings.resolvedReportsLabel,
          value = resolvedCount.toString(),
          icon = Icons.Filled.CheckCircle,
          accent = StatusSuccess,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DashboardMetricTile(
          label = strings.communityPostsLabel,
          value = posts.size.toString(),
          icon = Icons.Filled.Campaign,
          accent = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        DashboardMetricTile(
          label = strings.trustScoreLabel,
          value = trustScore.toString(),
          icon = Icons.Filled.VerifiedUser,
          accent = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Quick Access Carousel
    item {
      Text(
        text = strings.quickActionsTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(8.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
          QuickActionChipCard(
            title = strings.lostAndFoundTitle,
            icon = Icons.Filled.FindInPage,
            onClick = onOpenLostAndFound,
            testTag = "quick_lost_found",
          )
        }
        item {
          QuickActionChipCard(
            title = strings.eventsTitle,
            icon = Icons.Filled.Event,
            onClick = onOpenEvents,
            testTag = "quick_events",
          )
        }
        item {
          QuickActionChipCard(
            title = strings.officialAgenciesTitle,
            icon = Icons.Filled.AccountBalance,
            onClick = onOpenAgencies,
            testTag = "quick_agencies",
          )
        }
        item {
          QuickActionChipCard(
            title = strings.analyticsAdminTitle,
            icon = Icons.Filled.Analytics,
            onClick = onOpenAdmin,
            testTag = "quick_admin",
          )
        }
      }
    }

    // Active / Urgent Reports Section
    item {
      Text(
        text = strings.urgentAlertsTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    when (reportsState) {
      is UiState.Loading -> {
        item {
          Box(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorStateCard(message = reportsState.message) }
      }
      is UiState.Success -> {
        if (reports.isEmpty()) {
          item {
            EmptyCivicIllustrationCard(
              title = strings.emptyReportsTip,
              actionLabel = strings.newReportCta,
              onAction = onOpenCreateReport,
            )
          }
        } else {
          items(reports.take(5), key = { it.id }) { report ->
            ReportSummaryCard(
              report = report,
              lang = settings.language,
              onClick = { onOpenReport(report.id) },
              onUpvote = { onUpvoteReport(report.id) },
            )
          }
        }
      }
    }

    item { Spacer(Modifier.height(72.dp)) }
  }
}

@Composable
private fun DashboardMetricTile(
  label: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
      }
      Column {
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun QuickActionChipCard(
  title: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    modifier =
      Modifier.width(148.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
