package cl.inacap.condominioiot

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.appbar.MaterialToolbar
import android.content.res.ColorStateList
import android.view.View
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.SimpleAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.widget.TextView
import androidx.core.content.ContextCompat

object Estilo {

    fun prepararPantalla(activity: Activity) {
        val raiz = activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        val barra = activity.findViewById<MaterialToolbar>(R.id.barra)
        barra?.title = activity.title
        barra?.setNavigationOnClickListener { activity.finish() }
        val inferiorOriginal = raiz.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(raiz) { vista, insets ->
            // El fondo pasa por detrás de las barras; solo el contenido se aparta de ellas
            val sistema = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime() or
                    WindowInsetsCompat.Type.displayCutout()
            )
            barra?.updatePadding(top = sistema.top)
            vista.updatePadding(bottom = inferiorOriginal + sistema.bottom)
            insets
        }
    }

    fun pintarIcono(fondo: View, imagen: ImageView, icono: Int, color: Int, colorFondo: Int) {
        val ctx = fondo.context
        fondo.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, colorFondo))
        imagen.setImageResource(icono)
        imagen.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, color))
    }

    fun pintarChip(chip: TextView, texto: String) {
        val (color, fondo) = coloresEstado(texto)
        chip.text = texto
        chip.setTextColor(ContextCompat.getColor(chip.context, color))
        chip.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(chip.context, fondo))
    }

    fun coloresEstado(estado: String) = when (estado.uppercase()) {
        "ACTIVO", "PERMITIDO", "VÁLIDO" -> R.color.verde to R.color.verdeClaro
        "INACTIVO" -> R.color.textoSuave to R.color.grisClaro
        "PERDIDO" -> R.color.ambar to R.color.ambarClaro
        else -> R.color.rojo to R.color.rojoClaro
    }

    data class Opcion(val texto: String, val icono: Int, val color: Int, val fondo: Int, val peligrosa: Boolean = false)

    fun mostrarOpciones(ctx: Context, titulo: String, opciones: List<Opcion>, alElegir: (Int) -> Unit) {
        val adaptador = object : ArrayAdapter<Opcion>(ctx, R.layout.item_opcion, opciones) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val vista = convertView ?: LayoutInflater.from(ctx).inflate(R.layout.item_opcion, parent, false)
                val opcion = opciones[position]
                pintarIcono(vista.findViewById(R.id.fondoOpcion), vista.findViewById(R.id.imgOpcion),
                    opcion.icono, opcion.color, opcion.fondo)
                vista.findViewById<TextView>(R.id.lblOpcion).apply {
                    text = opcion.texto
                    setTextColor(ContextCompat.getColor(ctx, if (opcion.peligrosa) R.color.rojo else R.color.texto))
                }
                return vista
            }
        }
        MaterialAlertDialogBuilder(ctx)
            .setTitle(titulo)
            .setAdapter(adaptador) { _, i -> alElegir(i) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    fun adaptadorTarjetas(ctx: Context, filas: List<Map<String, Any>>): SimpleAdapter {
        val adaptador = SimpleAdapter(
            ctx, filas, R.layout.item_tarjeta,
            arrayOf("titulo", "detalle", "estado", "icono"),
            intArrayOf(R.id.lblTitulo, R.id.lblDetalle, R.id.lblEstado, R.id.imgIcono)
        )
        adaptador.setViewBinder { vista, dato, _ ->
            if (vista.id == R.id.lblEstado) {
                pintarChip(vista as TextView, dato.toString())
                true
            } else {
                false
            }
        }
        return adaptador
    }
}
