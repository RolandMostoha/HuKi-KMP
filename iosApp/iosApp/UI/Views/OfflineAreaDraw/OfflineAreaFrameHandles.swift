import QuartzCore
import Shared
import SwiftUI

/// A corner scales the frame by how far it moved along its diagonal, an edge moves only itself.
struct OfflineAreaFrameHandles: View {
    let rect: CGRect
    let center: CGPoint
    let maxSide: CGFloat
    let frame: OfflineAreaFrame
    let coordinateSpace: String
    let onFrameChange: (OfflineAreaFrame) -> Void
    /// The live area, read while the map zooms out under a handle held past the frame's limit.
    let areaSquareKilometers: () -> Double?
    let maxAreaSquareKilometers: Double
    let onZoomOut: (Double) -> Void

    @State private var dragStartFrame: OfflineAreaFrame?
    @State private var isPastLimit = false
    @State private var edgeZoomStarts = 0
    @GestureState private var isHandleHeld = false

    private let edges: [OfflineAreaEdge] = [.left, .top, .right, .bottom]

    var body: some View {
        ZStack(alignment: .topLeading) {
            ForEach(Array(rect.corners.enumerated()), id: \.offset) { _, corner in
                cornerHandle(corner)
            }
            ForEach(edges, id: \.self) { edge in
                edgeHandle(edge)
            }
        }
        .task(id: isPastLimit) {
            guard isPastLimit else { return }
            await zoomOutWhileHeld()
        }
        // A cancelled gesture never calls onEnded, which would leave the map zooming out
        .onChange(of: isHandleHeld) { _, isHeld in
            guard !isHeld else { return }
            dragStartFrame = nil
            isPastLimit = false
        }
        .sensoryFeedback(.impact(weight: .light), trigger: edgeZoomStarts)
    }

    private func zoomOutWhileHeld() async {
        try? await Task.sleep(for: .milliseconds(OfflineAreaEdgeZoom.shared.HOLD_DELAY_MILLIS))
        guard !Task.isCancelled else { return }
        edgeZoomStarts += 1
        var last = CACurrentMediaTime()
        while !Task.isCancelled {
            try? await Task.sleep(for: .milliseconds(16))
            let now = CACurrentMediaTime()
            let area = areaSquareKilometers().map { KotlinDouble(value: $0) }
            let step = OfflineAreaEdgeZoom.shared.zoomOutStep(
                elapsedSeconds: now - last,
                areaSquareKilometers: area,
                maxAreaSquareKilometers: maxAreaSquareKilometers
            )
            last = now
            if step > 0 {
                onZoomOut(step)
            }
        }
    }

    private func cornerHandle(_ corner: CGPoint) -> some View {
        let sign = CGPoint(x: corner.x < center.x ? -1 : 1, y: corner.y < center.y ? -1 : 1)
        let reach = { (point: CGPoint) in (point.x - center.x) * sign.x + (point.y - center.y) * sign.y }
        return handle(Circle(), width: Dimens.offlineAreaDrawHandleSize, height: Dimens.offlineAreaDrawHandleSize)
            .position(corner)
            .gesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .named(coordinateSpace))
                    .updating($isHandleHeld) { _, isHeld, _ in isHeld = true }
                    .onChanged { value in
                        let start = dragStartFrame ?? frame
                        dragStartFrame = start
                        let startReach = reach(value.startLocation)
                        guard startReach > 0 else { return }
                        let factor = Float(reach(value.location) / startReach)
                        isPastLimit = start.isScaledPastLimit(factor: factor)
                        onFrameChange(start.scaled(factor: factor))
                    }
            )
            .accessibilityHidden(true)
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREA_DRAW_HANDLE)
    }

    private func edgeHandle(_ edge: OfflineAreaEdge) -> some View {
        let isVertical = edge == .left || edge == .right
        let long = Dimens.offlineAreaDrawEdgeHandleLength
        let short = Dimens.offlineAreaDrawEdgeHandleThickness
        return handle(Capsule(), width: isVertical ? short : long, height: isVertical ? long : short)
            .position(edgeCenter(edge))
            .gesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .named(coordinateSpace))
                    .updating($isHandleHeld) { _, isHeld, _ in isHeld = true }
                    .onChanged { value in
                        guard maxSide > 0 else { return }
                        let distance = Float(edgeDistance(edge, to: value.location) / maxSide)
                        isPastLimit = OfflineAreaFrame.companion.isEdgePastLimit(distance: distance)
                        onFrameChange(frame.withEdge(edge: edge, distance: distance))
                    }
            )
            .accessibilityHidden(true)
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREA_DRAW_EDGE_HANDLE)
    }

    private func handle(_ shape: some InsettableShape, width: CGFloat, height: CGFloat) -> some View {
        shape
            .fill(.white)
            .overlay {
                shape
                    .inset(by: Dimens.offlineAreaDrawHandleStroke / 2)
                    .stroke(
                        Color(SharedRes.colors().primary.getUIColor()),
                        lineWidth: Dimens.offlineAreaDrawHandleStroke
                    )
            }
            .frame(width: width, height: height)
            .frame(width: Dimens.offlineAreaDrawHandleTouchSize, height: Dimens.offlineAreaDrawHandleTouchSize)
            .contentShape(Rectangle())
    }

    private func edgeCenter(_ edge: OfflineAreaEdge) -> CGPoint {
        switch edge {
        case .left: CGPoint(x: rect.minX, y: rect.midY)
        case .top: CGPoint(x: rect.midX, y: rect.minY)
        case .right: CGPoint(x: rect.maxX, y: rect.midY)
        case .bottom: CGPoint(x: rect.midX, y: rect.maxY)
        }
    }

    private func edgeDistance(_ edge: OfflineAreaEdge, to point: CGPoint) -> CGFloat {
        switch edge {
        case .left: center.x - point.x
        case .top: center.y - point.y
        case .right: point.x - center.x
        case .bottom: point.y - center.y
        }
    }
}

extension CGRect {
    var corners: [CGPoint] {
        [CGPoint(x: minX, y: minY), CGPoint(x: maxX, y: minY), CGPoint(x: minX, y: maxY), CGPoint(x: maxX, y: maxY)]
    }
}
