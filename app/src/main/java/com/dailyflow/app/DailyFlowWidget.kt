package com.dailyflow.app

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import org.json.JSONArray

class DailyFlowWidget: AppWidgetProvider() {
 override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
  val prefs=context.getSharedPreferences("dailyflow",0)
  val raw=prefs.getString("tasks","[]") ?: "[]"
  val tasks=try{JSONArray(raw)}catch(_:Exception){JSONArray()}
  val pending=mutableListOf<String>()
  for(i in 0 until tasks.length()) { val o=tasks.optJSONObject(i) ?: continue; if(!o.optBoolean("done")) pending.add(o.optString("title")) }
  ids.forEach { id ->
   val views=RemoteViews(context.packageName,R.layout.dailyflow_widget)
   views.setTextViewText(R.id.widget_count,"${pending.size} tasks left")
   views.setTextViewText(R.id.widget_task_1,pending.getOrNull(0) ?: "All caught up!")
   views.setTextViewText(R.id.widget_task_2,pending.getOrNull(1) ?: "")
   val launch=context.packageManager.getLaunchIntentForPackage(context.packageName)
   if(launch!=null) { val pi=android.app.PendingIntent.getActivity(context,id,launch,android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE); views.setOnClickPendingIntent(R.id.widget_root,pi) }
   manager.updateAppWidget(id,views)
  }
 }
}
