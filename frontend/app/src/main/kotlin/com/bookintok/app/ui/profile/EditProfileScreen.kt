package com.bookintok.app.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.bookintok.app.R
import com.bookintok.app.core.image.ImageCompressor
import com.bookintok.app.core.network.ApiException
import com.bookintok.app.data.UserRepository
import com.bookintok.app.ui.auth.ProfileSetupViewModel
import com.bookintok.app.ui.books.PhotoState
import com.bookintok.app.ui.common.LoadingBox
import com.bookintok.app.ui.common.UiText
import com.bookintok.app.ui.common.asString
import com.bookintok.app.ui.common.toUserMessage
import com.bookintok.app.ui.common.uiText
import com.bookintok.app.ui.components.Avatar
import com.bookintok.app.ui.components.BottomActionBar
import com.bookintok.app.ui.components.FormField
import com.bookintok.app.ui.components.GhostButton
import com.bookintok.app.ui.components.PrimaryButton
import com.bookintok.app.ui.components.apiImageUrl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject

data class EditProfileUiState(
    val loading: Boolean = true,
    val currentNickname: String = "",
    val nickname: String = "",
    val displayName: String = "",
    /** When the nickname can be changed again; null if it can be changed now. */
    val nicknameLockedUntil: Instant? = null,
    val photo: PhotoState = PhotoState.None,
    val hadPhoto: Boolean = false,
    val confirmingNickname: Boolean = false,
    val saving: Boolean = false,
    val error: UiText? = null,
    val nicknameError: UiText? = null,
    val saved: Boolean = false,
) {
    val nicknameChanged get() = nickname.trim() != currentNickname
}

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val users: UserRepository,
    private val compressor: ImageCompressor,
) : ViewModel() {
    private val _state = MutableStateFlow(EditProfileUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val profile = users.myProfile() ?: return@launch
                _state.update {
                    it.copy(
                        loading = false,
                        currentNickname = profile.nickname,
                        nickname = profile.nickname,
                        displayName = profile.displayName.orEmpty(),
                        nicknameLockedUntil = profile.nicknameChangeAvailableAt?.let(Instant::parse),
                        photo = profile.imageUrl?.let(PhotoState::Existing) ?: PhotoState.None,
                        hadPhoto = profile.imageUrl != null,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserMessage()) }
            }
        }
    }

    fun onNickname(value: String) = _state.update { it.copy(nickname = value, nicknameError = null, error = null) }

    fun onDisplayName(value: String) = _state.update { it.copy(displayName = value, error = null) }

    fun pickPhoto(uri: Uri) = _state.update { it.copy(photo = PhotoState.Picked(uri), error = null) }

    fun removePhoto() = _state.update { it.copy(photo = PhotoState.None, error = null) }

    /** A new nickname is confirmed first: it cannot be changed again for a week. */
    fun save() {
        val current = _state.value
        if (current.nicknameChanged) {
            if (!ProfileSetupViewModel.NICKNAME.matches(current.nickname.trim())) {
                _state.update { it.copy(nicknameError = uiText(R.string.profile_setup_nickname_rules)) }
                return
            }
            _state.update { it.copy(confirmingNickname = true) }
        } else {
            commit()
        }
    }

    fun dismissConfirmation() = _state.update { it.copy(confirmingNickname = false) }

    fun commit() {
        val current = _state.value
        _state.update { it.copy(confirmingNickname = false, saving = true, error = null) }
        viewModelScope.launch {
            try {
                users.updateProfile(current.nickname.trim().takeIf { current.nicknameChanged }, current.displayName)
                when (val photo = current.photo) {
                    is PhotoState.Picked -> users.uploadPhoto(compressor.compress(photo.uri))
                    is PhotoState.Cover -> users.uploadPhoto(photo.jpeg)
                    PhotoState.None -> if (current.hadPhoto) users.deletePhoto()
                    is PhotoState.Existing -> Unit
                }
                _state.update { it.copy(saved = true) }
            } catch (e: ApiException) {
                if (e.status == 409) {
                    _state.update { it.copy(nicknameError = uiText(R.string.edit_profile_nickname_taken)) }
                } else {
                    _state.update { it.copy(error = e.toUserMessage()) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserMessage()) }
            } finally {
                _state.update { it.copy(saving = false) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(onClose: () -> Unit, viewModel: EditProfileViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onClose() }
    // System photo picker: no storage permission needed
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(viewModel::pickPhoto) }
    val pickPhoto = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_edit)) },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (!state.loading) {
                BottomActionBar {
                    PrimaryButton(stringResource(R.string.edit_profile_save), onClick = viewModel::save, loading = state.saving, modifier = Modifier.fillMaxWidth())
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                PhotoCircle(state.photo, state.currentNickname, onPick = pickPhoto)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.edit_profile_photo), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.edit_profile_photo_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        GhostButton(
                            stringResource(if (state.photo == PhotoState.None) R.string.edit_profile_add_photo else R.string.edit_profile_change_photo),
                            pickPhoto,
                        )
                        if (state.photo != PhotoState.None) GhostButton(stringResource(R.string.edit_profile_remove_photo), viewModel::removePhoto)
                    }
                }
            }

            val lockedUntil = state.nicknameLockedUntil
            FormField(
                stringResource(R.string.profile_setup_nickname),
                state.nickname,
                viewModel::onNickname,
                leadingIcon = { Text("@", style = MaterialTheme.typography.bodyMedium) },
                enabled = lockedUntil == null,
                error = state.nicknameError?.asString(),
                hint = if (lockedUntil != null) {
                    stringResource(R.string.edit_profile_nickname_locked, formatDateTime(lockedUntil))
                } else {
                    stringResource(R.string.edit_profile_nickname_hint)
                },
            )
            FormField(
                stringResource(R.string.profile_setup_name),
                state.displayName,
                viewModel::onDisplayName,
                placeholder = stringResource(R.string.profile_setup_name_placeholder),
            )

            state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }

    if (state.confirmingNickname) {
        AlertDialog(
            onDismissRequest = viewModel::dismissConfirmation,
            title = { Text(stringResource(R.string.edit_profile_confirm_title)) },
            text = { Text(stringResource(R.string.edit_profile_confirm_body, state.nickname.trim())) },
            confirmButton = { TextButton(onClick = viewModel::commit) { Text(stringResource(R.string.action_confirm)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissConfirmation) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun PhotoCircle(photo: PhotoState, nickname: String, onPick: () -> Unit) {
    Box(contentAlignment = Alignment.BottomEnd) {
        when (photo) {
            is PhotoState.Picked, is PhotoState.Cover -> AsyncImage(
                if (photo is PhotoState.Picked) photo.uri else (photo as PhotoState.Cover).jpeg,
                contentDescription = stringResource(R.string.edit_profile_photo_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(96.dp).clip(CircleShape).clickable(onClick = onPick),
            )
            is PhotoState.Existing -> Avatar(nickname, Modifier.clickable(onClick = onPick), imageUrl = photo.url, size = 96)
            PhotoState.None -> Avatar(nickname, Modifier.clickable(onClick = onPick), size = 96)
        }
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

/** Date and time in the user's language and time zone, for example "12 Dec 2026, 18:30". */
@Composable
private fun formatDateTime(instant: Instant): String {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}
