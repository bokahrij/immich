package app.alextran.immich.widget.model

import android.graphics.Bitmap
import androidx.datastore.preferences.core.*

// MARK: Immich Entities

enum class AssetType {
  IMAGE, VIDEO, AUDIO, OTHER
}

data class Asset(
  val id: String,
  val type: AssetType,
  val people: List<Person>? = null,
)

data class Person(
  val id: String,
  val name: String,
)

data class PeopleResponse(
  val people: List<Person>,
)

enum class PeopleMatch {
  ANY, ALL;
}

enum class WidgetShape(val label: String) {
  ROUNDED("Rounded rectangle"),
  CIRCLE("Circle"),
  OVAL("Oval"),
  STAR("Star"),
  HEART("Heart");
}

enum class WidgetLayout(val label: String) {
  SINGLE("Single photo"),
  COLLAGE("Collage");
}

enum class RefreshInterval(val label: String, val minutes: Long?) {
  ONE_MINUTE("Every minute", 1),
  FIVE_MINUTES("Every 5 minutes", 5),
  FIFTEEN_MINUTES("Every 15 minutes", 15),
  TWENTY_MINUTES("Every 20 minutes (default)", 20),
  THIRTY_MINUTES("Every 30 minutes", 30),
  ONE_HOUR("Every hour", 60),
  SIX_HOURS("Every 6 hours", 360),
  ONE_DAY("Once a day", 1440),
  RANDOM("Random (5 minutes to 3 hours)", null);

  fun nextDelayMinutes(): Long = minutes ?: (5L..180L).random()
}

data class WidgetImage(
  val uuid: String,
  val deeplink: String,
)

data class WidgetDisplay(
  val images: List<WidgetImage>,
  val subtitle: String = "",
)

data class SearchFilters(
  var type: AssetType = AssetType.IMAGE,
  val size: Int = 1,
  var albumIds: List<String> = listOf(),
  var isFavorite: Boolean? = null,
  var personIds: List<String> = listOf(),
  var withPeople: Boolean? = null,
)

data class MemoryResult(
  val id: String,
  var assets: List<Asset>,
  val type: String,
  val data: MemoryData
) {
  data class MemoryData(val year: Int)
}

data class Album(
  val id: String,
  val albumName: String
)

// MARK: Widget Specific

enum class WidgetType {
  RANDOM, MEMORIES;
}

enum class WidgetState {
  LOADING, SUCCESS, LOG_IN;
}

enum class WidgetConfigState {
  LOADING, SUCCESS, LOG_IN, NO_CONNECTION
}

data class WidgetEntry (
  val images: List<Pair<Bitmap, String>>,
  val subtitle: String?,
)

data class ServerConfig(
  val serverEndpoint: String,
  val sessionKey: String,
  val customHeaders: Map<String, String>
)

// MARK: Widget State Keys
val kImageUUID = stringPreferencesKey("uuid")
val kSubtitleText = stringPreferencesKey("subtitle")
val kNow = longPreferencesKey("now")
val kWidgetState = stringPreferencesKey("state")
val kSelectedAlbum = stringPreferencesKey("albumID")
val kSelectedAlbumName = stringPreferencesKey("albumName")
val kShowAlbumName = booleanPreferencesKey("showAlbumName")
val kDeeplinkURL = stringPreferencesKey("deeplink")
val kSelectedPeople = stringSetPreferencesKey("personIds")
val kPeopleMatch = stringPreferencesKey("peopleMatch")
val kPeopleExclusive = booleanPreferencesKey("peopleExclusive")
val kDisplay = stringPreferencesKey("display")
val kHistory = stringPreferencesKey("history")
val kShape = stringPreferencesKey("shape")
val kLayout = stringPreferencesKey("layout")
val kShowRefreshButton = booleanPreferencesKey("showRefresh")
val kShowBackButton = booleanPreferencesKey("showBack")
val kWidgetType = stringPreferencesKey("widgetType")
val kRefreshInterval = stringPreferencesKey("refreshInterval")
val kCollageCount = intPreferencesKey("collageCount")
val kCollageUniform = booleanPreferencesKey("collageUniform")

const val kDefaultCollageCount = 4
val kCollageCountOptions = 2..9

const val kMaxHistory = 5

const val kWorkerWidgetType = "widgetType"
const val kWorkerWidgetID = "widgetId"
const val kTriggeredFromApp = "triggeredFromApp"

fun imageFilename(id: String): String {
  return "widget_image_$id.jpg"
}

fun assetDeeplink(asset: Asset): String {
  return "immich://asset?id=${asset.id}"
}
