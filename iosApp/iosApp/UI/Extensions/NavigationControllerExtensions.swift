import UIKit

/// Keeps the edge swipe back gesture working on screens that replace the system back button
/// via `navigationBarBackButtonHidden(true)`, which otherwise disables it.
extension UINavigationController: @retroactive UIGestureRecognizerDelegate {
    override open func viewDidLoad() {
        super.viewDidLoad()
        interactivePopGestureRecognizer?.delegate = self
    }

    public func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        // Popping the root or mid-transition corrupts the stack.
        viewControllers.count > 1 && transitionCoordinator == nil
    }
}
