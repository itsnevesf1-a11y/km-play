import React from 'react';
import {
  Home,
  Film,
  Clapperboard,
  Tv,
  Music2,
  Puzzle,
  Search,
  Bookmark,
  Gamepad2,
  Hand,
} from 'lucide-react';
import type { AppTab, InputMode } from '../types/media';

interface AppleTopNavProps {
  activeTab: AppTab;
  onChangeTab: (tab: AppTab) => void;
  onOpenSearch: () => void;
  showMyListOnly: boolean;
  onToggleMyList: () => void;
  myListCount: number;
  inputMode: InputMode;
  onToggleInputMode: () => void;
}

const NAV_ITEMS: Array<{
  id: AppTab;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'home', label: 'Destaques', icon: Home },
  { id: 'movies', label: 'Filmes', icon: Film },
  { id: 'series', label: 'Séries', icon: Clapperboard },
  { id: 'tv', label: 'TV & Rádio', icon: Tv },
  { id: 'music', label: 'Música', icon: Music2 },
  { id: 'extensions', label: 'Extensões', icon: Puzzle },
];

export const AppleTopNav: React.FC<AppleTopNavProps> = ({
  activeTab,
  onChangeTab,
  onOpenSearch,
  showMyListOnly,
  onToggleMyList,
  myListCount,
  inputMode,
  onToggleInputMode,
}) => {
  return (
    <header
      data-tv-group="topnav"
      className="sticky top-0 z-40 bg-black/75 backdrop-blur-2xl border-b border-white/[0.08]"
    >
      <div className="max-w-[1600px] mx-auto px-4 md:px-8 py-3 flex flex-wrap items-center justify-between gap-3">
        {/* Minimal Apple TV style Wordmark */}
        <button
          type="button"
          onClick={() => onChangeTab('home')}
          className="tv-focusable touch-pressable min-h-[44px] px-2.5 rounded-xl flex items-center gap-2.5 text-left"
        >
          <span className="w-8 h-8 rounded-lg bg-black border border-white/25 text-white rounded-full flex items-center justify-center font-display font-extrabold text-sm tracking-tight shadow-md">
            KM
          </span>
          <span className="font-display font-bold text-lg tracking-tight text-white">
            KM Play
          </span>
        </button>

        {/* Centered Frosted Glass Tab Pill (tvOS style) */}
        <nav
          data-tv-row="true"
          aria-label="Navegação principal"
          className="order-3 lg:order-2 w-full lg:w-auto flex items-center gap-1 p-1 rounded-2xl bg-white/[0.07] border border-white/[0.1] backdrop-blur-2xl overflow-x-auto no-scrollbar"
        >
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = (item.id === 'tv' ? activeTab === 'tv' || activeTab === 'radio' : activeTab === item.id) && !showMyListOnly;
            return (
              <button
                key={item.id}
                type="button"
                data-tv-active={isActive ? 'true' : undefined}
                onClick={() => onChangeTab(item.id)}
                className={`tv-focusable touch-pressable min-h-[42px] px-3.5 md:px-4 rounded-xl text-xs md:text-sm font-semibold flex items-center gap-2 whitespace-nowrap shrink-0 transition-colors ${
                  isActive
                    ? 'bg-[#7667F5] text-white shadow-[0_8px_24px_rgba(118,103,245,0.32)]'
                    : 'text-zinc-300 hover:text-white hover:bg-white/[0.08]'
                }`}
              >
                <Icon className="w-4 h-4 shrink-0" />
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>

        {/* Right Controls: Search, My List, Remote / Touch Mode */}
        <div data-tv-row="true" className="order-2 lg:order-3 flex items-center gap-2">
          <button
            type="button"
            onClick={onOpenSearch}
            aria-label="Pesquisar"
            className="tv-focusable touch-pressable min-h-[44px] px-3.5 rounded-xl bg-white/[0.08] hover:bg-white/[0.14] border border-white/[0.1] text-white text-xs md:text-sm font-medium flex items-center gap-2"
          >
            <Search className="w-4 h-4 text-[#9B91FF]" />
            <span className="hidden sm:inline">Pesquisar</span>
          </button>

          <button
            type="button"
            data-tv-active={showMyListOnly ? 'true' : undefined}
            onClick={onToggleMyList}
            aria-label="Favoritos e Lista"
            className={`tv-focusable touch-pressable min-h-[44px] px-3.5 rounded-xl border text-xs md:text-sm font-medium flex items-center gap-2 ${
              showMyListOnly
                ? 'bg-white text-black border-white'
                : 'bg-white/[0.08] hover:bg-white/[0.14] border-white/[0.1] text-white'
            }`}
          >
            <Bookmark className="w-4 h-4" />
            <span className="hidden sm:inline">Favoritos</span>
            {myListCount > 0 && (
              <span className="font-mono-nums text-xs opacity-75">{myListCount}</span>
            )}
          </button>

          <button
            type="button"
            onClick={onToggleInputMode}
            title="Alternar Comando TV / Tablet Tátil"
            className="tv-focusable touch-pressable min-h-[44px] px-3.5 rounded-xl bg-white/[0.08] hover:bg-white/[0.14] border border-white/[0.1] text-white text-xs font-semibold flex items-center gap-2"
          >
            {inputMode === 'tv' ? (
              <>
                <Gamepad2 className="w-4 h-4 text-[#9B91FF]" />
                <span className="hidden xl:inline">Comando TV</span>
              </>
            ) : (
              <>
                <Hand className="w-4 h-4 text-[#FF3B30]" />
                <span className="hidden xl:inline">Tátil</span>
              </>
            )}
          </button>
        </div>
      </div>
    </header>
  );
};
