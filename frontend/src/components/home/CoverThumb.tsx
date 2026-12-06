"use client";

import { useCallback, useMemo, useRef, useState } from "react";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import { sampleContentFor } from "@/lib/invitation/sample";
import type { TemplateConfig } from "@/lib/invitation/types";

/** 템플릿의 커버만 칸 폭에 맞춰 줄여 보여준다. */
export default function CoverThumb({
  template,
  ratio = "2 / 3",
}: {
  template: TemplateConfig;
  ratio?: string;
}) {
  const [w, setW] = useState(0);
  const observer = useRef<ResizeObserver | null>(null);
  const measure = useCallback((el: HTMLDivElement | null) => {
    observer.current?.disconnect();
    if (!el) return;
    const ro = new ResizeObserver(([e]) => setW(e.contentRect.width));
    ro.observe(el);
    observer.current = ro;
  }, []);
  const content = useMemo(
    () => sampleContentFor(template.id, THEME_PRESETS[template.defaultPreset].tokens),
    [template],
  );

  return (
    <div
      ref={measure}
      aria-hidden
      style={{
        width: "100%",
        aspectRatio: ratio,
        overflow: "hidden",
        background: THEME_PRESETS[template.defaultPreset].tokens.background,
        border: "1px solid #E9E5DD",
      }}
    >
      {w > 0 && (
        <div
          style={{
            width: 390,
            transform: `scale(${w / 390})`,
            transformOrigin: "top left",
            pointerEvents: "none",
          }}
        >
          <InvitationRenderer
            template={template}
            content={content}
            customization={{
              themePreset: template.defaultPreset,
              fontChoice: template.defaultFont,
              decorationOn: true,
            }}
            limit={1}
          />
        </div>
      )}
    </div>
  );
}
