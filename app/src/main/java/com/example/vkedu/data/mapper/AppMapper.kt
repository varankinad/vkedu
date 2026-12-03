package com.example.vkedu.data.mapper

import com.example.vkedu.data.local.AppDetailsEntity
import com.example.vkedu.data.remote.dto.AppDetailDto
import com.example.vkedu.data.remote.dto.CatalogAppDto
import com.example.vkedu.domain.model.App
import com.example.vkedu.domain.model.Category

fun CatalogAppDto.toDomain(): App {
    return App(
        id = id,
        name = name,
        description = description,
        category = Category(key = category, title = category),
        iconUrl = iconUrl,
    )
}

fun List<CatalogAppDto>.toDomainList(): List<App> {
    return map { it.toDomain() }
}

fun AppDetailDto.toDomain(): App {
    return App(
        id = id,
        name = name,
        description = description,
        category = Category(key = category, title = category),
        iconUrl = iconUrl,
        developer = developer,
        size = size,
        ageRating = ageRating,
        screenshotUrlList = screenshotUrlList,
    )
}

fun AppDetailsEntity.toDomain(): App = App(
    id = id,
    name = name,
    description = description,
    category = Category(key = categoryKey, title = categoryTitle),
    iconUrl = iconUrl,
    developer = developer,
    size = size,
    ageRating = ageRating,
    screenshotUrlList = screenshotUrlList,
    isInWishlist = isInWishlist,
)

fun App.toEntity(): AppDetailsEntity = AppDetailsEntity(
    id = id,
    name = name,
    description = description,
    categoryKey = category.key,
    categoryTitle = category.title,
    iconUrl = iconUrl,
    developer = developer,
    size = size,
    ageRating = ageRating,
    screenshotUrlList = screenshotUrlList,
    isInWishlist = isInWishlist,
)

fun App.toCatalogDto(): CatalogAppDto {
    return CatalogAppDto(
        id = id,
        name = name,
        description = description,
        category = category.key,
        iconUrl = iconUrl,
    )
}

fun App.toDetailDto(): AppDetailDto {
    return AppDetailDto(
        id = id,
        name = name,
        description = description,
        category = category.key,
        iconUrl = iconUrl,
        developer = developer,
        size = size,
        ageRating = ageRating,
        screenshotUrlList = screenshotUrlList,
    )
}
