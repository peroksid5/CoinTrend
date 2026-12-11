package com.cointrend.domain.features.app

import com.cointrend.domain.models.NumberFormatStyle
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetNumberFormatFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {

    operator fun invoke(): Flow<NumberFormatStyle> {
        return repository.getNumberFormatFlow()
    }

}

class SetNumberFormatUseCase @Inject constructor(
    private val repository: AppRepository
) {

    suspend operator fun invoke(numberFormat: NumberFormatStyle) {
        repository.setNumberFormat(numberFormat)
    }

}
