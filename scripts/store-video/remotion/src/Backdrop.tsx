import { AbsoluteFill } from 'remotion';
import { BLUE, BRIGHT_BLUE, DEEP_BLUE } from './theme';

const DAYS = 20; // enough to cross the screen for 45 s, the longest a video gets (locales.test.mjs)
const DAY_GAP = 360;
const LINE_Y = 1560;
const at = (x: number) => LINE_Y + Math.sin(x / 290) * 26;

// The listing's blues with the plan's dashed line of days running behind the phone, which passes as the video plays.
export const Backdrop = ({ time }: { time: number }) => {
  const width = DAYS * DAY_GAP;
  const points = Array.from({ length: width / 20 + 1 }, (_, i) => `${i * 20},${at(i * 20)}`);
  return (
    <AbsoluteFill
      style={{
        background: [
          `radial-gradient(1000px 1000px at ${28 + Math.sin(time * 0.5) * 10}% ${18 + Math.sin(time * 0.3) * 6}%, ${BRIGHT_BLUE}, transparent 75%)`,
          `radial-gradient(1100px 1100px at ${78 + Math.cos(time * 0.4) * 8}% ${82 + Math.cos(time * 0.35) * 5}%, ${DEEP_BLUE}, transparent 75%)`,
          BLUE,
        ].join(','),
      }}
    >
      <svg width={width} height={1920} style={{ position: 'absolute', left: -time * 130 }}>
        <polygon points={`${points.join(' ')} ${width},1920 0,1920`} fill="rgba(255,255,255,0.08)" />
        <polyline points={points.join(' ')} fill="none" stroke="rgba(255,255,255,0.6)" strokeWidth={5} strokeDasharray="20 20" strokeLinecap="round" />
        {Array.from({ length: DAYS }, (_, i) => (
          <g key={i} transform={`translate(${i * DAY_GAP + 60},${at(i * DAY_GAP + 60)}) scale(2.4)`}>
            <circle r={12} fill="white" />
            <path d="M-5,0.5 L-1.5,4 L5.5,-3.5" fill="none" stroke={BLUE} strokeWidth={2.6} strokeLinecap="round" strokeLinejoin="round" />
          </g>
        ))}
      </svg>
    </AbsoluteFill>
  );
};

export const ProBadge = ({ fontSize }: { fontSize: number }) => (
  <div
    style={{
      display: 'inline-block',
      padding: '0.28em 0.8em',
      borderRadius: 999,
      background: 'white',
      color: BLUE,
      fontSize,
      fontWeight: 800,
      lineHeight: 1.25,
    }}
  >
    Pro
  </div>
);
