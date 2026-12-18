package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.UserSettingsSnapshot
import com.example.data.model.ChatChannel
import com.example.data.model.ChatMessage
import com.example.ui.components.EmptyCivicIllustrationCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.formatTimestampShort
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.Flow

@Composable
fun MessagesScreen(
  channelsState: UiState<List<ChatChannel>>,
  settings: UserSettingsSnapshot,
  onOpenChannel: (ChatChannel) -> Unit,
  onCreateChannel: (String, String, Boolean, String, String, (Result<String>) -> Unit) -> Unit,
) {
  val strings = LocalAppStrings.current
  var showCreateDialog by remember { mutableStateOf(false) }
  var filterType by remember { mutableStateOf<String?>(null) }

  Column(modifier = Modifier.fillMaxSize().testTag("messages_screen")) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.messagesChannelsTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        Button(onClick = { showCreateDialog = true }) {
          Icon(Icons.Filled.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.newChannelLabel)
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = filterType == null,
            onClick = { filterType = null },
            label = { Text(strings.filterAll) },
          )
        }
        listOf("NEIGHBORHOOD", "TERRITORY", "GROUP", "DIRECT", "AGENCY").forEach { type ->
          item {
            FilterChip(
              selected = filterType == type,
              onClick = { filterType = if (filterType == type) null else type },
              label = { Text(type) },
            )
          }
        }
      }
    }

    when (channelsState) {
      is UiState.Loading -> {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(Modifier.padding(16.dp)) { ErrorStateCard(channelsState.message) }
      }
      is UiState.Success -> {
        val list = channelsState.data.filter { filterType == null || it.channelType == filterType }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (list.isEmpty()) {
            item {
              EmptyCivicIllustrationCard(
                title = strings.emptyMessagesTip,
                actionLabel = strings.newChannelLabel,
                onAction = { showCreateDialog = true },
              )
            }
          } else {
            items(list, key = { it.id }) { channel ->
              Card(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onOpenChannel(channel) }
                    .testTag("channel_card_${channel.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector =
                      if (channel.visibility == "PRIVATE") Icons.Filled.Lock else Icons.Filled.Forum,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                  )
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        channel.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        channel.channelType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                    Text(
                      channel.lastMessageText,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
          item { Spacer(Modifier.height(72.dp)) }
        }
      }
    }
  }

  if (showCreateDialog) {
    var title by remember { mutableStateOf("") }
    var channelType by remember { mutableStateOf("GROUP") }
    var isPrivate by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text(strings.newChannelLabel) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(strings.reportTitleLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("NEIGHBORHOOD", "TERRITORY", "GROUP", "DIRECT", "AGENCY")) { t ->
              FilterChip(
                selected = channelType == t,
                onClick = {
                  channelType = t
                  isPrivate = t == "DIRECT"
                },
                label = { Text(t) },
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                if (isPrivate) Icons.Filled.Lock else Icons.Filled.Public,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(if (isPrivate) "Şəxsi / Məhdud" else "İcma üçün açıq")
            }
            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isNotBlank()) {
              onCreateChannel(
                title,
                channelType,
                isPrivate,
                settings.selectedCity,
                settings.selectedNeighborhood,
              ) { res ->
                if (res.isSuccess) showCreateDialog = false
              }
            }
          }
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancelLabel) }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
  channel: ChatChannel,
  currentUserId: String,
  messagesFlow: Flow<List<ChatMessage>>,
  onSendMessage: (String, String?, (Result<Unit>) -> Unit) -> Unit,
  onEditMessage: (String, String) -> Unit,
  onDeleteMessage: (String) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
  var draftText by remember { mutableStateOf("") }
  var replyQuote by remember { mutableStateOf<String?>(null) }
  var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var showSearch by remember { mutableStateOf(false) }

  val filtered =
    remember(messages, searchQuery) {
      if (searchQuery.isBlank()) messages
      else messages.filter { it.text.contains(searchQuery, true) || it.senderName.contains(searchQuery, true) }
    }

  Column(modifier = Modifier.fillMaxSize().testTag("chat_thread_screen")) {
    TopAppBar(
      title = {
        Column {
          Text(channel.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(
            "${channel.city} • ${channel.neighborhood}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeLabel)
        }
      },
      actions = {
        IconButton(onClick = { showSearch = !showSearch }) {
          Icon(Icons.Filled.Search, contentDescription = strings.navSearch)
        }
      },
    )

    if (showSearch) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text(strings.searchPlaceholder) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      )
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(filtered, key = { it.id }) { msg ->
        val mine = msg.senderId == currentUserId
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        ) {
          Surface(
            color =
              if (mine) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                msg.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              if (!msg.replyToText.isNullOrBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    "↩ ${msg.replyToText}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(6.dp),
                  )
                }
              }
              Text(msg.text, style = MaterialTheme.typography.bodyMedium)
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = formatTimestampShort(msg.createdAt?.seconds) + if (msg.edited) " • redaktə" else "",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = { replyQuote = msg.text.take(80) }) {
                  Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = strings.replyLabel, modifier = Modifier.size(16.dp))
                }
                if (mine) {
                  IconButton(
                    onClick = {
                      editingMessage = msg
                      draftText = msg.text
                    }
                  ) {
                    Icon(Icons.Filled.Edit, contentDescription = strings.editLabel, modifier = Modifier.size(16.dp))
                  }
                  IconButton(onClick = { onDeleteMessage(msg.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = strings.deleteLabel, modifier = Modifier.size(16.dp))
                  }
                }
              }
            }
          }
        }
      }
    }

    if (replyQuote != null || editingMessage != null) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text =
              if (editingMessage != null) "${strings.editLabel}: ${editingMessage!!.text}"
              else "${strings.replyLabel}: $replyQuote",
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = {
              replyQuote = null
              editingMessage = null
            }
          ) {
            Icon(Icons.Filled.Close, contentDescription = strings.cancelLabel, modifier = Modifier.size(16.dp))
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
        value = draftText,
        onValueChange = { draftText = it },
        placeholder = { Text(strings.writeMessageHint) },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("chat_message_input"),
      )
      IconButton(
        onClick = {
          if (draftText.isNotBlank()) {
            val editing = editingMessage
            if (editing != null) {
              onEditMessage(editing.id, draftText)
              editingMessage = null
              draftText = ""
            } else {
              onSendMessage(draftText, replyQuote) { res ->
                if (res.isSuccess) {
                  draftText = ""
                  replyQuote = null
                }
              }
            }
          }
        },
        modifier = Modifier.testTag("chat_send_btn"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendLabel)
      }
    }
  }
}
