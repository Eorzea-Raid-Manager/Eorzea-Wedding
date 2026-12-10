"use client";

import { useEffect, useState } from "react";
import { listAdminActions, type AdminLog } from "@/lib/wedding/api";
import { formatTime } from "./ui";

const ACTIONS: Record<string, string> = {
  suspend_user: "이용 정지",
  unsuspend_user: "정지 해제",
  notice_create: "공지 등록",
  notice_update: "공지 수정",
  notice_delete: "공지 삭제",
  inquiry_reply: "문의 답변",
  inquiry_status: "문의 상태 변경",
  delete_user: "강제 탈퇴",
  block_invitation: "청첩장 차단",
  unblock_invitation: "차단 해제",
  report_dismiss: "신고: 문제없음",
  report_hide_entry: "신고: 글 숨김",
  report_delete_entry: "신고: 글 삭제",
  report_block_invitation: "신고: 청첩장 차단",
  report_unblock_invitation: "신고: 차단 해제",
  sheet_report_dismiss: "언약시트 신고: 문제없음",
  sheet_hide: "언약시트: 글 숨김",
  sheet_unhide: "언약시트: 숨김 해제",
  sheet_delete: "언약시트: 글 삭제",
  gallery_report_dismiss: "갤러리 신고: 문제없음",
  gallery_hide: "갤러리: 사진 숨김",
  gallery_unhide: "갤러리: 숨김 해제",
  gallery_delete: "갤러리: 사진 삭제",
};

const TARGETS: Record<string, string> = { user: "회원", wedding: "웨딩", report: "신고", sheet: "모집글", gallery: "갤러리 사진" };

export default function LogTab() {
  const [logs, setLogs] = useState<AdminLog[] | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    listAdminActions().then((res) => {
      if (!alive) return;
      if (res.ok) setLogs(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  return (
    <section>
      <p className="text-[14px] text-[#6F6B64]">운영자가 한 조치의 최근 100건입니다. 이메일은 기록하지 않고 번호만 남깁니다.</p>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {logs && logs.length === 0 && <p className="mt-8 text-[15px] text-[#6F6B64]">아직 기록이 없습니다.</p>}
      {logs && logs.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {logs.map((l) => (
            <li key={l.id} className="border-b border-[#E9E5DD] py-3 text-[14px]">
              <div className="flex flex-wrap gap-x-3 gap-y-1">
                <span className="text-[#292B2F]">{ACTIONS[l.action] ?? l.action}</span>
                <span className="text-[#4A4741]">
                  {TARGETS[l.targetType] ?? l.targetType}
                  {l.targetId !== null ? ` #${l.targetId}` : ""}
                </span>
                <span className="text-[#6F6B64]">{formatTime(l.createdAt)} · 운영자 #{l.adminId}</span>
              </div>
              {l.detail && <p className="mt-1 whitespace-pre-wrap text-[#4A4741]">{l.detail}</p>}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
