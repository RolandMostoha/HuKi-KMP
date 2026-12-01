import Shared
import SwiftUI

extension MainView {
    func infoDestinations<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        content()
            .navigationDestination(for: LicencesRoute.self) { _ in
                LicencesView(onLocationIqClicked: { navigationPath.append(LocationIqRoute.locationIq) })
            }
            .navigationDestination(for: LocationIqRoute.self) { _ in
                LocationIqView()
            }
            .navigationDestination(for: SupportRoute.self) { _ in
                SupportView()
            }
    }
}
