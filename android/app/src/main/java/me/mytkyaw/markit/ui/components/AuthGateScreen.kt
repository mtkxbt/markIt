package me.mytkyaw.markit.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.mytkyaw.markit.data.SupabaseVaultRepository
import me.mytkyaw.markit.ui.theme.InterFontFamily
import me.mytkyaw.markit.ui.theme.JetBrainsMonoFontFamily
import me.mytkyaw.markit.ui.theme.LocalMarkItColors
import me.mytkyaw.markit.ui.theme.ThemeMode

enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
    FORGOT,
    RECOVERY,
}

private data class PasswordRule(
    val label: String,
    val met: Boolean,
)

private const val ANDROID_CONFIG_SNIPPET =
    "SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co\n" +
        "SUPABASE_PUBLISHABLE_KEY=YOUR_SUPABASE_PUBLISHABLE_OR_ANON_KEY"

@Composable
fun AuthGateScreen(
    themeMode: ThemeMode,
    isSupabaseConfigured: Boolean,
    recoveryMode: Boolean,
    onToggleTheme: () -> Unit,
    onSignIn: suspend (String, String) -> Unit,
    onSignUp: suspend (String, String) -> Boolean,
    onResetPassword: suspend (String) -> Unit,
    onUpdatePassword: suspend (String) -> Unit,
    onRecoveryComplete: () -> Unit,
    onCancelRecovery: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var mode by remember { mutableStateOf(if (recoveryMode) AuthMode.RECOVERY else AuthMode.SIGN_IN) }
    val activeMode = if (recoveryMode) AuthMode.RECOVERY else mode

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var copiedSnippet by remember { mutableStateOf(false) }

    LaunchedEffect(copiedSnippet) {
        if (copiedSnippet) {
            delay(2400)
            copiedSnippet = false
        }
    }

    val passwordRules = remember(password, confirmPassword) {
        val hasMinLength = password.length >= 8
        val hasUpperLower = password.any { it.isLowerCase() } && password.any { it.isUpperCase() }
        val hasNumber = password.any { it.isDigit() }
        val matchesConfirm = password.isNotEmpty() && password == confirmPassword
        listOf(
            PasswordRule("At least 8 characters", hasMinLength),
            PasswordRule("Uppercase & lowercase letters", hasUpperLower),
            PasswordRule("At least one number", hasNumber),
            PasswordRule("Passwords match", matchesConfirm),
        )
    }

    val isFormReady = remember(activeMode, email, password, passwordRules) {
        when (activeMode) {
            AuthMode.FORGOT -> email.trim().isNotEmpty()
            AuthMode.SIGN_IN -> email.trim().isNotEmpty() && password.isNotEmpty()
            AuthMode.SIGN_UP -> email.trim().isNotEmpty() && passwordRules.all { it.met }
            AuthMode.RECOVERY -> passwordRules.all { it.met }
        }
    }

    fun switchMode(nextMode: AuthMode) {
        mode = nextMode
        error = null
        notice = null
        password = ""
        confirmPassword = ""
        showPassword = false
    }

    fun submit() {
        if (!isFormReady || submitting) return
        error = null
        notice = null
        submitting = true
        scope.launch {
            try {
                when (activeMode) {
                    AuthMode.SIGN_IN -> onSignIn(email, password)
                    AuthMode.SIGN_UP -> {
                        val hasSession = onSignUp(email, password)
                        if (!hasSession) {
                            notice = "Account created. Check your inbox to confirm your email, or disable email confirmation in Supabase to sign in immediately."
                        }
                    }
                    AuthMode.FORGOT -> {
                        onResetPassword(email)
                        notice = "Check email"
                    }
                    AuthMode.RECOVERY -> {
                        onUpdatePassword(password)
                        password = ""
                        confirmPassword = ""
                        mode = AuthMode.SIGN_IN
                        onRecoveryComplete()
                    }
                }
            } catch (err: Exception) {
                error = SupabaseVaultRepository.formatSupabaseError(
                    err,
                    "Authentication failed. Please try again.",
                )
            } finally {
                submitting = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 384.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.borderHairline),
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                ) {
                    Text(
                        text = "markIt",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontFamily = InterFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.42).sp,
                        color = palette.ink,
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (!isSupabaseConfigured) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "1. Create or open a Supabase project in your dashboard.",
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = palette.inkMuted,
                                )
                                Text(
                                    text = "2. Add SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY to android/local.properties or GitHub Actions secrets.",
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = palette.inkMuted,
                                )
                                Text(
                                    text = "3. Run supabase/schema.sql in SQL Editor and rebuild the APK.",
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = palette.inkMuted,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.surfaceSubtle)
                                    .border(1.dp, palette.borderHairline, RoundedCornerShape(11.dp))
                                    .horizontalScroll(rememberScrollState())
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = ANDROID_CONFIG_SNIPPET,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = palette.ink,
                                )
                            }

                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(ANDROID_CONFIG_SNIPPET))
                                    copiedSnippet = true
                                },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                                border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                            ) {
                                Icon(
                                    imageVector = if (copiedSnippet) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (copiedSnippet) "Snippet Copied" else "Copy Snippet",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    } else {
                        if (error != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.dangerSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = error.orEmpty(),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    lineHeight = 19.5.sp,
                                    color = palette.danger,
                                )
                            }
                        }

                        if (notice != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = notice.orEmpty(),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    lineHeight = 19.5.sp,
                                    color = palette.ink,
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = activeMode,
                            transitionSpec = {
                                (fadeIn() + slideInVertically { it / 16 }).togetherWith(fadeOut())
                            },
                            label = "auth_mode_transition",
                        ) { currentMode ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (currentMode != AuthMode.RECOVERY) {
                                    MarkItInputField(
                                        value = email,
                                        onValueChange = { email = it },
                                        placeholder = "Email",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = if (currentMode == AuthMode.FORGOT) ImeAction.Done else ImeAction.Next,
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (currentMode == AuthMode.FORGOT) submit()
                                            },
                                        ),
                                    )
                                }

                                if (currentMode != AuthMode.FORGOT) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MarkItInputField(
                                            value = password,
                                            onValueChange = { password = it },
                                            placeholder = if (currentMode == AuthMode.RECOVERY) "New password" else "Password",
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = if (currentMode == AuthMode.SIGN_IN) ImeAction.Done else ImeAction.Next,
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    if (currentMode == AuthMode.SIGN_IN) submit()
                                                },
                                            ),
                                            trailingContent = {
                                                IconButton(
                                                    onClick = { showPassword = !showPassword },
                                                    modifier = Modifier.size(34.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                        contentDescription = if (showPassword) "Hide password" else "Show password",
                                                        tint = palette.inkMuted,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            },
                                        )

                                        if (currentMode == AuthMode.SIGN_UP || currentMode == AuthMode.RECOVERY) {
                                            PasswordRuleList(rules = passwordRules.take(3))
                                        }
                                    }
                                }

                                if (currentMode == AuthMode.SIGN_UP || currentMode == AuthMode.RECOVERY) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MarkItInputField(
                                            value = confirmPassword,
                                            onValueChange = { confirmPassword = it },
                                            placeholder = "Confirm password",
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Done,
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = { submit() },
                                            ),
                                        )

                                        PasswordRuleList(rules = passwordRules.drop(3))
                                    }
                                }

                                Button(
                                    onClick = { submit() },
                                    enabled = !submitting && isFormReady,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .alpha(if (!submitting && isFormReady) 1f else 0.6f),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                        disabledContainerColor = palette.accent,
                                        disabledContentColor = palette.onAccent,
                                    ),
                                    border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                ) {
                                    if (submitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = palette.onAccent,
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Text(
                                            text = when (currentMode) {
                                                AuthMode.SIGN_IN -> "Sign in"
                                                AuthMode.SIGN_UP -> "Create account"
                                                AuthMode.FORGOT -> "Reset"
                                                AuthMode.RECOVERY -> "Update"
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (activeMode == AuthMode.SIGN_IN) Arrangement.SpaceBetween else Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (activeMode == AuthMode.SIGN_IN) {
                                Text(
                                    text = "Forgot password?",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.inkMuted,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { switchMode(AuthMode.FORGOT) }
                                        .padding(vertical = 8.dp, horizontal = 2.dp),
                                )
                            }

                            Text(
                                text = if (activeMode == AuthMode.SIGN_IN) "Create an account" else "Back to sign in",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        if (activeMode == AuthMode.RECOVERY) {
                                            onCancelRecovery()
                                        }
                                        switchMode(if (activeMode == AuthMode.SIGN_IN) AuthMode.SIGN_UP else AuthMode.SIGN_IN)
                                    }
                                    .padding(vertical = 8.dp, horizontal = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        // Top-right theme toggle matching web fixed button
        Surface(
            onClick = onToggleTheme,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 16.dp)
                .size(40.dp),
            shape = RoundedCornerShape(8.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderHairline),
            shadowElevation = 1.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (themeMode == ThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (themeMode == ThemeMode.DARK) "Switch to light mode" else "Switch to dark mode",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun PasswordRuleList(rules: List<PasswordRule>) {
    val palette = LocalMarkItColors.current
    Column(
        modifier = Modifier.padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rules.forEach { rule ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (rule.met) palette.accent else palette.surfaceSubtle)
                        .then(
                            if (rule.met) Modifier
                            else Modifier.border(1.dp, palette.borderHairline, CircleShape),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (rule.met) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.onAccent,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
                Text(
                    text = rule.label,
                    fontSize = 12.sp,
                    color = if (rule.met) palette.ink else palette.inkMuted,
                )
            }
        }
    }
}

@Composable
fun MarkItInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = InterFontFamily,
    fontSizeSp: Int = 15,
    singleLine: Boolean = true,
    minHeightDp: Int = 44,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val palette = LocalMarkItColors.current
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) palette.focusRing else palette.borderHairline
    val bgColor = palette.canvas.copy(alpha = 0.45f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (singleLine) Modifier.height(minHeightDp.dp) else Modifier.padding(0.dp),
            )
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(11.dp))
            .padding(
                start = 14.dp,
                end = if (trailingContent != null) 6.dp else 14.dp,
                top = if (singleLine) 0.dp else 11.dp,
                bottom = if (singleLine) 0.dp else 11.dp,
            ),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    color = palette.inkMuted.copy(alpha = 0.7f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { focused = it.isFocused },
                singleLine = singleLine,
                minLines = if (singleLine) 1 else 2,
                maxLines = if (singleLine) 1 else 5,
                textStyle = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = fontSizeSp.sp,
                    color = palette.ink,
                    lineHeight = 22.sp,
                ),
                cursorBrush = SolidColor(palette.accent),
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
            )
        }

        if (trailingContent != null) {
            trailingContent()
        }
    }
}
