package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppLanguage
import com.example.util.LocaleHelper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Coordinates", appName)
    }

    @Test
    fun `localization switches cleanly across all supported languages`() {
        val base = ApplicationProvider.getApplicationContext<Context>()

        val enCtx = LocaleHelper.wrapContext(base, AppLanguage.EN)
        assertEquals("Dashboard", enCtx.getString(R.string.nav_dashboard))
        assertEquals("Weather", enCtx.getString(R.string.nav_weather))

        val zhCtx = LocaleHelper.wrapContext(base, AppLanguage.ZH)
        assertEquals("仪表盘", zhCtx.getString(R.string.nav_dashboard))
        assertEquals("天气", zhCtx.getString(R.string.nav_weather))

        val zhTwCtx = LocaleHelper.wrapContext(base, AppLanguage.ZH_TW)
        assertEquals("儀表板", zhTwCtx.getString(R.string.nav_dashboard))
        assertEquals("天氣", zhTwCtx.getString(R.string.nav_weather))

        val frCtx = LocaleHelper.wrapContext(base, AppLanguage.FR)
        assertEquals("Boussole", frCtx.getString(R.string.nav_compass))
        assertEquals("Météo", frCtx.getString(R.string.nav_weather))

        val deCtx = LocaleHelper.wrapContext(base, AppLanguage.DE)
        assertEquals("Kompass", deCtx.getString(R.string.nav_compass))

        val esCtx = LocaleHelper.wrapContext(base, AppLanguage.ES)
        assertEquals("Brújula", esCtx.getString(R.string.nav_compass))

        val arCtx = LocaleHelper.wrapContext(base, AppLanguage.AR)
        assertEquals("البوصلة", arCtx.getString(R.string.nav_compass))

        val jaCtx = LocaleHelper.wrapContext(base, AppLanguage.JA)
        assertEquals("コンパス", jaCtx.getString(R.string.nav_compass))

        val koCtx = LocaleHelper.wrapContext(base, AppLanguage.KO)
        assertEquals("나침반", koCtx.getString(R.string.nav_compass))

        val ptCtx = LocaleHelper.wrapContext(base, AppLanguage.PT)
        assertEquals("Bússola", ptCtx.getString(R.string.nav_compass))

        val itCtx = LocaleHelper.wrapContext(base, AppLanguage.IT)
        assertEquals("Bussola", itCtx.getString(R.string.nav_compass))
    }
}
