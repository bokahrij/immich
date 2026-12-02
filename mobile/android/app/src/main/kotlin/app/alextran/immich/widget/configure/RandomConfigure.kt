package app.alextran.immich.widget.configure

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import app.alextran.immich.widget.ImageDownloadWorker
import app.alextran.immich.widget.ImmichAPI
import app.alextran.immich.widget.model.*
import kotlinx.coroutines.launch
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import java.io.File
import java.io.FileNotFoundException

open class RandomConfigure : ComponentActivity() {
  open val widgetType = WidgetType.RANDOM

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Get widget ID from intent
    val appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
      AppWidgetManager.INVALID_APPWIDGET_ID)
      ?: AppWidgetManager.INVALID_APPWIDGET_ID

    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
      finish()
      return
    }

    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
      runCatching { File(filesDir, CRASH_FILE).writeText(Log.getStackTraceString(error)) }
      previousHandler?.uncaughtException(thread, error)
    }
    val lastCrash = runCatching { File(filesDir, CRASH_FILE).takeIf { it.exists() }?.readText() }.getOrNull()

    val glanceId = GlanceAppWidgetManager(applicationContext)
      .getGlanceIdBy(appWidgetId)

    setContent {
      LightDarkTheme {
        RandomConfiguration(applicationContext, appWidgetId, glanceId, widgetType, lastCrash, onDone = {
          finish()
          Log.w("WIDGET_ACTIVITY", "SAVING")
        })
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RandomConfiguration(
  context: Context,
  appWidgetId: Int,
  glanceId: GlanceId,
  widgetType: WidgetType,
  lastCrash: String?,
  onDone: () -> Unit
) {

  var selectedAlbum by remember { mutableStateOf<DropdownItem?>(null) }
  var showAlbumName by remember { mutableStateOf(false) }
  var availableAlbums by remember { mutableStateOf<List<DropdownItem>>(listOf()) }
  var state by remember { mutableStateOf(WidgetConfigState.LOADING) }
  var availablePeople by remember { mutableStateOf<List<Person>>(listOf()) }
  var selectedPeople by remember { mutableStateOf<Set<String>>(setOf()) }
  var peopleMatch by remember { mutableStateOf(PeopleMatch.ANY) }
  var peopleExclusive by remember { mutableStateOf(false) }
  var shape by remember { mutableStateOf(WidgetShape.ROUNDED) }
  var layout by remember { mutableStateOf(WidgetLayout.SINGLE) }
  var showRefresh by remember { mutableStateOf(false) }
  var showBack by remember { mutableStateOf(false) }
  var refreshInterval by remember { mutableStateOf(RefreshInterval.TWENTY_MINUTES) }
  var collageCount by remember { mutableStateOf(kDefaultCollageCount) }
  var collageUniform by remember { mutableStateOf(true) }
  var api by remember { mutableStateOf<ImmichAPI?>(null) }

  val scope = rememberCoroutineScope()

  LaunchedEffect(Unit) {
    // get albums from server
    val serverCfg = ImmichAPI.getServerConfig(context)

    if (serverCfg == null) {
      state = WidgetConfigState.LOG_IN
      return@LaunchedEffect
    }

    val immichApi = ImmichAPI(serverCfg)
    api = immichApi

    val currentState = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
    val currentAlbumId = currentState[kSelectedAlbum] ?: "NONE"
    val currentAlbumName = currentState[kSelectedAlbumName] ?: "None"
    var albumItems: List<DropdownItem>

    try {
      albumItems = immichApi.fetchAlbums().map {
        DropdownItem(it.albumName, it.id)
      }

      state = WidgetConfigState.SUCCESS
    } catch (e: FileNotFoundException) {
      Log.e("WidgetWorker", "Error fetching albums: ${e.message}")

      state = WidgetConfigState.NO_CONNECTION
      albumItems = listOf(DropdownItem(currentAlbumName, currentAlbumId))
    }

    availableAlbums = listOf(DropdownItem("None", "NONE"), DropdownItem("Favorites", "FAVORITES")) + albumItems

    // load selected configuration
    val albumEntity = availableAlbums.firstOrNull { it.id == currentAlbumId }
    selectedAlbum = albumEntity ?: availableAlbums.first()

    // load showAlbumName
    showAlbumName = currentState[kShowAlbumName] == true

    selectedPeople = currentState[kSelectedPeople].orEmpty()
    peopleMatch = PeopleMatch.entries.firstOrNull { it.name == currentState[kPeopleMatch] } ?: PeopleMatch.ANY
    peopleExclusive = currentState[kPeopleExclusive] == true
    shape = WidgetShape.entries.firstOrNull { it.name == currentState[kShape] } ?: WidgetShape.ROUNDED
    layout = WidgetLayout.entries.firstOrNull { it.name == currentState[kLayout] } ?: WidgetLayout.SINGLE
    showRefresh = currentState[kShowRefreshButton] == true
    showBack = currentState[kShowBackButton] == true
    refreshInterval = RefreshInterval.entries.firstOrNull { it.name == currentState[kRefreshInterval] } ?: RefreshInterval.TWENTY_MINUTES
    collageCount = currentState[kCollageCount] ?: kDefaultCollageCount
    collageUniform = currentState[kCollageUniform] ?: true
    availablePeople = if (widgetType != WidgetType.RANDOM) listOf() else try {
      immichApi.fetchPeople()
    } catch (e: Exception) {
      Log.e("WidgetWorker", "Error fetching people: ${e.message}")
      listOf()
    }
  }

  suspend fun saveConfiguration() {
    updateAppWidgetState(context, glanceId) { prefs ->
      prefs[kSelectedAlbum] = selectedAlbum?.id ?: ""
      prefs[kSelectedAlbumName] = selectedAlbum?.label ?: ""
      prefs[kShowAlbumName] = showAlbumName
      prefs[kSelectedPeople] = selectedPeople
      prefs[kPeopleMatch] = peopleMatch.name
      prefs[kPeopleExclusive] = peopleExclusive
      prefs[kShape] = shape.name
      prefs[kLayout] = layout.name
      prefs[kShowRefreshButton] = showRefresh
      prefs[kShowBackButton] = showBack
      prefs[kRefreshInterval] = refreshInterval.name
      prefs[kCollageCount] = collageCount
      prefs[kCollageUniform] = collageUniform
      prefs[kWidgetType] = widgetType.name
    }

    File(context.filesDir, CRASH_FILE).delete()
    ImageDownloadWorker.singleShot(context, appWidgetId, widgetType)
  }

  Scaffold(
    topBar = {
      TopAppBar (
        title = { Text("Widget Configuration") },
        actions = {
          IconButton(onClick = {
            scope.launch {
              saveConfiguration()
              onDone()
            }
          }) {
            Icon(Icons.Default.Check, contentDescription = "Close", tint = MaterialTheme.colorScheme.primary)
          }
        }
      )
    }
  ) { innerPadding ->
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding), // Respect the top bar
      color = MaterialTheme.colorScheme.background
    ) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (state) {
          WidgetConfigState.LOADING -> CircularProgressIndicator(modifier = Modifier.size(48.dp))
          WidgetConfigState.LOG_IN -> Text("You must log in inside the Immich App to configure this widget.")
          else -> {
            Column(
              modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                if (widgetType == WidgetType.RANDOM) "View a random image from your library or a specific album." else "View photos from this day in past years.",
                style = MaterialTheme.typography.bodyMedium
              )

              if (lastCrash != null) {
                SelectionContainer {
                  Text(
                    "This screen crashed last time. Please send a screenshot of this:\n" + lastCrash.lines().take(25).joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                      .clip(RoundedCornerShape(12.dp))
                      .background(MaterialTheme.colorScheme.errorContainer)
                      .padding(12.dp)
                  )
                }
              }

              // no connection warning
              if (state == WidgetConfigState.NO_CONNECTION) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Warning",
                    modifier = Modifier.size(24.dp)
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Text(
                    text = "No connection to the server is available. Please try again later.",
                    style = MaterialTheme.typography.bodyMedium
                  )
                }
              }

              if (widgetType == WidgetType.RANDOM) Column(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainer)
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text("Album")
                Dropdown(
                  items = availableAlbums,
                  selectedItem = selectedAlbum,
                  onItemSelected = { selectedAlbum = it },
                  enabled = (state != WidgetConfigState.NO_CONNECTION)
                )

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(text = "Show Album Name")
                  Switch(
                    checked = showAlbumName,
                    onCheckedChange = { showAlbumName = it },
                    enabled = (state != WidgetConfigState.NO_CONNECTION)
                  )
                }
              }

              AppearanceSettings(
                shape = shape,
                onShapeChange = { shape = it },
                layout = layout,
                onLayoutChange = { layout = it },
                showRefresh = showRefresh,
                onShowRefreshChange = { showRefresh = it },
                showBack = showBack,
                onShowBackChange = { showBack = it },
                refreshInterval = refreshInterval,
                onRefreshIntervalChange = { refreshInterval = it },
                collageCount = collageCount,
                onCollageCountChange = { collageCount = it },
                collageUniform = collageUniform,
                onCollageUniformChange = { collageUniform = it },
              )

              if (availablePeople.isNotEmpty()) {
                PeopleFilter(
                  loadThumbnail = { id -> api?.fetchPersonThumbnail(id) },
                  people = availablePeople,
                  selected = selectedPeople,
                  onSelectedChange = { selectedPeople = it },
                  match = peopleMatch,
                  onMatchChange = { peopleMatch = it },
                  exclusive = peopleExclusive,
                  onExclusiveChange = { peopleExclusive = it },
                )
              }
            }
          }
        }
      }
    }
  }
}


private const val MAX_VISIBLE_PEOPLE = 60
private const val CRASH_FILE = "widget_configure_crash.txt"

@Composable
private fun PeopleFilter(
  loadThumbnail: suspend (String) -> Bitmap?,
  people: List<Person>,
  selected: Set<String>,
  onSelectedChange: (Set<String>) -> Unit,
  match: PeopleMatch,
  onMatchChange: (PeopleMatch) -> Unit,
  exclusive: Boolean,
  onExclusiveChange: (Boolean) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val visiblePeople = people
    .filter { it.id in selected || it.name.contains(query.trim(), ignoreCase = true) }
    .take(MAX_VISIBLE_PEOPLE)

  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .background(MaterialTheme.colorScheme.surfaceContainer)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Text("People")
    Text(
      if (selected.isEmpty()) "Pick people to only show photos of them." else "${selected.size} selected",
      style = MaterialTheme.typography.bodySmall
    )

    PeopleMatch.entries.forEach { option ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onMatchChange(option) }
      ) {
        RadioButton(selected = match == option, onClick = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (option == PeopleMatch.ANY) "Any of them (OR)" else "All of them (AND)")
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Only these people")
        Text("Skip photos that also have anyone else", style = MaterialTheme.typography.bodySmall)
      }
      Switch(checked = exclusive, onCheckedChange = onExclusiveChange)
    }

    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      label = { Text("Search people") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )

    visiblePeople.forEach { person ->
      val isSelected = person.id in selected
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelectedChange(if (isSelected) selected - person.id else selected + person.id) }
      ) {
        Checkbox(checked = isSelected, onCheckedChange = null)
        Spacer(modifier = Modifier.width(8.dp))
        PersonAvatar(person.id, loadThumbnail)
        Spacer(modifier = Modifier.width(12.dp))
        Text(person.name)
      }
    }
  }
}

@Composable
private fun PersonAvatar(personId: String, loadThumbnail: suspend (String) -> Bitmap?) {
  val thumbnail by produceState<Bitmap?>(initialValue = personThumbnailCache[personId], personId) {
    if (value == null) {
      value = runCatching { loadThumbnail(personId) }.getOrNull()?.also { personThumbnailCache[personId] = it }
    }
  }

  Box(
    modifier = Modifier
      .size(44.dp)
      .clip(CircleShape)
      .background(MaterialTheme.colorScheme.surfaceVariant)
  ) {
    thumbnail?.let {
      Image(
        bitmap = it.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    }
  }
}

private val personThumbnailCache = mutableMapOf<String, Bitmap>()

@Composable
private fun AppearanceSettings(
  shape: WidgetShape,
  onShapeChange: (WidgetShape) -> Unit,
  layout: WidgetLayout,
  onLayoutChange: (WidgetLayout) -> Unit,
  showRefresh: Boolean,
  onShowRefreshChange: (Boolean) -> Unit,
  showBack: Boolean,
  onShowBackChange: (Boolean) -> Unit,
  refreshInterval: RefreshInterval,
  onRefreshIntervalChange: (RefreshInterval) -> Unit,
  collageCount: Int,
  onCollageCountChange: (Int) -> Unit,
  collageUniform: Boolean,
  onCollageUniformChange: (Boolean) -> Unit,
) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .background(MaterialTheme.colorScheme.surfaceContainer)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Text("Appearance")

    Text("Change photo", style = MaterialTheme.typography.bodySmall)
    Dropdown(
      items = RefreshInterval.entries.map { DropdownItem(it.label, it.name) },
      selectedItem = DropdownItem(refreshInterval.label, refreshInterval.name),
      onItemSelected = { item -> RefreshInterval.entries.firstOrNull { it.name == item.id }?.let(onRefreshIntervalChange) }
    )
    if (refreshInterval == RefreshInterval.ONE_MINUTE || refreshInterval == RefreshInterval.FIVE_MINUTES) {
      Text(
        "Android may wait longer while the phone is idle to save battery.",
        style = MaterialTheme.typography.bodySmall
      )
    }

    Text("Layout", style = MaterialTheme.typography.bodySmall)
    Dropdown(
      items = WidgetLayout.entries.map { DropdownItem(it.label, it.name) },
      selectedItem = DropdownItem(layout.label, layout.name),
      onItemSelected = { item -> WidgetLayout.entries.firstOrNull { it.name == item.id }?.let(onLayoutChange) }
    )

    if (layout == WidgetLayout.SINGLE) {
      Text("Shape", style = MaterialTheme.typography.bodySmall)
      Dropdown(
        items = WidgetShape.entries.map { DropdownItem(it.label, it.name) },
        selectedItem = DropdownItem(shape.label, shape.name),
        onItemSelected = { item -> WidgetShape.entries.firstOrNull { it.name == item.id }?.let(onShapeChange) }
      )
    } else {
      Text("Number of photos", style = MaterialTheme.typography.bodySmall)
      Dropdown(
        items = kCollageCountOptions.map { DropdownItem("$it photos", it.toString()) },
        selectedItem = DropdownItem("$collageCount photos", collageCount.toString()),
        onItemSelected = { item -> item.id.toIntOrNull()?.let(onCollageCountChange) }
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Same size photos")
          Text("Turn off for a mix of big and small photos", style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = collageUniform, onCheckedChange = onCollageUniformChange)
      }

      Text("Tap any photo in the collage to open just that photo.", style = MaterialTheme.typography.bodySmall)
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Refresh button")
        Text("Bottom right: load a new photo", style = MaterialTheme.typography.bodySmall)
      }
      Switch(checked = showRefresh, onCheckedChange = onShowRefreshChange)
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Back button")
        Text("Bottom left: show the previous photo", style = MaterialTheme.typography.bodySmall)
      }
      Switch(checked = showBack, onCheckedChange = onShowBackChange)
    }
  }
}
