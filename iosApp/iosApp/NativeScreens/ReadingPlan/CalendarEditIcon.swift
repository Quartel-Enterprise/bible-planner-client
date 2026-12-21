#if os(iOS)
import UIKit

extension UIImage {
    // Why: a new instance on each body evaluation would make SwiftUI rebuild the toolbar menu.
    @MainActor private static var calendarEditCache: [UIContentSizeCategory: UIImage] = [:]

    @MainActor static var calendarEdit: UIImage {
        let category = UITraitCollection.current.preferredContentSizeCategory
        if let cached = calendarEditCache[category] { return cached }
        let image = composeCalendarEdit()
        calendarEditCache[category] = image
        return image
    }

    // Why: SF Symbols has no calendar with a pencil, so the two are composed into one template image.
    private static func composeCalendarEdit() -> UIImage {
        let configuration = UIImage.SymbolConfiguration(textStyle: .body, scale: .large)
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
