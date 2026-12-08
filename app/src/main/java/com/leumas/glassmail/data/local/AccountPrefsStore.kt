package com.leumas.glassmail.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.leumas.glassmail.model.MailAccount
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.accountDataStore by preferencesDataStore(name = "glassmail_accounts")

object AccountPrefsStore {
    private val KEY_ACCOUNTS_JSON = stringPreferencesKey("accounts_json")
    private val KEY_ACTIVE_ID = stringPreferencesKey("active_account_id")

    suspend fun loadAccounts(context: Context): Pair<List<MailAccount>, String?> {
        val prefs = context.accountDataStore.data.first()
        val raw = prefs[KEY_ACCOUNTS_JSON] ?: return emptyList<MailAccount>() to null
        val activeId = prefs[KEY_ACTIVE_ID]
        val list = mutableListOf<MailAccount>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    MailAccount(
                        id = o.getString("id"),
                        label = o.optString("label", "Mail"),
                        email = o.getString("email"),
                        password = o.optString("password", ""),
                        imapHost = o.optString("imapHost", "imap.gmail.com"),
                        imapPort = o.optInt("imapPort", 993),
                        smtpHost = o.optString("smtpHost", "smtp.gmail.com"),
                        smtpPort = o.optInt("smtpPort", 465),
                        isSignedIn = o.optBoolean("isSignedIn", true)
                    )
                )
            }
        }
        return list to activeId
    }

    suspend fun saveAccounts(context: Context, accounts: List<MailAccount>, activeId: String?) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            val o = JSONObject().apply {
                put("id", acc.id)
                put("label", acc.label)
                put("email", acc.email)
                put("password", acc.password)
                put("imapHost", acc.imapHost)
                put("imapPort", acc.imapPort)
                put("smtpHost", acc.smtpHost)
                put("smtpPort", acc.smtpPort)
                put("isSignedIn", acc.isSignedIn)
            }
            arr.put(o)
        }
        context.accountDataStore.edit { prefs ->
            prefs[KEY_ACCOUNTS_JSON] = arr.toString()
            if (activeId != null) {
                prefs[KEY_ACTIVE_ID] = activeId
            }
        }
    }
}
