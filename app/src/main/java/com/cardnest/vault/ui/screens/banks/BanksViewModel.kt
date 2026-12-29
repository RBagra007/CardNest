package com.cardnest.vault.ui.screens.banks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.domain.model.BankCardVariant
import com.cardnest.vault.domain.model.BankProfile
import com.cardnest.vault.domain.model.CardColorPreset
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.repository.CardRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BanksViewModel(
    private val repository: CardRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val banks: StateFlow<List<BankProfile>> = repository.observeBanksWithVariants()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureDefaultBanksSeeded()
        }
    }

    fun saveBank(
        id: Long = 0L,
        name: String,
        graceDays: Int,
        colorPreset: CardColorPreset,
        customerCare: String
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveBank(
                BankProfile(
                    id = id,
                    name = name.trim(),
                    defaultGraceDays = graceDays.coerceIn(1, 60),
                    colorPreset = colorPreset,
                    customerCareNumber = customerCare.trim()
                )
            )
            _events.emit(if (id == 0L) "${name.trim()} added" else "${name.trim()} updated")
        }
    }

    fun deleteBank(bank: BankProfile) {
        viewModelScope.launch {
            repository.deleteBank(bank.id)
            _events.emit("${bank.name} removed from saved banks")
        }
    }

    fun addVariant(
        bankId: Long,
        variantName: String,
        network: CardNetwork,
        isLifetimeFree: Boolean,
        annualFee: Double,
        waiverTarget: Double
    ) {
        if (variantName.isBlank()) return
        viewModelScope.launch {
            repository.saveVariant(
                BankCardVariant(
                    bankId = bankId,
                    variantName = variantName.trim(),
                    defaultNetwork = network,
                    defaultIsLifetimeFree = isLifetimeFree,
                    defaultAnnualFee = annualFee,
                    defaultWaiverTarget = waiverTarget
                )
            )
            _events.emit("${variantName.trim()} variant saved")
        }
    }

    fun deleteVariant(variant: BankCardVariant) {
        viewModelScope.launch {
            repository.deleteVariant(variant.id)
            _events.emit("${variant.variantName} removed")
        }
    }

    class Factory(private val repository: CardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BanksViewModel(repository) as T
        }
    }
}
