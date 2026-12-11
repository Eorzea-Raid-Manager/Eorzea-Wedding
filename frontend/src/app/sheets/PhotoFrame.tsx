import type { CSSProperties } from "react";
import type { PhotoFocus } from "@/lib/sheet/api";

/** 틀(className)은 그대로 두고, 사진은 그 안에서 고른 중심과 확대로 보인다. 위치를 안 골랐으면 가운데. */
export default function PhotoFrame({
  src,
  focus,
  alt = "",
  className = "",
}: {
  src: string;
  focus?: PhotoFocus;
  alt?: string;
  className?: string;
}) {
  const pos = focus ? `${focus.x}% ${focus.y}%` : "50% 50%";
  const z = Math.min(3, Math.max(1, (focus?.zoom ?? 100) / 100));
  const style: CSSProperties = {
    objectPosition: pos,
    ...(z === 1 ? {} : { transform: `scale(${z})`, transformOrigin: pos }),
  };
  return (
    <div className={`overflow-hidden ${className}`}>
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src={src} alt={alt} className="block h-full w-full object-cover" style={style} />
    </div>
  );
}
