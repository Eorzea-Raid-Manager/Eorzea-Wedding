"use client";

import Link from "next/link";
import { useState } from "react";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import { sampleContentFor } from "@/lib/invitation/sample";
import { TEMPLATES, TEMPLATE_TAGS } from "@/lib/invitation/templates";

const THUMB_W = 150;
const THUMB_H = 240;
const SCALE = THUMB_W / 390;

export default function SamplesClient() {
  const [tag, setTag] = useState<string | null>(null);
  const list = tag ? TEMPLATES.filter((t) => t.tags.includes(tag)) : TEMPLATES;

  const chip = (on: boolean): React.CSSProperties => ({
    padding: "6px 0",
    marginRight: 18,
    fontSize: 15,
    background: "none",
    border: 0,
    borderBottom: `2px solid ${on ? "#292B2F" : "transparent"}`,
    color: on ? "#292B2F" : "#6F6B64",
    cursor: "pointer",
  });

  return (
    <div style={{ background: "#FAF9F6", minHeight: "calc(100vh - 64px)" }}>
      <div className="mx-auto max-w-2xl px-5 py-12">
        <p
          style={{
            fontSize: 14,
            letterSpacing: "0.24em",
            color: "#B99B68",
            margin: "0 0 12px",
          }}
        >
          SAMPLES
        </p>
        <h1 style={{ fontSize: 24, fontWeight: 600, margin: "0 0 8px" }}>
          청첩장 샘플
        </h1>
        <p style={{ fontSize: 15, color: "#6F6B64", margin: "0 0 32px" }}>
          마음에 드는 샘플을 고르면 글과 사진만 바꿔서 완성할 수 있습니다.
        </p>

        <div style={{ marginBottom: 24, display: "flex", flexWrap: "wrap" }}>
          <button style={chip(tag === null)} onClick={() => setTag(null)}>
            전체 {TEMPLATES.length}
          </button>
          {TEMPLATE_TAGS.map((t) => (
            <button key={t} style={chip(tag === t)} onClick={() => setTag(t)}>
              {t}
            </button>
          ))}
        </div>

        <ul style={{ listStyle: "none", margin: 0, padding: 0 }}>
          {list.map((t) => (
            <li
              key={t.id}
              style={{
                display: "flex",
                gap: 20,
                padding: "20px 0",
                borderTop: "1px solid #E9E5DD",
              }}
            >
              <div
                aria-hidden
                style={{
                  width: THUMB_W,
                  height: THUMB_H,
                  overflow: "hidden",
                  flex: "0 0 auto",
                  border: "1px solid #E9E5DD",
                }}
              >
                <div
                  style={{
                    width: 390,
                    transform: `scale(${SCALE})`,
                    transformOrigin: "top left",
                    pointerEvents: "none",
                  }}
                >
                  <InvitationRenderer
                    template={t}
                    content={sampleContentFor(t.id, THEME_PRESETS[t.defaultPreset].tokens)}
                    customization={{
                      themePreset: t.defaultPreset,
                      fontChoice: t.defaultFont,
                      decorationOn: true,
                    }}
                    limit={1}
                  />
                </div>
              </div>
              <div style={{ flex: 1, minWidth: 0 }}>
                <p style={{ fontSize: 14, color: "#6F6B64", margin: 0 }}>
                  {String(TEMPLATES.indexOf(t) + 1).padStart(2, "0")}
                </p>
                <h2 style={{ fontSize: 20, fontWeight: 600, margin: "2px 0 8px" }}>
                  {t.name}
                </h2>
                <p style={{ fontSize: 14, color: "#6F6B64", margin: "0 0 4px" }}>
                  {t.tags.join(" · ")}
                </p>
                <p style={{ fontSize: 14, margin: "0 0 14px" }}>{t.description}</p>
                <Link
                  href={`/preview/${t.id}`}
                  style={{
                    fontSize: 15,
                    color: "#292B2F",
                    textDecoration: "underline",
                    textUnderlineOffset: 4,
                  }}
                >
                  미리보기
                </Link>
              </div>
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}
