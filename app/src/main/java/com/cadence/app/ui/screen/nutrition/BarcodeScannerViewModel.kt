package com.cadence.app.ui.screen.nutrition

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.R
import com.cadence.app.data.nutrition.OpenFoodFactsClient
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BarcodeScannerUiState(
    val barcodeInput: String = "",
    val isLoading: Boolean = false,
    val foundFood: Food? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
class BarcodeScannerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val nutritionRepository: NutritionRepository,
    private val openFoodFactsClient: OpenFoodFactsClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BarcodeScannerUiState())
    val uiState: StateFlow<BarcodeScannerUiState> = _uiState.asStateFlow()

    fun onBarcodeChanged(value: String) {
        _uiState.value = _uiState.value.copy(barcodeInput = value)
    }

    fun onBarcodeDetected(code: String) {
        val clean = code.trim()
        if (clean.isEmpty() || _uiState.value.isLoading || clean == _uiState.value.barcodeInput) return
        _uiState.value = _uiState.value.copy(barcodeInput = clean)
        lookupBarcode(clean)
    }

    fun lookupBarcode(code: String = _uiState.value.barcodeInput) {
        val clean = code.trim().filter { it.isDigit() }
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null)
            val local = nutritionRepository.getFoodByBarcode(clean)
            if (local != null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    foundFood = local,
                    statusMessage = context.getString(R.string.scanner_found_local, local.name),
                )
                return@launch
            }

            val remote = openFoodFactsClient.fetchByBarcode(clean)
            remote.fold(
                onSuccess = { fetched ->
                    nutritionRepository.saveFood(fetched)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        foundFood = fetched,
                        statusMessage = context.getString(R.string.scanner_found_off, fetched.name),
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        statusMessage = err.message ?: "Erreur réseau/produit",
                    )
                },
            )
        }
    }
}
