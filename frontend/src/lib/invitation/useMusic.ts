import { useCallback, useEffect, useRef, useState } from "react";
import { musicSrc, type MusicTrackId } from "./effects";

const DEFAULT_VOLUME = 0.7;

/**
 * 배경음악 재생. 브라우저는 하객이 화면을 누르기 전에는 소리를 내지 못하게 하므로,
 * start() 는 첫 화면을 누르는 순간처럼 사용자의 동작 안에서 불러야 한다.
 */
export function useMusic(track: MusicTrackId) {
  const audio = useRef<HTMLAudioElement | null>(null);
  const fade = useRef<ReturnType<typeof setInterval> | null>(null);
  const [playing, setPlaying] = useState(false);
  const [volume, setVolumeState] = useState(DEFAULT_VOLUME);
  const volumeRef = useRef(DEFAULT_VOLUME);
  // 아이폰의 사파리처럼 기기가 소리 크기를 앱에서 못 바꾸게 하는 곳에서는 false
  const [adjustable, setAdjustable] = useState(true);

  const stopFade = () => {
    if (fade.current) clearInterval(fade.current);
    fade.current = null;
  };

  const ensure = useCallback(() => {
    if (track === "none") return null;
    if (!audio.current) {
      const a = new Audio(musicSrc(track));
      a.loop = true;
      a.preload = "auto";
      a.volume = 0.5;
      setAdjustable(a.volume === 0.5);
      a.addEventListener("play", () => setPlaying(true));
      a.addEventListener("pause", () => setPlaying(false));
      audio.current = a;
    }
    return audio.current;
  }, [track]);

  const start = useCallback(() => {
    const a = ensure();
    if (!a || !a.paused) return;
    stopFade();
    a.volume = 0;
    a.play().then(
      () => {
        fade.current = setInterval(() => {
          const target = volumeRef.current;
          if (a.volume >= target - 0.05) {
            a.volume = target;
            stopFade();
          } else {
            a.volume = Math.min(target, a.volume + 0.05);
          }
        }, 120);
      },
      () => {
        // 재생이 막혔으면 하객이 버튼을 눌러 켠다.
      },
    );
  }, [ensure]);

  const stop = useCallback(() => {
    stopFade();
    audio.current?.pause();
  }, []);

  /** 0~1. 처음 켜지는 중이라도 하객이 고른 값이 바로 적용된다. */
  const setVolume = useCallback((value: number) => {
    const v = Math.min(1, Math.max(0, value));
    volumeRef.current = v;
    setVolumeState(v);
    stopFade();
    if (audio.current) audio.current.volume = v;
  }, []);

  const toggle = useCallback(() => {
    const a = audio.current;
    if (a && !a.paused) stop();
    else start();
  }, [start, stop]);

  // 곡이 바뀌거나 화면을 떠나면 멈추고 비운다.
  useEffect(() => {
    return () => {
      stopFade();
      audio.current?.pause();
      audio.current = null;
    };
  }, [track]);

  return { playing, start, stop, toggle, volume, setVolume, adjustable };
}
