@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

extension MapView {
    var myLocationPuck: Puck2D {
        let images = SharedRes.images()
        let ringColor = SharedRes.colors().accuracyRing.getUIColor().resolved(for: mapColorScheme)
        return Puck2D(bearing: PuckBearingSource.puck)
            .showsAccuracyRing(true)
            .accuracyRingColor(ringColor)
            // A transparent border hides the whole accuracy ring, so the fill color masks it instead
            .accuracyRingBorderColor(ringColor)
            .topImage(images.ic_my_location_top_image.appearanceImage(for: mapColorScheme))
            .bearingImage(images.ic_my_location_bearing.appearanceImage(for: mapColorScheme))
            .shadowImage(images.ic_my_location_shadow.appearanceImage(for: mapColorScheme))
            .scale(SharedDimens.shared.MY_LOCATION_PUCK_SCALE)
    }
}
