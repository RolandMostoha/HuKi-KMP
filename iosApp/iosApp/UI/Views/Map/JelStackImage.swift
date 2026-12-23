@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import UIKit

enum JelStackImage {
    private typealias Style = HikingVectorStyle

    /// Adds the stack image the style asks for: there is one per jel combination in the data, drawn on first use.
    static func addIfJelStack(imageId: String, to map: MapboxMap) {
        guard let request = Style.shared.jelStackRequest(imageId: imageId) else { return }
        let image = draw(request.jels)
        try? map.addImage(request.preGraded ? preGraded(image) : image, id: imageId)
    }

    /// The jel icons of one way stacked top to bottom.
    static func draw(_ jels: [String]) -> UIImage {
        let width = CGFloat(Style.shared.JEL_ICON_WIDTH)
        let height = CGFloat(Style.shared.JEL_ICON_HEIGHT)
        let border = CGFloat(Style.shared.JEL_ICON_BORDER)
        let step = height - border
        let size = CGSize(width: width, height: step * CGFloat(jels.count - 1) + height)
        // The map stays light in dark mode too, so the icons must not resolve to the dark appearance
        let format = UIGraphicsImageRendererFormat(for: UITraitCollection(userInterfaceStyle: .light))
        let oversample = CGFloat(Style.shared.JEL_STACK_IMAGE_OVERSAMPLE)
        format.scale = UIGraphicsImageRendererFormat.preferred().scale * oversample
        return UIGraphicsImageRenderer(size: size, format: format).image { context in
            for (index, jel) in jels.enumerated() {
                let rect = CGRect(x: 0, y: CGFloat(index) * step, width: width, height: height)
                if let icon = JelSymbol.companion.fromOsmValue(osmValue: jel)?.icon.appearanceImage(for: .light) {
                    icon.draw(in: rect)
                } else {
                    drawUnknown(jel, in: rect, context: context.cgContext)
                }
                context.cgContext.setStrokeColor(UIColor.black.cgColor)
                context.cgContext.setLineWidth(border)
                context.cgContext.stroke(rect.insetBy(dx: border / 2, dy: border / 2))
            }
        }
    }

    // The dark Outdoors colour theme grades image pixels too: painted through its inverse, it grades them back
    private static func preGraded(_ image: UIImage) -> UIImage {
        guard let cgImage = image.cgImage else { return image }
        let width = cgImage.width, height = cgImage.height
        var pixels = [UInt8](repeating: 0, count: width * height * 4)
        let drawn = pixels.withUnsafeMutableBytes { buffer -> CGImage? in
            guard let context = CGContext(
                data: buffer.baseAddress, width: width, height: height, bitsPerComponent: 8, bytesPerRow: width * 4,
                space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
            ) else { return nil }
            context.draw(cgImage, in: CGRect(x: 0, y: 0, width: width, height: height))
            gradePixels(buffer)
            return context.makeImage()
        }
        guard let drawn else { return image }
        return UIImage(cgImage: drawn, scale: image.scale, orientation: image.imageOrientation)
    }

    // RGBA, premultiplied: flat sign colours repeat across the image, only anti-aliased edges differ
    private static func gradePixels(_ buffer: UnsafeMutableRawBufferPointer) {
        var graded: [UInt32: Int32] = [:]
        let bytes = buffer.bindMemory(to: UInt8.self)
        for offset in stride(from: 0, to: bytes.count, by: 4) {
            let alpha = Int(bytes[offset + 3])
            guard alpha > 0 else { continue }
            let red = Int(bytes[offset]) * 255 / alpha
            let green = Int(bytes[offset + 1]) * 255 / alpha
            let blue = Int(bytes[offset + 2]) * 255 / alpha
            let key = UInt32(red << 16 | green << 8 | blue)
            let rgb = graded[key] ?? OutdoorsDarkImageGrading.shared.preGradeRgb(
                red: Int32(red), green: Int32(green), blue: Int32(blue)
            )
            graded[key] = rgb
            bytes[offset] = UInt8(Int(rgb >> 16 & 0xFF) * alpha / 255)
            bytes[offset + 1] = UInt8(Int(rgb >> 8 & 0xFF) * alpha / 255)
            bytes[offset + 2] = UInt8(Int(rgb & 0xFF) * alpha / 255)
        }
    }

    // A jel without an icon: a dot in its colour on white
    private static func drawUnknown(_ jel: String, in rect: CGRect, context: CGContext) {
        context.setFillColor(UIColor.white.cgColor)
        context.fill(rect)
        context.setFillColor(UIColor(argb: Style.shared.unknownJelColor(jel: jel)).cgColor)
        let radius = rect.height * CGFloat(Style.shared.UNKNOWN_JEL_DOT_RATIO)
        let dot = CGRect(x: rect.midX - radius, y: rect.midY - radius, width: radius * 2, height: radius * 2)
        context.fillEllipse(in: dot)
    }
}
