import Foundation
import Shared

/// A link of a legal text as the address its run carries, and back: `Text` only hands a tap its URL. The other legal
/// text, or a section of one, carries its page's address on the site, so copying the link still gives a page to open;
/// a section of the text being read carries only its `#anchor`.
enum LegalLinkAddress {
    static func url(of link: any LegalLink) -> URL? {
        switch link {
        case let external as LegalLinkExternal:
            return URL(string: external.url)
        case let section as LegalLinkSection:
            return URL(string: "#\(section.anchor)")
        case let page as LegalLinkPage:
            var components = URLComponents(string: siteAddress(of: page.page))
            components?.fragment = page.anchor
            return components?.url
        default:
            return nil
        }
    }

    static func link(of url: URL) -> any LegalLink {
        var components = URLComponents(url: url, resolvingAgainstBaseURL: false)
        let anchor = components?.fragment
        components?.fragment = nil
        if url.scheme == nil, let anchor {
            return LegalLinkSection(anchor: anchor)
        }
        guard let page = LegalPage.entries.first(where: { siteAddress(of: $0) == components?.string }) else {
            return LegalLinkExternal(url: url.absoluteString)
        }
        return LegalLinkPage(page: page, anchor: anchor)
    }

    private static func siteAddress(of page: LegalPage) -> String {
        page == .termsOfService ? LegalUrl.shared.TERMS_OF_SERVICE : LegalUrl.shared.PRIVACY_POLICY
    }
}
