import MapboxMaps
import Shared
import SwiftUI

extension Shared.Sheet: @retroactive Identifiable {
    public var id: String {
        switch onEnum(of: self) {
        // Reversing replaces the GPX details, which must not re-present the sheet
        case .gpx(let sheet):
            "gpx_\(sheet.gpxDetails.fileUri)"
        // Selecting a route replaces the sheet, which must not re-present it
        case .hikingTrails(let sheet):
            "hiking_trails_" + sheet.routes.map { String($0.id) }.joined(separator: ",")
        default:
            String(onEnum(of: self).hashValue)
        }
    }
}
