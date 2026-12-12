import React, { useState } from 'react';
import { Plus, Trash2, CheckCircle2, Puzzle, KeyRound, Play } from 'lucide-react';
import type { DebridConfig } from '../data/defaults';
import type { StremioAddon } from '../types/media';
import type { ActiveVideoPlayback } from './VideoPlaybackOverlay';
import { apiUrl } from '../lib/api';

interface ExtensionsViewProps {
  addons: StremioAddon[];
  onToggleAddon: (id: string) => void;
  onAddCustomAddon: (addon: StremioAddon) => void;
  onRemoveCustomAddon: (id: string) => void;
  debrid: DebridConfig;
  onSaveDebrid: (cfg: DebridConfig) => void;
  onPlayDirectStream?: (playback: ActiveVideoPlayback) => void;
}

export const ExtensionsView: React.FC<ExtensionsViewProps> = ({
  addons,
  onToggleAddon,
  onAddCustomAddon,
  onRemoveCustomAddon,
  debrid,
  onSaveDebrid,
  onPlayDirectStream,
}) => {
  const [addonUrl, setAddonUrl] = useState('');
  const [directLink, setDirectLink] = useState('');
  const [validating, setValidating] = useState(false);
  const [addonFeedback, setAddonFeedback] = useState<{ ok: boolean; msg: string } | null>(null);

  const [provider, setProvider] = useState<'none' | 'realdebrid' | 'torbox'>(debrid.provider);
  const [token, setToken] = useState(debrid.token);
  const [debridSaved, setDebridSaved] = useState(false);

  const handleInstallAddon = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!addonUrl.trim()) return;
    setValidating(true);
    setAddonFeedback(null);
    try {
      const resp = await fetch(apiUrl('/api/nuvio/validate-addon'), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ url: addonUrl.trim() }),
      });
      const data = await resp.json();
      if (!resp.ok || !data.addon) {
        throw new Error(data.error || 'Não foi possível validar o manifest.');
      }
      onAddCustomAddon(data.addon);
      setAddonUrl('');
      setAddonFeedback({
        ok: true,
        msg: `Addon "${data.addon.name}" instalado e validado com sucesso.`,
      });
    } catch (err) {
      setAddonFeedback({
        ok: false,
        msg: (err as Error).message || 'Erro ao instalar addon.',
      });
    } finally {
      setValidating(false);
    }
  };

  const handleDebridSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onSaveDebrid({ provider, token: token.trim() });
    setDebridSaved(true);
    setTimeout(() => setDebridSaved(false), 2500);
  };

  const handlePlayManualStream = (e: React.FormEvent) => {
    e.preventDefault();
    const raw = directLink.trim();
    if (!raw || !onPlayDirectStream) return;
    if (raw.startsWith('magnet:')) {
      onPlayDirectStream({
        title: 'Reprodutor Torrent',
        subtitle: 'Magnet Direto · Android TV / Tablet',
        mode: 'video',
        url: apiUrl(`/api/torrent/stream?magnet=${encodeURIComponent(raw)}`),
        externalUrl: raw,
        isTorrent: true,
      });
      return;
    }
    if (raw.startsWith('http://') || raw.startsWith('https://')) {
      const endpoint = raw.toLowerCase().includes('.m3u8')
        ? '/api/proxy/hls'
        : '/api/proxy/stream';
      onPlayDirectStream({
        title: 'Reprodutor de Addon / Stream',
        subtitle: 'Stream Direto · Android TV / Tablet',
        mode: 'video',
        url: apiUrl(`${endpoint}?url=${encodeURIComponent(raw)}`),
        externalUrl: raw,
      });
    }
  };

  return (
    <div className="max-w-[1600px] mx-auto px-5 md:px-10 py-6 space-y-8">
      <div>
        <h1 className="font-display text-2xl md:text-3xl font-bold text-white tracking-tight">
          Extensões, Addons Nuvio &amp; Reprodutor Direto
        </h1>
        <p className="text-sm text-zinc-400 mt-1">
          Gere addons Stremio/Nuvio (sem fontes 4K), configura Debrid e reproduz torrents ou links diretamente.
        </p>
      </div>

      <form
        onSubmit={handleInstallAddon}
        className="p-5 md:p-6 rounded-2xl bg-[#141013]/90 border border-white/[0.1] space-y-4"
      >
        <div className="flex items-center gap-2.5">
          <Puzzle className="w-5 h-5 text-[#FF3B30]" />
          <h2 className="font-display text-lg font-bold text-white">
            Instalar Addon Stremio / Nuvio
          </h2>
        </div>

        <div className="flex flex-col sm:flex-row gap-3">
          <input
            type="url"
            value={addonUrl}
            onChange={(e) => setAddonUrl(e.target.value)}
            placeholder="https://exemplo.com/manifest.json"
            className="tv-focusable flex-1 min-h-[48px] px-4 rounded-xl bg-black/60 border border-white/[0.12] text-sm text-white placeholder:text-zinc-500 focus:outline-none focus:border-[#FF3B30]"
          />
          <button
            type="submit"
            disabled={validating}
            className="tv-focusable touch-pressable min-h-[48px] px-6 rounded-xl bg-white hover:bg-zinc-200 text-black text-sm font-bold flex items-center justify-center gap-2 whitespace-nowrap"
          >
            <Plus className="w-4 h-4" />
            <span>{validating ? 'A validar...' : 'Validar e Instalar'}</span>
          </button>
        </div>

        {addonFeedback && (
          <p className={`text-xs md:text-sm ${addonFeedback.ok ? 'text-emerald-400' : 'text-red-400'}`}>
            {addonFeedback.msg}
          </p>
        )}
      </form>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {addons.map((addon) => (
          <div
            key={addon.id}
            className="p-5 rounded-2xl bg-[#141013]/90 border border-white/[0.1] flex flex-col justify-between gap-4"
          >
            <div className="space-y-1.5">
              <div className="flex items-center justify-between gap-3">
                <h3 className="font-display text-base md:text-lg font-bold text-white">
                  {addon.name}
                </h3>
                <span className="text-xs font-mono-nums text-[#FF3B30]">
                  {addon.badge ? `${addon.badge} · ` : ''}
                  {addon.enabled ? 'Ativo' : 'Desativado'}
                </span>
              </div>
              <p className="text-xs md:text-sm text-zinc-400 leading-relaxed">
                {addon.description}
              </p>
              <p className="text-xs font-mono-nums text-zinc-500 truncate">{addon.endpoint}</p>
            </div>

            <div className="flex items-center justify-between gap-3 pt-2 border-t border-white/[0.06]">
              <span className="text-xs text-zinc-400 font-mono-nums">
                {addon.resources.join(' · ')}
              </span>

              <div className="flex items-center gap-2">
                {!addon.locked && (
                  <button
                    type="button"
                    onClick={() => onToggleAddon(addon.id)}
                    className={`tv-focusable touch-pressable min-h-[42px] px-4 rounded-xl text-xs font-bold ${
                      addon.enabled
                        ? 'bg-white text-black'
                        : 'bg-white/[0.08] text-zinc-300 hover:text-white'
                    }`}
                  >
                    {addon.enabled ? 'Ativo' : 'Ativar'}
                  </button>
                )}

                {addon.id.startsWith('custom_') && (
                  <button
                    type="button"
                    aria-label={`Remover ${addon.name}`}
                    onClick={() => onRemoveCustomAddon(addon.id)}
                    className="tv-focusable touch-pressable min-h-[42px] min-w-[42px] rounded-xl bg-red-950/50 text-red-300 hover:bg-red-900/60 flex items-center justify-center"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                )}
              </div>
            </div>
          </div>
        ))}
      </div>

      <form
        onSubmit={handleDebridSubmit}
        className="p-5 md:p-6 rounded-2xl bg-[#141013]/90 border border-white/[0.1] space-y-4"
      >
        <div className="flex items-center gap-2.5">
          <KeyRound className="w-5 h-5 text-[#FF3B30]" />
          <div>
            <h2 className="font-display text-lg font-bold text-white">
              Debrid Opcional (Aceleração Real-Debrid / TorBox)
            </h2>
            <p className="text-xs text-zinc-400">
              O Torrentio já reproduz diretamente via motor integrado (até 1080p), ou usa Debrid para cache instantâneo.
            </p>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <select
            aria-label="Fornecedor Debrid"
            value={provider}
            onChange={(e) => setProvider(e.target.value as 'none' | 'realdebrid' | 'torbox')}
            className="tv-focusable md:col-span-4 min-h-[48px] px-4 rounded-xl bg-black/60 border border-white/[0.12] text-sm text-white focus:outline-none focus:border-[#FF3B30]"
          >
            <option value="none">Motor Torrent Integrado (Sem conta)</option>
            <option value="realdebrid">Real-Debrid</option>
            <option value="torbox">TorBox</option>
          </select>

          <input
            type="password"
            value={token}
            onChange={(e) => setToken(e.target.value)}
            placeholder="Cola o teu API Token privado..."
            disabled={provider === 'none'}
            className="tv-focusable md:col-span-6 min-h-[48px] px-4 rounded-xl bg-black/60 border border-white/[0.12] text-sm text-white placeholder:text-zinc-500 disabled:opacity-40 focus:outline-none focus:border-[#FF3B30]"
          />

          <button
            type="submit"
            className="md:col-span-2 tv-focusable touch-pressable min-h-[48px] px-5 rounded-xl bg-white text-black hover:bg-zinc-200 text-sm font-bold flex items-center justify-center gap-2"
          >
            {debridSaved ? (
              <>
                <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                <span>Guardado</span>
              </>
            ) : (
              <span>Guardar</span>
            )}
          </button>
        </div>
      </form>

      {onPlayDirectStream && (
        <form
          onSubmit={handlePlayManualStream}
          className="p-5 md:p-6 rounded-2xl bg-[#141013]/90 border border-white/[0.1] space-y-4"
        >
          <div className="flex items-center gap-2.5">
            <Play className="w-5 h-5 text-[#FF3B30]" fill="currentColor" />
            <div>
              <h2 className="font-display text-lg font-bold text-white">
                Reprodutor Torrent &amp; Streams de Addons (Android TV / Tablet)
              </h2>
              <p className="text-xs text-zinc-400">
                Cola um link magnet:? ou URL direta de stream para abrir no leitor integrado ou enviar para VLC/Android.
              </p>
            </div>
          </div>

          <div className="flex flex-col sm:flex-row gap-3">
            <input
              type="text"
              value={directLink}
              onChange={(e) => setDirectLink(e.target.value)}
              placeholder="magnet:?xt=urn:btih:... ou https://.../video.mp4"
              className="tv-focusable flex-1 min-h-[48px] px-4 rounded-xl bg-black/60 border border-white/[0.12] text-sm text-white placeholder:text-zinc-500 focus:outline-none focus:border-[#FF3B30]"
            />
            <button
              type="submit"
              className="tv-focusable touch-pressable min-h-[48px] px-6 rounded-xl bg-white hover:bg-zinc-200 text-black text-sm font-bold flex items-center justify-center gap-2 whitespace-nowrap"
            >
              <Play className="w-4 h-4" fill="currentColor" />
              <span>Reproduzir Agora</span>
            </button>
          </div>
        </form>
      )}
    </div>
  );
};
