package app.alextran.immich.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import androidx.core.net.toUri
import androidx.datastore.preferences.core.MutablePreferences
import androidx.glance.*
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.alextran.immich.R
import app.alextran.immich.widget.model.*
import java.io.File
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.random.Random

class PhotoWidget : GlanceAppWidget() {
  override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    provideContent {
      val prefs = currentState<MutablePreferences>()
      val display = WidgetDisplayStore.current(prefs)
      val shape = WidgetShape.entries.firstOrNull { it.name == prefs[kShape] } ?: WidgetShape.ROUNDED
      val layout = WidgetLayout.entries.firstOrNull { it.name == prefs[kLayout] } ?: WidgetLayout.SINGLE
      val showRefresh = prefs[kShowRefreshButton] == true
      val showBack = prefs[kShowBackButton] == true && WidgetDisplayStore.history(prefs).isNotEmpty()
      val size = LocalSize.current
      val aspectRatio = if (size.height.value > 0f) size.width.value / size.height.value else 1f

      val images = display?.images.orEmpty().mapNotNull { image ->
        val file = File(context.cacheDir, imageFilename(image.uuid))
        if (!file.exists()) return@mapNotNull null
        val maxSize = if (layout == WidgetLayout.COLLAGE) (if ((display?.images?.size ?: 1) > 4) 300 else 400) else 800
        loadScaledBitmap(file, maxSize, maxSize)?.let { it to image.deeplink }
      }

      if (images.isEmpty()) {
        Placeholder(prefs[kWidgetState] == WidgetState.LOG_IN.toString())
      } else Box(modifier = GlanceModifier.fillMaxSize()) {
        if (layout == WidgetLayout.COLLAGE && images.size > 1) {
          Collage(
            context,
            images,
            uniform = prefs[kCollageUniform] ?: true,
            seed = display?.images?.firstOrNull()?.uuid?.hashCode() ?: 0
          )
        } else {
          SinglePhoto(context, images.first(), shape, aspectRatio)
        }

        val subtitle = display?.subtitle
        if (!subtitle.isNullOrBlank()) {
          Column(
            verticalAlignment = Alignment.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = GlanceModifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, bottom = if (showBack || showRefresh) 48.dp else 12.dp)
          ) {
            Text(
              text = subtitle,
              style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp),
              modifier = GlanceModifier
                .background(ColorProvider(Color(0x99000000)))
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .cornerRadius(8.dp)
            )
          }
        }

        if (showBack) {
          OverlayButton(R.drawable.widget_ic_back, "Previous photo", actionRunCallback<PreviousWidgetImageAction>(), Alignment.BottomStart)
        }
        if (showRefresh) {
          OverlayButton(R.drawable.widget_ic_refresh, "New photo", actionRunCallback<RefreshWidgetAction>(), Alignment.BottomEnd)
        }
      }
    }
  }
}

private fun openAsset(context: Context, deeplink: String): Action = actionStartActivity(
  Intent(Intent.ACTION_VIEW, deeplink.ifBlank { "immich://" }.toUri())
    .setPackage(context.packageName)
    .putExtra("from_widget", true)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
)

@Composable
private fun SinglePhoto(context: Context, image: Pair<Bitmap, String>, shape: WidgetShape, aspectRatio: Float) {
  val (bitmap, deeplink) = image
  val shaped = applyShape(bitmap, shape, aspectRatio, 700)
  val modifier = GlanceModifier.fillMaxSize().clickable(openAsset(context, deeplink))

  if (shape == WidgetShape.ROUNDED) {
    Image(
      provider = ImageProvider(shaped),
      contentDescription = "Widget Image",
      contentScale = ContentScale.Crop,
      modifier = modifier.background(GlanceTheme.colors.background).cornerRadius(16.dp)
    )
  } else {
    Image(
      provider = ImageProvider(shaped),
      contentDescription = "Widget Image",
      contentScale = ContentScale.Fit,
      modifier = modifier
    )
  }
}

@Composable
private fun Collage(context: Context, images: List<Pair<Bitmap, String>>, uniform: Boolean, seed: Int) {
  if (uniform) {
    val columns = ceil(sqrt(images.size.toDouble())).toInt()
    Column(modifier = GlanceModifier.fillMaxSize()) {
      images.chunked(columns).forEach { row ->
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
          row.forEach { image -> CollageTile(context, image, GlanceModifier.defaultWeight().fillMaxHeight()) }
        }
      }
    }
  } else {
    MosaicGroup(context, images, horizontal = Random(seed).nextBoolean(), random = Random(seed), modifier = GlanceModifier.fillMaxSize())
  }
}

@Composable
private fun MosaicGroup(
  context: Context,
  images: List<Pair<Bitmap, String>>,
  horizontal: Boolean,
  random: Random,
  modifier: GlanceModifier,
) {
  if (images.size == 1) {
    CollageTile(context, images.first(), modifier)
  } else {
    MosaicSplit(context, images, horizontal, random, modifier)
  }
}

@Composable
private fun MosaicSplit(
  context: Context,
  images: List<Pair<Bitmap, String>>,
  horizontal: Boolean,
  random: Random,
  modifier: GlanceModifier,
) {
  val splitAt = if (images.size == 2) 1 else random.nextInt(1, images.size)
  val first = images.take(splitAt)
  val second = images.drop(splitAt)
  val firstHorizontal = random.nextBoolean()
  val secondHorizontal = random.nextBoolean()

  if (horizontal) {
    Row(modifier = modifier) {
      MosaicGroup(context, first, firstHorizontal, random, GlanceModifier.defaultWeight().fillMaxHeight())
      MosaicGroup(context, second, secondHorizontal, random, GlanceModifier.defaultWeight().fillMaxHeight())
    }
  } else {
    Column(modifier = modifier) {
      MosaicGroup(context, first, firstHorizontal, random, GlanceModifier.defaultWeight().fillMaxWidth())
      MosaicGroup(context, second, secondHorizontal, random, GlanceModifier.defaultWeight().fillMaxWidth())
    }
  }
}

@Composable
private fun CollageTile(context: Context, image: Pair<Bitmap, String>, modifier: GlanceModifier) {
  val (bitmap, deeplink) = image
  Box(modifier = modifier.padding(2.dp)) {
    Image(
      provider = ImageProvider(bitmap),
      contentDescription = "Widget Image",
      contentScale = ContentScale.Crop,
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(12.dp)
        .clickable(openAsset(context, deeplink))
    )
  }
}

@Composable
private fun OverlayButton(icon: Int, description: String, action: Action, alignment: Alignment) {
  Box(
    modifier = GlanceModifier.fillMaxSize().padding(8.dp),
    contentAlignment = alignment
  ) {
    Box(
      modifier = GlanceModifier
        .size(34.dp)
        .background(ColorProvider(Color(0x80000000)))
        .cornerRadius(17.dp)
        .clickable(action),
      contentAlignment = Alignment.Center
    ) {
      Image(
        provider = ImageProvider(icon),
        contentDescription = description,
        modifier = GlanceModifier.size(20.dp)
      )
    }
  }
}

@Composable
private fun Placeholder(needsLogin: Boolean) {
  Column(
    modifier = GlanceModifier.fillMaxSize().background(GlanceTheme.colors.background),
    verticalAlignment = Alignment.CenterVertically,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Image(
      provider = ImageProvider(R.drawable.splash),
      contentDescription = null,
    )

    if (needsLogin) {
      Box(
        modifier = GlanceModifier.fillMaxWidth().padding(16.dp),
        contentAlignment = Alignment.Center
      ) {
        Text("Log in to your Immich server", style = TextStyle(textAlign = TextAlign.Center, color = GlanceTheme.colors.primary))
      }
    } else {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = GlanceModifier.fillMaxWidth().padding(16.dp)
      ) {
        CircularProgressIndicator(modifier = GlanceModifier.size(12.dp))
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text("Loading widget...", style = TextStyle(textAlign = TextAlign.Center, color = GlanceTheme.colors.primary))
      }
    }
  }
}
