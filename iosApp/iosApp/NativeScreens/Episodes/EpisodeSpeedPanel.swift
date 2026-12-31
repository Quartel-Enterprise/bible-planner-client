import Shared
import SwiftUI

/// The speed panel: the speed on top, − a slider and + below it, then the suggested speeds. It opens as a popover by
/// the stage's corner on an iPad and the Mac, and as a short sheet on an iPhone, where a popover becomes one. − and +
/// send the neighbour step the state holds, and the slider sends its speed once the drag ends, while the speed on top
/// follows the thumb. The panel stays open, so the person can try a few.
struct EpisodeSpeedPanel: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var draggedSpeed: Float?
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.dismiss) private var dismiss

    #if os(macOS)
    private let stepButtonSize: CGFloat = 28
    private let presetHeight: CGFloat = 30
    private let spacing: CGFloat = 10
    #else
    private let stepButtonSize: CGFloat = 48
    private let presetHeight: CGFloat = 44
    private let spacing: CGFloat = 16
    #endif

    private var control: EpisodeSpeedControlUiModel {
        state.speedControl
    }

    private var shownSpeed: Float {
        draggedSpeed ?? state.speed
    }

    var body: some View {
        VStack(spacing: spacing) {
            Text(strings.format("speed_value", strings.speedNumber(shownSpeed, minimumFractionDigits: 2)))
                .font(valueFont)
                .monospacedDigit()
                .accessibilityAddTraits(.updatesFrequently)
            HStack(spacing: spacing) {
                stepButton(isFaster: false, target: control.slower)
                slider
                stepButton(isFaster: true, target: control.faster)
            }
            presets
        }
        // The dragged speed stays on top until the one it sent arrives, so it doesn't flick back meanwhile.
        .onChange(of: state.speed) { _, _ in draggedSpeed = nil }
        .padding(.horizontal, 14)
        .padding(.top, 14)
        .padding(.bottom, 8)
        .environment(\.locale, strings.locale)
        .onEscapeKey { dismiss() }
        #if os(macOS)
        .frame(width: 300)
        #else
        .frame(idealWidth: 380)
        // An accessibility text size needs more than the short sheet, so it opens full height.
        .presentationDetents(dynamicTypeSize.isAccessibilitySize ? [.large] : [.height(240), .large])
        .presentationDragIndicator(.visible)
        .presentationCompactAdaptation(.sheet)
        #endif
    }

    private var valueFont: Font {
        #if os(macOS)
        .headline
        #else
        .title2.weight(.semibold)
        #endif
    }

    private var slider: some View {
        // Float, as the state holds it: widened to Double, 0.05 drifts and the last step would miss 2×.
        Slider(
            value: Binding(
                get: { shownSpeed },
                set: { speed in draggedSpeed = speed }
            ),
            in: control.min...control.max,
            step: control.step
        ) {
            Text(strings.text("speed"))
        } onEditingChanged: { isEditing in
            guard !isEditing, let speed = draggedSpeed else { return }
            // A drag let go where it started changes nothing, so it sends nothing.
            if abs(speed - state.speed) < control.step / 2 {
                draggedSpeed = nil
            } else {
                onEvent(EpisodePlayerUiEventOnSpeedChange(speed: speed, source: .slider))
            }
        }
        // The Mac draws the slider's label beside it; VoiceOver still reads it.
        .labelsHidden()
        .accessibilityValue(strings.speed(shownSpeed))
    }

    private func stepButton(isFaster: Bool, target: KotlinFloat?) -> some View {
        Button {
            guard let target else { return }
            onEvent(EpisodePlayerUiEventOnSpeedChange(speed: target.floatValue, source: .step))
        } label: {
            Image(systemName: isFaster ? "plus" : "minus")
                .font(.body.weight(.semibold))
                .frame(width: stepButtonSize, height: stepButtonSize)
                .background(.fill.tertiary, in: Circle())
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .disabled(target == nil)
        .accessibilityLabel(strings.text(isFaster ? "speed_faster" : "speed_slower"))
    }

    private var presets: some View {
        HStack(alignment: .top, spacing: 6) {
            ForEach(control.presets.map(\.floatValue), id: \.self) { preset in
                presetButton(preset)
            }
        }
    }

    private func presetButton(_ preset: Float) -> some View {
        // The thumb lands on Float steps, so a dragged speed matches a preset within half a step.
        let isSelected = abs(preset - shownSpeed) < control.step / 2
        let isNormal = preset == 1
        return VStack(spacing: 6) {
            Button {
                onEvent(EpisodePlayerUiEventOnSpeedChange(speed: preset, source: .preset))
            } label: {
                Text(strings.speedNumber(preset, minimumFractionDigits: 1))
                    .font(.subheadline.weight(.semibold))
                    .monospacedDigit()
                    .frame(maxWidth: .infinity, minHeight: presetHeight)
                    .background(
                        isSelected ? AnyShapeStyle(Color.accentColor.opacity(0.25)) : AnyShapeStyle(.fill.tertiary),
                        in: Capsule()
                    )
                    .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(isNormal ? strings.format("speed_normal_value", strings.speed(preset), strings.text("speed_normal")) : strings.speed(preset))
            .accessibilityAddTraits(isSelected ? .isSelected : [])
            Text(isNormal ? strings.text("speed_normal") : " ")
                .font(.caption)
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
        }
    }
}
