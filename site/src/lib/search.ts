export interface Hit {
  page: number;
  before: string;
  match: string;
  after: string;
}

const CONTEXT = 42;

/** Folds case and accents, letter by letter, so that positions stay the same. */
const fold = (text: string): string =>
  Array.from(text.normalize('NFC'), (letter) => letter.normalize('NFD').charAt(0).toLowerCase()).join('');

const excerpt = (text: string, start: number, length: number): Omit<Hit, 'page'> => ({
  before: `${start > CONTEXT ? '… ' : ''}${text.slice(Math.max(0, start - CONTEXT), start)}`,
  match: text.slice(start, start + length),
  after: `${text.slice(start + length, start + length + CONTEXT)}…`,
});

/**
 * Finds words the way the app does: each has to be somewhere in the title or on the pages, no matter how it is written.
 * Gives the first place on a page, true for a match in the title alone, or false.
 */
export const search = (title: string, pages: string[], query: string): Hit | boolean => {
  const words = fold(query).split(/\s+/).filter(Boolean);
  const texts = pages.map(fold);
  if (!words.every((word) => [fold(title), ...texts].some((text) => text.includes(word)))) return false;
  for (const word of words) {
    const page = texts.findIndex((text) => text.includes(word));
    if (page >= 0) return { page: page + 1, ...excerpt(pages[page]!, texts[page]!.indexOf(word), word.length) };
  }
  return true;
};
