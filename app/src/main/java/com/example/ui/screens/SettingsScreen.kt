package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.AppConfig
import com.example.config.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.AuthMethod
import com.example.model.GitHubUser
import com.example.model.ThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.LtrText
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSemanticColors
import com.example.utils.AppCacheManager
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettings,
    user: GitHubUser?,
    isBusy: Boolean,
    showBackButton: Boolean = false,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveProxyUrl: (String) -> Unit,
    onUpdatePat: (String) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var proxyInput by remember(settings.oauthProxyUrl) { mutableStateOf(settings.oauthProxyUrl) }
    var patInput by remember { mutableStateOf("") }
    var showPat by remember { mutableStateOf(false) }
    var expandAuthEditor by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var cacheSizeBytes by remember { mutableStateOf<Long?>(null) }
    var isClearingCache by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cacheSizeBytes = AppCacheManager.getCacheSizeBytes(context)
    }

    BackHandler(enabled = showBackButton) { onBack() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // العنوان العلوي
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. الحساب (Account)
            if (user != null) {
                SettingsGroupHeader(title = strings.settingsGroupAccount)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            UserAvatar(
                                avatarUrl = user.avatarUrl,
                                fallbackText = user.login,
                                size = 58.dp,
                                showRing = true
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = user.name?.takeIf { it.isNotBlank() } ?: user.login,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                LtrText(
                                    text = "@${user.login}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = strings.settingsConnectionActive,
                                        color = semantic.onSuccessContainer,
                                        containerColor = semantic.successContainer
                                    )
                                    StatusPill(
                                        text = if (user.authMethod == AuthMethod.OAUTH) "OAuth" else "PAT",
                                        color = semantic.onInfoContainer,
                                        containerColor = semantic.infoContainer
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            title = strings.settingsOpenGitHubProfile,
                            subtitle = "github.com/${user.login}",
                            monoSubtitle = true,
                            testTag = "settings_github_profile_row",
                            onClick = {
                                if (!FormatUtils.openExternalUrl(context, "https://github.com/${user.login}")) {
                                    onShowMessage(strings.aboutOpenFailed, true)
                                }
                            }
                        )
                    }
                }
            }

            // 2. المظهر واللغة (Appearance)
            SettingsGroupHeader(title = strings.settingsAppearanceSection)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectableOptionTile(
                            icon = Icons.Rounded.DarkMode,
                            label = strings.settingsThemeDark,
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { onSelectTheme(ThemeMode.DARK) },
                            testTag = "theme_dark_chip",
                            modifier = Modifier.weight(1f)
                        )
                        SelectableOptionTile(
                            icon = Icons.Rounded.LightMode,
                            label = strings.settingsThemeLight,
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { onSelectTheme(ThemeMode.LIGHT) },
                            testTag = "theme_light_chip",
                            modifier = Modifier.weight(1f)
                        )
                        SelectableOptionTile(
                            icon = Icons.Rounded.BrightnessAuto,
                            label = strings.settingsThemeSystem,
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                            testTag = "theme_system_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = strings.settingsLanguageSection,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectableOptionTile(
                            icon = Icons.Rounded.Language,
                            label = strings.settingsLanguageAr,
                            selected = settings.language == AppLanguage.AR,
                            onClick = { onSelectLanguage(AppLanguage.AR) },
                            testTag = "language_ar_chip",
                            modifier = Modifier.weight(1f)
                        )
                        SelectableOptionTile(
                            icon = Icons.Rounded.Language,
                            label = strings.settingsLanguageEn,
                            selected = settings.language == AppLanguage.EN,
                            onClick = { onSelectLanguage(AppLanguage.EN) },
                            testTag = "language_en_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. إدارة التطبيق (App Management)
            SettingsGroupHeader(title = strings.settingsGroupApp)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // معلومات الإصدار
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBox(
                            icon = Icons.Rounded.Info,
                            tint = semantic.onInfoContainer,
                            containerColor = semantic.infoContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppConfig.APP_NAME,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.aboutVersionLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = "v${AppConfig.APP_VERSION}",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // الذاكرة المؤقتة الفعلية ومسحها
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBox(
                            icon = Icons.Rounded.Storage,
                            tint = semantic.onWarningContainer,
                            containerColor = semantic.warningContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.settingsCacheTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            val cacheText = cacheSizeBytes?.let { FormatUtils.formatBytes(it) }
                                ?: strings.settingsCacheComputing
                            LtrText(
                                text = cacheText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    isClearingCache = true
                                    AppCacheManager.clearAppCache(context)
                                    cacheSizeBytes = AppCacheManager.getCacheSizeBytes(context)
                                    isClearingCache = false
                                    onShowMessage(strings.settingsCacheCleared, false)
                                }
                            },
                            enabled = !isClearingCache && (cacheSizeBytes ?: 0L) > 0L,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_clear_cache_button")
                        ) {
                            if (isClearingCache) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.settingsClearCache)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // صفحة الإصدارات الفعلية على GitHub
                    SettingsActionRow(
                        icon = Icons.Rounded.NewReleases,
                        iconTint = semantic.onSuccessContainer,
                        iconBg = semantic.successContainer,
                        title = strings.settingsReleasesTitle,
                        subtitle = strings.settingsReleasesDesc,
                        testTag = "settings_releases_row",
                        onClick = {
                            if (!FormatUtils.openExternalUrl(context, AppConfig.APP_RELEASES_URL)) {
                                onShowMessage(strings.aboutOpenFailed, true)
                            }
                        }
                    )
                }
            }

            // 4. الخصوصية والأمان (Privacy & Security)
            SettingsGroupHeader(title = strings.settingsGroupPrivacy)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBox(
                            icon = Icons.Rounded.Shield,
                            tint = semantic.onSuccessContainer,
                            containerColor = semantic.successContainer
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.oauthSecurityBadge,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.settingsSecuritySummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    // إعدادات المصادقة المتقدمة قابلة للطي
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { expandAuthEditor = !expandAuthEditor }
                            .padding(vertical = 8.dp)
                            .testTag("settings_auth_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsIconBox(
                            icon = Icons.Rounded.Key,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.settingsAdvancedAuthToggle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (user?.authMethod == AuthMethod.OAUTH) strings.authMethodOAuth else strings.authMethodPat,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (expandAuthEditor) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = expandAuthEditor) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = proxyInput,
                                    onValueChange = { proxyInput = it },
                                    label = { Text(strings.oauthProxyLabel) },
                                    placeholder = { Text(strings.oauthProxyPlaceholder) },
                                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_proxy_input")
                                )
                            }
                            Text(
                                text = strings.settingsProxyHelp,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onSaveProxyUrl(proxyInput) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_save_proxy_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.settingsUpdateProxy)
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = patInput,
                                    onValueChange = { patInput = it },
                                    label = { Text(strings.patLabel) },
                                    placeholder = { Text(strings.patPlaceholder) },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    visualTransformation = if (showPat) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPat = !showPat }) {
                                            Icon(
                                                imageVector = if (showPat) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_pat_input")
                                )
                            }
                            Text(
                                text = strings.patHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    onUpdatePat(patInput)
                                    patInput = ""
                                },
                                enabled = patInput.isNotBlank() && !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_update_pat_button")
                            ) {
                                Text(strings.settingsUpdatePat, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 5. الدعم والمعلومات (Support & Info)
            SettingsGroupHeader(title = strings.settingsGroupSupport)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Info,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        title = strings.settingsOpenAbout,
                        subtitle = strings.settingsOpenAboutDesc,
                        testTag = "settings_about_row",
                        onClick = onOpenAbout
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsActionRow(
                        icon = Icons.Rounded.Code,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        title = strings.settingsOfficialRepoTitle,
                        subtitle = strings.settingsOfficialRepoDesc,
                        testTag = "settings_official_repo_row",
                        onClick = {
                            if (!FormatUtils.openExternalUrl(context, AppConfig.APP_REPO_URL)) {
                                onShowMessage(strings.aboutOpenFailed, true)
                            }
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactQuickButton(
                            imageRes = R.drawable.gmail,
                            label = strings.aboutEmailLabel,
                            testTag = "settings_email_button",
                            onClick = {
                                if (!FormatUtils.openEmail(context, AppConfig.CONTACT_EMAIL, AppConfig.APP_NAME)) {
                                    onShowMessage(strings.aboutOpenFailed, true)
                                }
                            }
                        )
                        ContactQuickButton(
                            imageRes = R.drawable.whatsapp,
                            label = strings.aboutWhatsAppLabel,
                            testTag = "settings_whatsapp_button",
                            onClick = {
                                if (!FormatUtils.openExternalUrl(context, AppConfig.WHATSAPP_URL)) {
                                    onShowMessage(strings.aboutOpenFailed, true)
                                }
                            }
                        )
                        ContactQuickButton(
                            imageRes = R.drawable.telegram,
                            label = strings.aboutTelegramLabel,
                            testTag = "settings_telegram_button",
                            onClick = {
                                if (!FormatUtils.openExternalUrl(context, AppConfig.TELEGRAM_URL)) {
                                    onShowMessage(strings.aboutOpenFailed, true)
                                }
                            }
                        )
                    }
                }
            }

            // زر تسجيل الخروج بتباين مضمون
            if (user != null) {
                Button(
                    onClick = { showSignOutConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_sign_out_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.drawerSignOut,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(strings.signOutConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.signOutConfirmBody) },
            dismissButton = {
                OutlinedButton(
                    onClick = { showSignOutConfirm = false },
                    shape = RoundedCornerShape(12.dp)
                ) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) { Text(strings.drawerSignOut) }
            }
        )
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsIconBox(
    icon: ImageVector,
    tint: Color,
    containerColor: Color
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    monoSubtitle: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBox(icon = icon, tint = iconTint, containerColor = iconBg)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (monoSubtitle) {
                LtrText(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ContactQuickButton(
    imageRes: Int,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(13.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = label,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SelectableOptionTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(68.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.5.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
