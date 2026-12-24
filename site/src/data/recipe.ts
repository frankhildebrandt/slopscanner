/** A piece of text that the app has read, and where it is on the page, in percent of its size. */
export interface ReadText {
  text: string;
  as?: 'h3' | 'h4' | 'em';
  /** The middle of the first line. */
  y: number;
  /** Where the first line ends. */
  end: number;
  /** What the paper says, where the app has misread it. */
  truth?: string;
}

/** The text of the recipe exactly as the app has read it, with its three mistakes. */
export const recipe: ReadText[] = [
  { text: 'Omas Apfelkuchen', as: 'h3', y: 10, end: 65.7 },
  { text: 'Für eine Springform, etwa zwölf Stücke', as: 'em', y: 14.7, end: 56.9 },
  { text: 'Zutaten', as: 'h4', y: 20.6, end: 23.5 },
  { text: '250 g Mehl', y: 24.3, end: 23.1 },
  { text: '125 g kalte Butter', y: 27, end: 30.4 },
  { text: '100 g Zucker', y: 29.8, end: 25.1 },
  { text: '2 EL Milch', y: 32.4, end: 22.8 },
  { text: 'Prise Salz', y: 35.2, end: 23, truth: '1 Prise Salz' },
  { text: '1TL Zimt', y: 38, end: 21.2, truth: '1 TL Zimt' },
  { text: '3 Eier', y: 40.9, end: 17 },
  { text: '1 kg Äpfel', y: 43.7, end: 21.3 },
  { text: 'Zubereitung', as: 'h4', y: 49.7, end: 31.4 },
  { text: 'Mehl, Butter, Zucker und Salz zu Streuseln verkneten. Eier und Milch unterrühren.', y: 54.6, end: 83.3 },
  { text: 'Den Teig in eine gefettete Springform geben und am Rand hochdrücken.', y: 61.3, end: 77.5 },
  { text: 'Die Äpfel schälen, in Spalten schneiden, mit Zimt mischen und dicht auf dem Teig verteilen.', y: 68.2, end: 89.5 },
  { text: 'Bei 18o Grad etwa 45 Minuten backen, bis der Rand goldbraun ist.', y: 73.6, end: 87, truth: 'Bei 180 Grad' },
];
