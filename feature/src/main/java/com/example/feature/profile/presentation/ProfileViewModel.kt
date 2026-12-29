package com.example.feature.profile.presentation

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.ehsan.domain.model.Donation
import com.example.feature.ehsan.domain.repository.UserRepository
import com.example.feature.ehsan.domain.usecase.DeleteDonationUseCase
import com.example.feature.ehsan.domain.usecase.GetMyDonationsUseCase
import com.example.feature.ehsan.domain.usecase.UpdateDonationStatusUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@androidx.compose.runtime.Immutable
data class ProfileUiState(
    val myDonations: List<Donation> = emptyList(),
    val userName: String = "زائر",
    val userPhone: String = "",
    val avatarUrl: String? = null,
    val isLoading: Boolean = false,
    val isUserLoggedIn: Boolean = false,
    val isDarkMode: Boolean = false,
    val fontSize: Float = 24f,
    val hasTrustedListingOwnership: Boolean = false,
    val localOwnerId: String? = null,
    val managementError: String? = null,
    val isManaging: Boolean = false,
    val city: String = "حلب"
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val getMyDonationsUseCase: GetMyDonationsUseCase,
    private val updateDonationStatusUseCase: UpdateDonationStatusUseCase,
    private val deleteDonationUseCase: DeleteDonationUseCase,
    private val userRepository: UserRepository,
    private val settingsManager: SettingsManager,
    private val userPreferences: UserPreferences,
    private val listings: com.example.feature.ehsan.domain.repository.EhsanRepository? = null,
    private val contributions: com.example.feature.ehsan.domain.repository.ContributionsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    private var observation: kotlinx.coroutines.Job? = null
    init {
        observeUserAndSettings()
    }

    fun retry() = observeUserAndSettings()
    private fun observeUserAndSettings() {
        observation?.cancel()
        _uiState.update { it.copy(isLoading = true, managementError = null) }
        observation = combine(
            userRepository.getUser(),
            userPreferences.userAvatarUri,
            settingsManager.darkModeFlow,
            settingsManager.fontSizeFlow,
            settingsManager.manualLocationCityFlow
        ) { user, avatarUri, darkMode, fontSize, city ->
            val fullName = if (user != null) "${user.firstName} ${user.lastName}".trim() else "زائر"
            _uiState.update {
                it.copy(
                    userName = if (fullName.isNotBlank()) fullName else "زائر",
                    userPhone = user?.phoneNumber ?: "",
                    avatarUrl = if (user != null) avatarUri else null,
                    isUserLoggedIn = user != null,
                    localOwnerId = user?.id?.takeIf { id -> id > 0 }?.let { id -> "local-profile:$id" },
                    myDonations = if (it.localOwnerId == user?.id?.let { id -> "local-profile:$id" }) it.myDonations else emptyList(),
                    hasTrustedListingOwnership = user != null && user.id > 0,
                    isDarkMode = darkMode,
                    fontSize = fontSize,
                    city = if (!user?.city.isNullOrBlank()) user.city else city.ifBlank { "حلب" }
                )
            }
            user
        }
        .flatMapLatest { user ->
            if (user != null && user.id > 0) getMyDonationsUseCase("local-profile:${user.id}")
            else kotlinx.coroutines.flow.flowOf(emptyList<Donation>())
        }
        .catch { error -> if (error is kotlinx.coroutines.CancellationException) throw error; _uiState.update { it.copy(isLoading = false, managementError = "تعذر تحميل سجلاتك المحلية") } }
        .onEach { list ->
            _uiState.update { it.copy(isLoading = false, myDonations = list) }
        }
        .launchIn(viewModelScope)
    }

    fun updateUserName(firstName: String, lastName: String) {
        manage { userRepository.updateName(firstName, lastName) }
    }

    val themeMode by lazy {
        settingsManager.themeModeFlow.map<SettingsManager.ThemeMode, SettingsManager.ThemeMode?> { it }
            .catch { error -> if (error is kotlinx.coroutines.CancellationException) throw error; emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    val contributionCount by lazy {
        (contributions?.observe()?.map { it.size } ?: kotlinx.coroutines.flow.flowOf(0))
            .catch { error -> if (error is kotlinx.coroutines.CancellationException) throw error; emit(0) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    }

    fun setThemeMode(mode: SettingsManager.ThemeMode) = saveChoice { settingsManager.setThemeMode(mode) }

    fun setDarkMode(enabled: Boolean) = saveChoice { settingsManager.setDarkMode(enabled) }

    fun setFontSize(size: Float) = saveChoice { settingsManager.setFontSize(size) }

    /** Unlike [manage] this never drops a call: the last choice always wins. */
    private fun saveChoice(action: suspend () -> Unit) {
        viewModelScope.launch {
            try { action() }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (error: Exception) { _uiState.update { it.copy(managementError = "تعذر حفظ التغيير محليًا؛ أعد المحاولة") } }
        }
    }

    fun logout() = manage {
        // Sign-out deactivates only the local profile. Stored presentation and worship records survive.
        userRepository.logout()
    }

    private fun manage(action: suspend () -> Unit) {
        if (_uiState.value.isManaging) return
        _uiState.update { it.copy(isManaging = true, managementError = null) }
        viewModelScope.launch {
            try { action() }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (error: Exception) { _uiState.update { it.copy(managementError = "تعذر حفظ التغيير محليًا؛ أعد المحاولة") } }
            finally { _uiState.update { it.copy(isManaging = false) } }
        }
    }

    fun updateStatus(id: Long, isCompleted: Boolean) {
        if (!owns(id)) return
        manage { updateDonationStatusUseCase(id, if (isCompleted) "COMPLETED" else "AVAILABLE") }
    }

    fun deleteDonation(donation: Donation) = deleteDonation(donation) {}

    fun deleteDonation(donation: Donation, onDeleted: () -> Unit) {
        if (!owns(donation.id)) return
        manage { deleteDonationUseCase(donation); onDeleted() }
    }

    private fun owns(id: Long): Boolean = _uiState.value.myDonations.any {
        it.id == id && it.origin == "USER" && it.ownerId == _uiState.value.localOwnerId
    }

    fun editListing(donation: Donation, imageSources: List<String>? = null, onSaved: () -> Unit) {
        if (!owns(donation.id)) return
        manage {
            val repository = requireNotNull(listings) { "تعديل السجل غير متاح" }
            if (imageSources == null) repository.updateDonation(donation)
            else repository.updateDonation(donation, imageSources)
            onSaved()
        }
    }
}
