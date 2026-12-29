import { Check, Download } from 'lucide-react';

interface DownloadButtonProps {
  title: string;
  downloaded: boolean;
  progress?: number;
  onDownload: () => void;
  onRemove?: () => void;
  size?: 'sm' | 'md';
}

export function DownloadButton({
  title,
  downloaded,
  progress,
  onDownload,
  onRemove,
  size = 'sm',
}: DownloadButtonProps) {
  const downloading = typeof progress === 'number' && progress > 0 && progress < 100;
  const dim = size === 'md' ? 'h-11 w-11' : 'h-10 w-10';
  const iconSize = size === 'md' ? 'h-5 w-5' : 'h-[18px] w-[18px]';

  if (downloading) {
    return (
      <span
        role="progressbar"
        aria-valuenow={progress}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label={`Downloading ${title}: ${progress}%`}
        className={`flex ${dim} shrink-0 items-center justify-center rounded-full bg-white/12 text-[11px] font-bold text-[#FA2D48] tabular-nums`}
      >
        {progress}%
      </span>
    );
  }

  return (
    <button
      type="button"
      onClick={(e) => {
        e.stopPropagation();
        if (downloaded && onRemove) {
          onRemove();
        } else if (!downloaded) {
          onDownload();
        }
      }}
      aria-label={
        downloaded
          ? `Remove offline download for ${title}`
          : `Download ${title} for offline playback`
      }
      title={downloaded ? 'Downloaded for offline playback' : 'Download offline'}
      className={`flex ${dim} shrink-0 items-center justify-center rounded-full transition-colors active:scale-90 ${
        downloaded
          ? 'bg-[#FA2D48]/18 text-[#FF4F6B] hover:bg-[#FA2D48]/28'
          : 'text-white/60 hover:bg-white/12 hover:text-white'
      }`}
    >
      {downloaded ? (
        <Check className={iconSize} aria-hidden="true" />
      ) : (
        <Download className={iconSize} aria-hidden="true" />
      )}
    </button>
  );
}
