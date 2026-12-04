package cl.inacap.condominioiot

import android.content.Context
import org.json.JSONObject

class Sesion(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    val activa get() = idUsuario > 0
    val idUsuario get() = prefs.getInt("id_usuario", 0)
    val nombre get() = prefs.getString("nombre", "") ?: ""
    val rol get() = prefs.getString("rol", "") ?: ""
    val departamento get() = prefs.getString("departamento", "") ?: ""
    val esAdmin get() = rol == "ADMINISTRADOR"

    fun guardar(usuario: JSONObject) {
        prefs.edit()
            .putInt("id_usuario", usuario.getInt("id_usuario"))
            .putString("nombre", usuario.getString("nombre"))
            .putString("rol", usuario.getString("rol"))
            .putString("departamento", usuario.getString("departamento"))
            .apply()
    }

    fun cerrar() {
        prefs.edit().clear().apply()
    }
}
