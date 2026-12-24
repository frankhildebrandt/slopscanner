import SwiftUI

/// Moves a bent page into place, so that the table next to it disappears, together with lines that follow its bends and
/// get straight. They fade away in the end.
struct Smoothing: View, Animatable {
    let image: UIImage
    let grid: ShiftGrid
    var share: Double

    var animatableData: Double {
        get { share }
        set { share = newValue }
    }

    var body: some View {
        Image(uiImage: image)
            .resizable()
            .visualEffect { [shifts = grid.shifts, cells = CGSize(width: Int(grid.columns), height: Int(grid.rows)), share] photo, space in
                photo.distortionEffect(
                    ShaderLibrary.smoothing(.float2(space.size), .float2(cells), .float(share), .floatArray(shifts)),
                    maxSampleOffset: space.size.largestShift(in: shifts)
                )
            }
            .clipped()
            .overlay { GridLines(grid: grid, share: share).stroke(Color.highlight, lineWidth: 1.5).opacity(1 - share) }
            .aspectRatio(image.size, contentMode: .fit)
    }
}

/// Every third row and column of a grid as they are on a page that has been smoothed up to a `share`.
private struct GridLines: Shape {
    private static let step = 3

    let grid: ShiftGrid
    let share: Double

    func path(in space: CGRect) -> Path {
        let (columns, rows, shifts) = (Int(grid.columns), Int(grid.rows), grid.shifts)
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

private extension CGSize {
    func largestShift(in shifts: [Float]) -> CGSize {
        let share = CGFloat(shifts.map(abs).max() ?? 0)
        return CGSize(width: width * share, height: height * share)
    }
}
