import {
  Compass,
  Library,
  PlayCircle,
  Plus,
  Radio,
  Search,
  User,
} from 'lucide-react';
import type { EditorialPlaylist, TabId } from '../types/music';
import type {
  SpotifyAccountProfile,
  SpotifyPlaylistItem,
} from '../hooks/useSpotifyAccount';

interface NavItem {
  id: TabId;
  label: string;
  shortLabel: string;
  icon: typeof PlayCircle;
}

export const NAV_ITEMS: NavItem[] = [
  { id: 'listen-now', label: 'Home', shortLabel: 'Home', icon: PlayCircle },
  { id: 'browse', label: 'Browse', shortLabel: 'Browse', icon: Compass },
  { id: 'radio', label: 'Radio', shortLabel: 'Radio', icon: Radio },
  { id: 'library', label: 'Your Library', shortLabel: 'Library', icon: Library },
  { id: 'search', label: 'Search', shortLabel: 'Search', icon: Search },
];

interface DesktopSidebarProps {
  activeTab: TabId;
  onSelectTab: (tab: TabId) => void;
  customPlaylists: EditorialPlaylist[];
  spotifyConnected: boolean;
  spotifyProfile: SpotifyAccountProfile | null;
  spotifyPlaylists: SpotifyPlaylistItem[];
  onOpenPlaylist: (id: string) => void;
  onOpenSpotifyPlaylist: (playlist: SpotifyPlaylistItem) => void;
  onCreatePlaylist: () => void;
  onOpenAccount: () => void;
}

export function DesktopSidebar({
  activeTab,
  onSelectTab,
  customPlaylists,
  spotifyConnected,
  spotifyProfile,
  spotifyPlaylists,
  onOpenPlaylist,
  onOpenSpotifyPlaylist,
  onCreatePlaylist,
  onOpenAccount,
}: DesktopSidebarProps) {
  return (
    <aside
      aria-label="Primary navigation"
      className="frosted-sidebar fixed inset-y-0 left-0 z-30 hidden w-[232px] flex-col pb-[80px] lg:flex"
    >
      <div className="px-5 pt-7 pb-5">
        <button
          type="button"
          onClick={() => onSelectTab('listen-now')}
          className="text-left text-[24px] font-black tracking-tight text-white whitespace-nowrap"
        >
          Music
        </button>
      </div>

      <nav className="flex flex-col gap-1 px-3">
        {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
          const active = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => onSelectTab(id)}
              aria-current={active ? 'page' : undefined}
              className={`flex min-h-[40px] items-center gap-4 rounded-full px-3 text-[14px] font-bold whitespace-nowrap transition-colors duration-150 ${
                active
                  ? 'text-white'
                  : 'text-[#b3b3b3] hover:text-white'
              }`}
            >
              <Icon
                className={`h-[24px] w-[24px] shrink-0 ${
                  active ? 'text-white' : 'text-[#b3b3b3]'
                }`}
                strokeWidth={active ? 2.2 : 1.85}
                aria-hidden="true"
              />
              <span className="flex items-center gap-2">
                {label}
                {active ? (
                  <span aria-hidden="true" className="h-1 w-1 rounded-full bg-[#1ed760]" />
                ) : null}
              </span>
            </button>
          );
        })}
      </nav>

      <div className="mt-7 flex min-h-0 flex-1 flex-col border-t border-white/8 px-3 pt-5">
        <div className="mb-2 flex items-center justify-between px-3">
          <span className="text-[12px] font-semibold tracking-wide text-white/50">
            Playlists
          </span>
          <button
            type="button"
            onClick={onCreatePlaylist}
            aria-label="Create new playlist"
            className="flex h-7 w-7 items-center justify-center rounded-full text-white/60 transition-colors hover:bg-white/10 hover:text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        <div className="no-scrollbar flex-1 overflow-y-auto">
          {customPlaylists.length === 0 && spotifyPlaylists.length === 0 ? (
            <p className="px-3 py-2 text-[13px] text-white/45">
              No custom playlists yet.
            </p>
          ) : (
            <div className="flex flex-col gap-0.5">
              {customPlaylists.map((pl) => (
                <button
                  key={pl.id}
                  type="button"
                  onClick={() => onOpenPlaylist(pl.id)}
                  className="flex min-h-[36px] items-center rounded-[8px] px-3 text-left text-[14px] text-white/75 transition-colors hover:bg-white/8 hover:text-white"
                >
                  <span className="truncate">{pl.title}</span>
                </button>
              ))}
              {spotifyPlaylists.slice(0, 12).map((pl) => (
                <button
                  key={`sp-${pl.id}`}
                  type="button"
                  onClick={() => onOpenSpotifyPlaylist(pl)}
                  className="flex min-h-[36px] items-center rounded-[8px] px-3 text-left text-[14px] text-white/65 transition-colors hover:bg-white/8 hover:text-white"
                >
                  <span className="truncate">{pl.title}</span>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Bottom Account / Spotify Login button */}
      <div className="border-t border-white/10 p-3">
        <button
          type="button"
          onClick={onOpenAccount}
          className="flex min-h-[44px] w-full items-center gap-2.5 rounded-[10px] px-2.5 text-left transition-colors hover:bg-white/8"
        >
          {spotifyConnected && spotifyProfile?.imageUrl ? (
            <img
              src={spotifyProfile.imageUrl}
              alt={spotifyProfile.displayName}
              referrerPolicy="no-referrer"
              className="h-7 w-7 shrink-0 rounded-full object-cover"
            />
          ) : (
            <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-white/14 text-white/85">
              <User className="h-4 w-4" aria-hidden="true" />
            </span>
          )}
          <div className="min-w-0 flex-1">
            <p className="truncate text-[13px] font-semibold text-white">
              {spotifyConnected ? spotifyProfile?.displayName || 'Spotify' : 'Sign In'}
            </p>
            <p className="truncate text-[11px] text-white/50">
              {spotifyConnected ? 'Spotify Connected' : 'Connect Spotify'}
            </p>
          </div>
        </button>
      </div>
    </aside>
  );
}

interface MobileBottomTabsProps {
  activeTab: TabId;
  onSelectTab: (tab: TabId) => void;
}

export function MobileBottomTabs({
  activeTab,
  onSelectTab,
}: MobileBottomTabsProps) {
  return (
    <nav
      aria-label="Bottom tabs"
      className="frosted-bar pb-safe fixed inset-x-0 bottom-0 z-40 border-t border-white/10 lg:hidden"
    >
      <div className="grid h-[56px] grid-cols-5 items-center px-1">
        {NAV_ITEMS.map(({ id, shortLabel, icon: Icon }) => {
          const active = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => onSelectTab(id)}
              aria-current={active ? 'page' : undefined}
              className={`flex min-h-[44px] flex-col items-center justify-center gap-0.5 transition-colors duration-150 ${
                active ? 'text-white' : 'text-[#b3b3b3] hover:text-white'
              }`}
            >
              <Icon
                className="h-[22px] w-[22px]"
                strokeWidth={active ? 2.25 : 1.75}
                aria-hidden="true"
              />
              <span className="max-w-full truncate px-0.5 text-[10px] font-medium leading-tight tracking-tight">
                {shortLabel}
              </span>
              <span
                aria-hidden="true"
                className={`h-1 w-1 rounded-full bg-[#1ed760] transition-opacity ${active ? 'opacity-100' : 'opacity-0'}`}
              />
            </button>
          );
        })}
      </div>
    </nav>
  );
}
