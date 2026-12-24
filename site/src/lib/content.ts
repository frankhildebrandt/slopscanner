import { getCollection } from 'astro:content';

/** The how-tos in the order of the sidebar. */
export const getDocs = async () => (await getCollection('docs')).sort((a, b) => a.data.order - b.data.order);

/** The release notes, the newest first. */
export const getReleases = async () =>
  (await getCollection('releases')).sort((a, b) => b.data.version.localeCompare(a.data.version, 'en', { numeric: true }));
