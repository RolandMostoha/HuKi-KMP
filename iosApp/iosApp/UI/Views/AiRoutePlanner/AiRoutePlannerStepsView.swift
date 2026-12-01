import Shared
import SwiftUI

struct AiRoutePlannerStepsView: View {
    let strings: Strings
    var activeStep = 0

    private let primary = Color(SharedRes.colors().primary.getUIColor())
    private let stepSize: CGFloat = 26

    private var labels: [String] {
        [
            strings.get(id: SharedRes.strings().ai_route_planner_step_describe),
            strings.get(id: SharedRes.strings().ai_route_planner_step_stops),
            strings.get(id: SharedRes.strings().ai_route_planner_step_route)
        ]
    }

    var body: some View {
        HStack(alignment: .top, spacing: 0) {
            ForEach(Array(labels.enumerated()), id: \.offset) { index, label in
                step(number: index + 1, label: label, index: index)
                    .frame(maxWidth: .infinity)
            }
        }
    }

    private func step(number: Int, label: String, index: Int) -> some View {
        let isActive = index == activeStep
        return VStack(spacing: 6) {
            HStack(spacing: 0) {
                connector(isVisible: index > 0)
                Text("\(number)")
                    .font(.caption.weight(.bold))
                    .foregroundStyle(isActive ? .white : primary)
                    .frame(width: stepSize, height: stepSize)
                    .background(isActive ? primary : primary.opacity(0.12), in: .circle)
                connector(isVisible: index < labels.count - 1)
            }
            Text(label)
                .font(.caption.weight(isActive ? .semibold : .medium))
                .foregroundStyle(isActive ? .primary : .secondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 3)
        }
    }

    private func connector(isVisible: Bool) -> some View {
        Rectangle()
            .fill(isVisible ? primary.opacity(0.22) : .clear)
            .frame(height: 1.5)
    }
}

#Preview {
    AiRoutePlannerStepsView(strings: Strings())
        .padding()
}
