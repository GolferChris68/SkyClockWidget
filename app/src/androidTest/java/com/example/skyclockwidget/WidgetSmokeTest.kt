package com.example.skyclockwidget

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.widget.RemoteViews
import com.example.skyclockwidget.data.WidgetState
import com.example.skyclockwidget.widget.SkyClockWidgetProvider
import com.example.skyclockwidget.widget.WidgetRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetSmokeTest {

    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.skyclockwidget", appContext.packageName)
    }

    @Test
    fun widgetProviderIsRegistered() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = AppWidgetManager.getInstance(context)
        val infoList = manager.installedProviders
        val found = infoList.any {
            it.provider == ComponentName(context, SkyClockWidgetProvider::class.java)
        }
        assertTrue("SkyClockWidgetProvider should be registered", found)
    }

    @Test
    fun remoteViewsInflateWithoutCrash() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val state = WidgetState.placeholder("Portland, OR").copy(
            temperatureF = 72f,
            conditionLabel = "Clear",
            iconResName = "ic_clear_day",
        )
        val views: RemoteViews = WidgetRenderer.buildRemoteViews(context, state)
        assertNotNull(views)
    }
}
