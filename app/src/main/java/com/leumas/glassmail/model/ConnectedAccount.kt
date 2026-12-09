package com.leumas.glassmail.model

/**
 * A signed-in IMAP account. Persisted by [com.leumas.glassmail.data.local.AccountPrefsStore]
 * (password encrypted with the Android Keystore) so the user stays signed in across launches.
 */
data class ConnectedAccount(
    val id: String,
    val displayName: String,
    val email: String,
    val passwordOrToken: String,
    val imapHost: String,
    val imapPort: Int = 993,
    val smtpHost: String = "",
    val smtpPort: Int = 587,
    val useOAuth2: Boolean = false,
    /** Absolute path of a profile photo the user picked, or null to use Gravatar / initials. */
    val avatarPath: String? = null
) {
    val initials: String
        get() {
            val local = email.substringBefore("@")
            val parts = local.split('.', '_', '-', '+').filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}"
                local.isNotEmpty() -> local.take(1)
                else -> "?"
            }.uppercase()
        }
}
