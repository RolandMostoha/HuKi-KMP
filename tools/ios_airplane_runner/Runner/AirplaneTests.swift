import XCTest

final class AirplaneTests: XCTestCase {
    private let settings = XCUIApplication(bundleIdentifier: "com.apple.Preferences")

    override func setUp() {
        continueAfterFailure = false
    }

    // One session for on and off: iOS refuses to launch a freshly installed runner while offline.
    func testOfflineSession() {
        let minutes = Double(ProcessInfo.processInfo.environment["OFFLINE_MINUTES"] ?? "") ?? 10
        let stop = XCTDarwinNotificationExpectation(notificationName: "hu.mostoha.huki.airplane.off")
        addTeardownBlock { @MainActor in
            self.setAirplaneMode(false)
            XCTAssertTrue(self.waitForConnection(online: true), "Airplane mode is off but the iPhone is still offline")
            print("AIRPLANE_OFF")
        }
        setAirplaneMode(true)
        XCTAssertTrue(waitForConnection(online: false), "Airplane mode is on but the iPhone is still online")
        print("AIRPLANE_ON")
        _ = XCTWaiter.wait(for: [stop], timeout: minutes * 60)
    }

    private func setAirplaneMode(_ enabled: Bool) {
        settings.terminate()
        settings.launch()
        let row = settings.switches["com.apple.settings.airplaneMode"]
        XCTAssertTrue(row.waitForExistence(timeout: 10), "Airplane Mode switch not found in Settings")
        let target = enabled ? "1" : "0"
        if row.value as? String != target {
            // Tapping the middle of the row doesn't flip the switch.
            row.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.5)).tap()
        }
        let reached = XCTNSPredicateExpectation(predicate: NSPredicate(format: "value == %@", target), object: row)
        XCTAssertEqual(XCTWaiter.wait(for: [reached], timeout: 5), .completed, "Airplane Mode switch did not change")
    }

    private func waitForConnection(online: Bool) -> Bool {
        for _ in 1...10 {
            if isOnline() == online { return true }
            sleep(1)
        }
        return false
    }

    private func isOnline() -> Bool {
        let done = expectation(description: "connectivity")
        var online = false
        let config = URLSessionConfiguration.ephemeral
        config.timeoutIntervalForRequest = 4
        let url = URL(string: "https://www.apple.com/library/test/success.html")!
        URLSession(configuration: config).dataTask(with: url) { _, response, _ in
            online = (response as? HTTPURLResponse)?.statusCode == 200
            done.fulfill()
        }.resume()
        wait(for: [done], timeout: 8)
        return online
    }
}
