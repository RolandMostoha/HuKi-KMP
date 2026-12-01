import Shared
import SwiftUI

struct RoutePlannerRemoveStopButton: View {
    let strings: Strings
    var height: CGFloat = 44
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: "xmark")
                .font(.system(size: 18, weight: .regular))
                .foregroundStyle(Color(.secondaryLabel))
                .frame(width: 44, height: height)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(strings.get(id: SharedRes.strings().route_planner_a11y_delete_stop))
        .accessibilityIdentifier(TestTags.shared.ROUTE_PLANNER_DELETE_STOP_BUTTON)
    }
}

#Preview {
    RoutePlannerRemoveStopButton(strings: Strings(), action: {})
        .padding()
}
