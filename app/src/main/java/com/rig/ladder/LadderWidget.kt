package com.rig.ladder

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class LadderWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { for (id in ids) m.updateAppWidget(id, views(c)) }

    companion object {
        fun views(c: Context): RemoteViews {
            val r = Ladder.compute(c); val st = r.steps[r.cur]
            val v = RemoteViews(c.packageName, R.layout.widget)
            v.setTextViewText(R.id.overall, "${(r.overall * 100).toInt()}%")
            v.setTextViewText(R.id.cleared, "${r.cleared}/${r.steps.size} cleared")
            v.setTextViewText(R.id.level, "${(st.p * 100).toInt()}%")
            val nx = r.steps.getOrNull(r.cur + 1)
            v.setTextViewText(R.id.next, if (nx != null) "Up next: ${nx.title}" else "Last level")
            v.setTextViewText(R.id.eta, "\$30K by ${Ladder.eta(c)}")
            v.setTextViewText(R.id.name, "Lv ${r.cur + 1}: ${st.title}")
            v.setProgressBar(R.id.sbar, 1000, (st.p * 1000).toInt(), false)
            v.setTextViewText(R.id.left, "${Ladder.money(st.have)} of ${Ladder.money(st.need)}")
            val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.root, pi)
            return v
        }
        fun refresh(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, LadderWidget::class.java))
            for (id in ids) m.updateAppWidget(id, views(c))
        }
    }
}
