type Point = readonly [x: number, y: number];
export type Corners = readonly [topLeft: Point, topRight: Point, bottomRight: Point, bottomLeft: Point];

export interface Box {
  left: number;
  top: number;
  width: number;
  height: number;
}

/**
 * The CSS variables --a to --h of the projection that puts a box onto four corners, seen from the top left corner of the box.
 * See "Fundamentals of Texture Mapping" by Paul Heckbert, chapter 2.2.3.
 */
export const projection = ({ left, top, width, height }: Box, corners: Corners): Record<string, string> => {
  const [[x0, y0], [x1, y1], [x2, y2], [x3, y3]] = corners.map(([x, y]) => [x - left, y - top]) as unknown as Corners;
  const [dx1, dy1, dx2, dy2] = [x1 - x2, y1 - y2, x3 - x2, y3 - y2];
  const [sx, sy] = [x0 - x1 + x2 - x3, y0 - y1 + y2 - y3];
  const scale = dx1 * dy2 - dx2 * dy1;
  const g = (sx * dy2 - dx2 * sy) / scale;
  const h = (dx1 * sy - sx * dy1) / scale;
  const values = {
    a: (x1 - x0 + g * x1) / width,
    b: (x3 - x0 + h * x3) / height,
    c: x0,
    d: (y1 - y0 + g * y1) / width,
    e: (y3 - y0 + h * y3) / height,
    f: y0,
    g: g / width,
    h: h / height,
  };
  return Object.fromEntries(Object.entries(values).map(([name, value]) => [`--${name}`, value.toFixed(8)]));
};
