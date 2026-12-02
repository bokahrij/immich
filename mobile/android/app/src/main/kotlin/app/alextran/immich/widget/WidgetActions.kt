package app.alextran.immich.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import app.alextran.immich.widget.model.*

class RefreshWidgetAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
    val widgetType = WidgetType.entries.firstOrNull { it.name == prefs[kWidgetType] } ?: WidgetType.RANDOM
    val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
    ImageDownloadWorker.singleShot(context, appWidgetId, widgetType)
  }
}

class PreviousWidgetImageAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    updateAppWidgetState(context, glanceId) { prefs ->
      WidgetDisplayStore.goBack(context, prefs)
    }
    PhotoWidget().update(context, glanceId)
  }
}
