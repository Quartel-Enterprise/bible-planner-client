package com.quare.bibleplanner.feature.books.presentation.model

/*
 * Why: the grids go from the largest cards to the smallest, the order a pinch walks. Each UI picks the columns of a
 * density for its own width. "Grid" is the name devices saved before the other densities, and stays the roomiest one.
 */
enum class BookLayoutFormat {
    List,
    Grid,
    GridMedium,
    GridDense,
    ;

    val isGrid: Boolean
        get() = this != List
}
