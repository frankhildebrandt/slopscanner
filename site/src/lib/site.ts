import type { Download } from '../data/downloads';

export const REPO = 'https://github.com/frankhildebrandt/slopscanner';
export const ISSUES = `${REPO}/issues`;
export const LICENSE = `${REPO}/blob/main/LICENSE`;
export const MODEL = 'https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm';

/** Puts the base path of the project page in front of a path like "docs/". */
export const link = (path = ''): string => `${import.meta.env.BASE_URL.replace(/\/$/, '')}/${path}`;

export const downloadUrl = ({ version, file }: Download): string => `${REPO}/releases/download/v${version}/${file}`;
