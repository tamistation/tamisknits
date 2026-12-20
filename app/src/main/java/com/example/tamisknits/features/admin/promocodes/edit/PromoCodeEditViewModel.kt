package com.example.tamisknits.features.admin.promocodes.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import com.example.tamisknits.features.admin.promocodes.PromoCodeForm
import com.example.tamisknits.features.admin.promocodes.PromoCodesAdminUseCase
import com.example.tamisknits.features.admin.promocodes.PromoField
import com.example.tamisknits.models.PromoCodeRules
import com.example.tamisknits.navigation.AdminRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class PromoCodeEditViewModel @Inject constructor(
    private val useCase: PromoCodesAdminUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val editingCode: String? = savedStateHandle.toRoute<AdminRoute.PromoCodeEdit>().code
    private var originalExpiresAt: Long? = null

    private val _uiState = MutableStateFlow(PromoCodeEditUiState(isEditing = editingCode != null))
    val uiState: StateFlow<PromoCodeEditUiState> = _uiState.asStateFlow()

    init {
        if (editingCode != null) load(editingCode)
    }

    private fun load(code: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        useCase.getPromoCode(
            code = code,
            onSuccess = { promo ->
                if (promo == null) {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "This code no longer exists")
                    }
                } else {
                    originalExpiresAt = promo.expiresAt.takeIf { promo.hasExpiry }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            form = useCase.toForm(promo),
                            usedCount = promo.usedCount
                        )
                    }
                }
            },
            onFailure = { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error) }
            }
        )
    }

    fun retry() {
        editingCode?.let(::load)
    }

    private fun updateForm(field: PromoField?, change: (PromoCodeForm) -> PromoCodeForm) {
        _uiState.update {
            it.copy(
                form = change(it.form),
                fieldErrors = if (field == null) it.fieldErrors else it.fieldErrors - field
            )
        }
    }

    fun onCodeChange(value: String) {
        if (_uiState.value.isEditing) return // the code is the document id: fixed once created
        updateForm(PromoField.CODE) { it.copy(code = PromoCodeRules.normalize(value)) }
    }

    fun onPercentageChange(value: String) =
        updateForm(PromoField.PERCENTAGE) {
            it.copy(
                percentage = value.filter(Char::isDigit).take(2)
            )
        }

    fun onMinOrderChange(value: String) =
        updateForm(PromoField.MIN_ORDER) {
            it.copy(minOrderTotal = value.filter { c -> c.isDigit() || c == '.' }.take(9))
        }

    fun onMaxUsesChange(value: String) =
        updateForm(PromoField.MAX_USES) { it.copy(maxUses = value.filter(Char::isDigit).take(7)) }

    fun onOnePerCustomerChange(value: Boolean) =
        updateForm(null) { it.copy(onePerCustomer = value) }

    fun onActiveChange(value: Boolean) = updateForm(null) { it.copy(active = value) }

    fun openDatePicker() = _uiState.update { it.copy(showDatePicker = true) }

    fun dismissDatePicker() = _uiState.update { it.copy(showDatePicker = false) }

    // pickerMillis is the DatePicker's UTC-midnight selection.
    fun onExpiryPicked(pickerMillis: Long?) {
        _uiState.update { it.copy(showDatePicker = false) }
        if (pickerMillis != null) {
            updateForm(PromoField.EXPIRY) {
                it.copy(
                    expiresAt = useCase.endOfDayFromPicker(
                        pickerMillis
                    )
                )
            }
        }
    }

    fun clearExpiry() = updateForm(PromoField.EXPIRY) { it.copy(expiresAt = null) }

    fun expiryPickerMillis(): Long? = _uiState.value.form.expiresAt?.let(useCase::pickerMillisFrom)

    fun todayPickerMillis(): Long = useCase.todayPickerMillis()

    fun save() {
        val state = _uiState.value
        if (state.isBusy || state.isLoading) return
        val errors = useCase.validate(state.form, state.usedCount, originalExpiresAt)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }
        val promo = useCase.toPromoCode(state.form)
        _uiState.update { it.copy(isSaving = true, fieldErrors = emptyMap()) }

        val onSuccess = { _uiState.update { it.copy(isSaving = false, isDone = true) } }
        if (state.isEditing) {
            useCase.update(
                promo,
                onSuccess = onSuccess,
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            message = error
                        )
                    }
                }
            )
        } else {
            useCase.create(
                promo,
                onSuccess = onSuccess,
                onFailure = { error ->
                    _uiState.update {
                        // An existing code is shown on the field itself.
                        if (useCase.isDuplicateCodeError(error)) {
                            it.copy(isSaving = false, fieldErrors = mapOf(PromoField.CODE to error))
                        } else {
                            it.copy(isSaving = false, message = error)
                        }
                    }
                }
            )
        }
    }

    fun onDeleteClick() = _uiState.update { it.copy(showDeleteDialog = true) }

    fun dismissDeleteDialog() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        val code = editingCode ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isDeleting = true) }
        useCase.delete(
            code,
            onSuccess = {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        isDone = true
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(isDeleting = false, showDeleteDialog = false, message = error)
                }
            }
        )
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }
}
