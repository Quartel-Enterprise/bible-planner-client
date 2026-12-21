#if os(iOS)
import SwiftUI
import UIKit

extension UIImage {
    private struct CalendarEditTraits: Hashable {
        let contentSizeCategory: UIContentSizeCategory
        let isBold: Bool
    }

    // Why: a new instance on each body evaluation would make SwiftUI rebuild the toolbar menu.
    @MainActor private static var calendarEditCache: [CalendarEditTraits: UIImage] = [:]

    // Why: UITraitCollection.current is not the view's traits during a SwiftUI body, so the view passes them in.
    @MainActor static func calendarEdit(
        dynamicTypeSize: DynamicTypeSize,
        legibilityWeight: LegibilityWeight?
    ) -> UIImage {
        let traits = CalendarEditTraits(
            contentSizeCategory: UIContentSizeCategory(dynamicTypeSize),
            isBold: legibilityWeight == .bold
        )
        if let cached = calendarEditCache[traits] { return cached }
        let image = composeCalendarEdit(traits: traits)
        calendarEditCache[traits] = image
        return image
    }

    // Why: SF Symbols has no calendar with a pencil, so the two are composed into one template image.
    private static func composeCalendarEdit(traits: CalendarEditTraits) -> UIImage {
        let traitCollection = UITraitCollection { mutableTraits in
            mutableTraits.preferredContentSizeCategory = traits.contentSizeCategory
            mutableTraits.legibilityWeight = traits.isBold ? .bold : .regular
        }
        let configuration = UIImage.SymbolConfiguration(textStyle: .body, scale: .large)
            .withTraitCollection(traitCollection)
        guard let calendar = UIImage(systemName: "calendar", withConfiguration: configuration),
              let pencil = UIImage(systemName: "pencil", withConfiguration: configuration.applying(
                  UIImage.SymbolConfiguration(weight: .bold)
              ))
        else { return UIImage() }
        let size = calendar.size
        let badgeSide = size.height * 0.62
        let badge = CGRect(
            x: size.width - badgeSide * 0.8,
            y: size.height - badgeSide * 0.8,
            width: badgeSide,
            height: badgeSide
        )
        let canvas = CGSize(width: badge.maxX, height: badge.maxY)
        return UIGraphicsImageRenderer(size: canvas).image { context in
            calendar.draw(at: .zero)
            context.cgContext.setBlendMode(.clear)
            context.cgContext.fillEllipse(in: badge)
            context.cgContext.setBlendMode(.normal)
            pencil.draw(in: badge.insetBy(dx: badgeSide * 0.1, dy: badgeSide * 0.1))
        }
        .withRenderingMode(.alwaysTemplate)
    }
}
#endif
