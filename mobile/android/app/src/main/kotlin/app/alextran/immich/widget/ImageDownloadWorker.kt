package app.alextran.immich.widget

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.glance.*
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import app.alextran.immich.widget.model.*
import java.time.LocalDate

class ImageDownloadWorker(
  private val context: Context,
  workerParameters: WorkerParameters
) : CoroutineWorker(context, workerParameters) {

  companion object {
    private const val PEOPLE_CANDIDATE_SIZE = 200

    private val uniqueWorkName = ImageDownloadWorker::class.java.simpleName

    private fun buildConstraints(): Constraints {
      return Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
    }

    private fun buildInputData(appWidgetId: Int, widgetType: WidgetType): Data {
      return Data.Builder()
        .putString(kWorkerWidgetType, widgetType.toString())
        .putInt(kWorkerWidgetID, appWidgetId)
        .build()
    }

    fun enqueuePeriodic(context: Context, appWidgetId: Int, widgetType: WidgetType) {
      val manager = WorkManager.getInstance(context)
      manager.cancelUniqueWork("$uniqueWorkName-$appWidgetId")
      scheduleNext(context, appWidgetId, widgetType, RefreshInterval.TWENTY_MINUTES.nextDelayMinutes(), ExistingWorkPolicy.KEEP)
    }

    fun scheduleNext(
      context: Context,
      appWidgetId: Int,
      widgetType: WidgetType,
      delayMinutes: Long,
      policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
    ) {
      val workRequest = OneTimeWorkRequestBuilder<ImageDownloadWorker>()
        .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
        .setConstraints(buildConstraints())
        .setInputData(buildInputData(appWidgetId, widgetType))
        .addTag(appWidgetId.toString())
        .addTag("$uniqueWorkName-$appWidgetId")
        .build()

      WorkManager.getInstance(context).enqueueUniqueWork(
        "$uniqueWorkName-$appWidgetId-next",
        policy,
        workRequest
      )
    }

    fun singleShot(context: Context, appWidgetId: Int, widgetType: WidgetType) {
      val manager = WorkManager.getInstance(context)

      val workRequest = OneTimeWorkRequestBuilder<ImageDownloadWorker>()
        .setConstraints(buildConstraints())
        .setInputData(buildInputData(appWidgetId, widgetType))
        .addTag(appWidgetId.toString())
        .addTag("$uniqueWorkName-$appWidgetId")
        .build()

      manager.enqueueUniqueWork(
        "$uniqueWorkName-$appWidgetId-singleShot",
        ExistingWorkPolicy.REPLACE,
        workRequest
      )
    }

    suspend fun cancel(context: Context, appWidgetId: Int) {
      WorkManager.getInstance(context).cancelAllWorkByTag("$uniqueWorkName-$appWidgetId")

      val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
      val widgetConfig = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
      WidgetDisplayStore.deleteAll(context, widgetConfig)
    }
  }

  override suspend fun doWork(): Result {
    return try {
      val widgetType = WidgetType.valueOf(inputData.getString(kWorkerWidgetType) ?: "")
      val widgetId = inputData.getInt(kWorkerWidgetID, -1)
      val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(widgetId)
      val widgetConfig = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)

      val serverConfig = ImmichAPI.getServerConfig(context)

      if (serverConfig == null) {
        updateAppWidgetState(context, glanceId) { prefs ->
          WidgetDisplayStore.clear(context, prefs)
          prefs[kWidgetType] = widgetType.name
          prefs[kWidgetState] = WidgetState.LOG_IN.toString()
        }
        PhotoWidget().update(context, glanceId)
        return Result.success()
      }

      val layout = WidgetLayout.entries.firstOrNull { it.name == widgetConfig[kLayout] } ?: WidgetLayout.SINGLE
      val count = if (layout == WidgetLayout.COLLAGE) widgetConfig[kCollageCount] ?: kDefaultCollageCount else 1
      val entry = when (widgetType) {
        WidgetType.RANDOM -> fetchRandom(serverConfig, widgetConfig, count)
        WidgetType.MEMORIES -> fetchMemory(serverConfig, count)
      }

      val images = entry.images.map { (bitmap, deeplink) ->
        val uuid = UUID.randomUUID().toString()
        saveImage(bitmap, uuid)
        WidgetImage(uuid, deeplink)
      }

      updateAppWidgetState(context, glanceId) { prefs ->
        WidgetDisplayStore.push(context, prefs, WidgetDisplay(images, entry.subtitle.orEmpty()))
        prefs[kNow] = System.currentTimeMillis()
        prefs[kWidgetType] = widgetType.name
        prefs[kWidgetState] = WidgetState.SUCCESS.toString()
      }
      PhotoWidget().update(context, glanceId)

      val interval = RefreshInterval.entries.firstOrNull { it.name == widgetConfig[kRefreshInterval] }
        ?: RefreshInterval.TWENTY_MINUTES
      scheduleNext(context, widgetId, widgetType, interval.nextDelayMinutes())

      Result.success()
    } catch (e: Exception) {
      Log.e(uniqueWorkName, "Error while loading image", e)
      if (runAttemptCount < 10) {
        Result.retry()
      } else {
        Result.failure()
      }
    }
  }

  private suspend fun fetchRandom(
    serverConfig: ServerConfig,
    widgetConfig: Preferences,
    count: Int,
  ): WidgetEntry {
    val api = ImmichAPI(serverConfig)

    val filters = SearchFilters(size = count)
    val albumId = widgetConfig[kSelectedAlbum]
    val showSubtitle = widgetConfig[kShowAlbumName]
    val albumName = widgetConfig[kSelectedAlbumName]
    var subtitle: String? = if (showSubtitle == true) albumName else ""

    if (albumId == "FAVORITES") {
      filters.isFavorite = true
    } else if (albumId != null && albumId != "NONE") {
      filters.albumIds = listOf(albumId)
    }

    val personIds = widgetConfig[kSelectedPeople].orEmpty()
    var assets = if (personIds.isEmpty()) {
      api.fetchSearchResults(filters)
    } else {
      searchWithPeople(
        api,
        filters,
        personIds,
        PeopleMatch.entries.firstOrNull { it.name == widgetConfig[kPeopleMatch] } ?: PeopleMatch.ANY,
        widgetConfig[kPeopleExclusive] == true,
        count,
      )
    }

    if (assets.isEmpty() && (albumId != null || personIds.isNotEmpty())) {
      assets = api.fetchSearchResults(SearchFilters(size = count))
      subtitle = ""
    }

    return WidgetEntry(downloadAll(api, assets.take(count)), subtitle)
  }

  private suspend fun searchWithPeople(
    api: ImmichAPI,
    baseFilters: SearchFilters,
    personIds: Set<String>,
    match: PeopleMatch,
    exclusive: Boolean,
    count: Int,
  ): List<Asset> {
    val candidateSize = if (exclusive) PEOPLE_CANDIDATE_SIZE else count
    val queries = when (match) {
      PeopleMatch.ALL -> listOf(personIds.toList())
      PeopleMatch.ANY -> personIds.shuffled().map { listOf(it) }
    }

    val found = linkedMapOf<String, Asset>()
    for (query in queries) {
      val candidates = api.fetchSearchResults(
        baseFilters.copy(size = candidateSize, personIds = query, withPeople = exclusive.takeIf { it })
      )
      candidates
        .filter { asset -> !exclusive || asset.people.orEmpty().all { it.id in personIds } }
        .shuffled()
        .forEach { found.putIfAbsent(it.id, it) }
      if (found.size >= count) {
        break
      }
    }

    return found.values.shuffled().take(count)
  }

  private suspend fun fetchMemory(
    serverConfig: ServerConfig,
    count: Int,
  ): WidgetEntry {
    val api = ImmichAPI(serverConfig)

    val today = LocalDate.now()
    val memories = api.fetchMemory(today)
    var subtitle: String? = null
    var assets: List<Asset> = emptyList()

    if (memories.isNotEmpty()) {
      val memory = memories.random()
      assets = memory.assets.shuffled()
      if (assets.size < count) {
        assets = assets + memories.flatMap { it.assets }.filter { it !in assets }.shuffled()
      }

      val yearDiff = today.year - memory.data.year
      subtitle = "$yearDiff ${if (yearDiff == 1) "year" else "years"} ago"
    }

    if (assets.isEmpty()) {
      assets = api.fetchSearchResults(SearchFilters(size = count))
    }

    return WidgetEntry(downloadAll(api, assets.take(count)), subtitle)
  }

  private suspend fun downloadAll(api: ImmichAPI, assets: List<Asset>): List<Pair<Bitmap, String>> {
    if (assets.isEmpty()) {
      throw Exception("No assets found")
    }
    return assets.map { api.fetchImage(it) to assetDeeplink(it) }
  }

  private suspend fun saveImage(bitmap: Bitmap, uuid: String) = withContext(Dispatchers.IO) {
    val file = File(context.cacheDir, imageFilename(uuid))
    FileOutputStream(file).use { out ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
  }
}
