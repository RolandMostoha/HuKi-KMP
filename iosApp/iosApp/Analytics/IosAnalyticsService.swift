import FirebaseAnalytics
import Shared

class IosAnalyticsService: AnalyticsService {
    init() {
        #if DEBUG
        Analytics.setAnalyticsCollectionEnabled(FeatureFlags.shared.DEBUG_ENABLE_ANALYTICS)
        #endif
    }

    func logEvent(event: AnalyticsEvent) {
        var parameters: [String: Any] = event.params
        event.metrics.forEach { parameters[$0.key] = $0.value.int64Value }
        Analytics.logEvent(event.name, parameters: parameters)
    }

    func setUserProperty(property: UserProperty) {
        Analytics.setUserProperty(property.value, forName: property.name)
    }

    func setUserId(userId: String?) {
        Analytics.setUserID(userId)
    }
}
