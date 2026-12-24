import { defineConfig, fontProviders } from 'astro/config';

const fontFile = (name: string, style: 'normal' | 'italic') =>
  `./node_modules/@fontsource-variable/${name}/files/${name}-latin-wght-${style}.woff2`;

export default defineConfig({
  site: 'https://frankhildebrandt.github.io',
  base: '/slopscanner',
  trailingSlash: 'always',
  compressHTML: true,
  image: { layout: 'constrained', responsiveStyles: true },
  fonts: [
    {
      name: 'Besley',
      cssVariable: '--font-besley',
      provider: fontProviders.local(),
      fallbacks: ['Georgia', 'serif'],
      options: { variants: [{ src: [fontFile('besley', 'normal')], weight: '400 900', style: 'normal' }] },
    },
    {
      name: 'Atkinson Hyperlegible Next',
      cssVariable: '--font-atkinson',
      provider: fontProviders.local(),
      fallbacks: ['system-ui', 'sans-serif'],
      options: {
        variants: [
          { src: [fontFile('atkinson-hyperlegible-next', 'normal')], weight: '200 800', style: 'normal' },
          { src: [fontFile('atkinson-hyperlegible-next', 'italic')], weight: '200 800', style: 'italic' },
        ],
      },
    },
  ],
});
