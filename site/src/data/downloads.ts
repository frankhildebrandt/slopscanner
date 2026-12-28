export interface Download {
  version: string;
  file: string;
  bytes: number;
  sha256: string;
  note?: string;
}

/**
 * Every version to download, the newest first. This is the only place to change for a new one.
 * Get the size and the checksum with `gh release view v<version> --json assets`.
 */
export const downloads: [Download, ...Download[]] = [
  {
    version: '0.7.0',
    file: 'slopscanner-0.7.0.apk',
    bytes: 88_725_037,
    sha256: 'ce355cc31dc5f0d62aa141bcdeeda5fd8056f0d452f37f220a51445584d46a19',
  },
  {
    version: '0.6.0',
    file: 'slopscanner-0.6.0.apk',
    bytes: 76_648_852,
    sha256: '6c53f8520f8eb2c66ac421d11372151199421cb5243335d41208f9e166a16012',
  },
  {
    version: '0.5.1',
    file: 'slopscanner-0.5.1.apk',
    bytes: 75_461_065,
    sha256: 'd5a8f58ad74376e5ceb86ccc938b1655d6a25f5690ab1c7db066a0a7b117d12e',
  },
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
