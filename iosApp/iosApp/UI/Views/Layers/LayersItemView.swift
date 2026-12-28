import Shared
import SwiftUI

struct LayersItemView: View {
    let title: String
    let provider: String
    let image: UIImage
    let selected: Bool
    var showsCheckmark = false
    /// Shows a remove badge on the thumbnail's bottom-left corner when set.
    var remove: RemoveAction?
    /// Set on the item button only: on the whole view it would overwrite the remove badge's own identifier.
    let testTag: String
    let onClick: () -> Void

    struct RemoveAction {
        let accessibilityLabel: String
        let action: () -> Void
    }

    private var primary: SwiftUI.Color { SwiftUI.Color(SharedRes.colors().primary.getUIColor()) }
    private var error: SwiftUI.Color { SwiftUI.Color(SharedRes.colors().errorOnMap.getUIColor()) }

    var body: some View {
        // The badge is a sibling of the item button, so it stays its own tap and accessibility target
        ZStack(alignment: .top) {
            itemButton
            Color.clear
                .frame(width: thumbnailSize, height: thumbnailSize)
                .overlay(alignment: .bottomLeading) {
                    if let remove {
                        removeBadge(remove)
                            .transition(.scale.combined(with: .opacity))
                    }
                }
                .animation(.spring(duration: 0.25), value: remove != nil)
        }
    }

    private let thumbnailSize: CGFloat = 84

    private func removeBadge(_ remove: RemoveAction) -> some View {
        Button(action: remove.action) {
            Image(systemName: "xmark")
                .font(.system(size: 11, weight: .bold))
                .foregroundStyle(error)
                .frame(width: 26, height: 26)
                .background(Circle().fill(.white).shadow(color: .black.opacity(0.2), radius: 3, x: 0, y: 1))
                // The badge sits in the target's corner, so the 44 pt target stays inside the thumbnail, off the title
                .frame(width: 44, height: 44, alignment: .bottomLeading)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(remove.accessibilityLabel)
        .accessibilityIdentifier(TestTags.shared.LAYERS_ITEM_GPX_REMOVE)
    }

    private var itemButton: some View {
        Button(action: onClick) {
            VStack(spacing: 8) {
                ZStack(alignment: .topTrailing) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 20)
                            .fill(selected ? primary.opacity(0.08) : Color.clear)
                            .stroke(selected ? primary : Color.clear, lineWidth: 2)
                        Color.clear
                            .overlay(Image(uiImage: image).resizable().scaledToFill())
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                            .padding(4)
                    }
                    .frame(width: thumbnailSize - 12, height: thumbnailSize - 12)
                    .shadow(color: Color.black.opacity(0.18), radius: 8, x: 0, y: 6)
                    .padding(6)
                    if showsCheckmark && selected {
                        Image(systemName: "checkmark.circle.fill")
                            .font(.system(size: 22, weight: .semibold))
                            .symbolRenderingMode(.palette)
                            .foregroundStyle(.white, primary)
                            .background(Circle().fill(.white))
                            .transition(.scale.combined(with: .opacity))
                    }
                }
                .animation(.spring(duration: 0.25), value: selected)
                ZStack {
                    // Reserves the semibold width, so selecting doesn't resize the item and shift its neighbours
                    label(weight: .semibold).hidden()
                    label(weight: selected ? .semibold : .regular)
                }
                providerPill
            }
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
        .accessibilityIdentifier(testTag)
    }

    private var providerPill: some View {
        Text(provider)
            .font(.caption)
            .fontWeight(.semibold)
            .foregroundStyle(.secondary)
            .lineLimit(1)
            .padding(.horizontal, 8)
            .padding(.vertical, 2)
            .background(Color(.tertiarySystemFill), in: .capsule)
    }

    private func label(weight: Font.Weight) -> some View {
        Text(title)
            .font(.subheadline)
            .fontWeight(weight)
            .foregroundStyle(.primary)
            .multilineTextAlignment(.center)
            .lineLimit(1)
            .minimumScaleFactor(0.8)
    }
}

#Preview {
    HStack {
        LayersItemView(
            title: "Hiking Trails",
            provider: "HuKi-Tiles",
            image: SharedRes.images().ic_layers_hiking.toUIImage()!,
            selected: true,
            showsCheckmark: true,
            testTag: TestTags.shared.LAYERS_ITEM_HIKING,
            onClick: {}
        )
        LayersItemView(
            title: "Satellite",
            provider: "Mapbox",
            image: SharedRes.images().ic_layers_satellite.toUIImage()!,
            selected: true,
            testTag: TestTags.shared.layersBaseLayerItem(baseLayer: BaseLayer.satellite.name),
            onClick: {}
        )
        LayersItemView(
            title: "GPX Layer",
            provider: "Your file",
            image: SharedRes.images().ic_layers_gpx.toUIImage()!,
            selected: true,
            showsCheckmark: true,
            remove: .init(accessibilityLabel: "Close GPX", action: {}),
            testTag: TestTags.shared.LAYERS_ITEM_GPX,
            onClick: {}
        )
    }
}
