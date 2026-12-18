package com.manish.edgelightning.model

import kotlinx.serialization.Serializable

@Serializable
data class SavedCombo(
    val name: String,
    val colors: List<Int>,
    val stops: List<Float>,
    val angle: Float
)

@Serializable
data class ColorLibrary(
    val favourites: List<Int> = emptyList(),
    val custom: List<Int> = emptyList(),
    val history: List<Int> = emptyList(),
    val combos: List<SavedCombo> = emptyList()
)
