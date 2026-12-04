package cl.inacap.condominioiot

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import org.json.JSONObject

class EventoAdapter(private val ctx: Context, val eventos: MutableList<JSONObject>) : BaseAdapter() {

    override fun getCount() = eventos.size
    override fun getItem(position: Int) = eventos[position]
    override fun getItemId(position: Int) = eventos[position].optLong("id_evento")

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val vista = convertView ?: LayoutInflater.from(ctx).inflate(R.layout.item_evento, parent, false)
        val e = eventos[position]
        val tipo = e.optString("tipo_evento")
        val permitido = e.optString("resultado") == "PERMITIDO"

        Estilo.pintarIcono(
            vista.findViewById(R.id.fondoIcono),
            vista.findViewById<ImageView>(R.id.imgIcono),
            icono(tipo, permitido),
            if (permitido) R.color.verde else R.color.rojo,
            if (permitido) R.color.verdeClaro else R.color.rojoClaro
        )
        vista.findViewById<TextView>(R.id.lblTitulo).text = e.optString("nombre_usuario")
        vista.findViewById<TextView>(R.id.lblDetalle).text = listOf(
            textoTipo(tipo),
            texto(e, "tipo_sensor")?.lowercase()?.replaceFirstChar { it.uppercase() },
            texto(e, "codigo")
        ).filterNotNull().joinToString(" · ")
        vista.findViewById<TextView>(R.id.lblFecha).text = e.optString("fecha_hora")
        Estilo.pintarChip(vista.findViewById(R.id.lblResultado), if (permitido) "VÁLIDO" else "FALLIDO")
        return vista
    }

    companion object {
        fun textoTipo(tipo: String) = when (tipo) {
            "ACCESO_VALIDO" -> "Acceso con sensor"
            "ACCESO_RECHAZADO" -> "Acceso rechazado"
            "APERTURA_APP" -> "Apertura desde app"
            "CIERRE_APP" -> "Cierre desde app"
            else -> tipo
        }

        fun icono(tipo: String, permitido: Boolean) = when (tipo) {
            "APERTURA_APP" -> R.drawable.ic_lock_open
            "CIERRE_APP" -> R.drawable.ic_lock
            else -> if (permitido) R.drawable.ic_check else R.drawable.ic_close
        }

        fun texto(e: JSONObject, campo: String) =
            e.optString(campo).takeIf { it.isNotEmpty() && it != "null" }
    }
}
