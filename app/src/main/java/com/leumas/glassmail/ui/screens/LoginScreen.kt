package com.leumas.glassmail.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.model.ConnectedAccount
import com.leumas.glassmail.model.MailProviderPreset
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private data class ProviderUi(
    val preset: MailProviderPreset,
    val title: String,
    val mark: String,
    val color: Color,
    val passwordLabel: String,
    val helpTitle: String?,
    val helpBody: String?,
    val helpUrl: String?
)

private val Providers = listOf(
    ProviderUi(
        MailProviderPreset.GOOGLE, "Gmail", "G", Color(0xFFEA4335), "App password",
        "Gmail needs an App Password",
        "1. Turn on 2-Step Verification for your Google account.\n" +
            "2. Create an App Password (name it \"GlassMail\").\n" +
            "3. Paste the 16-letter code below — spaces are fine.",
        "https://myaccount.google.com/apppasswords"
    ),
    ProviderUi(
        MailProviderPreset.OUTLOOK, "Outlook", "O", Color(0xFF0078D4), "Password or app password",
        "Outlook / Microsoft 365",
        "Use an app password if your account has two-step verification. Some Microsoft accounts only allow " +
            "modern (OAuth) sign-in for IMAP, which GlassMail doesn't support yet.",
        "https://account.live.com/proofs/AppPassword"
    ),
    ProviderUi(
        MailProviderPreset.ICLOUD, "iCloud", "iC", Color(0xFFB0B8C4), "App-specific password",
        "iCloud needs an app-specific password",
        "Create one under Sign-In and Security → App-Specific Passwords on your Apple Account page.",
        "https://account.apple.com/account/manage"
    ),
    ProviderUi(
        MailProviderPreset.CUSTOM, "Other", "@", Color(0xFF7CF5B8), "Password",
        null, null, null
    )
)

/** Full-screen sign-in. [onConnect] tests the IMAP login and returns an error message, or null on success. */
@Composable
fun LoginScreen(
    preset: AppBackgroundPreset,
    accentColor: Color,
    isFirstAccount: Boolean,
    onBack: () -> Unit,
    onConnect: suspend (ConnectedAccount) -> String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var providerIdx by remember { mutableStateOf(0) }
    val provider = Providers[providerIdx]
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var imapHost by remember { mutableStateOf("") }
    var imapPort by remember { mutableStateOf("993") }
    var smtpHost by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedBorderColor = accentColor,
        unfocusedBorderColor = TextPrimary.copy(alpha = 0.18f),
        focusedLabelColor = accentColor,
        unfocusedLabelColor = TextSecondary,
        cursorColor = accentColor,
        focusedContainerColor = LocalGlassPalette.current.surface(Color(0xFF0C1824)).copy(alpha = 0.7f),
        unfocusedContainerColor = LocalGlassPalette.current.surface(Color(0xFF0C1824)).copy(alpha = 0.5f)
    )

    fun submit() {
        if (busy) return
        val trimmedEmail = email.trim()
        if (!trimmedEmail.contains("@") || password.isBlank()) {
            error = "Enter your email address and password."
            return
        }
        val isCustom = provider.preset == MailProviderPreset.CUSTOM
        val host = if (isCustom) imapHost.trim() else provider.preset.imapHost
        if (host.isBlank()) {
            error = "Enter your IMAP server, e.g. imap.example.com"
            return
        }
        val account = ConnectedAccount(
            id = trimmedEmail.lowercase(),
            displayName = provider.title,
            email = trimmedEmail,
            // Google shows app passwords in groups of four; IMAP wants them without spaces.
            passwordOrToken = if (provider.preset == MailProviderPreset.GOOGLE) password.replace(" ", "") else password,
            imapHost = host,
            imapPort = if (isCustom) imapPort.toIntOrNull() ?: 993 else provider.preset.imapPort,
            smtpHost = if (isCustom) smtpHost.trim() else provider.preset.smtpHost,
            smtpPort = provider.preset.smtpPort
        )
        busy = true
        error = null
        scope.launch {
            error = onConnect(account)
            busy = false
        }
    }

    GlassScreen(
        title = if (isFirstAccount) "Connect your inbox" else "Add an account",
        preset = preset,
        accentColor = accentColor,
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Choose your provider",
                color = TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Providers.forEachIndexed { idx, p ->
                    val selected = idx == providerIdx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .opticalGlass(
                                shape = RoundedCornerShape(18.dp),
                                baseColor = if (selected) Color(0xFF16304A) else Color(0xFF0F1D2A),
                                glassOpacity = 0.88f,
                                refractionEnabled = true,
                                glowIntensity = if (selected) 0.5f else 0.1f,
                                isHighlighted = selected,
                                accentColor = accentColor
                            )
                            .clickable {
                                providerIdx = idx
                                error = null
                            }
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(p.color.copy(alpha = 0.18f), CircleShape)
                                .border(1.dp, p.color.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.mark, color = p.color, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            p.title,
                            color = if (selected) TextPrimary else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (provider.helpTitle != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .opticalGlass(
                            shape = RoundedCornerShape(18.dp),
                            baseColor = Color(0xFF0F1D2A),
                            glassOpacity = 0.8f,
                            refractionEnabled = true,
                            glowIntensity = 0.1f,
                            accentColor = accentColor
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(provider.helpTitle, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(provider.helpBody.orEmpty(), color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                    if (provider.helpUrl != null) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(provider.helpUrl))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Text("Open ${provider.title} settings", color = accentColor, fontSize = 13.sp)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; error = null },
                label = { Text("Email address") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                colors = fieldColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; error = null },
                label = { Text(provider.passwordLabel) },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                            tint = TextSecondary
                        )
                    }
                },
                colors = fieldColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = provider.preset == MailProviderPreset.CUSTOM) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = imapHost,
                            onValueChange = { imapHost = it; error = null },
                            label = { Text("IMAP server") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            colors = fieldColors,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = imapPort,
                            onValueChange = { imapPort = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.width(96.dp)
                        )
                    }
                    OutlinedTextField(
                        value = smtpHost,
                        onValueChange = { smtpHost = it },
                        label = { Text("SMTP server (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = fieldColors,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            AnimatedVisibility(visible = error != null) {
                Text(
                    text = error.orEmpty(),
                    color = Color(0xFFFF8A9B),
                    fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFF5C7A).copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }

            Spacer(Modifier.height(4.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = { submit() },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF04131D),
                    disabledContainerColor = accentColor.copy(alpha = 0.5f),
                    disabledContentColor = Color(0xFF04131D)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        color = Color(0xFF04131D),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Checking your login…", fontWeight = FontWeight.Bold)
                } else {
                    Text("Connect ${provider.title}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}
