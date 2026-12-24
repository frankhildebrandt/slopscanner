import SwiftUI

/// Shows how a photo is turned into a clean page: where the page was found, how it is straightened and the result.
struct ImportView: View {
    let progress: ImportProgress

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(message).font(.subheadline.weight(.medium)).lineLimit(2, reservesSpace: true)
            ProgressView(value: progress.share).animation(.default, value: progress.share)
            PreparedPhoto(preparation: progress.preparation)
                .id(ObjectIdentifier(progress.preparation))
                .transition(.opacity)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .animation(.easeInOut(duration: 0.3), value: ObjectIdentifier(progress.preparation))
        }
        .padding(16)
    }

    private var message: String {
        let step = String(localized: progress.preparation.step.label)
        guard progress.photoCount > 1 else { return step }
        return step + " · " + String(localized: .photoOf(Int(progress.photo) + 1, Int(progress.photoCount)))
    }
}

private extension ImportProgress {
    var share: Double {
        let steps = Double(preparation.step.rawValue + 1) / Double(PreparationStep.allCases.count)
        return (Double(photo) + steps) / Double(photoCount)
    }
}

private extension PreparationStep {
    var label: LocalizedStringResource {
        switch self {
        case .SEARCHING: .stepSearching
        case .CUTTING: .stepCutting
        case .FLATTENING: .stepFlattening
        case .DONE: .stepDone
        }
    }
}
