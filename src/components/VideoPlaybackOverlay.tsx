import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import Hls from 'hls.js';
import {
  X,
  Play,
  Pause,
  RotateCcw,
  RotateCw,
  Volume2,
  VolumeX,
  Maximize2,
  Captions,
  ExternalLink,
  RefreshCw,
  Copy,
  Check,
  Smartphone,
} from 'lucide-react';
import { BUFFERING_PHRASES_PT } from '../data/bufferingPhrases';
import type { SubtitleTrack } from '../types/media';

export interface ActiveVideoPlayback {
  title: string;
  subtitle?: string;
  mode: 'video' | 'youtube' | 'embed';
  url: string;
  externalUrl?: string;
  subtitles?: SubtitleTrack[];
  isTorrent?: boolean;
  fallbackQueue?: Array<{
    label: string;
    mode: 'video' | 'embed';
    url: string;
    externalUrl?: string;
  }>;
}

interface VideoPlaybackOverlayProps {
  playback: ActiveVideoPlayback;
  onClose: () => void;
  onChooseManualSource?: () => void;
}

export const VideoPlaybackOverlay: React.FC<VideoPlaybackOverlayProps> = ({
  playback,
  onClose,
  onChooseManualSource,
}) => {
  const containerRef = useRef<HTMLDivElement>(null);
  const videoRef = useRef<HTMLVideoElement>(null);
  const hideTimerRef = useRef<number | null>(null);

  const [activeStream, setActiveStream] = useState<{
    mode: 'video' | 'youtube' | 'embed';
    url: string;
    externalUrl?: string;
  }>({
    mode: playback.mode,
    url: playback.url,
    externalUrl: playback.externalUrl,
  });
  const [fallbackIdx, setFallbackIdx] = useState(0);

  const [isPlaying, setIsPlaying] = useState(true);
  const [isBuffering, setIsBuffering] = useState(true);
  const [isMuted, setIsMuted] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [showExternalMenu, setShowExternalMenu] = useState(false);
  const [copiedUrl, setCopiedUrl] = useState(false);
  const [controlsVisible, setControlsVisible] = useState(true);
  const [phraseIndex, setPhraseIndex] = useState(0);

  const defaultSubIndex = React.useMemo(() => {
    const subs = playback.subtitles || [];
    if (subs.length === 0) return -1;
    const ptIdx = subs.findIndex((s) => s.lang === 'por' || s.lang === 'pob');
    return ptIdx >= 0 ? ptIdx : 0;
  }, [playback.subtitles]);

  const [selectedSubIdx, setSelectedSubIdx] = useState<number>(defaultSubIndex);
  const [showSubMenu, setShowSubMenu] = useState(false);
  const [videoError, setVideoError] = useState<string | null>(null);

  const absolutePlayableUrl = useMemo(() => {
    if (!activeStream.url) return '';
    if (activeStream.url.startsWith('http://') || activeStream.url.startsWith('https://')) {
      return activeStream.url;
    }
    if (typeof window !== 'undefined') {
      return `${window.location.origin}${activeStream.url}`;
    }
    return activeStream.url;
  }, [activeStream.url]);

  const vlcUrl = useMemo(() => {
    if (!absolutePlayableUrl) return '';
    return `vlc://${absolutePlayableUrl.replace(/^https?:\/\//i, '')}`;
  }, [absolutePlayableUrl]);

  const androidIntentUrl = useMemo(() => {
    if (!absolutePlayableUrl) return '';
    return `intent:${absolutePlayableUrl}#Intent;action=android.intent.action.VIEW;type=video/*;end`;
  }, [absolutePlayableUrl]);

  const wakeControls = useCallback(() => {
    setControlsVisible(true);
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
      hideTimerRef.current = null;
    }
  }, []);

  // Auto-hide controls smoothly during active fullscreen video playback
  useEffect(() => {
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
      hideTimerRef.current = null;
    }
    if (
      activeStream.mode === 'video' &&
      controlsVisible &&
      isPlaying &&
      !isBuffering &&
      !showSubMenu &&
      !showExternalMenu &&
      !videoError
    ) {
      hideTimerRef.current = window.setTimeout(() => {
        setControlsVisible(false);
      }, 3600);
    }
    return () => {
      if (hideTimerRef.current !== null) {
        window.clearTimeout(hideTimerRef.current);
        hideTimerRef.current = null;
      }
    };
  }, [
    activeStream.mode,
    controlsVisible,
    isPlaying,
    isBuffering,
    showSubMenu,
    showExternalMenu,
    videoError,
  ]);

  // Rotate humorous PT-PT phrases every 3.5 seconds while buffering
  useEffect(() => {
    if (!isBuffering || videoError) return;
    const id = window.setInterval(() => {
      setPhraseIndex((prev) => {
        if (BUFFERING_PHRASES_PT.length <= 1) return 0;
        let next = Math.floor(Math.random() * BUFFERING_PHRASES_PT.length);
        if (next === prev) next = (prev + 1) % BUFFERING_PHRASES_PT.length;
        return next;
      });
    }, 3500);
    return () => window.clearInterval(id);
  }, [isBuffering, videoError]);

  useEffect(() => {
    setActiveStream({
      mode: playback.mode,
      url: playback.url,
      externalUrl: playback.externalUrl,
    });
    setFallbackIdx(0);
    setSelectedSubIdx(defaultSubIndex);
    setVideoError(null);
    setPhraseIndex(0);
    setControlsVisible(true);
    setIsBuffering(playback.mode === 'video');
  }, [playback, defaultSubIndex]);

  useEffect(() => {
    if (activeStream.mode !== 'video') return;
    const video = videoRef.current;
    if (!video) return;

    let hls: Hls | null = null;
    setVideoError(null);
    setIsBuffering(true);

    if (activeStream.url.includes('.m3u8') && Hls.isSupported()) {
      hls = new Hls({ enableWorker: true });
      hls.loadSource(activeStream.url);
      hls.attachMedia(video);
      hls.on(Hls.Events.MANIFEST_PARSED, () => {
        video.play().catch(() => {});
      });
      hls.on(Hls.Events.ERROR, (_e, data) => {
        if (data.fatal) handleSourceError('Erro ao reproduzir vídeo.');
      });
    } else {
      video.src = activeStream.url;
      video.play().catch(() => setIsPlaying(false));
    }

    return () => {
      hls?.destroy();
    };
  }, [activeStream]);

  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;
    const syncTracks = () => {
      const tracks = video.textTracks;
      for (let i = 0; i < tracks.length; i++) {
        tracks[i].mode = i === selectedSubIdx ? 'showing' : 'hidden';
      }
    };
    syncTracks();
    const timer = window.setTimeout(syncTracks, 400);
    return () => window.clearTimeout(timer);
  }, [selectedSubIdx, playback.subtitles, activeStream]);

  const handleSourceError = (message: string) => {
    setIsBuffering(false);
    const queue = playback.fallbackQueue || [];
    if (fallbackIdx < queue.length) {
      const next = queue[fallbackIdx];
      setFallbackIdx((i) => i + 1);
      setActiveStream({
        mode: next.mode,
        url: next.url,
        externalUrl: next.externalUrl,
      });
      return;
    }
    setControlsVisible(true);
    setVideoError(message);
  };

  const togglePlay = () => {
    wakeControls();
    const v = videoRef.current;
    if (!v) return;
    if (v.paused) {
      v.play().then(() => setIsPlaying(true)).catch(() => {});
    } else {
      v.pause();
      setIsPlaying(false);
    }
  };

  const seekBy = (delta: number) => {
    wakeControls();
    const v = videoRef.current;
    if (!v) return;
    v.currentTime = Math.max(0, Math.min(v.duration || 0, v.currentTime + delta));
  };

  const formatTime = (sec: number) => {
    if (!Number.isFinite(sec) || sec <= 0) return '0:00';
    const h = Math.floor(sec / 3600);
    const m = Math.floor((sec % 3600) / 60);
    const s = Math.floor(sec % 60);
    return h > 0
      ? `${h}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
      : `${m}:${String(s).padStart(2, '0')}`;
  };

  const toggleFullscreen = () => {
    wakeControls();
    if (!containerRef.current) return;
    if (!document.fullscreenElement) {
      containerRef.current.requestFullscreen?.().catch(() => {});
    } else {
      document.exitFullscreen?.().catch(() => {});
    }
  };

  const handleCopyStreamUrl = async () => {
    if (!absolutePlayableUrl) return;
    try {
      await navigator.clipboard.writeText(absolutePlayableUrl);
      setCopiedUrl(true);
      window.setTimeout(() => setCopiedUrl(false), 2200);
    } catch {
      // ignore
    }
  };

  const showOsd =
    activeStream.mode !== 'video' ||
    controlsVisible ||
    isBuffering ||
    Boolean(videoError) ||
    showSubMenu ||
    showExternalMenu;

  return (
    <div
      ref={containerRef}
      data-tv-modal="true"
      role="dialog"
      aria-modal="true"
      aria-label={playback.title}
      onMouseMove={wakeControls}
      onTouchStart={wakeControls}
      onKeyDown={wakeControls}
      className="fixed inset-0 z-50 bg-black flex flex-col justify-between select-none"
    >
      {/* Top Bar (Clean: title & optional episode only — ZERO addon/peer telemetry) */}
      <div
        className={`relative z-20 px-5 md:px-8 py-4 bg-gradient-to-b from-black/90 to-transparent flex flex-wrap items-center justify-between gap-4 transition-opacity duration-300 ${
          showOsd ? 'opacity-100' : 'opacity-0 pointer-events-none'
        }`}
      >
        <div className="min-w-0">
          <h2 className="font-display text-lg md:text-2xl font-bold text-white truncate">
            {playback.title}
          </h2>
          {playback.subtitle && (
            <p className="text-xs md:text-sm text-zinc-300 truncate">{playback.subtitle}</p>
          )}
        </div>

        <div data-tv-row="true" className="flex flex-wrap items-center gap-2.5 shrink-0">
          {(playback.fallbackQueue?.length || 0) > fallbackIdx && (
            <button
              type="button"
              onClick={() => handleSourceError('A mudar de fonte...')}
              className="tv-focusable touch-pressable min-h-[44px] px-3.5 py-2 rounded-full bg-white/[0.1] border border-white/15 text-xs md:text-sm font-medium text-white flex items-center gap-2"
            >
              <RefreshCw className="w-4 h-4" />
              <span>Trocar Fonte</span>
            </button>
          )}

          {activeStream.mode === 'video' && (
            <div className="relative">
              <button
                type="button"
                onClick={() => {
                  wakeControls();
                  setShowExternalMenu((v) => !v);
                }}
                className="tv-focusable touch-pressable min-h-[44px] px-3.5 py-2 rounded-full bg-white/[0.1] border border-white/15 text-xs md:text-sm font-medium text-white flex items-center gap-2"
              >
                <Smartphone className="w-4 h-4 text-[#FF3B30]" />
                <span>Leitor Externo</span>
              </button>

              {showExternalMenu && (
                <div className="absolute right-0 top-12 w-64 rounded-2xl bg-[#16161C]/95 backdrop-blur-2xl border border-white/15 shadow-2xl p-2 z-30 space-y-1">
                  <a
                    href={androidIntentUrl}
                    className="tv-focusable flex items-center justify-between px-3 py-2.5 rounded-xl text-xs font-semibold text-white hover:bg-white/10"
                  >
                    <span>Abrir no Leitor Android TV</span>
                    <ExternalLink className="w-3.5 h-3.5 text-[#FF3B30]" />
                  </a>
                  <a
                    href={vlcUrl}
                    className="tv-focusable flex items-center justify-between px-3 py-2.5 rounded-xl text-xs font-semibold text-white hover:bg-white/10"
                  >
                    <span>Abrir no VLC (TV / Tablet)</span>
                    <ExternalLink className="w-3.5 h-3.5 text-[#FF3B30]" />
                  </a>
                  {activeStream.externalUrl && activeStream.externalUrl.startsWith('magnet:') && (
                    <a
                      href={activeStream.externalUrl}
                      className="tv-focusable flex items-center justify-between px-3 py-2.5 rounded-xl text-xs font-semibold text-white hover:bg-white/10"
                    >
                      <span>Abrir App Externa</span>
                      <ExternalLink className="w-3.5 h-3.5 text-zinc-400" />
                    </a>
                  )}
                  <button
                    type="button"
                    onClick={handleCopyStreamUrl}
                    className="tv-focusable w-full flex items-center justify-between px-3 py-2.5 rounded-xl text-xs font-medium text-zinc-200 hover:bg-white/10"
                  >
                    <span>{copiedUrl ? 'URL Copiado' : 'Copiar Endereço do Vídeo'}</span>
                    {copiedUrl ? (
                      <Check className="w-3.5 h-3.5 text-[#FF3B30]" />
                    ) : (
                      <Copy className="w-3.5 h-3.5" />
                    )}
                  </button>
                </div>
              )}
            </div>
          )}

          {activeStream.externalUrl && activeStream.mode !== 'video' && (
            <a
              href={activeStream.externalUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="tv-focusable touch-pressable min-h-[44px] px-3.5 py-2 rounded-full bg-white/[0.1] border border-white/15 text-xs md:text-sm font-medium text-white flex items-center gap-2"
            >
              <ExternalLink className="w-4 h-4" />
              <span>Abrir Origem</span>
            </a>
          )}

          <button
            type="button"
            data-tv-autofocus={activeStream.mode !== 'video' ? 'true' : undefined}
            onClick={onClose}
            aria-label="Voltar"
            className="tv-focusable touch-pressable min-h-[44px] px-4 rounded-full bg-white/[0.12] border border-white/20 text-white flex items-center justify-center gap-2 text-sm font-semibold"
          >
            <X className="w-4 h-4" />
            <span>Voltar</span>
          </button>
        </div>
      </div>

      {/* Main Fullscreen Cinema Viewport */}
      <div
        onClick={() => {
          if (activeStream.mode === 'video') {
            if (!controlsVisible) wakeControls();
            else togglePlay();
          }
        }}
        className="absolute inset-0 flex items-center justify-center bg-black"
      >
        {activeStream.mode === 'video' ? (
          <>
            <video
              ref={videoRef}
              crossOrigin="anonymous"
              playsInline
              onTimeUpdate={(e) => setCurrentTime(e.currentTarget.currentTime)}
              onLoadedMetadata={(e) => {
                setDuration(e.currentTarget.duration);
                setIsBuffering(false);
              }}
              onCanPlay={() => setIsBuffering(false)}
              onWaiting={() => setIsBuffering(true)}
              onPlaying={() => {
                setIsBuffering(false);
                setIsPlaying(true);
              }}
              onPlay={() => setIsPlaying(true)}
              onPause={() => setIsPlaying(false)}
              onError={() =>
                handleSourceError(
                  'Este vídeo usa um formato não suportado diretamente pelo browser. Podes abrir no VLC / Leitor Android TV.'
                )
              }
              className="w-full h-full object-contain"
            >
              {(playback.subtitles || []).map((sub, idx) => (
                <track
                  key={sub.id}
                  kind="subtitles"
                  src={sub.vttUrl}
                  srcLang={sub.lang}
                  label={`${sub.langLabel} — ${sub.fileName}`}
                  default={idx === defaultSubIndex}
                />
              ))}
            </video>

            {/* Clean Buffering Overlay with Rotating Funny PT-PT Phrases (NO addon info!) */}
            {isBuffering && !videoError && (
              <div className="absolute inset-0 bg-black/70 backdrop-blur-sm flex flex-col items-center justify-center gap-5 pointer-events-none px-8 text-center">
                <div className="w-14 h-14 rounded-full border-[3px] border-white/15 border-t-[#FF3B30] animate-spin shadow-lg" />
                <p className="max-w-xl font-display text-lg md:text-2xl font-bold text-white leading-snug tracking-tight">
                  {BUFFERING_PHRASES_PT[phraseIndex] || BUFFERING_PHRASES_PT[0]}
                </p>
              </div>
            )}

            {videoError && (
              <div
                onClick={(e) => e.stopPropagation()}
                className="absolute inset-0 bg-black/90 flex flex-col items-center justify-center p-6 text-center gap-4 z-30"
              >
                <p className="text-base font-semibold text-white max-w-md">{videoError}</p>
                <div data-tv-row="true" className="flex flex-wrap items-center justify-center gap-3">
                  <a
                    href={androidIntentUrl}
                    className="tv-focusable min-h-[44px] px-5 py-2.5 rounded-full bg-white text-black text-sm font-bold flex items-center gap-2"
                  >
                    <Smartphone className="w-4 h-4" />
                    <span>Abrir no Leitor Android TV / Tablet</span>
                  </a>
                  <a
                    href={vlcUrl}
                    className="tv-focusable min-h-[44px] px-5 py-2.5 rounded-full bg-[#FF3B30] text-white text-sm font-bold flex items-center gap-2"
                  >
                    <ExternalLink className="w-4 h-4" />
                    <span>Abrir no VLC</span>
                  </a>
                  <button
                    type="button"
                    onClick={() => (onChooseManualSource ? onChooseManualSource() : onClose())}
                    className="tv-focusable min-h-[44px] px-5 py-2.5 rounded-full bg-white/[0.12] text-white text-sm font-semibold"
                  >
                    Escolher Outra Fonte
                  </button>
                </div>
              </div>
            )}
          </>
        ) : (
          <iframe
            src={activeStream.url}
            title={playback.title}
            allow="autoplay; fullscreen; encrypted-media; picture-in-picture"
            allowFullScreen
            className="w-full h-full border-0 bg-black"
          />
        )}
      </div>

      {/* Apple TV Frosted Floating Controls */}
      {activeStream.mode === 'video' && (
        <div
          className={`relative z-20 px-5 md:px-8 py-4 bg-gradient-to-t from-black/95 via-black/75 to-transparent space-y-3 transition-opacity duration-300 ${
            showOsd ? 'opacity-100' : 'opacity-0 pointer-events-none'
          }`}
        >
          <div className="flex items-center gap-3">
            <span className="text-xs font-mono-nums text-zinc-300 w-14 text-right">
              {formatTime(currentTime)}
            </span>
            <input
              type="range"
              aria-label="Posição do vídeo"
              min={0}
              max={duration || 100}
              value={currentTime}
              onChange={(e) => {
                wakeControls();
                const t = Number(e.target.value);
                if (videoRef.current) videoRef.current.currentTime = t;
                setCurrentTime(t);
              }}
              className="flex-1 accent-[#FF3B30] cursor-pointer h-2"
            />
            <span className="text-xs font-mono-nums text-zinc-400 w-14">
              {formatTime(duration)}
            </span>
          </div>

          <div data-tv-row="true" className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <button
                type="button"
                onClick={() => seekBy(-10)}
                className="tv-focusable touch-pressable min-h-[48px] px-4 rounded-full bg-white/[0.1] border border-white/15 text-white flex items-center gap-1.5 text-sm font-medium"
              >
                <RotateCcw className="w-4 h-4" />
                <span>-10s</span>
              </button>

              <button
                type="button"
                data-tv-autofocus="true"
                onClick={togglePlay}
                className="tv-focusable touch-pressable min-h-[48px] px-6 rounded-full bg-white text-black flex items-center gap-2 text-sm font-bold"
              >
                {isPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5" />}
                <span>{isPlaying ? 'Pausar' : 'Reproduzir'}</span>
              </button>

              <button
                type="button"
                onClick={() => seekBy(10)}
                className="tv-focusable touch-pressable min-h-[48px] px-4 rounded-full bg-white/[0.1] border border-white/15 text-white flex items-center gap-1.5 text-sm font-medium"
              >
                <span>+10s</span>
                <RotateCw className="w-4 h-4" />
              </button>
            </div>

            <div className="relative flex items-center gap-2.5">
              <button
                type="button"
                aria-label={isMuted ? 'Ativar som' : 'Silenciar'}
                onClick={() => {
                  wakeControls();
                  if (videoRef.current) videoRef.current.muted = !isMuted;
                  setIsMuted((m) => !m);
                }}
                className="tv-focusable touch-pressable min-h-[48px] min-w-[48px] rounded-full bg-white/[0.1] border border-white/15 text-white flex items-center justify-center"
              >
                {isMuted ? <VolumeX className="w-5 h-5" /> : <Volume2 className="w-5 h-5" />}
              </button>

              {playback.subtitles && playback.subtitles.length > 0 && (
                <div className="relative">
                  <button
                    type="button"
                    onClick={() => {
                      wakeControls();
                      setShowSubMenu((v) => !v);
                    }}
                    className="tv-focusable touch-pressable min-h-[48px] px-4 rounded-full bg-white/[0.1] border border-white/15 text-white flex items-center gap-2 text-sm font-medium"
                  >
                    <Captions className="w-5 h-5 text-[#FF3B30]" />
                    <span>
                      {selectedSubIdx >= 0
                        ? playback.subtitles[selectedSubIdx]?.langLabel
                        : 'Sem Legendas'}
                    </span>
                  </button>

                  {showSubMenu && (
                    <div className="absolute right-0 bottom-14 w-72 max-h-64 overflow-y-auto sleek-scroll rounded-2xl bg-[#16161C]/95 backdrop-blur-2xl border border-white/15 shadow-2xl p-1.5 z-30">
                      <button
                        type="button"
                        onClick={() => {
                          setSelectedSubIdx(-1);
                          setShowSubMenu(false);
                        }}
                        className={`tv-focusable w-full text-left px-3 py-2.5 rounded-xl text-xs font-medium ${
                          selectedSubIdx === -1
                            ? 'bg-white text-black font-bold'
                            : 'text-zinc-300 hover:bg-white/10'
                        }`}
                      >
                        Desativar legendas
                      </button>
                      {playback.subtitles.map((sub, idx) => (
                        <button
                          key={sub.id}
                          type="button"
                          onClick={() => {
                            setSelectedSubIdx(idx);
                            setShowSubMenu(false);
                          }}
                          className={`tv-focusable w-full text-left px-3 py-2.5 rounded-xl text-xs truncate ${
                            selectedSubIdx === idx
                              ? 'bg-white text-black font-bold'
                              : 'text-zinc-300 hover:bg-white/10'
                          }`}
                        >
                          {sub.langLabel} · {sub.fileName}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              )}

              <button
                type="button"
                aria-label="Ecrã inteiro"
                onClick={toggleFullscreen}
                className="tv-focusable touch-pressable min-h-[48px] min-w-[48px] rounded-full bg-white/[0.1] border border-white/15 text-white flex items-center justify-center"
              >
                <Maximize2 className="w-5 h-5" />
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
