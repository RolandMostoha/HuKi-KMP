@preconcurrency import MapboxMaps
import SwiftUI

extension MapView {
    /// Draws each jel sign stack the first time the style asks for it.
    func addJelStackImagesOnDemand(map: MapboxMap?) async {
        guard let map else { return }
        // The image must be added inside the callback, before the style gives up on it
        let imageRequests = AsyncStream<Void> { continuation in
            let cancelable = map.onStyleImageMissing.observe { event in
                JelStackImage.addIfJelStack(imageId: event.imageId, to: map)
            }
            continuation.onTermination = { _ in cancelable.cancel() }
        }
        for await _ in imageRequests {}
    }
}
