"use client";

import { useRef, useState, type PointerEvent } from "react";
import {
  MAX_FILE_COUNT,
  checkFiles,
  fromLocalInput,
  toLocalInput,
} from "@/lib/invitation/upload";
import type { FocusPoint, InvitationContent } from "@/lib/invitation/types";
import { uploadImage } from "@/lib/wedding/api";
import {
  INK,
  MUTED,
  fieldStyle,
  groupStyle,
  labelStyle,
  linkButton,
  solidButton,
} from "./ui";

export type EditableFields = Pick<
  InvitationContent,
  | "title"
  | "groomName"
  | "brideName"
  | "world"
  | "ceremonyAt"
  | "place"
  | "meetingPlace"
  | "directions"
  | "introduction"
>;

export interface Uploads {
  cover: string | null;
  photos: string[];
  /** 사진 주소 → 틀 안에서 보여 줄 중심점(%) */
  focus: Record<string, FocusPoint>;
}

interface Props {
  fields: EditableFields;
  onField: <K extends keyof EditableFields>(k: K, v: EditableFields[K]) => void;
  uploads: Uploads;
  onUploads: (next: Uploads) => void;
  /** 있으면 사진을 서버에 올리고, 없으면 이 화면에서만 미리 본다. */
  weddingId?: number;
}

export default function ContentPanel({ fields, onField, uploads, onUploads, weddingId }: Props) {
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const coverInput = useRef<HTMLInputElement>(null);
  const photoInput = useRef<HTMLInputElement>(null);

  function text(key: keyof EditableFields, label: string, multiline = false) {
    const id = `f-${key}`;
    return (
      <div style={groupStyle}>
        <label htmlFor={id} style={labelStyle}>
          {label}
        </label>
        {multiline ? (
          <textarea
            id={id}
            rows={3}
            value={fields[key]}
            onChange={(e) => onField(key, e.target.value)}
            style={{ ...fieldStyle, resize: "vertical", lineHeight: 1.6 }}
          />
        ) : (
          <input
            id={id}
            value={fields[key]}
            onChange={(e) => onField(key, e.target.value)}
            style={fieldStyle}
          />
        )}
      </div>
    );
  }

  /** 파일을 보여 줄 주소로 바꾼다. 편집 중이면 서버에 올리고, 아니면 임시 주소를 만든다. */
  async function toUrls(files: File[]): Promise<{ urls: string[]; errors: string[] }> {
    if (weddingId === undefined) return { urls: files.map((f) => URL.createObjectURL(f)), errors: [] };
    const urls: string[] = [];
    const errs: string[] = [];
    for (const f of files) {
      const res = await uploadImage(weddingId, f);
      if (res.ok) urls.push(res.data.url);
      else errs.push(`${f.name}: ${res.messages[0] ?? "올리지 못했습니다."}`);
    }
    return { urls, errors: errs };
  }

  async function pickCover(files: FileList | null) {
    if (!files?.length || busy) return;
    const { accepted, errors: errs } = checkFiles([files[0]], 1);
    setErrors(errs);
    if (!accepted.length) return;
    setBusy(true);
    const { urls, errors: upErrs } = await toUrls(accepted);
    setBusy(false);
    setErrors([...errs, ...upErrs]);
    if (!urls.length) return;
    if (uploads.cover) URL.revokeObjectURL(uploads.cover);
    onUploads({ ...uploads, cover: urls[0] });
  }

  async function pickPhotos(files: FileList | null) {
    if (!files?.length || busy) return;
    const room = MAX_FILE_COUNT - uploads.photos.length;
    const { accepted, errors: errs } = checkFiles(Array.from(files), room);
    setErrors(errs);
    if (!accepted.length) return;
    setBusy(true);
    const { urls, errors: upErrs } = await toUrls(accepted);
    setBusy(false);
    setErrors([...errs, ...upErrs]);
    if (!urls.length) return;
    onUploads({ ...uploads, photos: [...uploads.photos, ...urls] });
  }

  const shots = [...(uploads.cover ? [uploads.cover] : []), ...uploads.photos];
  const [picked, setPicked] = useState<string | null>(null);
  const current = picked && shots.includes(picked) ? picked : (shots[0] ?? null);
  const point: FocusPoint = (current && uploads.focus[current]) || { x: 50, y: 50 };
  const zoom = point.zoom ?? 100;

  function setFocus(src: string, p: FocusPoint | null) {
    const next = { ...uploads.focus };
    if (p) next[src] = p;
    else delete next[src];
    onUploads({ ...uploads, focus: next });
  }

  function aim(e: PointerEvent<HTMLDivElement>) {
    if (!current) return;
    const r = e.currentTarget.getBoundingClientRect();
    const clamp = (n: number) => Math.min(100, Math.max(0, Math.round(n)));
    setFocus(current, {
      x: clamp(((e.clientX - r.left) / r.width) * 100),
      y: clamp(((e.clientY - r.top) / r.height) * 100),
      zoom,
    });
  }

  /** 갤러리 사진의 순서를 한 칸 옮긴다. (대표 사진은 순서가 없다) */
  function movePhoto(src: string, step: -1 | 1) {
    const i = uploads.photos.indexOf(src);
    const j = i + step;
    if (i < 0 || j < 0 || j >= uploads.photos.length) return;
    const photos = [...uploads.photos];
    [photos[i], photos[j]] = [photos[j], photos[i]];
    onUploads({ ...uploads, photos });
  }

  function removeShot(src: string) {
    const isCover = uploads.cover === src;
    const focus = { ...uploads.focus };
    delete focus[src];
    onUploads({
      cover: isCover ? null : uploads.cover,
      photos: isCover ? uploads.photos : uploads.photos.filter((p) => p !== src),
      focus,
    });
  }

  function clearUploads() {
    if (uploads.cover) URL.revokeObjectURL(uploads.cover);
    uploads.photos.forEach((u) => URL.revokeObjectURL(u));
    setErrors([]);
    onUploads({ cover: null, photos: [], focus: {} });
  }

  return (
    <div>
      <h2 style={{ fontSize: 14, fontWeight: 600, margin: "0 0 16px" }}>두 사람</h2>
      {text("groomName", "신랑 캐릭터명")}
      {text("brideName", "신부 캐릭터명")}
      {text("world", "서버")}

      <h2 style={{ fontSize: 14, fontWeight: 600, margin: "28px 0 16px" }}>예식</h2>
      <div style={groupStyle}>
        <label htmlFor="f-date" style={labelStyle}>
          일시
        </label>
        <input
          id="f-date"
          type="datetime-local"
          value={toLocalInput(fields.ceremonyAt)}
          onChange={(e) => onField("ceremonyAt", fromLocalInput(e.target.value))}
          style={fieldStyle}
        />
      </div>
      {text("place", "예식 장소")}
      {text("meetingPlace", "집합 장소")}
      {text("directions", "찾아오는 방법", true)}

      <h2 style={{ fontSize: 14, fontWeight: 600, margin: "28px 0 16px" }}>문구</h2>
      {text("title", "제목")}
      {text("introduction", "초대 문구", true)}

      <h2 style={{ fontSize: 14, fontWeight: 600, margin: "28px 0 8px" }}>사진</h2>
      <p style={{ fontSize: 12, color: MUTED, margin: "0 0 14px", lineHeight: 1.6 }}>
        JPG, PNG, WebP · 장당 10MB 이하 · 최대 {MAX_FILE_COUNT}장.
        <br />
        {weddingId === undefined
          ? "이 화면에서만 보이고 저장되지 않습니다."
          : "올린 사진은 위쪽의 저장 버튼을 눌러야 청첩장에 반영됩니다. 저장할 때 쓰지 않는 사진은 지워집니다."}
      </p>
      <div style={{ display: "flex", gap: 12, alignItems: "center", marginBottom: 12 }}>
        <button type="button" style={{ ...solidButton, opacity: busy ? 0.5 : 1 }} disabled={busy} onClick={() => coverInput.current?.click()}>
          대표 사진
        </button>
        <span style={{ fontSize: 12, color: MUTED }}>
          {busy ? "올리는 중…" : uploads.cover ? "올림" : "샘플 이미지"}
        </span>
      </div>
      <div style={{ display: "flex", gap: 12, alignItems: "center", marginBottom: 12 }}>
        <button type="button" style={{ ...solidButton, opacity: busy ? 0.5 : 1 }} disabled={busy} onClick={() => photoInput.current?.click()}>
          갤러리 사진
        </button>
        <span style={{ fontSize: 12, color: MUTED }}>
          {uploads.photos.length ? `${uploads.photos.length}장` : "샘플 이미지"}
        </span>
      </div>
      <input
        ref={coverInput}
        type="file"
        accept="image/jpeg,image/png,image/webp"
        hidden
        onChange={(e) => {
          pickCover(e.target.files);
          e.target.value = "";
        }}
      />
      <input
        ref={photoInput}
        type="file"
        accept="image/jpeg,image/png,image/webp"
        multiple
        hidden
        onChange={(e) => {
          pickPhotos(e.target.files);
          e.target.value = "";
        }}
      />
      {current && (
        <div style={{ margin: "20px 0 16px" }}>
          <span style={labelStyle}>보이는 부분 정하기</span>
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap", margin: "0 0 10px" }}>
            {shots.map((src, i) => (
              <button
                key={src}
                type="button"
                onClick={() => setPicked(src)}
                aria-label={src === uploads.cover ? "대표 사진" : `갤러리 사진 ${i + (uploads.cover ? 0 : 1)}`}
                aria-pressed={src === current}
                style={{
                  width: 44,
                  height: 44,
                  padding: 0,
                  border: `2px solid ${src === current ? INK : "transparent"}`,
                  background: "none",
                  cursor: "pointer",
                }}
              >
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={src} alt="" style={{ width: "100%", height: "100%", objectFit: "cover", display: "block" }} />
              </button>
            ))}
          </div>
          <div
            onPointerDown={(e) => {
              e.currentTarget.setPointerCapture(e.pointerId);
              aim(e);
            }}
            onPointerMove={(e) => {
              if (e.buttons) aim(e);
            }}
            style={{ position: "relative", touchAction: "none", cursor: "crosshair", lineHeight: 0 }}
          >
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src={current} alt="" draggable={false} style={{ width: "100%", height: "auto", display: "block", userSelect: "none" }} />
            <span
              aria-hidden
              style={{
                position: "absolute",
                left: `${point.x}%`,
                top: `${point.y}%`,
                width: 22,
                height: 22,
                marginLeft: -11,
                marginTop: -11,
                borderRadius: "50%",
                border: "2px solid #FAF9F6",
                boxShadow: "0 0 0 1px rgba(0,0,0,0.45)",
                pointerEvents: "none",
              }}
            />
          </div>
          <p style={{ fontSize: 12, color: MUTED, margin: "8px 0 12px", lineHeight: 1.6 }}>
            사진이 틀에 맞춰 잘릴 때 어느 부분을 보여 줄지 정합니다. 보여 주고 싶은 곳(얼굴 등)을 누르거나 끌어 주세요. 오른쪽 화면에 바로 반영됩니다.
          </p>
          <label htmlFor="f-zoom" style={labelStyle}>
            확대 {(zoom / 100).toFixed(1)}배
          </label>
          <input
            id="f-zoom"
            type="range"
            min={100}
            max={300}
            step={10}
            value={zoom}
            onChange={(e) => setFocus(current, { ...point, zoom: Number(e.target.value) })}
            style={{ width: "100%", margin: "0 0 12px", accentColor: INK }}
          />
          <div style={{ display: "flex", gap: 16 }}>
            <button type="button" style={linkButton} onClick={() => setFocus(current, null)}>
              가운데로
            </button>
            {uploads.photos.includes(current) && (
              <>
                <button
                  type="button"
                  style={{ ...linkButton, opacity: uploads.photos.indexOf(current) === 0 ? 0.35 : 1 }}
                  disabled={uploads.photos.indexOf(current) === 0}
                  onClick={() => movePhoto(current, -1)}
                >
                  앞으로
                </button>
                <button
                  type="button"
                  style={{
                    ...linkButton,
                    opacity: uploads.photos.indexOf(current) === uploads.photos.length - 1 ? 0.35 : 1,
                  }}
                  disabled={uploads.photos.indexOf(current) === uploads.photos.length - 1}
                  onClick={() => movePhoto(current, 1)}
                >
                  뒤로
                </button>
              </>
            )}
            <button type="button" style={linkButton} onClick={() => removeShot(current)}>
              이 사진 빼기
            </button>
          </div>
        </div>
      )}
      {(uploads.cover || uploads.photos.length > 0) && (
        <button type="button" style={linkButton} onClick={clearUploads}>
          샘플 이미지로 되돌리기
        </button>
      )}
      {errors.length > 0 && (
        <ul
          role="alert"
          style={{ margin: "12px 0 0", padding: 0, listStyle: "none", fontSize: 12, color: "#9A4B45" }}
        >
          {errors.map((e) => (
            <li key={e}>{e}</li>
          ))}
        </ul>
      )}
    </div>
  );
}
