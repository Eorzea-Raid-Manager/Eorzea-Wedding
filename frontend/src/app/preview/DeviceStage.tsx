"use client";

import type { ReactNode } from "react";
import { INK, MUTED } from "./ui";

export const DEVICES = {
  mobile: { label: "모바일", width: 390 },
  tablet: { label: "태블릿", width: 768 },
  desktop: { label: "데스크톱", width: 1200 },
} as const;

export type DeviceId = keyof typeof DEVICES;

export default function DeviceStage({
  device,
  onDevice,
  children,
  overlay,
}: {
  device: DeviceId;
  onDevice: (d: DeviceId) => void;
  children: ReactNode;
  /** 화면 틀 위에 겹쳐 보여 줄 것(첫 화면 연출). 스크롤과 상관없이 틀에 붙어 있다. */
  overlay?: ReactNode;
}) {
  return (
    <div>
      <div style={{ display: "flex", alignItems: "center", gap: 20, marginBottom: 12 }}>
        {(Object.keys(DEVICES) as DeviceId[]).map((id) => {
          const on = id === device;
          return (
            <button
              key={id}
              type="button"
              onClick={() => onDevice(id)}
              aria-pressed={on}
              style={{
                padding: "6px 0",
                background: "none",
                border: 0,
                borderBottom: `2px solid ${on ? INK : "transparent"}`,
                color: on ? INK : MUTED,
                fontSize: 14,
                cursor: "pointer",
              }}
            >
              {DEVICES[id].label}
            </button>
          );
        })}
        <span style={{ marginLeft: "auto", fontSize: 12, color: MUTED }}>
          {DEVICES[device].width}px
        </span>
      </div>
      <div style={{ background: "#E4E0D8", padding: "24px 16px" }}>
        <div
          style={{
            position: "relative",
            width: DEVICES[device].width,
            maxWidth: "100%",
            height: "calc(100vh - 170px)",
            minHeight: 520,
            margin: "0 auto",
            border: "1px solid #CFC8BB",
            overflow: "hidden",
          }}
        >
          <div style={{ height: "100%", overflowY: "auto", background: "#FFFFFF" }}>{children}</div>
          {overlay}
        </div>
      </div>
    </div>
  );
}
