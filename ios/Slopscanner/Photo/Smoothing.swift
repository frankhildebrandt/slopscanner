import SwiftUI

/// Moves a bent page into place, so that the table next to it disappears, together with lines that follow its bends and
/// get straight. They fade away in the end.
struct Smoothing: View, Animatable {
    let image: UIImage
    private let columns: Int
    private let rows: Int
    private let shifts: [Float]
    private let largestShift: CGFloat
    var share: Double

    // Read the grid from Kotlin once. The shader and the shape use the same snapshot on every frame.
    init(image: UIImage, grid: ShiftGrid, share: Double) {
        self.image = image
        columns = Int(grid.columns)
        rows = Int(grid.rows)
        shifts = grid.shifts
        largestShift = CGFloat(shifts.lazy.map(abs).max() ?? 0)
        self.share = share
    }

    var animatableData: Double {
        get { share }
        set { share = newValue }
    }

    var body: some View {
        let cells = CGSize(width: columns, height: rows)
        Image(uiImage: image)
            .resizable()
            .visualEffect { [shifts, share, largestShift] photo, space in
                photo.distortionEffect(
                    ShaderLibrary.smoothing(.float2(space.size), .float2(cells), .float(share), .floatArray(shifts)),
                    maxSampleOffset: CGSize(width: space.size.width * largestShift, height: space.size.height * largestShift)
                )
            }
            .clipped()
            .overlay {
                GridLines(columns: columns, rows: rows, shifts: shifts, share: share)
                    .stroke(Color.highlight, lineWidth: 1.5).opacity(1 - share)
            }
            .aspectRatio(image.size, contentMode: .fit)
    }
}

/// Every third row and column of a grid as they are on a page that has been smoothed up to a `share`.
private struct GridLines: Shape {
    private static let step = 3

    let columns: Int
    let rows: Int
    let shifts: [Float]
    let share: Double

    func path(in space: CGRect) -> Path {
        func point(_ column: Int, _ row: Int) -> CGPoint {
            let index = 2 * (row * (columns + 1) + column)
            return CGPoint(
                x: space.width * (Double(column) / Double(columns) + Double(shifts[index]) * (1 - share)),
                y: space.height * (Double(row) / Double(rows) + Double(shifts[index + 1]) * (1 - share))
            )
        }
        return Path { path in
            for row in stride(from: 0, through: rows, by: Self.step) { path.addLines((0...columns).map { point($0, row) }) }
            for column in stride(from: 0, through: columns, by: Self.step) { path.addLines((0...rows).map { point(column, $0) }) }
        }
    }
}
