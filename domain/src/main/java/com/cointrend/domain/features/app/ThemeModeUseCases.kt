package com.cointrend.domain.features.app

import com.cointrend.domain.models.ThemeMode
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetThemeModeFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {

    operator fun invoke(): Flow<ThemeMode> {
        return repository.getThemeModeFlow()
    }

}

class SetThemeModeUseCase @Inject constructor(
    private val repository: AppRepository
) {

    suspend operator fun invoke(themeMode: ThemeMode) {
        repository.setThemeMode(themeMode)
    }

}

class GetPureBlackFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {

    operator fun invoke(): Flow<Boolean> {
        return repository.getPureBlackFlow()
    }

}

class SetPureBlackUseCase @Inject constructor(
    private val repository: AppRepository
) {

    suspend operator fun invoke(enabled: Boolean) {
        repository.setPureBlack(enabled)
    }

}

class GetPureWhiteFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {

    operator fun invoke(): Flow<Boolean> {
        return repository.getPureWhiteFlow()
    }

}

class SetPureWhiteUseCase @Inject constructor(
    private val repository: AppRepository
) {

    suspend operator fun invoke(enabled: Boolean) {
        repository.setPureWhite(enabled)
    }

}

class GetWallpaperColorsFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {

    operator fun invoke(): Flow<Boolean> {
        return repository.getWallpaperColorsFlow()
    }

}

class SetWallpaperColorsUseCase @Inject constructor(
    private val repository: AppRepository
) {

    suspend operator fun invoke(enabled: Boolean) {
        repository.setWallpaperColors(enabled)
    }

}
