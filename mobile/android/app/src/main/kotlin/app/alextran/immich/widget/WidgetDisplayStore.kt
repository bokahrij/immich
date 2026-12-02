package app.alextran.immich.widget

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import app.alextran.immich.widget.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

object WidgetDisplayStore {
  private val gson = Gson()
  private val historyType = object : TypeToken<List<WidgetDisplay>>() {}.type

  fun current(prefs: Preferences): WidgetDisplay? {
    prefs[kDisplay]?.let { json ->
      return runCatching { gson.fromJson(json, WidgetDisplay::class.java) }.getOrNull()
    }
    val legacyUUID = prefs[kImageUUID]?.takeIf { it.isNotEmpty() } ?: return null
    return WidgetDisplay(
      images = listOf(WidgetImage(legacyUUID, prefs[kDeeplinkURL].orEmpty())),
      subtitle = prefs[kSubtitleText].orEmpty(),
    )
  }

  fun history(prefs: Preferences): List<WidgetDisplay> {
    val json = prefs[kHistory] ?: return emptyList()
    return runCatching { gson.fromJson<List<WidgetDisplay>>(json, historyType) }.getOrNull().orEmpty()
  }

  fun push(context: Context, prefs: MutablePreferences, display: WidgetDisplay) {
    val previous = current(prefs)
    val history = (listOfNotNull(previous) + history(prefs))
    val kept = history.take(kMaxHistory)
    history.drop(kMaxHistory).forEach { deleteFiles(context, it) }

    prefs[kDisplay] = gson.toJson(display)
    prefs[kHistory] = gson.toJson(kept)
    prefs.remove(kImageUUID)
  }

  fun goBack(context: Context, prefs: MutablePreferences): Boolean {
    val history = history(prefs)
    val previous = history.firstOrNull() ?: return false
    current(prefs)?.let { deleteFiles(context, it) }
    prefs[kDisplay] = gson.toJson(previous)
    prefs[kHistory] = gson.toJson(history.drop(1))
    prefs.remove(kImageUUID)
    return true
  }

  fun clear(context: Context, prefs: MutablePreferences) {
    (listOfNotNull(current(prefs)) + history(prefs)).forEach { deleteFiles(context, it) }
    prefs.remove(kDisplay)
    prefs.remove(kHistory)
    prefs.remove(kImageUUID)
  }

  fun deleteAll(context: Context, prefs: Preferences) {
    (listOfNotNull(current(prefs)) + history(prefs)).forEach { deleteFiles(context, it) }
  }

  private fun deleteFiles(context: Context, display: WidgetDisplay) {
    display.images.forEach { File(context.cacheDir, imageFilename(it.uuid)).delete() }
  }
}
