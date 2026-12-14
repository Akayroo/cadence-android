package com.cadence.app.ui.screen.equipment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.repository.EquipmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class EquipmentViewModel @Inject constructor(
    private val equipmentRepository: EquipmentRepository,
) : ViewModel() {

    val equipmentList: StateFlow<List<Equipment>> = equipmentRepository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun toggleAvailability(equipment: Equipment) {
        viewModelScope.launch {
            equipmentRepository.setAvailability(equipment.id, !equipment.isAvailable)
        }
    }

    fun addEquipment(name: String, category: EquipmentCategory) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            equipmentRepository.upsert(
                Equipment(
                    id = UUID.randomUUID().toString(),
                    name = trimmed,
                    category = category,
                    isAvailable = true,
                    updatedAt = Instant.now(),
                ),
            )
        }
    }

    fun deleteEquipment(equipmentId: String) {
        viewModelScope.launch {
            equipmentRepository.deleteById(equipmentId)
        }
    }
}
