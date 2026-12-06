import SwiftUI

/// Equal-width columns whose ideal width is the widest subview's times the count, so `ViewThatFits` skips it once any
/// column would overflow.
struct EqualWidthHStack: Layout {
    var spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        guard !subviews.isEmpty else { return .zero }
        let idealSizes = subviews.map { $0.sizeThatFits(.unspecified) }
        let maxIdealWidth = idealSizes.map(\.width).max() ?? 0
        let totalSpacing = spacing * CGFloat(subviews.count - 1)
        let width = proposal.width ?? (maxIdealWidth * CGFloat(subviews.count) + totalSpacing)
        let columnWidth = (width - totalSpacing) / CGFloat(subviews.count)
        let height = subviews
            .map { $0.sizeThatFits(ProposedViewSize(width: columnWidth, height: nil)).height }
            .max() ?? 0
        return CGSize(width: width, height: height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        guard !subviews.isEmpty else { return }
        let totalSpacing = spacing * CGFloat(subviews.count - 1)
        let columnWidth = (bounds.width - totalSpacing) / CGFloat(subviews.count)
        let columnProposal = ProposedViewSize(width: columnWidth, height: bounds.height)
        for (index, subview) in subviews.enumerated() {
            let originX = bounds.minX + CGFloat(index) * (columnWidth + spacing)
            subview.place(at: CGPoint(x: originX, y: bounds.minY), proposal: columnProposal)
        }
    }
}

#Preview {
    VStack(spacing: 16) {
        EqualWidthHStack {
            Text("Short").frame(maxWidth: .infinity).background(.yellow)
            Text("A much longer label").frame(maxWidth: .infinity).background(.orange)
        }
        ViewThatFits(in: .horizontal) {
            EqualWidthHStack {
                Text("Short").frame(maxWidth: .infinity)
                Text("A much longer label that does not fit half").frame(maxWidth: .infinity)
            }
            VStack {
                Text("Short")
                Text("A much longer label that does not fit half")
            }
        }
    }
    .padding()
}
