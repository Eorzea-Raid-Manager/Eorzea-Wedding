/** 두 개의 반지와 별. 색은 부모의 text 색이 아니라 고정 금색을 쓴다. */
export default function LogoMark({ className, color = "#C29E62" }: { className?: string; color?: string }) {
  return (
    <svg
      viewBox="283 391 687 466"
      className={className}
      aria-hidden="true"
      focusable="false"
    >
      <g fill="none" stroke={color} strokeWidth="16">
        <ellipse cx="500.5" cy="624" rx="201.5" ry="217" />
        <ellipse cx="753.5" cy="624" rx="201.5" ry="217" />
      </g>
      <path fill={color} d="M627 544L636 613L694 624L636 635L627 703L618 635L560 624L618 613Z" />
    </svg>
  );
}
