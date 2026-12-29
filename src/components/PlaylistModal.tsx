import { useEffect, useState } from 'react';
import { Check, Plus, X } from 'lucide-react';
import { getTrackById } from '../data/catalog';
import type { EditorialPlaylist } from '../types/music';

interface PlaylistModalProps {
  open: boolean;
  trackIdToAdd: string | null;
  customPlaylists: EditorialPlaylist[];
  onClose: () => void;
  onCreatePlaylist: (
    name: string,
    description: string,
    initialTrackIds: string[]
  ) => { error?: string; id?: string };
  onAddTrackToPlaylist: (playlistId: string, trackId: string) => void;
}

export function PlaylistModal({
  open,
  trackIdToAdd,
  customPlaylists,
  onClose,
  onCreatePlaylist,
  onAddTrackToPlaylist,
}: PlaylistModalProps) {
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [showCreateForm, setShowCreateForm] = useState(!trackIdToAdd);

  useEffect(() => {
    if (open) {
      setError(null);
      setName('');
      setDescription('');
      setShowCreateForm(!trackIdToAdd || customPlaylists.length === 0);
    }
  }, [open, trackIdToAdd, customPlaylists.length]);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  if (!open) return null;

  const track = trackIdToAdd ? getTrackById(trackIdToAdd) : null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const res = onCreatePlaylist(
      name,
      description,
      trackIdToAdd ? [trackIdToAdd] : []
    );
    if (res.error) {
      setError(res.error);
      return;
    }
    setError(null);
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-[60] flex items-end justify-center bg-black/70 p-4 backdrop-blur-sm sm:items-center"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={track ? `Add ${track.title} to playlist` : 'New Playlist'}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-[420px] rounded-[20px] border border-white/12 bg-[#1a1a1a] p-5 shadow-2xl"
      >
        <div className="mb-4 flex items-center justify-between">
          <div>
            <h2 className="text-[19px] font-bold text-white">
              {track && !showCreateForm ? 'Add to Playlist' : 'New Playlist'}
            </h2>
            {track && (
              <p className="mt-0.5 text-[13px] text-white/60">
                {track.title} · {track.artist}
              </p>
            )}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="flex h-9 w-9 items-center justify-center rounded-full bg-white/10 text-white/80 hover:bg-white/20 hover:text-white"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        {track && !showCreateForm && (
          <div className="mb-4">
            <button
              type="button"
              onClick={() => setShowCreateForm(true)}
              className="mb-2 flex min-h-[46px] w-full items-center gap-3 rounded-[12px] bg-white/8 px-3.5 text-left text-[15px] font-medium text-[#1ed760] transition-colors hover:bg-white/14"
            >
              <Plus className="h-5 w-5" aria-hidden="true" />
              <span>Create New Playlist</span>
            </button>

            <div className="max-h-[240px] space-y-1 overflow-y-auto">
              {customPlaylists.map((pl) => {
                const alreadyIn = pl.trackIds.includes(track.id);
                return (
                  <button
                    key={pl.id}
                    type="button"
                    onClick={() => {
                      if (!alreadyIn) onAddTrackToPlaylist(pl.id, track.id);
                      onClose();
                    }}
                    className="flex min-h-[48px] w-full items-center justify-between rounded-[12px] px-3.5 text-left transition-colors hover:bg-white/8"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-[15px] font-medium text-white">{pl.title}</p>
                      <p className="text-[12px] text-white/50">
                        {pl.trackIds.length} {pl.trackIds.length === 1 ? 'song' : 'songs'}
                      </p>
                    </div>
                    {alreadyIn ? (
                      <Check className="h-4 w-4 shrink-0 text-[#1ed760]" aria-hidden="true" />
                    ) : (
                      <Plus className="h-4 w-4 shrink-0 text-white/50" aria-hidden="true" />
                    )}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {showCreateForm && (
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label
                htmlFor="playlist-name-input"
                className="mb-1.5 block text-[13px] font-medium text-white/75"
              >
                Playlist Name
              </label>
              <input
                id="playlist-name-input"
                type="text"
                autoFocus
                value={name}
                onChange={(e) => {
                  setName(e.target.value);
                  if (error) setError(null);
                }}
                placeholder="e.g. Weekend Roadtrip"
                className="w-full rounded-[12px] border border-white/12 bg-black/50 px-3.5 py-2.5 text-[15px] text-white placeholder:text-white/35 focus:border-[#1ed760] focus:outline-none"
              />
              {error && (
                <p role="alert" className="mt-1.5 text-[13px] text-[#FF5E78]">
                  {error}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="playlist-desc-input"
                className="mb-1.5 block text-[13px] font-medium text-white/75"
              >
                Description (optional)
              </label>
              <input
                id="playlist-desc-input"
                type="text"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Add a short note"
                className="w-full rounded-[12px] border border-white/12 bg-black/50 px-3.5 py-2.5 text-[15px] text-white placeholder:text-white/35 focus:border-[#1ed760] focus:outline-none"
              />
            </div>

            <div className="flex items-center justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={onClose}
                className="min-h-[42px] rounded-[10px] px-4 text-[14px] font-medium text-white/75 hover:bg-white/10 hover:text-white"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="min-h-[42px] rounded-[10px] bg-[#1ed760] px-5 text-[14px] font-semibold text-white transition-colors hover:bg-[#1fdf64]"
              >
                Create Playlist
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
