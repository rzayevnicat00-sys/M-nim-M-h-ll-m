package com.example.data.model

import androidx.annotation.Keep
import com.example.core.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val azLabel: String, val ruLabel: String, val enLabel: String) {
  RESIDENT("Sakin", "Житель", "Resident"),
  MODERATOR("Moderator", "Модератор", "Moderator"),
  AGENCY_REP("Qurum nümayəndəsi", "Представитель службы", "Agency Rep"),
  TERRITORY_ADMIN("Ərazi administratoru", "Территориальный админ", "Territory Admin"),
  SUPER_ADMIN("Baş administrator", "Главный администратор", "Super Admin");

  fun label(lang: AppLanguage): String =
    when (lang) {
      AppLanguage.AZ -> azLabel
      AppLanguage.RU -> ruLabel
      AppLanguage.EN -> enLabel
    }

  companion object {
    fun safe(raw: String?): UserRole =
      entries.firstOrNull { it.name == raw } ?: RESIDENT
  }
}

enum class VerifiedStatus(val azLabel: String, val ruLabel: String, val enLabel: String) {
  UNVERIFIED("Standart hesab", "Базовый аккаунт", "Standard"),
  PHONE_VERIFIED("Telefon təsdiqli", "Телефон подтверждён", "Phone Verified"),
  ID_VERIFIED("Şəxsiyyət təsdiqli", "Личность подтверждена", "ID Verified"),
  AGENCY_VERIFIED("Rəsmi qurum təsdiqli", "Ведомство подтверждено", "Agency Verified");

  fun label(lang: AppLanguage): String =
    when (lang) {
      AppLanguage.AZ -> azLabel
      AppLanguage.RU -> ruLabel
      AppLanguage.EN -> enLabel
    }

  companion object {
    fun safe(raw: String?): VerifiedStatus =
      entries.firstOrNull { it.name == raw } ?: UNVERIFIED
  }
}

enum class ReportCategory(val azLabel: String, val ruLabel: String, val enLabel: String) {
  ROAD("Yol və asfalt", "Дороги и асфальт", "Roads & Asphalt"),
  LIGHTING("Küçə işıqlandırması", "Уличное освещение", "Street Lighting"),
  WATER("Su təchizatı", "Водоснабжение", "Water Supply"),
  ELECTRICITY("Elektrik enerjisi", "Электроэнергия", "Electricity"),
  GAS("Qaz təchizatı", "Газоснабжение", "Gas Supply"),
  INTERNET("İnternet və rabitə", "Интернет и связь", "Internet & Telecom"),
  WASTE("Zibil və təmizlik", "Мусор и чистота", "Waste & Sanitation"),
  SEWAGE("Kanalizasiya", "Канализация", "Sewage"),
  TRANSIT("İctimai nəqliyyat", "Общественный транспорт", "Public Transit"),
  PARKS("Parklar və yaşıllıq", "Парки и озеленение", "Parks & Greenery"),
  HAZARD("Təhlükəli ərazi", "Опасная зона", "Safety Hazard"),
  OTHER("Digər problemlər", "Прочие проблемы", "Other");

  fun label(lang: AppLanguage): String =
    when (lang) {
      AppLanguage.AZ -> azLabel
      AppLanguage.RU -> ruLabel
      AppLanguage.EN -> enLabel
    }

  companion object {
    fun safe(raw: String?): ReportCategory =
      entries.firstOrNull { it.name == raw } ?: OTHER
  }
}

enum class ReportUrgency(val azLabel: String, val ruLabel: String, val enLabel: String) {
  LOW("Aşağı", "Низкая", "Low"),
  MEDIUM("Orta", "Средняя", "Medium"),
  HIGH("Yüksək", "Высокая", "High"),
  CRITICAL("Təcili", "Критическая", "Critical");

  fun label(lang: AppLanguage): String =
    when (lang) {
      AppLanguage.AZ -> azLabel
      AppLanguage.RU -> ruLabel
      AppLanguage.EN -> enLabel
    }

  companion object {
    fun safe(raw: String?): ReportUrgency =
      entries.firstOrNull { it.name == raw } ?: MEDIUM
  }
}

enum class ReportStatus(val azLabel: String, val ruLabel: String, val enLabel: String) {
  NEW("Yeni", "Новая", "New"),
  ACCEPTED("Qəbul edildi", "Принято", "Accepted"),
  INVESTIGATING("Araşdırılır", "Изучается", "Investigating"),
  ROUTED("Quruma göndərildi", "Направлено в службу", "Routed to Agency"),
  IN_PROGRESS("Həll edilir", "В работе", "In Progress"),
  RESOLVED("Həll edildi", "Решено", "Resolved"),
  REJECTED("Rədd edildi", "Отклонено", "Rejected");

  fun label(lang: AppLanguage): String =
    when (lang) {
      AppLanguage.AZ -> azLabel
      AppLanguage.RU -> ruLabel
      AppLanguage.EN -> enLabel
    }

  companion object {
    fun safe(raw: String?): ReportStatus =
      entries.firstOrNull { it.name == raw } ?: NEW
  }
}

enum class PostType(val azLabel: String, val ruLabel: String, val enLabel: String) {
  TEXT("Mətn", "Текст", "Text"),
  PHOTO("Foto", "Фото", "Photo"),
  POLL("Sorğu", "Опрос", "Poll"),
  ANNOUNCEMENT("Elan", "Объявление", "Announcement"),
  INFO("Faydalı məlumat", "Полезная информация", "Useful Info"),
  LOST_FOUND("İtmiş / Tapılmış", "Бюро находок", "Lost & Found"),
  NEWS("Yerli xəbər", "Местные новости", "Local News"),
  EVENT("Tədbir", "Мероприятие", "Event"),
  HELP("Yardım çağırışı", "Запрос помощи", "Help Request");

  fun label(lang: AppLanguage): String =
    when (lang) {
      AppLanguage.AZ -> azLabel
      AppLanguage.RU -> ruLabel
      AppLanguage.EN -> enLabel
    }

  companion object {
    fun safe(raw: String?): PostType =
      entries.firstOrNull { it.name == raw } ?: TEXT
  }
}

enum class CommunityScope(val azLabel: String, val ruLabel: String, val enLabel: String) {
  NEIGHBORHOOD("Məhəllə", "Квартал", "Neighborhood"),
  SETTLEMENT("Qəsəbə / Kənd", "Посёлок / Село", "Settlement"),
  DISTRICT("Rayon", "Район", "District"),
  CITY("Şəhər", "Город", "City"),
  COUNTRY("Azərbaycan", "Азербайджан", "Azerbaijan");

  fun label(lang: AppLanguage): String =
    when (lang) {
      AppLanguage.AZ -> azLabel
      AppLanguage.RU -> ruLabel
      AppLanguage.EN -> enLabel
    }

  companion object {
    fun safe(raw: String?): CommunityScope =
      entries.firstOrNull { it.name == raw } ?: NEIGHBORHOOD
  }
}

enum class ThemeModePreference {
  SYSTEM,
  LIGHT,
  DARK;

  companion object {
    fun safe(raw: String?): ThemeModePreference =
      entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val username: String = "",
  val avatarUrl: String? = null,
  val city: String = "Bakı",
  val district: String = "Yasamal",
  val settlement: String? = "Yasamal qəsəbəsi",
  val neighborhood: String = "Yeni Yasamal",
  val role: String = UserRole.RESIDENT.name,
  val verifiedStatus: String = VerifiedStatus.UNVERIFIED.name,
  val trustScore: Long = 100L,
  val preferredLanguage: String = "az",
  val darkMode: String = ThemeModePreference.SYSTEM.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "userId" to userId,
      "displayName" to displayName.take(80),
      "username" to username.take(40),
      "avatarUrl" to avatarUrl?.take(500),
      "city" to city.take(80),
      "district" to district.take(80),
      "settlement" to settlement?.take(80),
      "neighborhood" to neighborhood.take(100),
      "role" to UserRole.RESIDENT.name,
      "verifiedStatus" to VerifiedStatus.UNVERIFIED.name,
      "trustScore" to 100L,
      "preferredLanguage" to preferredLanguage,
      "darkMode" to darkMode,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class PrivateUserInfo(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String? = null,
  val phone: String? = null,
  val streetAddress: String? = null,
  val pushEnabled: Boolean = true,
  val smsEnabled: Boolean = false,
  val emailNotifEnabled: Boolean = true,
  val inAppEnabled: Boolean = true,
  val locationPrecision: String = "APPROXIMATE",
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "userId" to userId,
      "email" to email?.take(160),
      "phone" to phone?.take(40),
      "streetAddress" to streetAddress?.take(200),
      "pushEnabled" to pushEnabled,
      "smsEnabled" to smsEnabled,
      "emailNotifEnabled" to emailNotifEnabled,
      "inAppEnabled" to inAppEnabled,
      "locationPrecision" to locationPrecision,
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class UserNotification(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val body: String = "",
  val category: String = "REPORT_STATUS",
  val channel: String = "IN_APP",
  val read: Boolean = false,
  val targetRoute: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "userId" to userId,
      "title" to title.take(120),
      "body" to body.take(500),
      "category" to category,
      "channel" to channel,
      "read" to read,
      "targetRoute" to targetRoute?.take(120),
      "createdAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class CivicReport(
  @DocumentId val id: String = "",
  val userId: String = "",
  val authorDisplayName: String = "",
  val anonymous: Boolean = false,
  val visibility: String = "PUBLIC",
  val title: String = "",
  val description: String = "",
  val category: String = ReportCategory.ROAD.name,
  val urgency: String = ReportUrgency.MEDIUM.name,
  val status: String = ReportStatus.ROUTED.name,
  val city: String = "Bakı",
  val district: String = "Yasamal",
  val settlement: String? = null,
  val neighborhood: String = "Yeni Yasamal",
  val streetAddress: String? = null,
  val latitude: Double = 40.3882,
  val longitude: Double = 49.8015,
  val approximateLocation: Boolean = false,
  val assignedAgencyId: String = "agency_icra",
  val assignedAgencyName: String = "Rayon İcra Hakimiyyəti",
  val upvotesCount: Long = 0L,
  val duplicateCount: Long = 0L,
  val mergedIntoReportId: String? = null,
  val resolutionConfirmedByAuthor: Boolean = false,
  val photoUri: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "userId" to userId,
      "authorDisplayName" to authorDisplayName.take(80),
      "anonymous" to anonymous,
      "visibility" to visibility,
      "title" to title.take(120),
      "description" to description.take(2000),
      "category" to category,
      "urgency" to urgency,
      "status" to status,
      "city" to city.take(80),
      "district" to district.take(80),
      "settlement" to settlement?.take(80),
      "neighborhood" to neighborhood.take(100),
      "streetAddress" to streetAddress?.take(160),
      "latitude" to latitude,
      "longitude" to longitude,
      "approximateLocation" to approximateLocation,
      "assignedAgencyId" to assignedAgencyId.take(80),
      "assignedAgencyName" to assignedAgencyName.take(120),
      "upvotesCount" to 0L,
      "duplicateCount" to 0L,
      "mergedIntoReportId" to mergedIntoReportId?.take(128),
      "resolutionConfirmedByAuthor" to false,
      "photoUri" to photoUri?.take(500),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ReportHistoryItem(
  @DocumentId val id: String = "",
  val reportId: String = "",
  val userId: String = "",
  val actorName: String = "",
  val visibility: String = "PUBLIC",
  val fromStatus: String = "",
  val toStatus: String = "",
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "reportId" to reportId,
      "userId" to userId,
      "actorName" to actorName.take(80),
      "visibility" to visibility,
      "fromStatus" to fromStatus.take(40),
      "toStatus" to toStatus.take(40),
      "note" to note.take(400),
      "createdAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class CommunityPost(
  @DocumentId val id: String = "",
  val userId: String = "",
  val authorName: String = "",
  val authorRole: String = UserRole.RESIDENT.name,
  val type: String = PostType.TEXT.name,
  val scope: String = CommunityScope.NEIGHBORHOOD.name,
  val visibility: String = "PUBLIC",
  val city: String = "Bakı",
  val district: String = "Yasamal",
  val neighborhood: String = "Yeni Yasamal",
  val title: String = "",
  val body: String = "",
  val photoUri: String? = null,
  val lostFoundKind: String? = null,
  val eventDateText: String? = null,
  val pollOptionA: String? = null,
  val pollOptionB: String? = null,
  val pollVotesA: Long = 0L,
  val pollVotesB: Long = 0L,
  val likesCount: Long = 0L,
  val commentsCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "userId" to userId,
      "authorName" to authorName.take(80),
      "authorRole" to authorRole.take(40),
      "type" to type,
      "scope" to scope,
      "visibility" to visibility,
      "city" to city.take(80),
      "district" to district.take(80),
      "neighborhood" to neighborhood.take(100),
      "title" to title.take(140),
      "body" to body.take(3000),
      "photoUri" to photoUri?.take(500),
      "lostFoundKind" to lostFoundKind,
      "eventDateText" to eventDateText?.take(80),
      "pollOptionA" to pollOptionA?.take(80),
      "pollOptionB" to pollOptionB?.take(80),
      "pollVotesA" to 0L,
      "pollVotesB" to 0L,
      "likesCount" to 0L,
      "commentsCount" to 0L,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class PostComment(
  @DocumentId val id: String = "",
  val postId: String = "",
  val userId: String = "",
  val authorName: String = "",
  val visibility: String = "PUBLIC",
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "postId" to postId,
      "userId" to userId,
      "authorName" to authorName.take(80),
      "visibility" to visibility,
      "text" to text.take(1000),
      "createdAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class ChatChannel(
  @DocumentId val id: String = "",
  val title: String = "",
  val channelType: String = "NEIGHBORHOOD",
  val visibility: String = "PUBLIC",
  val city: String = "Bakı",
  val neighborhood: String = "Yeni Yasamal",
  val createdBy: String = "",
  val memberUids: List<String> = emptyList(),
  val lastMessageText: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "title" to title.take(100),
      "channelType" to channelType,
      "visibility" to visibility,
      "city" to city.take(80),
      "neighborhood" to neighborhood.take(100),
      "createdBy" to createdBy,
      "memberUids" to memberUids.take(20),
      "lastMessageText" to lastMessageText.take(300),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val channelId: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val visibility: String = "PUBLIC",
  val memberUids: List<String> = emptyList(),
  val text: String = "",
  val replyToText: String? = null,
  val edited: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "channelId" to channelId,
      "senderId" to senderId,
      "senderName" to senderName.take(80),
      "visibility" to visibility,
      "memberUids" to memberUids.take(20),
      "text" to text.take(2000),
      "replyToText" to replyToText?.take(200),
      "edited" to false,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class OfficialAgency(
  @DocumentId val id: String = "",
  val name: String = "",
  val code: String = "",
  val visibility: String = "PUBLIC",
  val category: String = "",
  val coverageAreas: String = "",
  val contactPhone: String = "",
  val contactEmail: String = "",
  val verified: Boolean = true,
  val integrationMode: String = "INTERNAL_ROUTING",
  val responseRatePercent: Long = 0L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val actorName: String = "",
  val action: String = "",
  val targetPath: String = "",
  val details: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    mapOf(
      "userId" to userId,
      "actorName" to actorName.take(80),
      "action" to action.take(80),
      "targetPath" to targetPath.take(200),
      "details" to details.take(400),
      "createdAt" to FieldValue.serverTimestamp(),
    )
}
