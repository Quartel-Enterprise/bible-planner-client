import { loadFont } from '@remotion/google-fonts/Inter';

// What the video and its thumbnails share, so a change to the brand or the phone reaches both. The blues, the Pro badge
// and the dashed line of days are the store listing's (scripts/store-screenshots/listing-art/compose.mjs).
export const { fontFamily } = loadFont('normal', { weights: ['500', '700', '800'], subsets: ['latin'] });
export const DEEP_BLUE = '#2438A0';
export const BLUE = '#2F4BC9';
export const BRIGHT_BLUE = '#3D5FEA';
export const BEZEL_GRADIENT = 'linear-gradient(145deg, #4b5468, #151a27 35%, #0b0e16 70%, #3d4659)';
export const PHONE_SHADOW = '0 70px 140px rgba(6,12,48,0.55), 0 18px 44px rgba(0,0,0,0.35), inset 0 0 0 2px rgba(255,255,255,0.12)';
