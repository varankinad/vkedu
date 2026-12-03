package com.example.vkedu.domain.usecase

import com.example.vkedu.domain.model.App
import com.example.vkedu.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetAppByIdUseCase @Inject constructor(
    private val appRepository: AppRepository,
) {
    operator fun invoke(id: String): Flow<App> = flow {
        val app = appRepository.getAppById(id).getOrThrow()
        emitAll(appRepository.observeAppDetails(app.id))
    }
}
