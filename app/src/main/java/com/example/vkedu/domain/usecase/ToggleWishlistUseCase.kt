package com.example.vkedu.domain.usecase

import com.example.vkedu.domain.repository.AppRepository
import javax.inject.Inject

class ToggleWishlistUseCase @Inject constructor(
    private val appRepository: AppRepository,
) {
    suspend operator fun invoke(id: String) = appRepository.toggleWishlist(id)
}
