package com.cointrend.domain.features.app

import com.cointrend.domain.models.StartScreen
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetStartScreenFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {

    operator fun invoke(): Flow<StartScreen> {
        return repository.getStartScreenFlow()
    }

}

class SetStartScreenUseCase @Inject constructor(
    private val repository: AppRepository
) {

    suspend operator fun invoke(startScreen: StartScreen) {
        repository.setStartScreen(startScreen)
    }

}
