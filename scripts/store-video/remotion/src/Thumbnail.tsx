import { AbsoluteFill, Composition, Img, staticFile } from 'remotion';
import { Backdrop } from './Backdrop';
import { BEZEL_GRADIENT, fontFamily, PHONE_SHADOW } from './theme';

// The YouTube thumbnails of a locale's store video, rendered by thumbnail.sh: the app's icon and name, the listing's
// first title and two of the recording's stills in the video's phone, over its background. Thumbnail is 1280x720;
// ThumbnailVertical is 1080x1920, the one YouTube shows for a vertical video.
export type ThumbProps = { name: string; headline: string[]; back: string; front: string };

type PhoneProps = { src: string; left: number; top: number; width: number; rotate: number };

const Phone = ({ src, left, top, width, rotate }: PhoneProps) => (
  <div
    style={{
      position: 'absolute',
      left,
      top,
      padding: width * 0.026,
      borderRadius: width * 0.16,
      background: BEZEL_GRADIENT,
      boxShadow: PHONE_SHADOW,
      transform: `rotate(${rotate}deg)`,
    }}
  >
    <Img src={staticFile(src)} style={{ width, height: Math.round((width * 2400) / 1080), borderRadius: width * 0.135, display: 'block' }} />
  </div>
);

const Brand = ({ name, size }: { name: string; size: number }) => (
  <div style={{ display: 'flex', alignItems: 'center', gap: size * 0.3, whiteSpace: 'nowrap' }}>
    <Img src={staticFile('icon.png')} style={{ width: size, height: size, borderRadius: size * 0.235, boxShadow: '0 16px 40px rgba(6,12,48,0.45)' }} />
    <div style={{ fontSize: size * 0.54, fontWeight: 800, letterSpacing: '-0.02em' }}>{name}</div>
  </div>
);

const Headline = ({ lines, size }: { lines: string[]; size: number }) => (
  <div style={{ fontSize: size, fontWeight: 800, lineHeight: 1.08, letterSpacing: '-0.035em', whiteSpace: 'nowrap' }}>
    {lines.map((line) => (
      <div key={line}>{line}</div>
    ))}
  </div>
);

export const Thumbnail = ({ name, headline, back, front }: ThumbProps) => (
  <AbsoluteFill style={{ fontFamily, color: 'white', overflow: 'hidden' }}>
    <Backdrop time={0} />
    <div style={{ position: 'absolute', left: 64, top: 130, display: 'flex', flexDirection: 'column', gap: 56 }}>
      <Brand name={name} size={104} />
      <Headline lines={headline} size={78} />
    </div>
    <Phone src={back} left={760} top={64} width={240} rotate={-7} />
    <Phone src={front} left={985} top={130} width={240} rotate={6} />
  </AbsoluteFill>
);

// Name and words on top, where the feed's own title and buttons don't cover them, and the phones below.
export const ThumbnailVertical = ({ name, headline, back, front }: ThumbProps) => (
  <AbsoluteFill style={{ fontFamily, color: 'white', overflow: 'hidden' }}>
    <Backdrop time={0} />
    <div style={{ position: 'absolute', left: 76, top: 170, display: 'flex', flexDirection: 'column', gap: 84 }}>
      <Brand name={name} size={160} />
      <Headline lines={headline} size={118} />
    </div>
    <Phone src={back} left={70} top={830} width={440} rotate={-7} />
    <Phone src={front} left={545} top={910} width={440} rotate={6} />
  </AbsoluteFill>
);

const defaults: ThumbProps = { name: '', headline: [], back: 'plan.png', front: 'episode_player.png' };
const still = { fps: 30, durationInFrames: 1, defaultProps: defaults };

export const ThumbnailRoot = () => (
  <>
    <Composition id="Thumbnail" component={Thumbnail} width={1280} height={720} {...still} />
    <Composition id="ThumbnailVertical" component={ThumbnailVertical} width={1080} height={1920} {...still} />
  </>
);
