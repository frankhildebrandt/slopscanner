export interface Download {
  version: string;
  file: string;
  bytes: number;
  sha256: string;
  note?: string;
}

/**
 * Every version to download, the newest first. This is the only place to change for a new one.
 * Get the size and the checksum with `stat -f %z <file>` and `shasum -a 256 <file>`.
 */
export const downloads: [Download, ...Download[]] = [
  {
    version: '0.5.0',
    file: 'slopscanner-0.5.0.apk',
    bytes: 75_461_069,
    sha256: '447ab30e31c19ba3edef5f1ff3429fc9039a3f449a42c6881af164fc0e4a011d',
  },
  {
    version: '0.1.0',
    file: 'slopscanner-0.1.0-debug.apk',
    bytes: 81_681_938,
    sha256: '2b7ae3662d19b5575a4ba75bb16b028390258e5d391625802a3f4029c0f64fb3',
    note: 'Debug-Build',
  },
];
