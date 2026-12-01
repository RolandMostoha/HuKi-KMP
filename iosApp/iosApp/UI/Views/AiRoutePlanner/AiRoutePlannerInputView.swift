import Shared
import SwiftUI

struct AiRoutePlannerInputView: View {
    let strings: Strings
    @Binding var description: String
    let isError: Bool
    var isFocused: FocusState<Bool>.Binding

    private let primary = Color(SharedRes.colors().primary.getUIColor())
    private let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)

    var body: some View {
        VStack(alignment: .trailing, spacing: 0) {
            TextField(
                strings.get(id: SharedRes.strings().ai_route_planner_input_hint),
                text: $description,
                axis: .vertical
            )
            .lineLimit(4...10)
            .focused(isFocused)
            .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_INPUT)
            .padding(.horizontal, 16)
            .padding(.top, 16)
            actionButton
                .padding(.horizontal, 6)
                .padding(.bottom, 4)
        }
        .background(Color(.secondarySystemGroupedBackground), in: shape)
        .overlay {
            shape.strokeBorder(borderColor, lineWidth: isError || isFocused.wrappedValue ? 2 : 1)
        }
    }

    private var borderColor: SwiftUI.Color {
        if isError { return .red }
        return isFocused.wrappedValue ? primary : Color(.separator)
    }

    @ViewBuilder
    private var actionButton: some View {
        if description.isEmpty {
            Button(strings.get(id: SharedRes.strings().ai_route_planner_paste_example)) {
                description = strings.get(id: SharedRes.strings().ai_route_planner_input_example)
            }
            .font(.subheadline.weight(.semibold))
            .tint(primary)
            .padding(10)
            .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_PASTE_EXAMPLE)
        } else {
            Button {
                description = ""
            } label: {
                Image(systemName: "xmark.circle.fill")
                    .font(.system(size: 20))
                    .foregroundStyle(.tertiary)
                    .padding(10)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.get(id: SharedRes.strings().ai_route_planner_a11y_clear))
            .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_CLEAR_BUTTON)
        }
    }
}

#Preview {
    @Previewable @State var description = ""
    @Previewable @FocusState var isFocused: Bool
    AiRoutePlannerInputView(strings: Strings(), description: $description, isError: false, isFocused: $isFocused)
        .padding()
        .background(Color(.systemGroupedBackground))
}
