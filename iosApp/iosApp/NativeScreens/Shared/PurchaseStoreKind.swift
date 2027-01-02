import Shared

enum PurchaseStoreKind: String {
    case appStore = "APP_STORE"
    case playStore = "PLAY_STORE"
    case web = "WEB"

    init?(_ store: PurchaseStore?) {
        guard let store else { return nil }
        self.init(rawValue: store.name)
    }
}
