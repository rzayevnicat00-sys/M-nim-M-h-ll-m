package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.UserSettingsSnapshot
import com.example.data.model.CommunityPost
import com.example.data.model.CommunityScope
import com.example.data.model.PostComment
import com.example.data.model.PostType
import com.example.ui.components.EmptyCivicIllustrationCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.formatTimestampShort
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.Flow

@Composable
fun CommunityScreen(
  postsState: UiState<List<CommunityPost>>,
  settings: UserSettingsSnapshot,
  initialTypeFilter: PostType? = null,
  onLikePost: (String) -> Unit,
  onVotePoll: (String, Boolean) -> Unit,
  onOpenPost: (String) -> Unit,
  onCreatePost: (
    title: String,
    body: String,
    type: PostType,
    scope: CommunityScope,
    city: String,
    district: String,
    neighborhood: String,
    photoUri: String?,
    lostFoundKind: String?,
    eventDateText: String?,
    pollOptionA: String?,
    pollOptionB: String?,
    onResult: (Result<Unit>) -> Unit,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  var selectedScope by remember { mutableStateOf(CommunityScope.NEIGHBORHOOD) }
  var selectedType by remember(initialTypeFilter) { mutableStateOf(initialTypeFilter) }
  var showCreateDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize().testTag("community_screen")) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.navCommunity, style = MaterialTheme.typography.titleLarge)
        Button(
          onClick = { showCreateDialog = true },
          modifier = Modifier.testTag("create_post_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.communityPostCreate)
        }
      }

      // 5-tier Community Scope Selector
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CommunityScope.entries) { scopeItem ->
          FilterChip(
            selected = selectedScope == scopeItem,
            onClick = { selectedScope = scopeItem },
            label = { Text(scopeItem.label(settings.language)) },
          )
        }
      }

      // Post Type Filters
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedType == null,
            onClick = { selectedType = null },
            label = { Text(strings.filterAll) },
          )
        }
        items(PostType.entries) { pType ->
          FilterChip(
            selected = selectedType == pType,
            onClick = { selectedType = if (selectedType == pType) null else pType },
            label = { Text(pType.label(settings.language)) },
          )
        }
      }
    }

    when (postsState) {
      is UiState.Loading -> {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(Modifier.padding(16.dp)) { ErrorStateCard(postsState.message) }
      }
      is UiState.Success -> {
        val filtered =
          postsState.data.filter { post ->
            val typeMatch = selectedType == null || post.type == selectedType!!.name
            val scopeMatch =
              when (selectedScope) {
                CommunityScope.COUNTRY -> true
                CommunityScope.CITY -> post.city == settings.selectedCity || post.scope == CommunityScope.COUNTRY.name
                CommunityScope.DISTRICT -> post.district == settings.selectedDistrict || post.scope in listOf("CITY", "COUNTRY")
                CommunityScope.SETTLEMENT, CommunityScope.NEIGHBORHOOD ->
                  post.neighborhood == settings.selectedNeighborhood ||
                    post.city == settings.selectedCity
              }
            typeMatch && scopeMatch
          }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (filtered.isEmpty()) {
            item {
              EmptyCivicIllustrationCard(
                title = strings.emptyPostsTip,
                actionLabel = strings.communityPostCreate,
                onAction = { showCreateDialog = true },
              )
            }
          } else {
            items(filtered, key = { it.id }) { post ->
              CommunityPostCard(
                post = post,
                language = settings.language,
                onClick = { onOpenPost(post.id) },
                onLike = { onLikePost(post.id) },
                onVotePoll = { optA -> onVotePoll(post.id, optA) },
                onShare = {
                  val intent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, "${post.title}\n\n${post.body}\n(${post.city}, ${post.neighborhood})")
                    }
                  context.startActivity(Intent.createChooser(intent, strings.appName))
                },
              )
            }
          }
          item { Spacer(Modifier.height(72.dp)) }
        }
      }
    }
  }

  if (showCreateDialog) {
    CreatePostDialog(
      settings = settings,
      onDismiss = { showCreateDialog = false },
      onCreate = { title, body, type, scope, photoUri, lostFoundKind, eventDate, optA, optB ->
        onCreatePost(
          title,
          body,
          type,
          scope,
          settings.selectedCity,
          settings.selectedDistrict,
          settings.selectedNeighborhood,
          photoUri,
          lostFoundKind,
          eventDate,
          optA,
          optB,
        ) { res ->
          if (res.isSuccess) showCreateDialog = false
        }
      },
    )
  }
}

@Composable
fun CommunityPostCard(
  post: CommunityPost,
  language: AppLanguage,
  onClick: () -> Unit,
  onLike: () -> Unit,
  onVotePoll: (Boolean) -> Unit,
  onShare: () -> Unit,
) {
  val pType = PostType.safe(post.type)
  val pScope = CommunityScope.safe(post.scope)
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("post_card_${post.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(post.authorName, style = MaterialTheme.typography.titleSmall)
          Text(
            "${post.city} • ${post.neighborhood} • ${pScope.label(language)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(
            text =
              if (post.lostFoundKind != null) "${pType.label(language)} (${post.lostFoundKind})"
              else pType.label(language),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      Text(post.body, style = MaterialTheme.typography.bodyMedium)

      if (!post.eventDateText.isNullOrBlank()) {
        Text(
          text = "Tarix: ${post.eventDateText}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      if (!post.photoUri.isNullOrBlank()) {
        AsyncImage(
          model = post.photoUri,
          contentDescription = post.title,
          modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
          contentScale = ContentScale.Crop,
        )
      }

      if (!post.pollOptionA.isNullOrBlank() && !post.pollOptionB.isNullOrBlank()) {
        val total = (post.pollVotesA + post.pollVotesB).coerceAtLeast(1L).toFloat()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(onClick = { onVotePoll(true) }, modifier = Modifier.fillMaxWidth()) {
            Text("${post.pollOptionA} (${post.pollVotesA})")
          }
          LinearProgressIndicator(
            progress = { post.pollVotesA / total },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
          )
          OutlinedButton(onClick = { onVotePoll(false) }, modifier = Modifier.fillMaxWidth()) {
            Text("${post.pollOptionB} (${post.pollVotesB})")
          }
          LinearProgressIndicator(
            progress = { post.pollVotesB / total },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(onClick = onLike) {
            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("${post.likesCount}")
          }
          TextButton(onClick = onClick) {
            Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("${post.commentsCount}")
          }
        }
        IconButton(onClick = onShare) {
          Icon(Icons.Filled.Share, contentDescription = "Share")
        }
      }
    }
  }
}

@Composable
private fun CreatePostDialog(
  settings: UserSettingsSnapshot,
  onDismiss: () -> Unit,
  onCreate: (
    title: String,
    body: String,
    type: PostType,
    scope: CommunityScope,
    photoUri: String?,
    lostFoundKind: String?,
    eventDate: String?,
    optA: String?,
    optB: String?,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }
  var postType by remember { mutableStateOf(PostType.TEXT) }
  var scope by remember { mutableStateOf(CommunityScope.NEIGHBORHOOD) }
  var lostFoundKind by remember { mutableStateOf("LOST") }
  var eventDate by remember { mutableStateOf("") }
  var optA by remember { mutableStateOf("") }
  var optB by remember { mutableStateOf("") }
  var photoUri by remember { mutableStateOf<Uri?>(null) }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) photoUri = uri
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.communityPostCreate) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(PostType.entries) { t ->
            FilterChip(
              selected = postType == t,
              onClick = { postType = t },
              label = { Text(t.label(settings.language)) },
            )
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(CommunityScope.entries) { s ->
            FilterChip(
              selected = scope == s,
              onClick = { scope = s },
              label = { Text(s.label(settings.language)) },
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(strings.reportTitleLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text(strings.reportDescLabel) },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        if (postType == PostType.LOST_FOUND) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = lostFoundKind == "LOST",
              onClick = { lostFoundKind = "LOST" },
              label = { Text("İtmiş") },
            )
            FilterChip(
              selected = lostFoundKind == "FOUND",
              onClick = { lostFoundKind = "FOUND" },
              label = { Text("Tapılmış") },
            )
          }
        }
        if (postType == PostType.EVENT) {
          OutlinedTextField(
            value = eventDate,
            onValueChange = { eventDate = it },
            label = { Text("Tarix / Saat") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (postType == PostType.POLL) {
          OutlinedTextField(
            value = optA,
            onValueChange = { optA = it },
            label = { Text(strings.voteOptionA) },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = optB,
            onValueChange = { optB = it },
            label = { Text(strings.voteOptionB) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedButton(
          onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.reportAttachPhoto)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.trim().length >= 2 && body.trim().length >= 2) {
            onCreate(
              title,
              body,
              postType,
              scope,
              photoUri?.toString(),
              if (postType == PostType.LOST_FOUND) lostFoundKind else null,
              if (postType == PostType.EVENT) eventDate else null,
              if (postType == PostType.POLL) optA else null,
              if (postType == PostType.POLL) optB else null,
            )
          }
        }
      ) {
        Text(strings.sendLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
  post: CommunityPost?,
  language: AppLanguage,
  commentsFlow: Flow<List<PostComment>>,
  onLike: (String) -> Unit,
  onVotePoll: (String, Boolean) -> Unit,
  onAddComment: (String, String, (Result<Unit>) -> Unit) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
  var commentText by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize().testTag("post_detail_screen")) {
    TopAppBar(
      title = { Text(strings.navCommunity) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeLabel)
        }
      },
    )

    if (post == null) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(strings.emptyPostsTip)
      }
      return
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        CommunityPostCard(
          post = post,
          language = language,
          onClick = {},
          onLike = { onLike(post.id) },
          onVotePoll = { onVotePoll(post.id, it) },
          onShare = {},
        )
      }

      item {
        Text(strings.commentsTitle, style = MaterialTheme.typography.titleMedium)
      }

      items(comments, key = { it.id }) { comment ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(comment.authorName, style = MaterialTheme.typography.labelLarge)
              Text(
                formatTimestampShort(comment.createdAt?.seconds),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(comment.text, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = commentText,
        onValueChange = { commentText = it },
        placeholder = { Text(strings.writeCommentHint) },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = {
          if (commentText.isNotBlank()) {
            onAddComment(post.id, commentText) { res ->
              if (res.isSuccess) commentText = ""
            }
          }
        }
      ) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendLabel)
      }
    }
  }
}
