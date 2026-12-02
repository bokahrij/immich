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

enum class WidgetLayout(val label: String, val imageCount: Int) {
  SINGLE("Single photo", 1),
  COLLAGE("Collage (4 photos)", 4);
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
