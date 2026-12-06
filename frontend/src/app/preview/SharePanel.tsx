"use client";

import QRCode from "qrcode";
import { useEffect, useState, useSyncExternalStore } from "react";
import { INK, LINE, MUTED, labelStyle, linkButton, solidButton } from "./ui";

const noopSubscribe = () => () => {};

export default function SharePanel({ templateId }: { templateId: string }) {
  const origin = useSyncExternalStore(
    noopSubscribe,
    () => window.location.origin,
    () => "",
  );
  const link = origin ? `${origin}/preview/${templateId}` : "";
  const [qr, setQr] = useState("");
  const [copied, setCopied] = useState<"done" | "fail" | null>(null);

  useEffect(() => {
    if (!link) return;
    let alive = true;
    QRCode.toDataURL(link, { width: 480, margin: 2, color: { dark: "#292B2F", light: "#FFFFFF" } }).then(
      (url) => alive && setQr(url),
    );
    return () => {
      alive = false;
    };
  }, [link]);

  async function copy() {
    try {
      await navigator.clipboard.writeText(link);
      setCopied("done");
    } catch {
      setCopied("fail");
    }
    setTimeout(() => setCopied(null), 2000);
  }

  return (
    <div>
      <label style={labelStyle} htmlFor="share-link">
        청첩장 주소
      </label>
      <div style={{ display: "flex", gap: 8, marginBottom: 8 }}>
        <input
          id="share-link"
          readOnly
          value={link}
          onFocus={(e) => e.target.select()}
          style={{
            flex: 1,
            minWidth: 0,
            padding: "8px 0",
            border: 0,
            borderBottom: `1px solid ${LINE}`,
            background: "transparent",
            color: INK,
            fontSize: 13,
            outline: "none",
          }}
        />
        <button type="button" style={solidButton} onClick={copy} disabled={!link}>
          {copied === "done" ? "복사됨" : copied === "fail" ? "복사 실패" : "복사"}
        </button>
      </div>
      <p style={{ fontSize: 12, color: MUTED, lineHeight: 1.7, margin: "0 0 28px" }}>
        서버가 연결되기 전에는 이 미리보기 화면의 주소로 연결됩니다. 서버가 생기면
        청첩장마다 고유한 주소가 만들어집니다.
      </p>

      <span style={labelStyle}>QR 코드</span>
      {qr ? (
        // eslint-disable-next-line @next/next/no-img-element
        <img
          src={qr}
          alt="청첩장 주소 QR 코드"
          width={200}
          height={200}
          style={{ display: "block", border: `1px solid ${LINE}`, marginBottom: 12 }}
        />
      ) : (
        <div style={{ width: 200, height: 200, border: `1px dashed ${LINE}`, marginBottom: 12 }} />
      )}
      {qr && (
        <a href={qr} download={`eorzea-wedding-${templateId}-qr.png`} style={linkButton}>
          QR 이미지 저장
        </a>
      )}
      {link.startsWith("http://localhost") && (
        <p style={{ fontSize: 12, color: MUTED, lineHeight: 1.7, margin: "16px 0 0" }}>
          지금은 내 컴퓨터(localhost) 주소라서 휴대폰으로 QR을 찍어도 열리지 않습니다.
          배포한 뒤에 실제로 쓸 수 있습니다.
        </p>
      )}
    </div>
  );
}
