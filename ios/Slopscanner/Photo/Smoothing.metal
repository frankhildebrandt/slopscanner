#include <metal_stdlib>
using namespace metal;

/// The shift at a corner of the grid, which has one more corner than cells in each direction.
static float2 shiftAt(device const float *shifts, int2 corner, int2 cells) {
    int index = 2 * (corner.y * (cells.x + 1) + corner.x);
    return float2(shifts[index], shifts[index + 1]);
}

/// Tells for a place on a page that is being smoothed where that part of the bent page is. The shifts are those of a
/// `ShiftGrid`, `share` goes from 0 for a bent page to 1 for a flat one.
[[ stitchable ]] float2 smoothing(
    float2 position, float2 size, float2 cellCounts, float share, device const float *shifts, int count
) {
    int2 cells = int2(cellCounts);
    float2 place = clamp(position / size, 0.0, 1.0) * cellCounts;
    int2 corner = min(int2(place), cells - 1);
    float2 part = place - float2(corner);
    float2 top = mix(shiftAt(shifts, corner, cells), shiftAt(shifts, corner + int2(1, 0), cells), part.x);
    float2 bottom = mix(shiftAt(shifts, corner + int2(0, 1), cells), shiftAt(shifts, corner + int2(1, 1), cells), part.x);
    return position + mix(top, bottom, part.y) * size * share;
}
