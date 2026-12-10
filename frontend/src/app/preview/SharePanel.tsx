"use client";

import { BRAND } from "@/lib/brand";
import QRCode from "qrcode";
import { useEffect, useState, useSyncExternalStore } from "react";
import { publishInvitation, unpublishInvitation, type SavedInvitation } from "@/lib/wedding/api";
import { INK, LINE, MUTED, labelStyle, linkButton, solidButton } from "./ui";

const noopSubscribe = () => () => {};

export default function SharePanel({
  templateId,
  weddingId,
  invitation = null,
  onInvitation,
}: {
  templateId: string;
  weddingId?: number;
  invitation?: SavedInvitation | null;
  onInvitation?: (next: SavedInvitation) => void;
}) {
  const origin = useSyncExternalStore(
    noopSubscribe,
    () => window.location.origin,
    () => "",
  );
  const editing = weddingId !== undefined;
  const published = invitation !== null && invitation.visibility !== "private";
  const link = !origin
    ? ""
    : !editing
      ? `${origin}/preview/${templateId}`
      : published
        ? `${origin}/i/${invitation.slug}`
        : "";
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function togglePublish() {
    if (weddingId === undefined || !invitation || busy) return;
    setBusy(true);
    setError("");
    const res = await (published ? unpublishInvitation(weddingId) : publishInvitation(weddingId));
    setBusy(false);
    if (res.ok) onInvitation?.(res.data);
    else setError(res.messages[0] ?? "처리하지 못했습니다. 잠시 후 다시 시도해 주세요.");
  }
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
      {editing && (
        <div style={{ margin: "0 0 28px" }}>
          <span style={labelStyle}>공개 상태</span>
          {invitation === null ? (
            <p style={{ fontSize: 14, color: MUTED, lineHeight: 1.7, margin: 0 }}>
              먼저 위쪽의 저장 버튼으로 청첩장을 저장해 주세요. 저장하면 공개할 수 있습니다.
            </p>
          ) : (
            <>
              <p style={{ fontSize: 15, margin: "0 0 10px" }}>
                {published ? "링크를 아는 사람은 누구나 볼 수 있습니다." : "나만 볼 수 있습니다. (비공개)"}
              </p>
              <button type="button" style={solidButton} onClick={togglePublish} disabled={busy}>
                {busy ? "처리 중…" : published ? "공개 중지" : "공개하기"}
              </button>
              <p style={{ fontSize: 14, color: MUTED, lineHeight: 1.7, margin: "10px 0 0" }}>
                공개한 뒤에 내용을 고치면, 저장한 즉시 하객이 보는 화면에도 반영됩니다.
              </p>
              {error && (
                <p role="alert" style={{ fontSize: 14, color: "#A33B2F", margin: "8px 0 0" }}>
                  {error}
                </p>
              )}
            </>
          )}
        </div>
      )}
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
            fontSize: 14,
            outline: "none",
          }}
        />
        <button type="button" style={solidButton} onClick={copy} disabled={!link}>
          {copied === "done" ? "복사됨" : copied === "fail" ? "복사 실패" : "복사"}
        </button>
      </div>
      <p style={{ fontSize: 14, color: MUTED, lineHeight: 1.7, margin: "0 0 28px" }}>
        {editing
          ? published
            ? "하객에게 이 주소를 보내 주세요."
            : "공개하면 하객에게 보낼 수 있는 주소가 만들어집니다."
          : "샘플 미리보기 주소입니다. 로그인해서 만들면 청첩장마다 고유한 주소가 생깁니다."}
      </p>

      <span style={labelStyle}>QR 코드</span>
      {qr && link ? (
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
      {qr && link && (
        <a href={qr} download={`${BRAND.slug}-${templateId}-qr.png`} style={linkButton}>
          QR 이미지 저장
        </a>
      )}
      {link.startsWith("http://localhost") && (
        <p style={{ fontSize: 14, color: MUTED, lineHeight: 1.7, margin: "16px 0 0" }}>
          지금은 내 컴퓨터(localhost) 주소라서 휴대폰으로 QR을 찍어도 열리지 않습니다.
          배포한 뒤에 실제로 쓸 수 있습니다.
        </p>
      )}
    </div>
  );
}
