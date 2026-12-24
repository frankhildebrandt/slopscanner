import type { ImageMetadata } from 'astro';
import invoice from '../assets/scene/invoice.jpg';
import receipt from '../assets/scene/receipt.jpg';
import recipe from '../assets/scene/recipe.jpg';
import type { Corners } from '../lib/perspective';

/** The scene is this wide and half as high. All positions in it use this unit. */
export const SCENE_WIDTH = 1000;

export interface ScenePaper {
  /** The title that the app has given to the document. */
  name: string;
  scan: ImageMetadata;
  alt: string;
  /** Where the paper lies in the photo of the desk. */
  corners: Corners;
  /** Where the finished scan goes. The height follows from the picture. */
  left: number;
  top: number;
  width: number;
}

/** The papers on the desk. Each scan is what the app made of the part of the photo around that paper. */
export const papers: ScenePaper[] = [
  {
    name: '2026-03-14 Hotel Adler',
    scan: invoice,
    alt: 'Scan einer Hotelrechnung mit Anschrift und Tabelle',
    corners: [[399.72, 101.66], [629.4, 77.22], [652.01, 385.25], [434.88, 411.54]],
    left: 398,
    top: 66,
    width: 214,
  },
  {
    name: 'Omas Apfelkuchen',
    scan: recipe,
    alt: 'Scan eines Rezepts für Apfelkuchen',
    corners: [[702.48, 175.5], [853.69, 198.73], [806.61, 407.85], [659.83, 388.28]],
    left: 642,
    top: 66,
    width: 160,
  },
  {
    name: '2026-11-21 Biomarkt Lerche',
    scan: receipt,
    alt: 'Scan eines Kassenbons',
    corners: [[858.6, 148], [941.27, 132.95], [954.84, 285.01], [874.46, 300.09]],
    left: 832,
    top: 66,
    width: 106,
  },
];
