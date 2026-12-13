import Shared
import SwiftUI

/// What the timeline shows over the scene at this instant: a title, a quote, a grid, a list or the end card. Each one
/// fades in and out with the timeline, so the stage never jumps from one to the next.
struct EpisodeStageElements: View {
    let elements: [ActiveElementModel]
    let strings: EpisodePlayerText
    let onReferenceClick: (String) -> Void

    var body: some View {
        VStack(spacing: 12) {
            ForEach(StageElement.of(elements)) { element in
                StageElementContent(active: element.model, strings: strings, onReferenceClick: onReferenceClick)
                    .transition(.opacity)
            }
        }
        .frame(maxWidth: .infinity)
        .animation(.easeInOut(duration: 0.3), value: StageElement.of(elements).map(\.id))
    }
}

/// An element with an identity that lasts while it shows, as more of its rows or items appear.
private struct StageElement: Identifiable {
    let id: String
    let model: ActiveElementModel

    static func of(_ elements: [ActiveElementModel]) -> [StageElement] {
        elements.map { active in
            StageElement(id: "\(type(of: active.element))@\(active.element.fromSeconds)", model: active)
        }
    }
}

private struct StageElementContent: View {
    let active: ActiveElementModel
    let strings: EpisodePlayerText
    let onReferenceClick: (String) -> Void

    var body: some View {
        switch active.element {
        case let title as TimelineElementModelTitle:
            titleContent(title)
        case let quote as TimelineElementModelQuote:
            quoteContent(quote)
        case let grid as TimelineElementModelGrid:
            StageGrid(
                rows: Array(grid.rows.prefix(Int(active.visibleParts))),
                highlightedColumns: Set(active.highlightedColumns.map(\.intValue))
            )
        case let list as TimelineElementModelItemList:
            listContent(list)
        case let endCard as TimelineElementModelEndCard:
            endCardContent(endCard)
        default:
            EmptyView()
        }
    }

    @ViewBuilder
    private func titleContent(_ element: TimelineElementModelTitle) -> some View {
        VStack(spacing: 6) {
            if let kicker = element.kicker {
                Text(kicker.uppercased(with: strings.locale))
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(EpisodeStageColors.accent)
            }
            Text(element.title)
                .font(.system(.title, design: .serif).weight(.semibold))
                .foregroundStyle(EpisodeStageColors.text)
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
            if let reference = element.reference {
                referenceButton(reference)
            }
        }
    }

    @ViewBuilder
    private func quoteContent(_ element: TimelineElementModelQuote) -> some View {
        VStack(spacing: 6) {
            Text(strings.format("quote", element.text))
                .font(.system(.title3, design: .serif).italic())
                .foregroundStyle(EpisodeStageColors.text)
                .multilineTextAlignment(.center)
            if let reference = element.reference {
                referenceButton(reference)
            }
        }
    }

    /// A reference opens the reader in the person's own version, which the label says for VoiceOver.
    private func referenceButton(_ reference: String) -> some View {
        Button {
            onReferenceClick(reference)
        } label: {
            Text(reference)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(EpisodeStageColors.accent)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(strings.format("open_reference", reference))
    }

    private func listContent(_ element: TimelineElementModelItemList) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            if let heading = element.heading {
                Text(heading)
                    .font(.system(.headline, design: .serif))
                    .foregroundStyle(EpisodeStageColors.text)
                    .accessibilityAddTraits(.isHeader)
            }
            ForEach(Array(element.items.prefix(Int(active.visibleParts)).enumerated()), id: \.offset) { _, item in
                VStack(alignment: .leading, spacing: 2) {
                    Text(strings.format("list_item", item.text))
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(EpisodeStageColors.text)
                    if let caption = item.caption {
                        Text(caption)
                            .font(.caption)
                            .foregroundStyle(EpisodeStageColors.mutedText)
                            .padding(.leading, 14)
                    }
                }
                .accessibilityElement(children: .combine)
                .transition(.opacity)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .animation(.easeInOut(duration: 0.3), value: active.visibleParts)
    }

    private func endCardContent(_ element: TimelineElementModelEndCard) -> some View {
        VStack(spacing: 6) {
            Text(element.title)
                .font(.system(.title2, design: .serif).weight(.semibold))
                .foregroundStyle(EpisodeStageColors.text)
                .multilineTextAlignment(.center)
            if let subtitle = element.subtitle {
                Text(subtitle)
                    .font(.subheadline)
                    .foregroundStyle(EpisodeStageColors.mutedText)
                    .multilineTextAlignment(.center)
            }
        }
    }
}

/// A comparison grid whose rows appear one by one and whose columns light up as the episode talks about them.
private struct StageGrid: View {
    let rows: [TimelineGridRowModel]
    let highlightedColumns: Set<Int>

    var body: some View {
        // A row without a label keeps an empty cell where the others have one, so the columns stay aligned.
        let hasLabels = rows.contains { $0.label != nil }
        Grid(horizontalSpacing: 6, verticalSpacing: 6) {
            ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                GridRow(alignment: .center) {
                    if let label = row.label {
                        Text(label)
                            .font(.caption.weight(.medium))
                            .foregroundStyle(EpisodeStageColors.mutedText)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    } else if hasLabels {
                        Color.clear
                            .gridCellUnsizedAxes(.vertical)
                    }
                    ForEach(Array(row.cells.enumerated()), id: \.offset) { column, cell in
                        cellView(cell, isHighlighted: highlightedColumns.contains(column))
                    }
                }
                .accessibilityElement(children: .combine)
                .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.3), value: rows.count)
        .animation(.easeInOut(duration: 0.3), value: highlightedColumns)
    }

    private func cellView(_ cell: TimelineGridCellModel, isHighlighted: Bool) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            if let kicker = cell.kicker {
                Text(kicker)
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(EpisodeStageColors.accent)
            }
            Text(cell.text)
                .font(.caption)
                .foregroundStyle(EpisodeStageColors.text)
        }
        .padding(6)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            isHighlighted ? Color.white.opacity(0.16) : Color.clear,
            in: RoundedRectangle(cornerRadius: 8)
        )
    }
}
