package com.accessmap.app.sos

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class EmergencyContact(val name: String, val phone: String)

/**
 * Stores the user's name and emergency contacts on this phone only.
 * Nothing is uploaded anywhere.
 */
class EmergencyContactStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("accessmap_sos", Context.MODE_PRIVATE)

    var userName: String
        get() = prefs.getString(KEY_NAME, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_NAME, value.trim()).apply()
        }

    fun getContacts(): List<EmergencyContact> {
        val raw = prefs.getString(KEY_CONTACTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length())
                .map { i ->
                    val obj = array.getJSONObject(i)
                    EmergencyContact(obj.optString("name"), obj.optString("phone"))
                }
                .filter { it.phone.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveContacts(contacts: List<EmergencyContact>) {
        val array = JSONArray()
        contacts.forEach { contact ->
            array.put(
                JSONObject()
                    .put("name", contact.name)
                    .put("phone", contact.phone)
            )
        }
        prefs.edit().putString(KEY_CONTACTS, array.toString()).apply()
    }

    private companion object {
        const val KEY_NAME = "user_name"
        const val KEY_CONTACTS = "contacts"
    }
}
