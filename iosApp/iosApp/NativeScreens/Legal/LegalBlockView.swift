import Shared
import SwiftUI

/// One block of a legal text: a section's title, a heading, a paragraph, a list, a callout or a table.
struct LegalBlockView: View {
    let block: any LegalBlock

    var body: some View {
        switch block {
        case let section as LegalBlockSection:
            Text(section.title.attributed)
                .font(.title3.bold())
                .padding(.top, 14)
                .accessibilityAddTraits(.isHeader)
        case let heading as LegalBlockHeading:
            Text(heading.text.attributed)
                .font(.headline)
                .padding(.top, 4)
                .accessibilityAddTraits(.isHeader)
        case let paragraph as LegalBlockParagraph:
            Text(paragraph.text.attributed)
        case let bullets as LegalBlockBullets:
            LegalBulletList(items: bullets.items)
        case let callout as LegalBlockCallout:
            LegalCalloutCard(callout: callout)
        case let table as LegalBlockTable:
            LegalTableCards(table: table)
        default:
            EmptyView()
        }
    }
}

private struct LegalBulletList: View {
    let items: [LegalText]

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(Array(items.enumerated()), id: \.offset) { _, item in
                HStack(alignment: .firstTextBaseline, spacing: 10) {
                    Text(verbatim: "•")
                        .foregroundStyle(.secondary)
                        .accessibilityHidden(true)
                    Text(item.attributed)
                }
            }
        }
    }
}

/// The policy's summary or the terms' acknowledgment.
private struct LegalCalloutCard: View {
    let callout: LegalBlockCallout

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(callout.title.attributed)
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            if let paragraph = callout.paragraph {
                Text(paragraph.attributed)
            }
            if !callout.items.isEmpty {
                LegalBulletList(items: callout.items)
            }
        }
        .legalCard()
    }
}

/// A table as cards, one per row, since the column is too narrow for columns of prose: the row's first cell its title,
/// each other cell under its column's name.
private struct LegalTableCards: View {
    let table: LegalBlockTable

    var body: some View {
        VStack(spacing: 10) {
            ForEach(Array(table.rows.enumerated()), id: \.offset) { _, row in
                VStack(alignment: .leading, spacing: 10) {
                    if let title = row.cells.first {
                        Text(title.attributed)
                            .font(.headline)
                    }
                    ForEach(Array(table.detailsOf(row: row).enumerated()), id: \.offset) { _, detail in
                        VStack(alignment: .leading, spacing: 2) {
                            if let label = detail.label {
                                Text(label.attributed)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            Text(detail.text.attributed)
                                .font(.subheadline)
                        }
                    }
                }
                .legalCard()
            }
        }
    }
}

private extension View {
    func legalCard() -> some View {
        padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius))
    }
}

private extension LegalText {
    /// The line with its bold runs and its links, whose taps reach the ViewModel through `LegalLinkAddress`.
    var attributed: AttributedString {
        spans.reduce(into: AttributedString()) { text, span in
            var run = AttributedString(span.text)
            if span.isBold {
                run.inlinePresentationIntent = .stronglyEmphasized
            }
            if let link = span.link {
                run.link = LegalLinkAddress.url(of: link)
            }
            text.append(run)
        }
    }
}
