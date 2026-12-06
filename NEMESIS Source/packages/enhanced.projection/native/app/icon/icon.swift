import AppKit
import CoreGraphics

// EPP icon: a phone casting to the car's screen, on a blue tile
func draw(_ size: CGFloat, _ out: String) {
    let s = size / 256
    let cs = CGColorSpaceCreateDeviceRGB()
    let ctx = CGContext(data: nil, width: Int(size), height: Int(size), bitsPerComponent: 8, bytesPerRow: 0,
                        space: cs, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    ctx.scaleBy(x: s, y: s)
    // tile
    let tile = CGPath(roundedRect: CGRect(x: 8, y: 8, width: 240, height: 240), cornerWidth: 52, cornerHeight: 52, transform: nil)
    ctx.addPath(tile); ctx.clip()
    let g = CGGradient(colorsSpace: cs, colors: [CGColor(red: 0.13, green: 0.47, blue: 0.86, alpha: 1),
                                                 CGColor(red: 0.04, green: 0.16, blue: 0.36, alpha: 1)] as CFArray, locations: [0, 1])!
    ctx.drawLinearGradient(g, start: CGPoint(x: 40, y: 248), end: CGPoint(x: 216, y: 8), options: [])
    ctx.resetClip()
    let white = CGColor(red: 1, green: 1, blue: 1, alpha: 1)
    ctx.setStrokeColor(white); ctx.setFillColor(white); ctx.setLineCap(.round); ctx.setLineJoin(.round)
    // car screen (wide display on a short stand), right/bottom
    ctx.setLineWidth(12)
    ctx.addPath(CGPath(roundedRect: CGRect(x: 96, y: 74, width: 124, height: 84), cornerWidth: 14, cornerHeight: 14, transform: nil))
    ctx.strokePath()
    ctx.move(to: CGPoint(x: 140, y: 56)); ctx.addLine(to: CGPoint(x: 176, y: 56)); ctx.strokePath()
    // tiles on the screen (the projected UI)
    for (x, y) in [(116.0, 120.0), (146.0, 120.0), (176.0, 120.0), (116.0, 94.0), (146.0, 94.0), (176.0, 94.0)] {
        ctx.addPath(CGPath(roundedRect: CGRect(x: x, y: y, width: 18, height: 16), cornerWidth: 4, cornerHeight: 4, transform: nil))
    }
    ctx.fillPath()
    // phone, left/top
    ctx.setLineWidth(10)
    ctx.addPath(CGPath(roundedRect: CGRect(x: 40, y: 112, width: 52, height: 92), cornerWidth: 11, cornerHeight: 11, transform: nil))
    ctx.strokePath()
    ctx.move(to: CGPoint(x: 58, y: 126)); ctx.addLine(to: CGPoint(x: 74, y: 126)); ctx.strokePath()
    // casting waves from the phone toward the screen
    ctx.setLineWidth(10)
    for r in [24.0, 46.0] {
        ctx.addArc(center: CGPoint(x: 100, y: 190), radius: CGFloat(r), startAngle: -0.42, endAngle: 0.72, clockwise: false)
        ctx.strokePath()
    }
    let img = ctx.makeImage()!
    let rep = NSBitmapImageRep(cgImage: img)
    try! rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: out))
}
let a = CommandLine.arguments
draw(CGFloat(Double(a[1])!), a[2])
