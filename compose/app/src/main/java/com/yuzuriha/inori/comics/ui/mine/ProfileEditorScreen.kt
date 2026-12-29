package com.yuzuriha.inori.comics.ui.mine

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.R
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.ProfileEditUtils
import com.yuzuriha.inori.comics.data.UserProfile
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import com.yuzuriha.inori.comics.ui.components.RemoteImage
import com.yuzuriha.inori.comics.ui.components.TextInputDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Port of Flutter's `views/mine/editor.dart`: read-only profile details plus
 * avatar upload (base64 JPEG data URL, max 5 MB) and slogan editing.
 */
@Composable
fun ProfileEditorScreen(
    api: PicaApi,
    apiHost: ApiHost,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var loadingProfile by remember { mutableStateOf(true) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var updatingAvatar by remember { mutableStateOf(false) }
    var updatingSlogan by remember { mutableStateOf(false) }
    var showSloganDialog by remember { mutableStateOf(false) }

    LaunchedEffect(apiHost, reloadKey) {
        loadingProfile = true
        profileError = null
        try {
            profile = api.fetchProfile()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Exception) {
            profileError = failure.message ?: "加载失败"
        } finally {
            loadingProfile = false
        }
    }

    suspend fun refreshProfileAfterEdit() {
        runCatching { api.fetchProfile() }.onSuccess { profile = it }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri == null || updatingAvatar) return@rememberLauncherForActivityResult
        scope.launch {
            updatingAvatar = true
            var message: String? = null
            try {
                val bytes = withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("文件读取失败")
                    stream.use { input -> input.readBytes() }
                }
                val sizeProblem = ProfileEditUtils.validateAvatarSize(bytes.size.toLong())
                if (sizeProblem != null) {
                    message = sizeProblem
                } else {
                    try {
                        api.updateAvatar(ProfileEditUtils.encodeAvatar(bytes))
                        AppLog.i("Update avatar success", "avatar")
                        refreshProfileAfterEdit()
                        message = "头像更新成功"
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (failure: Exception) {
                        AppLog.e("Update avatar error", failure)
                        message = "头像更新失败"
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                if (failure is IllegalStateException && failure.message == "文件读取失败") {
                    message = "文件读取失败"
                } else {
                    AppLog.e("Error picking image", failure)
                    message = "选择图片失败"
                }
            } finally {
                updatingAvatar = false
            }
            message?.let { snackbarHostState.showSnackbar(it) }
        }
    }

    fun updateSlogan(slogan: String) {
        if (updatingSlogan || slogan.isEmpty()) return
        updatingSlogan = true
        scope.launch {
            try {
                api.updateProfile(slogan)
                AppLog.i("Update slogan success", "slogan")
                refreshProfileAfterEdit()
                snackbarHostState.showSnackbar("自我介绍更新成功")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                AppLog.e("Update slogan error", failure)
                snackbarHostState.showSnackbar("自我介绍更新失败")
            } finally {
                updatingSlogan = false
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "编辑",
                largeTitle = "编辑",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .then(Modifier.pageBodyInsets(innerPadding)),
        ) {
            val loaded = profile
            when {
                loaded == null && profileError != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "个人资料加载失败",
                        message = profileError,
                        onRetry = { reloadKey++ },
                    )
                }

                loaded == null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在读取个人资料")
                }

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = topInset + 8.dp, bottom = 28.dp + bottomInset),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (loadingProfile || updatingAvatar || updatingSlogan) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            height = 4.dp,
                        )
                    }
                    Text(
                        text = "个人资料",
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        BasicComponent(
                            title = "头像",
                            endActions = {
                                val avatarUrl = loaded.avatar?.url(apiHost).orEmpty()
                                if (avatarUrl.isNotBlank()) {
                                    RemoteImage(
                                        url = avatarUrl,
                                        contentDescription = loaded.name,
                                        modifier = Modifier.size(52.dp).clip(CircleShape),
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(R.drawable.foreground),
                                        contentDescription = null,
                                        modifier = Modifier.size(52.dp).clip(CircleShape),
                                    )
                                }
                            },
                            onClick = {
                                if (!updatingAvatar) {
                                    runCatching { avatarPicker.launch("image/*") }
                                        .onFailure { failure ->
                                            AppLog.e("Error picking image", failure)
                                            scope.launch { snackbarHostState.showSnackbar("选择图片失败") }
                                        }
                                }
                            },
                        )
                        BasicComponent(
                            title = "昵称",
                            endActions = { ProfileValue(loaded.name.ifBlank { "--" }) },
                        )
                        BasicComponent(
                            title = "哔咔账号",
                            endActions = { ProfileValue(loaded.email.ifBlank { "--" }) },
                        )
                        BasicComponent(
                            title = "出生日期",
                            endActions = { ProfileValue(ProfileEditUtils.formatBirthday(loaded.birthday)) },
                        )
                        BasicComponent(
                            title = "类别",
                            endActions = { ProfileValue(ProfileEditUtils.charactersLabel(loaded.characters)) },
                        )
                        BasicComponent(
                            title = "自我介绍",
                            summary = loaded.slogan.takeIf { it.isNotBlank() },
                            endActions = {
                                Icon(
                                    imageVector = MiuixIcons.ChevronForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { if (!updatingSlogan) showSloganDialog = true },
                        )
                    }
                }
            }
        }
    }

    val currentSlogan = profile?.slogan.orEmpty()
    TextInputDialog(
        show = showSloganDialog,
        title = "编辑",
        label = "自我介绍",
        initialValue = currentSlogan,
        confirmText = "确定",
        singleLine = false,
        minLines = 3,
        maxLines = 8,
        onDismissRequest = { showSloganDialog = false },
        onConfirm = { slogan ->
            showSloganDialog = false
            updateSlogan(slogan)
        },
    )
}

@Composable
private fun ProfileValue(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = 200.dp),
    )
}
