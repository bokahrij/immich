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
  val image: Bitmap,
  val subtitle: String?,
  val deeplink: String?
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

const val kWorkerWidgetType = "widgetType"
const val kWorkerWidgetID = "widgetId"
const val kTriggeredFromApp = "triggeredFromApp"

fun imageFilename(id: String): String {
  return "widget_image_$id.jpg"
}

fun assetDeeplink(asset: Asset): String {
  return "immich://asset?id=${asset.id}"
}
