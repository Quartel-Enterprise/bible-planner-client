import Foundation

/// A listening speed as "1.25", with the decimal separator of the app's language, for each player's own "×" string;
/// `minimumFractionDigits` pads it ("1.00", "1.0") where a column of speeds lines up.
func listeningSpeedNumber(_ speed: Float, locale: Locale, minimumFractionDigits: Int = 0) -> String {
    Double(speed).formatted(.number.precision(.fractionLength(minimumFractionDigits...2)).locale(locale))
}
