package cl.inacap.condominioiot

import android.app.Activity
import android.app.Application
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.core.view.WindowCompat

/**
 * Hace que el color de la app llegue de borde a borde: la barra de estado (arriba) y la de
 * navegación (abajo) siguen visibles, pero transparentes, con el fondo de la app por detrás.
 */
class App : Application() {

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, estado: Bundle?) = bordeABorde(activity)
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, estado: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    @Suppress("DEPRECATION")
    private fun bordeABorde(activity: Activity) {
        val ventana = activity.window
        WindowCompat.setDecorFitsSystemWindows(ventana, false)
        ventana.statusBarColor = Color.TRANSPARENT
        ventana.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Sin el velo gris que Android pone detrás de los botones de navegación
            ventana.isNavigationBarContrastEnforced = false
            ventana.isStatusBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // También se pinta la zona de la cámara frontal
            ventana.attributes = ventana.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        // Íconos de navegación oscuros sobre el fondo claro de la app.
        // Los de la barra de estado los define cada tema (windowLightStatusBar).
        WindowCompat.getInsetsController(ventana, ventana.decorView).isAppearanceLightNavigationBars = true
    }
}
