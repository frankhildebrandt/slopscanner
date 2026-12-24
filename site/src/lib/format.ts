const megabytes = new Intl.NumberFormat('de-DE', { maximumFractionDigits: 1 });
const bytes = new Intl.NumberFormat('de-DE');
const date = new Intl.DateTimeFormat('de-DE', { dateStyle: 'long', timeZone: 'UTC' });

export const formatSize = (size: number): string => `${megabytes.format(size / 1_000_000)} MB (${bytes.format(size)} Byte)`;

export const formatDate = (day: Date): string => date.format(day);
