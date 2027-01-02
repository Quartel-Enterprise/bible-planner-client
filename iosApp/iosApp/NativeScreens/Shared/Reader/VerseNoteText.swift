import Shared
import SwiftUI

/// Maps the verse note sheet's state to text in the in-app language.
struct VerseNoteText: Equatable, LocalizedStringTable {
    static let table = "VerseNote"

    let localization: NativeLocalization
}
