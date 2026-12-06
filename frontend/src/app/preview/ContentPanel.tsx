"use client";

import { useRef, useState } from "react";
import {
  MAX_FILE_COUNT,
  checkFiles,
  fromLocalInput,
  toLocalInput,
} from "@/lib/invitation/upload";
import type { InvitationContent } from "@/lib/invitation/types";
import {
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
}

interface Props {
  fields: EditableFields;
  onField: <K extends keyof EditableFields>(k: K, v: EditableFields[K]) => void;
  uploads: Uploads;
  onUploads: (next: Uploads) => void;
}

export default function ContentPanel({ fields, onField, uploads, onUploads }: Props) {
  const [errors, setErrors] = useState<string[]>([]);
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

  function pickCover(files: FileList | null) {
    if (!files?.length) return;
    const { accepted, errors: errs } = checkFiles([files[0]], 1);
    setErrors(errs);
    if (!accepted.length) return;
    if (uploads.cover) URL.revokeObjectURL(uploads.cover);
    onUploads({ ...uploads, cover: URL.createObjectURL(accepted[0]) });
  }

  function pickPhotos(files: FileList | null) {
    if (!files?.length) return;
    const room = MAX_FILE_COUNT - uploads.photos.length;
    const { accepted, errors: errs } = checkFiles(Array.from(files), room);
    setErrors(errs);
    if (!accepted.length) return;
    onUploads({
      ...uploads,
      photos: [...uploads.photos, ...accepted.map((f) => URL.createObjectURL(f))],
    });
  }

  function clearUploads() {
    if (uploads.cover) URL.revokeObjectURL(uploads.cover);
    uploads.photos.forEach((u) => URL.revokeObjectURL(u));
    setErrors([]);
    onUploads({ cover: null, photos: [] });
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
        JPG, PNG · 장당 10MB 이하 · 최대 {MAX_FILE_COUNT}장.
        <br />이 화면에서만 보이고 저장되지 않습니다.
      </p>
      <div style={{ display: "flex", gap: 12, alignItems: "center", marginBottom: 12 }}>
        <button type="button" style={solidButton} onClick={() => coverInput.current?.click()}>
          대표 사진
        </button>
        <span style={{ fontSize: 12, color: MUTED }}>
          {uploads.cover ? "올림" : "샘플 이미지"}
        </span>
      </div>
      <div style={{ display: "flex", gap: 12, alignItems: "center", marginBottom: 12 }}>
        <button type="button" style={solidButton} onClick={() => photoInput.current?.click()}>
          갤러리 사진
        </button>
        <span style={{ fontSize: 12, color: MUTED }}>
          {uploads.photos.length ? `${uploads.photos.length}장` : "샘플 이미지"}
        </span>
      </div>
      <input
        ref={coverInput}
        type="file"
        accept="image/jpeg,image/png"
        hidden
        onChange={(e) => {
          pickCover(e.target.files);
          e.target.value = "";
        }}
      />
      <input
        ref={photoInput}
        type="file"
        accept="image/jpeg,image/png"
        multiple
        hidden
        onChange={(e) => {
          pickPhotos(e.target.files);
          e.target.value = "";
        }}
      />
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
