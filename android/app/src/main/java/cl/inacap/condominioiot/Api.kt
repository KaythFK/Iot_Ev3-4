package cl.inacap.condominioiot

import android.content.Context
import android.net.Uri
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.VolleyError
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

object Api {
    const val BASE_URL = "http://TU_IP_ELASTICA/api/"

    private var cola: RequestQueue? = null

    private fun cola(ctx: Context): RequestQueue =
        cola ?: Volley.newRequestQueue(ctx.applicationContext).also { cola = it }

    fun get(
        ctx: Context,
        recurso: String,
        params: Map<String, String>,
        ok: (JSONObject) -> Unit,
        fallo: (String) -> Unit
    ) {
        val uri = Uri.parse(BASE_URL + recurso).buildUpon()
        params.forEach { (k, v) -> uri.appendQueryParameter(k, v) }
        enviar(ctx, StringRequest(Request.Method.GET, uri.toString(),
            { procesar(it, ok, fallo) }, { fallo(mensajeError(it)) }))
    }

    fun post(
        ctx: Context,
        recurso: String,
        params: Map<String, String>,
        ok: (JSONObject) -> Unit,
        fallo: (String) -> Unit
    ) {
        val req = object : StringRequest(Method.POST, BASE_URL + recurso,
            { procesar(it, ok, fallo) }, { fallo(mensajeError(it)) }) {
            override fun getParams(): Map<String, String> = params
        }
        enviar(ctx, req)
    }

    private fun enviar(ctx: Context, req: StringRequest) {
        req.retryPolicy = DefaultRetryPolicy(5000, 0, 1f)
        cola(ctx).add(req)
    }

    private fun procesar(texto: String, ok: (JSONObject) -> Unit, fallo: (String) -> Unit) {
        try {
            val json = JSONObject(texto)
            if (json.optBoolean("ok")) ok(json) else fallo(json.optString("mensaje", "Error desconocido"))
        } catch (e: Exception) {
            fallo("Respuesta no válida del servidor")
        }
    }

    private fun mensajeError(error: VolleyError): String {
        val datos = error.networkResponse?.data ?: return "Sin conexión con el servidor"
        return try {
            JSONObject(String(datos)).optString("mensaje", "Error del servidor")
        } catch (e: Exception) {
            "Error del servidor (${error.networkResponse.statusCode})"
        }
    }
}
