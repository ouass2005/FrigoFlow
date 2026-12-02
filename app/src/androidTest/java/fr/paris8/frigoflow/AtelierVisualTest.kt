package fr.paris8.frigoflow

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inspector.WindowInspector
import androidx.compose.ui.window.DialogWindowProvider
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.ui.inventory.*
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import org.junit.Rule
import org.junit.Test

class AtelierVisualTest {
    @get:Rule val compose = createComposeRule()
    @Test fun captureFormAndSelectorsAcrossThemesAndNarrowWidth() {
        var dark by mutableStateOf(false)
        var narrow by mutableStateOf(false)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(if (narrow) density.density * 1.28f else density.density, if (narrow) 1.15f else 1f)) {
                FrigoFlowTheme(darkTheme = dark) {
                    InventoryScreen(InventoryState.Ready(emptyList()), { _, _, _, _ -> SaveResult.SAVED }, { _, _, _, _, _ -> SaveResult.SAVED }, { SaveResult.SAVED }, {}, prefillName = "Produit de démonstration", onSaveDetailed = { SaveResult.SAVED })
                }
            }
        }
        val directory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("atelier-visual-test").apply { mkdirs() }
        fun capture(name: String, marker: String = "Enregistrer") {
            compose.onNodeWithText(marker).assertIsDisplayed()
            fun dialogWindow(view: View): Window? {
                if (view is DialogWindowProvider) return view.window
                if (view is ViewGroup) for (index in 0 until view.childCount) dialogWindow(view.getChildAt(index))?.let { return it }
                return null
            }
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val copied = CountDownLatch(1)
            var bitmap: Bitmap? = null
            var status = -1
            instrumentation.runOnMainSync {
                val window = WindowInspector.getGlobalWindowViews().mapNotNull { dialogWindow(it) }.last()
                bitmap = Bitmap.createBitmap(window.decorView.width, window.decorView.height, Bitmap.Config.ARGB_8888)
                PixelCopy.request(window, requireNotNull(bitmap), { status = it; copied.countDown() }, Handler(Looper.getMainLooper()))
            }
            assertTrue(copied.await(10, TimeUnit.SECONDS))
            assertEquals(PixelCopy.SUCCESS, status)
            directory.resolve(name).outputStream().use { requireNotNull(bitmap).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        compose.onNodeWithText("Enregistrer").assertIsDisplayed()
        capture("form-light.png")
        compose.onNodeWithTag("category_picker").performScrollTo().performClick()
        compose.onNodeWithText("Fruits et légumes").performScrollTo().assertIsDisplayed()
        capture("selector-light.png", "Fruits et légumes")
        compose.onNodeWithText("Fruits et légumes").performClick()
        compose.runOnIdle { dark = true }
        compose.onNodeWithText("Enregistrer").assertIsDisplayed()
        capture("form-dark.png")
        compose.runOnIdle { narrow = true }
        compose.onNodeWithText("Enregistrer").assertIsDisplayed()
        compose.onNodeWithTag("category_picker").performScrollTo().assertIsDisplayed()
        capture("form-narrow.png")
        compose.onNodeWithText("Nom du produit").performScrollTo().performClick()
        compose.onNodeWithText("Nom du produit").performTextReplacement("Produit au clavier")
        compose.onNodeWithText("Enregistrer").assertIsDisplayed()
        capture("form-keyboard.png")
    }
}
