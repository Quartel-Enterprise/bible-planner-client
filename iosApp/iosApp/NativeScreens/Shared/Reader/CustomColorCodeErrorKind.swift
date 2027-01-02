import Shared
import SwiftUI

/// Kotlin enums reach Swift as classes, so this mirrors `CustomColorCodeError` by `name` for an exhaustive switch.
enum CustomColorCodeErrorKind: String {
    case notACode = "NOT_A_CODE"
    case rgbOutOfRange = "RGB_OUT_OF_RANGE"

    init?(_ error: CustomColorCodeError?) {
        guard let error else { return nil }
        self.init(rawValue: error.name)
    }
}
