import WatchShared

/// A chapter of a day, or the day's reading from the first one still to be read.
struct WatchReadingRoute: Hashable {
    let day: PlanDayLocationModel
    /// The chapter's place in the day.
    let rowIndex: Int?

    var kotlinRowIndex: KotlinInt? {
        rowIndex.map { KotlinInt(int: Int32($0)) }
    }
}
