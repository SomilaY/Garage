package com.potplant.garage.widget

import android.content.Context
import android.content.ComponentName
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.potplant.garage.MainActivity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

// A widget isn't a normal Hilt-managed class, so we use an "entry point":
// a side door that lets non-Hilt code ask Hilt for something.
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun widgetDataProvider(): WidgetDataProvider
}

class GarageWidget : GlanceAppWidget() {

    // Called whenever the widget needs (re)drawing.
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val provider = EntryPointAccessors
            .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
            .widgetDataProvider()
        val data = provider.load()          // fetch BEFORE drawing

        provideContent { WidgetContent(data, context) }
    }
}

// The widget's "front door" that Android talks to (registered in the manifest).
class GarageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GarageWidget()
}

// Widgets can't use our normal theme or fonts, so colours are spelled out here.
private val Surface = Color(0xFF11151A)
private val White = Color(0xFFFFFFFF)
private val Grey = Color(0xFFA5ADB8)
private val Teal = Color(0xFF00D1B2)
private val Amber = Color(0xFFFFB020)
private val Red = Color(0xFFFF4E5D)

@Composable
private fun WidgetContent(data: WidgetData?, context: Context) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Surface))
            .cornerRadius(24.dp)                              // rounded corners (Android 12+)
            .padding(16.dp)
            .clickable(actionStartActivity(ComponentName(context, MainActivity::class.java))), // tap opens the app
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        if (data == null) {
            Text("Open Garage to add your car", style = TextStyle(color = ColorProvider(Grey), fontSize = 14.sp))
        } else {
            val deadline = data.deadline

            // Work out the big text, the small caption and the colour from how close the deadline is.
            val (big, small, color) = when {
                deadline == null -> Triple("All clear", "No deadlines set", Teal)
                deadline.daysRemaining < 0 -> Triple("Overdue", "${deadline.label} · ${-deadline.daysRemaining} days", Red)
                deadline.daysRemaining == 0L -> Triple("Today", deadline.label, Red)
                deadline.daysRemaining <= 14 -> Triple("${deadline.daysRemaining} days", "until ${deadline.label}", Amber)
                else -> Triple("${deadline.daysRemaining} days", "until ${deadline.label}", Teal)
            }

            Text(
                data.carName,
                style = TextStyle(color = ColorProvider(Grey), fontSize = 12.sp)
            )
            Spacer(GlanceModifier.height(6.dp))
            Text(
                big,
                style = TextStyle(color = ColorProvider(color), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            )
            Text(small, style = TextStyle(color = ColorProvider(White), fontSize = 13.sp))
            Spacer(GlanceModifier.height(8.dp))
            Text(
                text = data.fuelLevelPercent?.let { "Fuel ~$it%" } ?: "Fuel —",
                style = TextStyle(color = ColorProvider(Grey), fontSize = 12.sp)
            )
        }
    }
}