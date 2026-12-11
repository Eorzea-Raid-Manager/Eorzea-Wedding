"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState, type PointerEvent } from "react";
import VerifyBanner from "@/components/auth/VerifyBanner";
import {
  createSheet,
  deleteSheetPhoto,
  MAX_PHOTOS,
  photoUrl,
  setSheetPhotoFocus,
  uploadSheetPhoto,
  getSheet,
  publishSheet,
  unpublishSheet,
  updateSheet,
  type PhotoFocus,
  type Sheet,
  type SheetContent,
  type SheetInput,
} from "@/lib/sheet/api";
import PhotoFrame from "./PhotoFrame";
import { areaInput, RequireLogin, SAFETY, textInput, useSchema, wrap, btn, btnLine } from "./shared";

export default function SheetEditor() {
  return (
    <RequireLogin>
      <Inner />
    </RequireLogin>
  );
}

function Inner() {
  const params = useParams<{ id?: string }>();
  const router = useRouter();
  const editingId = params.id ? Number(params.id) : null;
  const schema = useSchema();

  const [loaded, setLoaded] = useState(editingId === null);
  const [sheet, setSheet] = useState<Sheet | null>(null);
  const [content, setContent] = useState<SheetContent>({});
  const [characterName, setCharacterName] = useState("");
  const [kakaoUrl, setKakaoUrl] = useState("");
  const [adult, setAdult] = useState(false);
  const [busy, setBusy] = useState(false);
  const [photos, setPhotos] = useState<number[]>([]);
  const [photoFocus, setPhotoFocus] = useState<Record<string, PhotoFocus>>({});
  const [picked, setPicked] = useState<number | null>(null);
  const [noNameplate, setNoNameplate] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  useEffect(() => {
    if (editingId === null || !Number.isInteger(editingId)) return;
    let alive = true;
    getSheet(editingId).then((res) => {
      if (!alive) return;
      if (res.ok && res.data.mine) {
        setSheet(res.data);
        setPhotos(res.data.photos ?? []);
        setPhotoFocus(res.data.photoFocus ?? {});
        setContent(res.data.content);
        setCharacterName(res.data.characterName ?? "");
        setKakaoUrl(res.data.kakaoUrl ?? "");
        setAdult(res.data.adultConfirmed === true);
      } else setError("찾을 수 없거나 내 글이 아닙니다.");
      setLoaded(true);
    });
    return () => {
      alive = false;
    };
  }, [editingId]);

  function setSingle(key: string, value: string) {
    setContent((c) => {
      const next = { ...c };
      if (value === "") delete next[key];
      else next[key] = value;
      return next;
    });
  }

  function toggleMulti(key: string, value: string) {
    setContent((c) => {
      const cur = Array.isArray(c[key]) ? (c[key] as string[]) : [];
      const list = cur.includes(value) ? cur.filter((x) => x !== value) : [...cur, value];
      const next = { ...c };
      if (list.length) next[key] = list;
      else delete next[key];
      return next;
    });
  }

  async function onAddPhoto(file: File | undefined) {
    if (!file || !sheet || busy) return;
    setBusy(true);
    setError("");
    const res = await uploadSheetPhoto(sheet.id, file, noNameplate);
    setBusy(false);
    if (res.ok) {
      setPhotos(res.data.photos);
      setPhotoFocus(res.data.focus ?? {});
    } else setError(res.messages[0] ?? "사진을 올리지 못했습니다.");
  }

  async function onRemovePhoto(photoId: number) {
    if (!sheet || busy) return;
    setBusy(true);
    setError("");
    const res = await deleteSheetPhoto(sheet.id, photoId);
    setBusy(false);
    if (res.ok) {
      setPhotos(res.data.photos);
      setPhotoFocus(res.data.focus ?? {});
    } else setError(res.messages[0] ?? "사진을 지우지 못했습니다.");
  }

  function input(): SheetInput {
    return { content, characterName, kakaoUrl, adultConfirmed: adult };
  }

  /** 저장하고 글 번호를 돌려준다. 실패하면 null. */
  async function save(): Promise<Sheet | null> {
    const res = sheet ? await updateSheet(sheet.id, input()) : await createSheet(input());
    if (!res.ok) {
      setError(res.messages[0] ?? "저장하지 못했습니다.");
      return null;
    }
    setSheet(res.data);
    return res.data;
  }

  async function onSave() {
    if (busy) return;
    setBusy(true);
    setError("");
    setNotice("");
    const saved = await save();
    setBusy(false);
    if (!saved) return;
    setNotice("저장했습니다.");
    if (editingId === null) router.replace(`/sheets/${saved.id}/edit`);
  }

  async function onPublish() {
    if (busy) return;
    setBusy(true);
    setError("");
    setNotice("");
    const saved = await save();
    if (saved) {
      const res = await publishSheet(saved.id);
      if (res.ok) {
        router.push(`/sheets/${saved.id}`);
        return;
      }
      setError(res.messages[0] ?? "올리지 못했습니다.");
    }
    setBusy(false);
  }

  async function onUnpublish() {
    if (!sheet || busy) return;
    setBusy(true);
    const res = await unpublishSheet(sheet.id);
    setBusy(false);
    if (res.ok) {
      setSheet(res.data);
      setNotice("내렸습니다. 다시 올리기 전까지 목록에 보이지 않습니다.");
    } else setError(res.messages[0] ?? "내리지 못했습니다.");
  }

  if (!loaded || !schema) return <main className={wrap} />;
  if (editingId !== null && !sheet) {
    return (
      <main className={wrap}>
        <p className="text-[16px] text-[#292B2F]">{error || "찾을 수 없는 글입니다."}</p>
        <Link href="/sheets/mine" className="mt-4 inline-block text-[16px] underline underline-offset-4">
          내 언약시트
        </Link>
      </main>
    );
  }

  return (
    <main className={wrap}>
      <Link href="/sheets" className="text-[14px] text-[#6F6B64] underline underline-offset-4">
        언약시트 목록
      </Link>
      <h1 className="mt-3 font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">{sheet ? "모집글 수정" : "모집글 쓰기"}</h1>
      <p className="mt-3 max-w-[640px] text-[15px] leading-7 text-[#4A4741]">
        모집글에는 캐릭터명과 오픈카톡 링크가 보이지 않습니다. 지원을 수락한 사람에게만 알려 줍니다. 임시저장은 필수 항목이
        비어 있어도 됩니다.
      </p>
      <p className="mt-3 max-w-[640px] border-l-2 border-[#B99B68] pl-3 text-[14px] leading-6 text-[#5E5A54]">{SAFETY}</p>
      <VerifyBanner />

      <div className="mt-10 space-y-12">
        <section>
          <h2 className="border-b border-[#292B2F] pb-2 text-[18px] font-semibold text-[#292B2F]">수락한 사람에게만 보이는 정보</h2>
          <div className="mt-4 space-y-5">
            <label className="block">
              <span className="text-[14px] text-[#6F6B64]">내 캐릭터명 (필수)</span>
              <input value={characterName} onChange={(e) => setCharacterName(e.target.value)} maxLength={40} className={textInput} />
            </label>
            <label className="block">
              <span className="text-[14px] text-[#6F6B64]">오픈카톡 링크 (필수, https://open.kakao.com/ 으로 시작하는 주소만)</span>
              <input value={kakaoUrl} onChange={(e) => setKakaoUrl(e.target.value)} maxLength={300} inputMode="url" placeholder="https://open.kakao.com/o/..." className={textInput} />
            </label>
            <label className="flex items-start gap-2 text-[15px] leading-6 text-[#292B2F]">
              <input type="checkbox" checked={adult} onChange={(e) => setAdult(e.target.checked)} className="mt-1 h-4 w-4 accent-[#292B2F]" />
              성인입니다. 교류는 인게임과 음성 채팅 안에서만 하겠습니다. (필수)
            </label>
          </div>
        </section>

        <section>
          <h2 className="border-b border-[#292B2F] pb-2 text-[18px] font-semibold text-[#292B2F]">대표 사진 (선택, 최대 {MAX_PHOTOS}장)</h2>
          {!sheet ? (
            <p className="mt-4 text-[15px] leading-6 text-[#5E5A54]">먼저 임시저장하면 사진을 올릴 수 있습니다.</p>
          ) : (
            <div className="mt-4">
              <p className="text-[14px] leading-6 text-[#5E5A54]">
                캐릭터 이름표(캐릭터명)가 보이지 않는 사진만 올려 주세요. 이름표가 보이면 신고 대상입니다. JPG, PNG, WebP, 한 장당 5MB까지.
              </p>
              <ul className="mt-4 flex flex-wrap gap-3">
                {photos.map((pid) => (
                  <li key={pid} className="w-[120px]">
                    <button type="button" onClick={() => setPicked(picked === pid ? null : pid)} className={`block w-full ${picked === pid ? "outline outline-2 outline-offset-2 outline-[#292B2F]" : ""}`}>
                      <PhotoFrame src={photoUrl(sheet.id, pid)} focus={photoFocus[String(pid)]} alt="모집글 대표 사진" className="aspect-[4/3] w-full" />
                    </button>
                    <button type="button" onClick={() => onRemovePhoto(pid)} disabled={busy} className="mt-1 text-[14px] text-[#A33B2F] underline underline-offset-4">
                      지우기
                    </button>
                  </li>
                ))}
              </ul>
              {sheet && picked !== null && photos.includes(picked) && (
                <FocusPicker
                  key={picked}
                  src={photoUrl(sheet.id, picked)}
                  initial={photoFocus[String(picked)] ?? { x: 50, y: 50, zoom: 100 }}
                  busy={busy}
                  onSave={async (f) => {
                    setBusy(true);
                    setError("");
                    const res = await setSheetPhotoFocus(sheet.id, picked, f);
                    setBusy(false);
                    if (res.ok) {
                      setPhotoFocus(res.data.focus ?? {});
                      setPicked(null);
                    } else setError(res.messages[0] ?? "사진 위치를 저장하지 못했습니다.");
                  }}
                  onClose={() => setPicked(null)}
                />
              )}
              {photos.length > 0 && picked === null && (
                <p className="mt-3 text-[14px] text-[#6F6B64]">사진을 누르면 보여 줄 위치와 크기를 고를 수 있어요.</p>
              )}
              {photos.length < MAX_PHOTOS && (
                <div className="mt-4 space-y-3">
                  <label className="flex items-start gap-2 text-[15px] leading-6 text-[#292B2F]">
                    <input type="checkbox" checked={noNameplate} onChange={(e) => setNoNameplate(e.target.checked)} className="mt-1 h-4 w-4 accent-[#292B2F]" />
                    캐릭터 이름표가 보이지 않는 사진입니다.
                  </label>
                  <input
                    type="file"
                    accept="image/jpeg,image/png,image/webp"
                    disabled={busy || !noNameplate}
                    onChange={(e) => {
                      void onAddPhoto(e.target.files?.[0]);
                      e.target.value = "";
                    }}
                    className="block text-[14px]"
                  />
                </div>
              )}
            </div>
          )}
        </section>

        {schema.sections.map((section) => (
          <section key={section.no}>
            <h2 className="border-b border-[#292B2F] pb-2 text-[18px] font-semibold text-[#292B2F]">
              <span className="mr-2 text-[14px] text-[#B99B68]">{String(section.no).padStart(2, "0")}</span>
              {section.title}
            </h2>
            {section.lead && <p className="mt-2 text-[14px] text-[#6F6B64]">{section.lead}</p>}
            <div className="mt-4 space-y-6">
              {schema.fields
                .filter((f) => f.section === section.no)
                .map((f) => (
                  <fieldset key={f.key}>
                    <legend className="text-[14px] text-[#4A4741]">
                      {f.label}
                      {f.required && <span className="ml-1 text-[#A33B2F]">필수</span>}
                    </legend>
                    {f.type === "SINGLE" && (
                      <div className="mt-2 flex flex-wrap gap-x-5 gap-y-2">
                        {!f.required && (
                          <label className="flex items-center gap-1.5 text-[15px] text-[#6F6B64]">
                            <input type="radio" name={f.key} checked={content[f.key] === undefined} onChange={() => setSingle(f.key, "")} className="h-4 w-4 accent-[#292B2F]" />
                            정하지 않음
                          </label>
                        )}
                        {f.options.map((o) => (
                          <label key={o.value} className="flex items-center gap-1.5 text-[15px] text-[#292B2F]">
                            <input type="radio" name={f.key} checked={content[f.key] === o.value} onChange={() => setSingle(f.key, o.value)} className="h-4 w-4 accent-[#292B2F]" />
                            {o.label}
                          </label>
                        ))}
                      </div>
                    )}
                    {f.type === "MULTI" && (
                      <div className="mt-2 flex flex-wrap gap-x-5 gap-y-2">
                        {f.options.map((o) => (
                          <label key={o.value} className="flex items-center gap-1.5 text-[15px] text-[#292B2F]">
                            <input
                              type="checkbox"
                              checked={Array.isArray(content[f.key]) && (content[f.key] as string[]).includes(o.value)}
                              onChange={() => toggleMulti(f.key, o.value)}
                              className="h-4 w-4 accent-[#292B2F]"
                            />
                            {o.label}
                          </label>
                        ))}
                      </div>
                    )}
                    {f.type === "TEXT" &&
                      (f.max > 100 ? (
                        <textarea
                          value={typeof content[f.key] === "string" ? (content[f.key] as string) : ""}
                          onChange={(e) => setSingle(f.key, e.target.value)}
                          maxLength={f.max}
                          rows={3}
                          className={`${areaInput} mt-2`}
                        />
                      ) : (
                        <input
                          value={typeof content[f.key] === "string" ? (content[f.key] as string) : ""}
                          onChange={(e) => setSingle(f.key, e.target.value)}
                          maxLength={f.max}
                          className={`${textInput} mt-1`}
                        />
                      ))}
                    {f.hint && <p className="mt-1 text-[14px] text-[#6F6B64]">{f.hint}</p>}
                  </fieldset>
                ))}
            </div>
          </section>
        ))}
      </div>

      {error && (
        <p role="alert" className="mt-8 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {notice && (
        <p role="status" className="mt-8 text-[15px] text-[#5E5A54]">
          {notice}
        </p>
      )}
      <div className="mt-6 flex flex-wrap gap-3">
        <button type="button" onClick={onSave} disabled={busy} className={btnLine}>
          임시저장
        </button>
        <button type="button" onClick={onPublish} disabled={busy} className={btn}>
          {sheet?.published ? "저장하고 계속 올려 두기" : "올리기"}
        </button>
        {sheet?.published && (
          <button type="button" onClick={onUnpublish} disabled={busy} className="text-[14px] text-[#6F6B64] underline underline-offset-4">
            내리기
          </button>
        )}
      </div>
    </main>
  );
}

/** 사진이 틀에 맞춰 잘릴 때 어느 곳을 보여 줄지 고른다. 누르거나 끌어서 중심을, 막대로 확대를 정한다. */
function FocusPicker({
  src,
  initial,
  busy,
  onSave,
  onClose,
}: {
  src: string;
  initial: PhotoFocus;
  busy: boolean;
  onSave: (f: PhotoFocus) => void;
  onClose: () => void;
}) {
  const [f, setF] = useState<PhotoFocus>(initial);
  function aim(e: PointerEvent<HTMLDivElement>) {
    const r = e.currentTarget.getBoundingClientRect();
    const clamp = (n: number) => Math.min(100, Math.max(0, Math.round(n)));
    setF((cur) => ({
      ...cur,
      x: clamp(((e.clientX - r.left) / r.width) * 100),
      y: clamp(((e.clientY - r.top) / r.height) * 100),
    }));
  }
  return (
    <div className="mt-4 border border-[#E9E5DD] p-4">
      <p className="text-[15px] font-semibold text-[#292B2F]">사진 보여 줄 위치</p>
      <p className="mt-1 text-[14px] leading-6 text-[#5E5A54]">
        왼쪽 사진에서 보여 주고 싶은 곳(얼굴, 풍경 등)을 누르거나 끌어 주세요. 오른쪽이 모집글에 보이는 모습입니다.
      </p>
      <div className="mt-3 flex flex-wrap items-start gap-4">
        <div
          onPointerDown={(e) => {
            e.currentTarget.setPointerCapture(e.pointerId);
            aim(e);
          }}
          onPointerMove={(e) => {
            if (e.buttons) aim(e);
          }}
          className="relative w-full max-w-[320px] cursor-crosshair leading-none"
          style={{ touchAction: "none" }}
        >
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={src} alt="" draggable={false} className="block h-auto w-full select-none" />
          <span
            aria-hidden
            className="pointer-events-none absolute h-[22px] w-[22px] rounded-full border-2 border-[#FAF9F6]"
            style={{ left: `${f.x}%`, top: `${f.y}%`, marginLeft: -11, marginTop: -11, boxShadow: "0 0 0 1px rgba(0,0,0,0.45)" }}
          />
        </div>
        <div className="w-full max-w-[240px]">
          <PhotoFrame src={src} focus={f} className="aspect-[4/3] w-full" />
          <label className="mt-3 block text-[14px] text-[#6F6B64]">
            확대 {(f.zoom / 100).toFixed(1)}배
            <input
              type="range"
              min={100}
              max={300}
              step={10}
              value={f.zoom}
              onChange={(e) => setF({ ...f, zoom: Number(e.target.value) })}
              className="mt-1 block w-full accent-[#292B2F]"
            />
          </label>
        </div>
      </div>
      <div className="mt-4 flex flex-wrap gap-3">
        <button type="button" onClick={() => onSave(f)} disabled={busy} className={btn}>
          위치 저장
        </button>
        <button type="button" onClick={() => setF({ x: 50, y: 50, zoom: 100 })} disabled={busy} className={btnLine}>
          가운데로
        </button>
        <button type="button" onClick={onClose} disabled={busy} className={btnLine}>
          닫기
        </button>
      </div>
    </div>
  );
}
