package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.DEFAULT_GAS_URL
import com.example.data.model.UserProfile
import org.json.JSONObject

class LocalSessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("agrobangla_session", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString("auth_token", null)
        set(value) = prefs.edit().putString("auth_token", value).apply()

    var language: AppLanguage
        get() = if (prefs.getString("language", "en") == "bn") AppLanguage.BN else AppLanguage.EN
        set(value) = prefs.edit().putString("language", value.code).apply()

    var gasWebAppUrl: String
        get() = prefs.getString("gas_web_app_url", DEFAULT_GAS_URL)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_GAS_URL
        set(value) = prefs.edit().putString("gas_web_app_url", value.trim().ifBlank { DEFAULT_GAS_URL }).apply()

    var darkMode: Boolean
        get() = prefs.getBoolean("dark_mode", false)
        set(value) = prefs.edit().putBoolean("dark_mode", value).apply()

    fun saveUser(user: UserProfile?) {
        if (user == null) {
            prefs.edit().remove("user_json").apply()
            return
        }
        val json = JSONObject().apply {
            put("id", user.id)
            put("name", user.name)
            put("email", user.email)
            put("phone", user.phone)
            put("role", user.role)
            put("status", user.status)
            put("division", user.division)
            put("district", user.district)
            put("upazila", user.upazila)
            put("bio", user.bio)
            put("joinedDate", user.joinedDate)
        }
        prefs.edit().putString("user_json", json.toString()).apply()
    }

    fun loadUser(): UserProfile? {
        val raw = prefs.getString("user_json", null) ?: return null
        return runCatching {
            val j = JSONObject(raw)
            UserProfile(
                id = j.optString("id", "u1"),
                name = j.optString("name", "Farmer"),
                email = j.optString("email", ""),
                phone = j.optString("phone", ""),
                role = j.optString("role", "farmer").ifBlank { "farmer" },
                status = j.optString("status", "active"),
                division = j.optString("division", "Dhaka"),
                district = j.optString("district", "Gazipur"),
                upazila = j.optString("upazila", "Sreepur"),
                bio = j.optString("bio", ""),
                joinedDate = j.optString("joinedDate", "2026-01-01")
            )
        }.getOrNull()
    }

    fun clearAuth() {
        prefs.edit().remove("auth_token").remove("user_json").apply()
    }
}
