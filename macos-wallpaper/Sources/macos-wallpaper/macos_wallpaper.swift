
import AppKit
import WebKit
import CoreGraphics

@MainActor
final class AppDelegate: NSObject, NSApplicationDelegate {

    private var window: NSWindow?
    private var webView: WKWebView?
    private var statusItem: NSStatusItem?
    private var hoverTimer: Timer?
    private var lastHoverPoint: NSPoint?

    func applicationDidFinishLaunching(_ notification: Notification) {

        guard let screen = NSScreen.screens.first else {
            NSApp.terminate(nil)
            return
        }

        let browser = WKWebView(
            frame: screen.frame,
            configuration: WKWebViewConfiguration()
        )

        browser.load(URLRequest(
            url: URL(string: "http://localhost:8080/")!
        ))

        let wallpaperWindow = NSWindow(
            contentRect: screen.frame,
            styleMask: .borderless,
            backing: .buffered,
            defer: false
        )

        wallpaperWindow.contentView = browser
        wallpaperWindow.level = NSWindow.Level(
            rawValue: Int(CGWindowLevelForKey(.desktopWindow))
        )

        wallpaperWindow.collectionBehavior = [
            .canJoinAllSpaces,
            .stationary,
            .ignoresCycle
        ]

        wallpaperWindow.isOpaque = true
        wallpaperWindow.backgroundColor = .black
        wallpaperWindow.hasShadow = false
        wallpaperWindow.ignoresMouseEvents = true
        wallpaperWindow.orderFrontRegardless()

        window = wallpaperWindow
        webView = browser

        setupMenuBar()

        startHoverMonitoring()

        print("SkyWallpaper is running.")
    }

    private func setupMenuBar() {

        statusItem = NSStatusBar.system.statusItem(
            withLength: NSStatusItem.variableLength
        )

        statusItem?.button?.title = "✈"

        let menu = NSMenu()

        let enable = NSMenuItem(
            title: "Enable Map Interaction",
            action: #selector(enableMapInteraction),
            keyEquivalent: "e"
        )
        enable.target = self

        let disable = NSMenuItem(
            title: "Return to Wallpaper Mode",
            action: #selector(disableMapInteraction),
            keyEquivalent: "d"
        )
        disable.target = self

        menu.addItem(enable)
        menu.addItem(disable)
        menu.addItem(NSMenuItem.separator())

        let quit = NSMenuItem(
            title: "Quit SkyWallpaper",
            action: #selector(NSApplication.terminate(_:)),
            keyEquivalent: "q"
        )

        menu.addItem(quit)

        statusItem?.menu = menu
    }


    private func startHoverMonitoring() {

        hoverTimer?.invalidate()

        hoverTimer = Timer.scheduledTimer(
            withTimeInterval: 0.05,
            repeats: true
        ) { [weak self] _ in

            Task { @MainActor [weak self] in
                self?.updateAircraftHover()
            }
        }

        print("Aircraft hover monitoring started.")
    }

    private func updateAircraftHover() {

        guard let window = window,
            let webView = webView else {
            return
        }

        // Only detect hover in wallpaper mode
        guard window.ignoresMouseEvents else {

            webView.evaluateJavaScript(
                "window.clearAircraftHover();"
            )

            lastHoverPoint = nil
            return
        }

        let mouseLocation = NSEvent.mouseLocation

        // Check whether mouse is inside wallpaper window
        guard window.frame.contains(mouseLocation) else {

            if lastHoverPoint != nil {

                webView.evaluateJavaScript(
                    "window.clearAircraftHover();"
                )
            }

            lastHoverPoint = nil
            return
        }

        // Convert macOS screen coordinates
        // into WebView coordinates
        let x = mouseLocation.x - window.frame.minX
        let y = window.frame.maxY - mouseLocation.y

        let currentPoint = NSPoint(x: x, y: y)

        // Avoid unnecessary JavaScript calls
        if let previous = lastHoverPoint {

            if abs(previous.x - x) < 2 &&
            abs(previous.y - y) < 2 {
                return
            }
        }

        lastHoverPoint = currentPoint

        webView.evaluateJavaScript(
            "window.showAircraftHoverAt(\(x), \(y));"
        )
    }


    
    @objc private func enableMapInteraction() {

        guard let window = window else { return }

        // Temporarily bring the map above normal windows.
        window.level = .normal
        window.ignoresMouseEvents = false

        NSApp.activate(ignoringOtherApps: true)
        window.makeKeyAndOrderFront(nil)

        print("Map interaction enabled.")
    }

    @objc private func disableMapInteraction() {

        guard let window = window else { return }

        // Return the window to the desktop wallpaper level.
        window.ignoresMouseEvents = true

        window.level = NSWindow.Level(
            rawValue: Int(CGWindowLevelForKey(.desktopWindow))
        )

        window.orderFrontRegardless()

        print("Wallpaper mode enabled.")
    }

}

@main
@MainActor
struct SkyWallpaperApp {

    static func main() {
        let app = NSApplication.shared
        let delegate = AppDelegate()

        app.delegate = delegate
        app.setActivationPolicy(.accessory)
        app.run()
    }
}
