import Shared
import SwiftUI

struct AiRouteIdeasView: View {
    let strings: Strings
    @Binding var selectedIdeas: Set<AiRouteIdea>
    @Binding var isExpanded: Bool

    private let primary = Color(SharedRes.colors().primary.getUIColor())

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            toggle
            if isExpanded {
                VStack(alignment: .leading, spacing: 14) {
                    ForEach(AiRouteIdeaGroup.allCases, id: \.self) { group in
                        groupChips(group)
                    }
                }
                .padding(.horizontal, 4)
                .transition(.opacity)
            }
        }
    }

    private var toggle: some View {
        Button {
            withAnimation(.snappy) { isExpanded.toggle() }
        } label: {
            HStack(spacing: 6) {
                Image(systemName: "sparkles")
                Text(strings.get(id: isExpanded
                    ? SharedRes.strings().ai_route_planner_ideas_hide
                    : SharedRes.strings().ai_route_planner_help))
                    .fontWeight(.semibold)
                if !isExpanded && !selectedIdeas.isEmpty {
                    Text("\(selectedIdeas.count)")
                        .font(.caption2.weight(.bold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(primary, in: .capsule)
                }
                Image(systemName: "chevron.right")
                    .font(.caption.weight(.semibold))
                    .rotationEffect(.degrees(isExpanded ? 90 : 0))
            }
            .font(.subheadline)
            .foregroundStyle(primary)
            .padding(.vertical, 8)
        }
        .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_IDEAS_TOGGLE)
    }

    private func groupChips(_ group: AiRouteIdeaGroup) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(strings.get(id: group.title).uppercased())
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            FlowLayout(spacing: 6) {
                ForEach(AiRouteIdea.allCases.filter { $0.group == group }, id: \.self) { idea in
                    chip(idea)
                }
            }
        }
    }

    private func chip(_ idea: AiRouteIdea) -> some View {
        let isSelected = selectedIdeas.contains(idea)
        return Button {
            selectedIdeas = AiRouteIdeaKt.toggle(selectedIdeas, idea: idea)
        } label: {
            Text(strings.get(id: idea.label))
                .font(.subheadline.weight(isSelected ? .semibold : .regular))
                .foregroundStyle(isSelected ? .white : .primary)
                .padding(.horizontal, 14)
                .padding(.vertical, 7)
                .background(isSelected ? primary : Color(.secondarySystemGroupedBackground), in: .capsule)
                .overlay {
                    if !isSelected { Capsule().strokeBorder(Color(.separator)) }
                }
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
        .accessibilityIdentifier("\(TestTags.shared.AI_ROUTE_PLANNER_IDEA)_\(idea.name)")
    }
}

#Preview {
    @Previewable @State var ideas: Set<AiRouteIdea> = [.byCar, .spring]
    @Previewable @State var isExpanded = true
    AiRouteIdeasView(strings: Strings(), selectedIdeas: $ideas, isExpanded: $isExpanded)
        .padding()
}
