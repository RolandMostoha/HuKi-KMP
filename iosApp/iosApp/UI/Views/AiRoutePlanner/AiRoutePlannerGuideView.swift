import Shared
import SwiftUI

struct AiRoutePlannerGuideView: View {
    let strings: Strings

    @Environment(\.dismiss) private var dismiss

    private let primary = Color(SharedRes.colors().primary.getUIColor())

    private var steps: [(title: StringResource, description: StringResource)] {
        let res = SharedRes.strings()
        return [
            (res.ai_route_planner_step_describe, res.ai_route_planner_guide_step_describe),
            (res.ai_route_planner_step_stops, res.ai_route_planner_guide_step_stops),
            (res.ai_route_planner_step_link, res.ai_route_planner_guide_step_link),
            (res.ai_route_planner_step_route, res.ai_route_planner_guide_step_route)
        ]
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                requirementsCard
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                        guideStep(number: index + 1, step: step, hasNext: index < steps.count - 1)
                    }
                }
                Text(strings.get(id: SharedRes.strings().ai_route_planner_guide_disclaimer))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(.horizontal, 16)
                Button {
                    dismiss()
                } label: {
                    Text(strings.get(id: SharedRes.strings().ai_route_planner_guide_confirm))
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .buttonBorderShape(.capsule)
                .controlSize(.large)
                .tint(primary)
                .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_GUIDE_CONFIRM)
            }
            .padding(16)
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle(strings.get(id: SharedRes.strings().ai_route_planner_guide_title))
        .navigationBarTitleDisplayMode(.inline)
        .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_GUIDE_PAGE)
    }

    private var requirementsCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(strings.get(id: SharedRes.strings().ai_route_planner_guide_requirements_title).uppercased())
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(strings.get(id: SharedRes.strings().ai_route_planner_guide_requirements))
                .font(.subheadline)
            FlowLayout(spacing: 8) {
                assistantPill(strings.get(id: SharedRes.strings().ai_route_planner_chatgpt)) {
                    ChatGptLogo(size: 16)
                }
                assistantPill(strings.get(id: SharedRes.strings().ai_route_planner_gemini)) {
                    Image(uiImage: SharedRes.images().ic_logo_gemini.toUIImage()!)
                        .resizable()
                        .frame(width: 16, height: 16)
                }
                assistantPill(strings.get(id: SharedRes.strings().ai_route_planner_guide_any_ai), isMuted: true) {
                    EmptyView()
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            Color(.secondarySystemGroupedBackground),
            in: RoundedRectangle(cornerRadius: 24, style: .continuous)
        )
    }

    private func assistantPill<Icon: View>(
        _ title: String,
        isMuted: Bool = false,
        @ViewBuilder icon: () -> Icon
    ) -> some View {
        HStack(spacing: 8) {
            icon()
            Text(title)
                .font(.subheadline.weight(isMuted ? .regular : .semibold))
                .foregroundStyle(isMuted ? .secondary : .primary)
        }
        .padding(.horizontal, 13)
        .padding(.vertical, 8)
        .background(Color(.tertiarySystemFill), in: .capsule)
    }

    private func guideStep(
        number: Int,
        step: (title: StringResource, description: StringResource),
        hasNext: Bool
    ) -> some View {
        HStack(alignment: .top, spacing: 16) {
            VStack(spacing: 6) {
                Text("\(number)")
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(.white)
                    .frame(width: 32, height: 32)
                    .background(primary, in: .circle)
                if hasNext {
                    Rectangle()
                        .fill(primary.opacity(0.22))
                        .frame(width: 2)
                }
            }
            VStack(alignment: .leading, spacing: 3) {
                Text(strings.get(id: step.title))
                    .font(.headline)
                Text(strings.get(id: step.description))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            .padding(.bottom, hasNext ? 24 : 0)
        }
        .fixedSize(horizontal: false, vertical: true)
    }
}

#Preview {
    NavigationStack {
        AiRoutePlannerGuideView(strings: Strings())
    }
}
