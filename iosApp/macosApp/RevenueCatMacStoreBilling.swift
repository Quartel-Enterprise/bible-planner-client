import Foundation
import RevenueCat
import Shared

/// The Mac's purchases, through RevenueCat's Apple SDK and StoreKit. RevenueCat's Kotlin SDK, which the iOS app buys
/// through, has no macOS version, so Kotlin reaches the same RevenueCat project through this (`MacStoreBilling`).
/// Nothing here throws: a failure comes back as a `MacStoreError`, which Kotlin turns into what the paywall shows.
final class RevenueCatMacStoreBilling: MacStoreBilling {
    /// Kotlin calls in from any thread, and the async methods run on Swift's concurrent executor, so the two fields
    /// below are only read and written under this lock.
    private let lock = NSLock()
    private var customerInfoUpdates: Task<Void, Never>?
    /// The packages of the last `getOfferings`, so a purchase buys the one the paywall showed, even when RevenueCat
    /// would now serve another current offering (the user signed in from the paywall into an experiment's variant).
    private var shownPackages: [String: RevenueCat.Package] = [:]

    func configure(apiKey: String) {
        #if DEBUG
        Purchases.logLevel = .debug
        #endif
        Purchases.configure(withAPIKey: apiKey)
    }

    func getOfferings() async throws -> MacStoreOfferings {
        do {
            let packages = try await Purchases.shared.offerings().current?.availablePackages ?? []
            let packagesByIdentifier = Dictionary(packages.map { package in (package.identifier, package) }) { _, last in
                last
            }
            lock.withLock { shownPackages = packagesByIdentifier }
            return MacStoreOfferings(packages: packages.map(Self.macStorePackage), error: nil)
        } catch {
            return MacStoreOfferings(packages: [], error: Self.macStoreError(error))
        }
    }

    func getPurchaseError(packageIdentifier: String) async throws -> MacStoreError? {
        do {
            let shownPackage = lock.withLock { shownPackages[packageIdentifier] }
            let currentPackage = shownPackage == nil
                ? try await Purchases.shared.offerings().current?.package(identifier: packageIdentifier)
                : nil
            guard let package = shownPackage ?? currentPackage else {
                return MacStoreError(code: .other, message: "No package \(packageIdentifier) in the current offering")
            }
            let result = try await Purchases.shared.purchase(package: package)
            return result.userCancelled ? MacStoreError(code: .purchaseCancelled, message: nil) : nil
        } catch {
            return Self.macStoreError(error)
        }
    }

    func restorePurchases() async throws -> MacStoreRestoreResult {
        do {
            let customerInfo = try await Purchases.shared.restorePurchases()
            return MacStoreRestoreResult(customerInfo: Self.macStoreCustomerInfo(customerInfo), error: nil)
        } catch {
            return MacStoreRestoreResult(customerInfo: nil, error: Self.macStoreError(error))
        }
    }

    func getCustomerInfo(fetchPolicy: MacStoreFetchPolicy) async throws -> MacStoreCustomerInfo? {
        let customerInfo = try? await Purchases.shared.customerInfo(fetchPolicy: Self.cacheFetchPolicy(fetchPolicy))
        return customerInfo.map(Self.macStoreCustomerInfo)
    }

    /// A failed log in leaves RevenueCat on the user it had, so Pro follows the last account it could confirm.
    func logIn(appUserId: String) async throws {
        _ = try? await Purchases.shared.logIn(appUserId)
    }

    /// RevenueCat refuses to log out a user that is already anonymous, which is the state this asks for anyway.
    func logOut() async throws {
        guard !Purchases.shared.isAnonymous else { return }
        _ = try? await Purchases.shared.logOut()
    }

    func setFirebaseAppInstanceId(firebaseAppInstanceId: String?) {
        Purchases.shared.attribution.setFirebaseAppInstanceID(firebaseAppInstanceId)
    }

    func setCustomerInfoListener(listener: MacStoreCustomerInfoListener?) {
        lock.withLock {
            customerInfoUpdates?.cancel()
            customerInfoUpdates = listener.map { listener in
                Task {
                    for await customerInfo in Purchases.shared.customerInfoStream {
                        listener.onCustomerInfoUpdated(customerInfo: Self.macStoreCustomerInfo(customerInfo))
                    }
                }
            }
        }
    }

    private static func macStorePackage(_ package: RevenueCat.Package) -> MacStorePackage {
        let product = package.storeProduct
        var micros = product.price * 1_000_000
        var roundedMicros = Decimal()
        NSDecimalRound(&roundedMicros, &micros, 0, .plain)
        let priceMicros = NSDecimalNumber(decimal: roundedMicros).int64Value
        return MacStorePackage(
            identifier: package.identifier,
            type: storePackageType(package.packageType),
            priceString: product.localizedPriceString,
            priceMicros: priceMicros,
            title: product.localizedTitle
        )
    }

    private static func storePackageType(_ packageType: PackageType) -> StorePackageType {
        switch packageType {
        case .monthly: .monthly
        case .annual: .annual
        default: .unknown
        }
    }

    private static func macStoreCustomerInfo(_ customerInfo: CustomerInfo) -> MacStoreCustomerInfo {
        var subscriptionManagementUrls: [String: String] = [:]
        var gracePeriodEndsMillis: [String: KotlinLong] = [:]
        customerInfo.subscriptionsByProductIdentifier.forEach { productIdentifier, subscription in
            subscriptionManagementUrls[productIdentifier] = subscription.managementURL?.absoluteString
            gracePeriodEndsMillis[productIdentifier] = subscription.gracePeriodExpiresDate.map(epochMillis)
        }
        return MacStoreCustomerInfo(
            entitlements: customerInfo.entitlements.all.values.map(macStoreEntitlement),
            managementUrl: customerInfo.managementURL?.absoluteString,
            subscriptionManagementUrls: subscriptionManagementUrls,
            gracePeriodEndsMillis: gracePeriodEndsMillis
        )
    }

    private static func macStoreEntitlement(_ entitlement: EntitlementInfo) -> MacStoreEntitlement {
        MacStoreEntitlement(
            identifier: entitlement.identifier,
            productIdentifier: entitlement.productIdentifier,
            latestPurchaseDateMillis: entitlement.latestPurchaseDate.map(epochMillis),
            expirationDateMillis: entitlement.expirationDate.map(epochMillis),
            isActive: entitlement.isActive,
            willRenew: entitlement.willRenew,
            unsubscribeDetectedAtMillis: entitlement.unsubscribeDetectedAt.map(epochMillis),
            billingIssueDetectedAtMillis: entitlement.billingIssueDetectedAt.map(epochMillis),
            store: purchaseStore(entitlement.store)
        )
    }

    private static func epochMillis(_ date: Date) -> KotlinLong {
        KotlinLong(value: Int64(date.timeIntervalSince1970 * 1000))
    }

    /// The store a subscription was bought in, as the iOS app's Kotlin SDK names it (`PurchaseStoreMapper`).
    private static func purchaseStore(_ store: Store) -> PurchaseStore? {
        switch store {
        case .appStore, .macAppStore: .appStore
        case .playStore: .playStore
        case .rcBilling, .stripe: .web
        default: nil
        }
    }

    private static func cacheFetchPolicy(_ fetchPolicy: MacStoreFetchPolicy) -> CacheFetchPolicy {
        if fetchPolicy == .cachedOrFetched {
            .cachedOrFetched
        } else if fetchPolicy == .fetchCurrent {
            .fetchCurrent
        } else {
            .notStaleCachedOrFetched
        }
    }

    private static func macStoreError(_ error: Error) -> MacStoreError {
        let code: MacStoreErrorCode = switch error as? RevenueCat.ErrorCode {
        case .purchaseCancelledError: .purchaseCancelled
        case .networkError, .offlineConnectionError: .network
        case .paymentPendingError: .paymentPending
        default: .other
        }
        return MacStoreError(code: code, message: error.localizedDescription)
    }
}
