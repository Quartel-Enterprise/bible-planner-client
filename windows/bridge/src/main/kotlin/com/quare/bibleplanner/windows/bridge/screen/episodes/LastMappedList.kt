package com.quare.bibleplanner.windows.bridge.screen.episodes

// Why: by identity, which costs nothing to compare: the same list again gives the one it was mapped to.
internal class LastMappedList<Source, Mapped>(
    private val mapItem: (Source) -> Mapped,
) {
    private var source: List<Source>? = null
    private var mapped: List<Mapped> = emptyList()

    fun getMapped(list: List<Source>): List<Mapped> {
        if (list !== source) {
            mapped = list.map(mapItem)
            source = list
        }
        return mapped
    }
}
