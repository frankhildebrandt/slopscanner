import type { Download } from '../data/downloads';

export const REPO = 'https://github.com/frankhildebrandt/slopscanner';
export const ISSUES = `${REPO}/issues`;
export const LICENSE = `${REPO}/blob/main/LICENSE`;
export const MODEL = 'https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm';
export const OSMF_PRIVACY = 'https://osmfoundation.org/wiki/Privacy_Policy';
export const COFFEE_PRIVACY = 'https://overpass.private.coffee/#privacy';
export const FOSSGIS_PRIVACY = 'https://www.fossgis.de/datenschutzerkl%C3%A4rung/';

/** Puts the base path of the project page in front of a path like "docs/". */
export const link = (path = ''): string => `${import.meta.env.BASE_URL.replace(/\/$/, '')}/${path}`;

export const downloadUrl = ({ version, file }: Download): string => `${REPO}/releases/download/v${version}/${file}`;
