import SwiftUI

/// What a profile row shows at its end: where its tap leads, or that it's working.
enum ProfileRowAccessory {
    /// Opens another screen of the app.
    case chevron
    /// Leaves the app for a web page or the App Store.
    case externalLink
    case progress
}

/// Where a profile row's symbol comes from.
enum ProfileRowImage {
    case systemSymbol
    /// A custom symbol of the asset catalog, sized by the font like an SF Symbol.
    case customSymbol
    /// A template image of the asset catalog, for a brand's glyph.
    case assetGlyph
}

/// A row of the profile: a symbol in the tint, a title and an optional value. A row that deletes reads like the
/// others: red is for the button that confirms it.
struct ProfileRow: View {
    let title: String
    let systemImage: String
    var image = ProfileRowImage.systemSymbol
    var subtitle: String? = nil
    /// Draws a placeholder where the subtitle goes while its value loads.
    var isSubtitleLoading = false
    /// Draws the subtitle in red, for something the person has to fix.
    var isWarning = false
    /// Marks the row whose screen is open beside the profile on a wide window.
    var isSelected = false
    var accessory = ProfileRowAccessory.chevron
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                ProfileRowSymbol(systemImage: systemImage, image: image)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .foregroundStyle(Color.primary)
                    subtitleView
                }
                // A Mac button centers the lines of its label.
                .multilineTextAlignment(.leading)
                Spacer(minLength: 8)
                accessoryView
            }
            .profileCardRowInsets()
            .contentShape(Rectangle())
        }
        .disabled(accessory == .progress)
        .listRowBackground(isSelected ? GroupedCard.selectedRowBackground : nil)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    @ViewBuilder
    private var subtitleView: some View {
        if isSubtitleLoading {
            Text(verbatim: "Placeholder value")
                .font(.footnote)
                .redacted(reason: .placeholder)
                .accessibilityHidden(true)
        } else if let subtitle {
            // The colors by name: inside a button, the hierarchical styles are shades of the tint.
            Text(subtitle)
                .font(.footnote)
                .foregroundStyle(isWarning ? Color.red : Color.secondary)
        }
    }

    @ViewBuilder
    private var accessoryView: some View {
        switch accessory {
        case .chevron:
            ProfileChevron()
        case .externalLink:
            ProfileChevron(systemImage: "arrow.up.forward")
        case .progress:
            ProgressView()
        }
    }
}

/// A row's symbol: an outline in the tint, in a column as wide as the widest symbol so the titles line up. It grows
/// with Dynamic Type.
struct ProfileRowSymbol: View {
    let systemImage: String
    var image = ProfileRowImage.systemSymbol
    @ScaledMetric(relativeTo: .body) private var width: CGFloat = 28
    /// The size of an asset glyph beside the SF Symbols of the other rows at the body font.
    @ScaledMetric(relativeTo: .body) private var assetSize: CGFloat = bodySymbolSize

    var body: some View {
        symbol
            .foregroundStyle(Color.accentColor)
            .frame(width: width)
            .accessibilityHidden(true)
    }

    @ViewBuilder
    private var symbol: some View {
        switch image {
        case .systemSymbol:
            Image(systemName: systemImage)
                .font(.body)
        case .customSymbol:
            Image(systemImage)
                .font(.body)
        case .assetGlyph:
            Image(systemImage)
                .resizable()
                .scaledToFit()
                .frame(width: assetSize, height: assetSize)
        }
    }
}

#if os(macOS)
private let bodySymbolSize: CGFloat = 16
#else
private let bodySymbolSize: CGFloat = 21
#endif

/// The small symbol at a row's end that says where its tap leads.
struct ProfileChevron: View {
    var systemImage = "chevron.forward"

    var body: some View {
        Image(systemName: systemImage)
            .font(.footnote.weight(.semibold))
            .foregroundStyle(Color(uiColor: .tertiaryLabel))
            .accessibilityHidden(true)
    }
}
