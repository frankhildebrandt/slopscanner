import UIKit

/// Keeps the display on while the app works, because the language model takes a while.
@MainActor
enum ScreenLock {
    static func hold(_ isHeld: Bool) {
        UIApplication.shared.isIdleTimerDisabled = isHeld
    }
}
