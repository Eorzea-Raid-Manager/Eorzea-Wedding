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
}: {
  device: DeviceId;
  onDevice: (d: DeviceId) => void;
  children: ReactNode;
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
            width: DEVICES[device].width,
            maxWidth: "100%",
            height: "calc(100vh - 170px)",
            minHeight: 520,
            overflowY: "auto",
            margin: "0 auto",
            background: "#FFFFFF",
            border: "1px solid #CFC8BB",
          }}
        >
          {children}
        </div>
      </div>
    </div>
  );
}
