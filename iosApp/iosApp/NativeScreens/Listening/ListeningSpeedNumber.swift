import Foundation

/// A listening speed as "1.25", with the decimal separator of the app's language, for each player's own "×" string.
func listeningSpeedNumber(_ speed: Float, locale: Locale) -> String {
    Double(speed).formatted(.number.precision(.fractionLength(0...2)).locale(locale))
}
