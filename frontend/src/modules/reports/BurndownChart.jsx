// Диаграмма сгорания: две линии (идеальная и фактическая) в виде SVG без внешних библиотек.

const WIDTH = 640;
const HEIGHT = 280;
const PAD = { left: 48, right: 16, top: 16, bottom: 32 };

export default function BurndownChart({ points }) {
  if (!points || points.length === 0) {
    return <p>Нет данных для диаграммы.</p>;
  }
  const max = Math.max(1, ...points.map((p) => Math.max(p.ideal, p.actual)));
  const innerWidth = WIDTH - PAD.left - PAD.right;
  const innerHeight = HEIGHT - PAD.top - PAD.bottom;
  const x = (index) =>
    PAD.left + (points.length === 1 ? 0 : (index / (points.length - 1)) * innerWidth);
  const y = (value) => PAD.top + innerHeight - (value / max) * innerHeight;
  const line = (key) => points.map((p, i) => `${x(i)},${y(p[key])}`).join(' ');

  return (
    <svg
      role="img"
      aria-label="Диаграмма сгорания"
      viewBox={`0 0 ${WIDTH} ${HEIGHT}`}
      className="burndown"
    >
      <line x1={PAD.left} y1={PAD.top} x2={PAD.left} y2={HEIGHT - PAD.bottom} stroke="#6b7280" />
      <line
        x1={PAD.left}
        y1={HEIGHT - PAD.bottom}
        x2={WIDTH - PAD.right}
        y2={HEIGHT - PAD.bottom}
        stroke="#6b7280"
      />
      <text x={4} y={PAD.top + 8} fontSize="11">
        {max} ч
      </text>
      <text x={PAD.left - 14} y={HEIGHT - PAD.bottom + 4} fontSize="11">
        0
      </text>
      <text x={PAD.left} y={HEIGHT - 8} fontSize="11">
        {points[0].date}
      </text>
      <text x={WIDTH - PAD.right} y={HEIGHT - 8} fontSize="11" textAnchor="end">
        {points[points.length - 1].date}
      </text>
      <polyline
        data-testid="ideal-line"
        points={line('ideal')}
        fill="none"
        stroke="#9ca3af"
        strokeWidth="2"
        strokeDasharray="6 4"
      />
      <polyline
        data-testid="actual-line"
        points={line('actual')}
        fill="none"
        stroke="#1d4ed8"
        strokeWidth="2.5"
      />
      <text x={WIDTH - 150} y={PAD.top + 10} fontSize="12" fill="#1d4ed8">
        — фактический остаток
      </text>
      <text x={WIDTH - 150} y={PAD.top + 26} fontSize="12" fill="#6b7280">
        - - идеальная линия
      </text>
    </svg>
  );
}
