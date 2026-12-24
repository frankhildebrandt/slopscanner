/// Where the language model is on its way onto the device.
enum ModelState: Equatable {
    case missing
    case downloading(progress: Double, isWaiting: Bool)
    case verifying
    case failed
    case ready
}
