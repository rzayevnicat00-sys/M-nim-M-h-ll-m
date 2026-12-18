package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.geo.AutoRouter
import com.example.core.geo.AzerbaijanGeography
import com.example.data.local.CachedReportEntity
import com.example.data.local.DraftReportEntity
import com.example.data.local.OfflineDao
import com.example.data.local.PendingActionEntity
import com.example.data.model.AuditLogEntry
import com.example.data.model.ChatChannel
import com.example.data.model.ChatMessage
import com.example.data.model.CivicReport
import com.example.data.model.CommunityPost
import com.example.data.model.CommunityScope
import com.example.data.model.OfficialAgency
import com.example.data.model.PostComment
import com.example.data.model.PostType
import com.example.data.model.PrivateUserInfo
import com.example.data.model.ReportCategory
import com.example.data.model.ReportHistoryItem
import com.example.data.model.ReportStatus
import com.example.data.model.ReportUrgency
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NeighborhoodRepository(
  private val db: FirebaseFirestore,
  private val offlineDao: OfflineDao,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context, offlineDao: OfflineDao) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    offlineDao,
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun <T> wrapListError(
    upstream: Flow<T>,
    uid: String,
    path: String,
  ): Flow<T> =
    upstream.catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val exceptionToLog = firestoreError ?: (error as? Exception)
      if (exceptionToLog != null && auth.currentUser?.uid == uid) {
        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
      }
      throw error
    }

  suspend fun ensureUserInitialized(
    city: String,
    district: String,
    settlement: String,
    neighborhood: String,
    languageCode: String,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    val userPath = "users/$uid"
    return try {
      val user = auth.currentUser!!
      val userRef = db.collection("users").document(uid)
      val snap = userRef.get().await()
      if (!snap.exists()) {
        val display = (user.displayName ?: "Sakin").ifBlank { "Sakin" }.take(80)
        val rawUsername =
          (user.email?.substringBefore("@") ?: "sakin_${uid.take(6)}")
            .replace(Regex("[^a-zA-Z0-9_]"), "_")
            .take(36)
            .let { if (it.length < 2) "sakin_${uid.take(6)}" else it }
        val profile =
          UserProfile(
            userId = uid,
            displayName = display,
            username = rawUsername,
            avatarUrl = user.photoUrl?.toString(),
            city = city,
            district = district,
            settlement = settlement,
            neighborhood = neighborhood,
            preferredLanguage = languageCode,
          )
        userRef.set(profile.toCreateMap()).await()

        val privateRef = userRef.collection("private").document("info")
        val pii =
          PrivateUserInfo(
            userId = uid,
            email = user.email,
            phone = user.phoneNumber,
          )
        privateRef.set(pii.toCreateMap()).await()

        // Create welcome in-app notification
        val welcomeNotif =
          UserNotification(
            userId = uid,
            title = "Mənim Məhəlləm",
            body = "$neighborhood ($city) icmasına xoş gəldiniz!",
            category = "OFFICIAL",
            channel = "IN_APP",
            read = false,
          )
        userRef.collection("notifications").document().set(welcomeNotif.toCreateMap()).await()

        // Ensure neighborhood public chat channel exists
        val channelId = "ch_${city}_${neighborhood}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)
        val channelRef = db.collection("channels").document(channelId)
        val channelSnap = channelRef.get().await()
        if (!channelSnap.exists()) {
          val ch =
            ChatChannel(
              title = "$neighborhood — Məhəllə Çatı",
              channelType = "NEIGHBORHOOD",
              visibility = "PUBLIC",
              city = city,
              neighborhood = neighborhood,
              createdBy = uid,
              memberUids = listOf(uid),
              lastMessageText = "$neighborhood sakinləri üçün rəsmi məhəllə çatı açıldı.",
            )
          channelRef.set(ch.toCreateMap()).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, userPath)
      Result.failure(e)
    }
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    val path = "users/$userId"
    emitAll(
      wrapListError(
        db.collection("users").document(userId).snapshots().map {
          it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
        uid,
        path,
      )
    )
  }

  fun observePrivateInfo(userId: String): Flow<PrivateUserInfo?> = flow {
    val uid = requireUserId()
    val path = "users/$userId/private/info"
    emitAll(
      wrapListError(
        db.collection("users").document(userId).collection("private").document("info").snapshots()
          .map {
            it.toObject(
              PrivateUserInfo::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          },
        uid,
        path,
      )
    )
  }

  fun observePublicReports(): Flow<List<CivicReport>> = flow {
    val uid = requireUserId()
    val path = "reports"
    emitAll(
      wrapListError(
        db.collection("reports")
          .whereEqualTo("visibility", "PUBLIC")
          .snapshots()
          .map { snapshot ->
            val list =
              snapshot
                .toObjects(
                  CivicReport::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            offlineDao.cacheReports(
              list.map {
                CachedReportEntity(
                  id = it.id,
                  title = it.title,
                  category = it.category,
                  urgency = it.urgency,
                  status = it.status,
                  city = it.city,
                  district = it.district,
                  neighborhood = it.neighborhood,
                  assignedAgencyName = it.assignedAgencyName,
                  latitude = it.latitude,
                  longitude = it.longitude,
                  upvotesCount = it.upvotesCount,
                  updatedAtMillis = (it.updatedAt?.seconds ?: 0L) * 1000L,
                )
              }
            )
            list
          },
        uid,
        path,
      )
    )
  }

  fun observeMyReports(userId: String): Flow<List<CivicReport>> = flow {
    val uid = requireUserId()
    val path = "reports"
    emitAll(
      wrapListError(
        db.collection("reports")
          .whereEqualTo("userId", userId)
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                CivicReport::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedByDescending { it.createdAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observeReportHistory(reportId: String): Flow<List<ReportHistoryItem>> = flow {
    val uid = requireUserId()
    val path = "reports/$reportId/history"
    emitAll(
      wrapListError(
        db.collection("reports")
          .document(reportId)
          .collection("history")
          .whereEqualTo("visibility", "PUBLIC")
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                ReportHistoryItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedByDescending { it.createdAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observePublicPosts(): Flow<List<CommunityPost>> = flow {
    val uid = requireUserId()
    val path = "posts"
    emitAll(
      wrapListError(
        db.collection("posts")
          .whereEqualTo("visibility", "PUBLIC")
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                CommunityPost::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedByDescending { it.createdAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observePostComments(postId: String): Flow<List<PostComment>> = flow {
    val uid = requireUserId()
    val path = "posts/$postId/comments"
    emitAll(
      wrapListError(
        db.collection("posts")
          .document(postId)
          .collection("comments")
          .whereEqualTo("visibility", "PUBLIC")
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                PostComment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedBy { it.createdAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observePublicChannels(): Flow<List<ChatChannel>> = flow {
    val uid = requireUserId()
    val path = "channels"
    emitAll(
      wrapListError(
        db.collection("channels")
          .whereEqualTo("visibility", "PUBLIC")
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                ChatChannel::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedByDescending { it.updatedAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observePrivateChannels(userId: String): Flow<List<ChatChannel>> = flow {
    val uid = requireUserId()
    val path = "channels"
    emitAll(
      wrapListError(
        db.collection("channels")
          .whereArrayContains("memberUids", userId)
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                ChatChannel::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedByDescending { it.updatedAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observeChannelMessages(
    channelId: String,
    isPrivate: Boolean,
    userId: String,
  ): Flow<List<ChatMessage>> = flow {
    val uid = requireUserId()
    val path = "channels/$channelId/messages"
    val query =
      if (isPrivate) {
        db.collection("channels")
          .document(channelId)
          .collection("messages")
          .whereArrayContains("memberUids", userId)
      } else {
        db.collection("channels")
          .document(channelId)
          .collection("messages")
          .whereEqualTo("visibility", "PUBLIC")
      }
    emitAll(
      wrapListError(
        query.snapshots().map { snapshot ->
          snapshot
            .toObjects(
              ChatMessage::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedBy { it.createdAt?.seconds ?: 0L }
        },
        uid,
        path,
      )
    )
  }

  fun observeNotifications(userId: String): Flow<List<UserNotification>> = flow {
    val uid = requireUserId()
    val path = "users/$userId/notifications"
    emitAll(
      wrapListError(
        db.collection("users")
          .document(userId)
          .collection("notifications")
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                UserNotification::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedByDescending { it.createdAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observeOfficialAgencies(): Flow<List<OfficialAgency>> = flow {
    val uid = requireUserId()
    val path = "agencies"
    emitAll(
      wrapListError(
        db.collection("agencies")
          .whereEqualTo("visibility", "PUBLIC")
          .snapshots()
          .map { snapshot ->
            snapshot.toObjects(
              OfficialAgency::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          },
        uid,
        path,
      )
    )
  }

  fun observeAuditLogs(userId: String): Flow<List<AuditLogEntry>> = flow {
    val uid = requireUserId()
    val path = "audit_logs"
    emitAll(
      wrapListError(
        db.collection("audit_logs")
          .whereEqualTo("userId", userId)
          .snapshots()
          .map { snapshot ->
            snapshot
              .toObjects(
                AuditLogEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .sortedByDescending { it.createdAt?.seconds ?: 0L }
          },
        uid,
        path,
      )
    )
  }

  fun observeOfflineDrafts(userId: String): Flow<List<DraftReportEntity>> =
    offlineDao.observeDrafts(userId)

  fun observeCachedReports(): Flow<List<CachedReportEntity>> = offlineDao.observeCachedReports()

  fun observePendingActions(userId: String): Flow<List<PendingActionEntity>> =
    offlineDao.observePendingActions(userId)

  suspend fun createReport(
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
    authorName: String,
  ): Result<String> {
    var docPath = "reports"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim()
      val cleanDesc = description.trim()
      require(cleanTitle.length in 3..120) { "Title must be 3..120 chars" }
      require(cleanDesc.length in 5..2000) { "Description must be 5..2000 chars" }

      val (safeLat, safeLon) =
        AzerbaijanGeography.applyPrivacyPrecision(latitude, longitude, approximateLocation)
      val routing = AutoRouter.route(category, city, district, urgency)
      val docRef = db.collection("reports").document()
      docPath = docRef.path

      val report =
        CivicReport(
          userId = uid,
          authorDisplayName = if (anonymous) "Anonim Sakin" else authorName.ifBlank { "Sakin" },
          anonymous = anonymous,
          visibility = "PUBLIC",
          title = cleanTitle,
          description = cleanDesc,
          category = category.name,
          urgency = urgency.name,
          status = ReportStatus.ROUTED.name,
          city = city,
          district = district,
          settlement = settlement.ifBlank { null },
          neighborhood = neighborhood,
          streetAddress = streetAddress.trim().ifBlank { null },
          latitude = safeLat,
          longitude = safeLon,
          approximateLocation = approximateLocation,
          assignedAgencyId = routing.agencyId,
          assignedAgencyName = routing.agencyName,
          photoUri = photoUri?.take(500),
        )
      docRef.set(report.toCreateMap()).await()

      val history =
        ReportHistoryItem(
          reportId = docRef.id,
          userId = uid,
          actorName = if (anonymous) "Anonim Sakin" else authorName.ifBlank { "Sakin" },
          visibility = "PUBLIC",
          fromStatus = ReportStatus.NEW.name,
          toStatus = ReportStatus.ROUTED.name,
          note = "${routing.agencyName} • ${routing.priorityNote}",
        )
      docRef.collection("history").document().set(history.toCreateMap()).await()

      val notif =
        UserNotification(
          userId = uid,
          title = cleanTitle,
          body = "${routing.agencyName} ünvanına yönləndirildi.",
          category = "REPORT_STATUS",
          channel = "IN_APP",
          read = false,
          targetRoute = "report/${docRef.id}",
        )
      db.collection("users").document(uid).collection("notifications").document()
        .set(notif.toCreateMap()).await()

      writeAuditLog(uid, authorName, "CREATE_REPORT", docPath, "Category=${category.name}")
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveDraftOffline(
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
    pendingSync: Boolean,
  ): Result<Long> =
    try {
      val uid = requireUserId()
      val id =
        offlineDao.upsertDraft(
          DraftReportEntity(
            userId = uid,
            title = title.trim(),
            description = description.trim(),
            category = category.name,
            urgency = urgency.name,
            city = city,
            district = district,
            settlement = settlement,
            neighborhood = neighborhood,
            streetAddress = streetAddress.trim(),
            latitude = latitude,
            longitude = longitude,
            approximateLocation = approximateLocation,
            anonymous = anonymous,
            photoUri = photoUri,
            pendingSync = pendingSync,
            lastSyncError = null,
            createdAtMillis = System.currentTimeMillis(),
          )
        )
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }

  suspend fun deleteDraft(localId: Long) {
    offlineDao.deleteDraft(localId)
  }

  suspend fun syncPendingQueue(authorName: String): Result<Int> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    var synced = 0
    val pendingDrafts = offlineDao.getPendingSyncDrafts(uid)
    for (draft in pendingDrafts) {
      val res =
        createReport(
          title = draft.title,
          description = draft.description,
          category = ReportCategory.safe(draft.category),
          urgency = ReportUrgency.safe(draft.urgency),
          city = draft.city,
          district = draft.district,
          settlement = draft.settlement,
          neighborhood = draft.neighborhood,
          streetAddress = draft.streetAddress,
          latitude = draft.latitude,
          longitude = draft.longitude,
          approximateLocation = draft.approximateLocation,
          anonymous = draft.anonymous,
          photoUri = draft.photoUri,
          authorName = authorName,
        )
      if (res.isSuccess) {
        offlineDao.deleteDraft(draft.localId)
        synced++
      } else {
        offlineDao.setDraftSyncError(draft.localId, res.exceptionOrNull()?.localizedMessage)
      }
    }

    val pendingActions = offlineDao.getPendingActions(uid)
    for (action in pendingActions) {
      val res =
        when (action.actionType) {
          "UPVOTE_REPORT" -> upvoteReport(action.targetId)
          "CONFIRM_RESOLUTION" -> confirmReportResolution(action.targetId, true)
          else -> Result.success(Unit)
        }
      if (res.isSuccess) {
        offlineDao.deletePendingAction(action.actionId)
        synced++
      }
    }
    return Result.success(synced)
  }

  suspend fun queueOfflineAction(actionType: String, targetId: String, payloadText: String = "") {
    val uid = auth.currentUser?.uid ?: return
    offlineDao.insertPendingAction(
      PendingActionEntity(
        userId = uid,
        actionType = actionType,
        targetId = targetId,
        payloadText = payloadText,
        createdAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun upvoteReport(reportId: String): Result<Unit> {
    val path = "reports/$reportId"
    return try {
      requireUserId()
      db.collection("reports")
        .document(reportId)
        .update(
          mapOf(
            "upvotesCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun confirmReportResolution(reportId: String, confirmed: Boolean): Result<Unit> {
    val path = "reports/$reportId"
    return try {
      val uid = requireUserId()
      val newStatus =
        if (confirmed) ReportStatus.RESOLVED.name else ReportStatus.INVESTIGATING.name
      db.collection("reports")
        .document(reportId)
        .update(
          mapOf(
            "resolutionConfirmedByAuthor" to confirmed,
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      val history =
        ReportHistoryItem(
          reportId = reportId,
          userId = uid,
          actorName = auth.currentUser?.displayName ?: "Sakin",
          visibility = "PUBLIC",
          fromStatus = ReportStatus.RESOLVED.name,
          toStatus = newStatus,
          note =
            if (confirmed) "Sakin həlli təsdiqlədi."
            else "Sakin yenidən baxılması üçün müraciət etdi.",
        )
      db.collection("reports").document(reportId).collection("history").document()
        .set(history.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateReportStatus(
    reportId: String,
    fromStatus: String,
    toStatus: ReportStatus,
    note: String,
  ): Result<Unit> {
    val path = "reports/$reportId"
    return try {
      val uid = requireUserId()
      db.collection("reports")
        .document(reportId)
        .update(
          mapOf(
            "status" to toStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      val history =
        ReportHistoryItem(
          reportId = reportId,
          userId = uid,
          actorName = auth.currentUser?.displayName ?: "Admin",
          visibility = "PUBLIC",
          fromStatus = fromStatus,
          toStatus = toStatus.name,
          note = note.take(400),
        )
      db.collection("reports").document(reportId).collection("history").document()
        .set(history.toCreateMap()).await()
      writeAuditLog(uid, auth.currentUser?.displayName ?: "Admin", "STATUS_CHANGE", path, "${fromStatus}->${toStatus.name}")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createPost(
    title: String,
    body: String,
    type: PostType,
    scope: CommunityScope,
    city: String,
    district: String,
    neighborhood: String,
    authorName: String,
    authorRole: String,
    photoUri: String?,
    lostFoundKind: String?,
    eventDateText: String?,
    pollOptionA: String?,
    pollOptionB: String?,
  ): Result<Unit> {
    var path = "posts"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 2..140) { "Title must be 2..140 chars" }
      require(body.trim().length in 2..3000) { "Body must be 2..3000 chars" }
      val docRef = db.collection("posts").document()
      path = docRef.path
      val post =
        CommunityPost(
          userId = uid,
          authorName = authorName.ifBlank { "Sakin" },
          authorRole = authorRole,
          type = type.name,
          scope = scope.name,
          visibility = "PUBLIC",
          city = city,
          district = district,
          neighborhood = neighborhood,
          title = title.trim(),
          body = body.trim(),
          photoUri = photoUri?.take(500),
          lostFoundKind = lostFoundKind,
          eventDateText = eventDateText?.trim()?.ifBlank { null },
          pollOptionA = pollOptionA?.trim()?.ifBlank { null },
          pollOptionB = pollOptionB?.trim()?.ifBlank { null },
        )
      docRef.set(post.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun likePost(postId: String): Result<Unit> {
    val path = "posts/$postId"
    return try {
      requireUserId()
      db.collection("posts")
        .document(postId)
        .update(
          mapOf(
            "likesCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun votePoll(postId: String, optionA: Boolean): Result<Unit> {
    val path = "posts/$postId"
    return try {
      requireUserId()
      val field = if (optionA) "pollVotesA" else "pollVotesB"
      db.collection("posts")
        .document(postId)
        .update(
          mapOf(
            field to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun addComment(postId: String, authorName: String, text: String): Result<Unit> {
    val path = "posts/$postId/comments"
    return try {
      val uid = requireUserId()
      require(text.trim().length in 1..1000) { "Comment must be 1..1000 chars" }
      val comment =
        PostComment(
          postId = postId,
          userId = uid,
          authorName = authorName.ifBlank { "Sakin" },
          visibility = "PUBLIC",
          text = text.trim(),
        )
      db.collection("posts").document(postId).collection("comments").document()
        .set(comment.toCreateMap()).await()
      db.collection("posts").document(postId)
        .update(
          mapOf(
            "commentsCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun createChannel(
    title: String,
    channelType: String,
    isPrivate: Boolean,
    city: String,
    neighborhood: String,
  ): Result<String> {
    var path = "channels"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 1..100)
      val docRef = db.collection("channels").document()
      path = docRef.path
      val channel =
        ChatChannel(
          title = title.trim(),
          channelType = channelType,
          visibility = if (isPrivate) "PRIVATE" else "PUBLIC",
          city = city,
          neighborhood = neighborhood,
          createdBy = uid,
          memberUids = listOf(uid),
          lastMessageText = "Çat yaradıldı",
        )
      docRef.set(channel.toCreateMap()).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun sendMessage(
    channel: ChatChannel,
    senderName: String,
    text: String,
    replyToText: String?,
  ): Result<Unit> {
    val path = "channels/${channel.id}/messages"
    return try {
      val uid = requireUserId()
      require(text.trim().length in 1..2000)
      val members =
        if (uid in channel.memberUids) channel.memberUids
        else (channel.memberUids + uid).take(20)
      val msg =
        ChatMessage(
          channelId = channel.id,
          senderId = uid,
          senderName = senderName.ifBlank { "Sakin" },
          visibility = channel.visibility,
          memberUids = members,
          text = text.trim(),
          replyToText = replyToText?.take(200),
        )
      db.collection("channels").document(channel.id).collection("messages").document()
        .set(msg.toCreateMap()).await()
      db.collection("channels").document(channel.id)
        .update(
          mapOf(
            "lastMessageText" to text.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun editMessage(channelId: String, messageId: String, newText: String): Result<Unit> {
    val path = "channels/$channelId/messages/$messageId"
    return try {
      requireUserId()
      require(newText.trim().length in 1..2000)
      db.collection("channels").document(channelId).collection("messages").document(messageId)
        .update(
          mapOf(
            "text" to newText.trim(),
            "edited" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMessage(channelId: String, messageId: String): Result<Unit> {
    val path = "channels/$channelId/messages/$messageId"
    return try {
      requireUserId()
      db.collection("channels").document(channelId).collection("messages").document(messageId)
        .delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun markNotificationRead(notificationId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    val path = "users/$uid/notifications/$notificationId"
    return try {
      db.collection("users").document(uid).collection("notifications").document(notificationId)
        .update(mapOf("read" to true)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    return try {
      for (id in ids) {
        db.collection("users").document(uid).collection("notifications").document(id)
          .update(mapOf("read" to true)).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    displayName: String,
    username: String,
    city: String,
    district: String,
    settlement: String,
    neighborhood: String,
    languageCode: String,
    darkMode: String,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    val path = "users/$uid"
    return try {
      require(displayName.trim().length in 1..80)
      require(username.trim().length in 2..40)
      db.collection("users").document(uid)
        .update(
          mapOf(
            "displayName" to displayName.trim().take(80),
            "username" to username.trim().take(40),
            "city" to city.take(80),
            "district" to district.take(80),
            "settlement" to settlement.take(80),
            "neighborhood" to neighborhood.take(100),
            "preferredLanguage" to languageCode,
            "darkMode" to darkMode,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePrivateSettings(
    phone: String?,
    streetAddress: String?,
    pushEnabled: Boolean,
    smsEnabled: Boolean,
    emailNotifEnabled: Boolean,
    inAppEnabled: Boolean,
    locationPrecision: String,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    val path = "users/$uid/private/info"
    return try {
      val map =
        mapOf(
          "phone" to phone?.trim()?.take(40),
          "streetAddress" to streetAddress?.trim()?.take(200),
          "pushEnabled" to pushEnabled,
          "smsEnabled" to smsEnabled,
          "emailNotifEnabled" to emailNotifEnabled,
          "inAppEnabled" to inAppEnabled,
          "locationPrecision" to locationPrecision,
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
      db.collection("users").document(uid).collection("private").document("info").update(map)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun writeAuditLog(
    userId: String,
    actorName: String,
    action: String,
    targetPath: String,
    details: String,
  ) {
    try {
      val entry =
        AuditLogEntry(
          userId = userId,
          actorName = actorName.ifBlank { "Sakin" },
          action = action,
          targetPath = targetPath,
          details = details,
        )
      db.collection("audit_logs").document().set(entry.toCreateMap()).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "audit_logs")
    }
  }

  suspend fun deleteOwnAccountData(): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    val path = "users/$uid"
    return try {
      db.collection("users").document(uid).collection("private").document("info").delete().await()
      db.collection("users").document(uid).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
