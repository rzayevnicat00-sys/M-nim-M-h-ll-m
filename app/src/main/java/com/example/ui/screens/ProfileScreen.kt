package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.core.geo.AzerbaijanGeography
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.UserSettingsSnapshot
import com.example.data.model.PrivateUserInfo
import com.example.data.model.ThemeModePreference
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VerifiedStatus
import com.example.data.remote.signOut
import com.example.ui.theme.StatusCritical
import com.example.ui.viewmodel.UiState

@Composable
fun ProfileScreen(
  profileState: UiState<UserProfile?>,
  privateInfoState: UiState<PrivateUserInfo?>,
  settings: UserSettingsSnapshot,
  onSaveProfile: (
    displayName: String,
    username: String,
    city: String,
    district: String,
    settlement: String,
    neighborhood: String,
    language: AppLanguage,
    theme: ThemeModePreference,
    onDone: (Result<Unit>) -> Unit,
  ) -> Unit,
  onSavePrivateInfo: (
    phone: String?,
    streetAddress: String?,
    locationPrecision: String,
    onDone: (Result<Unit>) -> Unit,
  ) -> Unit,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetThemeMode: (ThemeModePreference) -> Unit,
  onSetTerritory: (String, String, String) -> Unit,
  onDeleteAccountData: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }

  val profile = (profileState as? UiState.Success)?.data
  val privateInfo = (privateInfoState as? UiState.Success)?.data

  var showEditProfile by remember { mutableStateOf(false) }
  var showLocationPicker by remember { mutableStateOf(false) }
  var showSecuritySheet by remember { mutableStateOf(false) }
  var showLangThemeSheet by remember { mutableStateOf(false) }
  var showHelpDialog by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  val role = UserRole.safe(profile?.role)
  val verified = VerifiedStatus.safe(profile?.verifiedStatus)

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("profile_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (!profile?.avatarUrl.isNullOrBlank()) {
            AsyncImage(
              model = profile.avatarUrl,
              contentDescription = profile.displayName,
              modifier = Modifier.size(64.dp).clip(CircleShape),
              contentScale = ContentScale.Crop,
            )
          } else {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
              )
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = profile?.displayName?.ifBlank { "Sakin" } ?: "Sakin",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "@${profile?.username ?: "sakin"} • ${profile?.city ?: settings.selectedCity}, ${profile?.neighborhood ?: settings.selectedNeighborhood}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = role.label(settings.language),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = "${strings.trustScoreLabel}: ${profile?.trustScore ?: 100}",
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
            Text(
              text = "${strings.verificationLabel}: ${verified.label(settings.language)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.tertiary,
            )
          }
        }
      }
    }

    item {
      ProfileMenuRow(
        icon = Icons.Filled.Edit,
        title = strings.profileEdit,
        subtitle = profile?.displayName ?: "",
        onClick = { showEditProfile = true },
        testTag = "profile_edit_btn",
      )
    }
    item {
      ProfileMenuRow(
        icon = Icons.Filled.LocationOn,
        title = strings.locationSelect,
        subtitle = "${settings.selectedCity} • ${settings.selectedDistrict} • ${settings.selectedNeighborhood}",
        onClick = { showLocationPicker = true },
        testTag = "profile_location_btn",
      )
    }
    item {
      ProfileMenuRow(
        icon = Icons.Filled.Security,
        title = strings.securitySettings,
        subtitle = privateInfo?.email ?: "PII isolated • Zero-Trust",
        onClick = { showSecuritySheet = true },
        testTag = "profile_security_btn",
      )
    }
    item {
      ProfileMenuRow(
        icon = Icons.Filled.Language,
        title = strings.languageAndTheme,
        subtitle = "${settings.language.nativeLabel} • ${settings.themeMode.name}",
        onClick = { showLangThemeSheet = true },
        testTag = "profile_lang_theme_btn",
      )
    }
    item {
      ProfileMenuRow(
        icon = Icons.AutoMirrored.Filled.Help,
        title = strings.helpAndSupport,
        subtitle = "Qaydalar, məxfilik və etirazlar",
        onClick = { showHelpDialog = true },
        testTag = "profile_help_btn",
      )
    }

    item {
      Spacer(Modifier.height(8.dp))
      OutlinedButton(
        onClick = {
          signOut(credentialManager = credentialManager, scope = scope)
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_btn"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(strings.signOutLabel)
      }
    }

    item {
      TextButton(
        onClick = { showDeleteConfirm = true },
        colors = ButtonDefaults.textButtonColors(contentColor = StatusCritical),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Filled.DeleteForever, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("Hesab məlumatlarını sil")
      }
    }

    item { Spacer(Modifier.height(72.dp)) }
  }

  if (showEditProfile) {
    var displayName by remember { mutableStateOf(profile?.displayName ?: "Sakin") }
    var username by remember { mutableStateOf(profile?.username ?: "sakin") }
    var phone by remember { mutableStateOf(privateInfo?.phone ?: "") }
    var street by remember { mutableStateOf(privateInfo?.streetAddress ?: "") }

    AlertDialog(
      onDismissRequest = { showEditProfile = false },
      title = { Text(strings.profileEdit) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Ad və soyad") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("İstifadəçi adı") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Telefon (yalnız sizin üçün gizli saxlanılır)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = street,
            onValueChange = { street = it },
            label = { Text(strings.streetLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveProfile(
              displayName,
              username,
              profile?.city ?: settings.selectedCity,
              profile?.district ?: settings.selectedDistrict,
              profile?.settlement ?: "",
              profile?.neighborhood ?: settings.selectedNeighborhood,
              settings.language,
              settings.themeMode,
            ) {}
            onSavePrivateInfo(
              phone.ifBlank { null },
              street.ifBlank { null },
              privateInfo?.locationPrecision ?: "APPROXIMATE",
            ) {}
            showEditProfile = false
          }
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditProfile = false }) { Text(strings.cancelLabel) }
      },
    )
  }

  if (showLocationPicker) {
    var selectedNode by remember {
      mutableStateOf(
        AzerbaijanGeography.neighborhoods.firstOrNull {
          it.city == settings.selectedCity && it.neighborhood == settings.selectedNeighborhood
        } ?: AzerbaijanGeography.defaultNode()
      )
    }
    AlertDialog(
      onDismissRequest = { showLocationPicker = false },
      title = { Text(strings.locationSelect) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AzerbaijanGeography.neighborhoods.forEach { node ->
            FilterChip(
              selected = node == selectedNode,
              onClick = { selectedNode = node },
              label = { Text("${node.city} • ${node.district} • ${node.neighborhood}") },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSetTerritory(selectedNode.city, selectedNode.district, selectedNode.neighborhood)
            onSaveProfile(
              profile?.displayName ?: "Sakin",
              profile?.username ?: "sakin",
              selectedNode.city,
              selectedNode.district,
              selectedNode.settlement,
              selectedNode.neighborhood,
              settings.language,
              settings.themeMode,
            ) {}
            showLocationPicker = false
          }
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLocationPicker = false }) { Text(strings.cancelLabel) }
      },
    )
  }

  if (showSecuritySheet) {
    var precision by remember { mutableStateOf(privateInfo?.locationPrecision ?: "APPROXIMATE") }
    AlertDialog(
      onDismissRequest = { showSecuritySheet = false },
      title = { Text(strings.securitySettings) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Şəxsi məlumatlar (e-mail, telefon, ünvan) ayrı məxfilik kolleksiyasında qorunur.", style = MaterialTheme.typography.bodySmall)
          }
          Text("Məkan məxfiliyi:", style = MaterialTheme.typography.titleSmall)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = precision == "APPROXIMATE",
              onClick = { precision = "APPROXIMATE" },
              label = { Text("Təxmini (~450m)") },
            )
            FilterChip(
              selected = precision == "EXACT",
              onClick = { precision = "EXACT" },
              label = { Text("Dəqiq GPS") },
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSavePrivateInfo(privateInfo?.phone, privateInfo?.streetAddress, precision) {}
            showSecuritySheet = false
          }
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSecuritySheet = false }) { Text(strings.cancelLabel) }
      },
    )
  }

  if (showLangThemeSheet) {
    AlertDialog(
      onDismissRequest = { showLangThemeSheet = false },
      title = { Text(strings.languageAndTheme) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          LanguageSelectorRow(
            currentLanguage = settings.language,
            onSelectLanguage = onSetLanguage,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = settings.themeMode == ThemeModePreference.SYSTEM,
                onClick = { onSetThemeMode(ThemeModePreference.SYSTEM) },
                label = { Text(strings.themeSystem) },
              )
            }
            item {
              FilterChip(
                selected = settings.themeMode == ThemeModePreference.LIGHT,
                onClick = { onSetThemeMode(ThemeModePreference.LIGHT) },
                label = { Text(strings.themeLight) },
              )
            }
            item {
              FilterChip(
                selected = settings.themeMode == ThemeModePreference.DARK,
                onClick = { onSetThemeMode(ThemeModePreference.DARK) },
                label = { Text(strings.themeDark) },
              )
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = { showLangThemeSheet = false }) { Text(strings.closeLabel) }
      },
    )
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = { Text(strings.helpAndSupport) },
      text = {
        Text(
          "Mənim Məhəlləm icma qaydaları:\n• Hörmətli və konstruktiv ünsiyyət\n• Saxta müraciətlər etibar balını azaldır\n• Anonim müraciətlərdə kimlik sakinlərə gizli saxlanılır\n• Fövqəladə hallarda 112 / 102 / 103 / 104 xidmətlərinə zəng edin.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(onClick = { showHelpDialog = false }) { Text(strings.closeLabel) }
      },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Hesab məlumatlarını sil") },
      text = { Text("Profil və gizli əlaqə məlumatlarınız Firestore bazasından silinəcək və hesabdan çıxış ediləcək.") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDeleteAccountData()
            signOut(credentialManager = credentialManager, scope = scope)
          },
          colors = ButtonDefaults.buttonColors(containerColor = StatusCritical),
        ) {
          Text(strings.deleteLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancelLabel) }
      },
    )
  }
}

@Composable
private fun ProfileMenuRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag(testTag),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (subtitle.isNotBlank()) {
          Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}
