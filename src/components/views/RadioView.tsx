import { Play } from 'lucide-react';
import { RADIO_STATIONS } from '../../data/catalog';
import type { CollectionTarget } from '../../types/music';
import { Artwork } from '../Artwork';

interface RadioViewProps {
  onOpenCollection: (target: CollectionTarget) => void;
  onPlayQueue: (trackIds: string[], startIndex?: number) => void;
}

export function RadioView({ onOpenCollection, onPlayQueue }: RadioViewProps) {
  return (
    <div className="view-enter mx-auto max-w-[1220px] px-5 pt-6 pb-8 lg:px-9 lg:pt-8">
      <header className="mb-6 flex items-end justify-between border-b border-white/10 pb-3">
        <h1 className="text-[34px] font-bold tracking-tight leading-none text-white sm:text-[38px]">
          Radio
        </h1>
      </header>

      <section className="mb-10" aria-labelledby="radio-stations-heading">
        <h2
          id="radio-stations-heading"
          className="mb-4 text-[22px] font-bold tracking-tight text-white"
        >
          Live & Hosted Stations
        </h2>

        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {RADIO_STATIONS.map((station) => (
            <article key={station.id} className="flex flex-col">
              <div className="relative overflow-hidden rounded-[14px]">
                <button
                  type="button"
                  onClick={() => onOpenCollection({ kind: 'radio', id: station.id })}
                  className="block w-full text-left"
                  aria-label={`Open ${station.title}`}
                >
                  <Artwork
                    artwork={station.artwork}
                    className="aspect-square w-full"
                    roundedClass="rounded-[14px]"
                  />
                </button>
                <button
                  type="button"
                  onClick={() => onPlayQueue(station.trackIds, 0)}
                  aria-label={`Play ${station.title}`}
                  className="absolute right-3 bottom-3 flex h-11 w-11 items-center justify-center rounded-full bg-white text-black shadow-lg transition-transform hover:scale-105 active:scale-95"
                >
                  <Play className="h-4 w-4 translate-x-[1px] fill-current" aria-hidden="true" />
                </button>
              </div>
              <div className="mt-2.5">
                <p className="text-[12px] font-semibold text-[#1ed760]">
                  {station.schedule}
                </p>
                <h3 className="mt-0.5 truncate text-[17px] font-bold text-white">
                  {station.title}
                </h3>
                <p className="truncate text-[13px] text-white/60">{station.host}</p>
                <p className="mt-1 line-clamp-2 text-[13px] leading-snug text-white/45">
                  {station.tagline}
                </p>
              </div>
            </article>
          ))}
        </div>
      </section>

      <section aria-labelledby="radio-schedule-heading">
        <h2
          id="radio-schedule-heading"
          className="mb-3 text-[22px] font-bold tracking-tight text-white"
        >
          Daily Broadcast Schedule
        </h2>
        <div className="border-t border-white/10">
          {RADIO_STATIONS.map((station) => (
            <button
              key={`sched-${station.id}`}
              type="button"
              onClick={() => onPlayQueue(station.trackIds, 0)}
              className="flex min-h-[68px] w-full items-center justify-between gap-4 border-b border-white/10 py-3 text-left transition-colors hover:bg-white/5"
            >
              <div className="min-w-0 flex-1">
                <p className="truncate text-[16px] font-semibold text-white">
                  {station.title}
                </p>
                <p className="truncate text-[13px] text-white/60">
                  {station.host} · {station.schedule}
                </p>
              </div>
              <span className="shrink-0 text-[13px] font-semibold text-[#1ed760] whitespace-nowrap">
                Listen
              </span>
            </button>
          ))}
        </div>
      </section>
    </div>
  );
}
