package cl.inacap.condominioiot

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.airbnb.lottie.LottieAnimationView

/** Pantalla de bienvenida: flor de sakura girando y el nombre de la app. */
class InicioActivity : AppCompatActivity() {

    private val espera = Handler(Looper.getMainLooper())
    private val continuar = Runnable {
        startActivity(Intent(this, LoginActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)

        // "IoT" en rojo
        val texto = SpannableString("Condominio IoT")
        texto.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color.shu)),
            11, texto.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        findViewById<TextView>(R.id.txtMarca).text = texto

        val marca = findViewById<android.view.View>(R.id.marca)
        marca.translationY = 8 * resources.displayMetrics.density

        // La cuenta parte cuando la flor ya está cargada, para que siempre se alcance a ver
        val flor = findViewById<LottieAnimationView>(R.id.animFlor)
        flor.setFailureListener { espera.post(continuar) }
        flor.addLottieOnCompositionLoadedListener {
            if (iniciado) return@addLottieOnCompositionLoadedListener
            iniciado = true
            espera.removeCallbacks(continuar)
            // El nombre aparece suave después de la flor
            marca.animate().alpha(1f).translationY(0f).setStartDelay(400).setDuration(900).start()
            espera.postDelayed(continuar, DURACION_MS)
        }
        // Respaldo por si la animación nunca carga
        espera.postDelayed(continuar, RESPALDO_MS)
    }

    private var iniciado = false

    override fun onDestroy() {
        espera.removeCallbacks(continuar)
        super.onDestroy()
    }

    companion object {
        private const val DURACION_MS = 2600L
        private const val RESPALDO_MS = 6000L
    }
}
