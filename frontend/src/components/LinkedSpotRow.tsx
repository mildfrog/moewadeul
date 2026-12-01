import { Button } from './Button';
import { Icon } from './icons';

export function LinkedSpotRow({ label, disabled, onClear }: { label: string; disabled: boolean; onClear: () => void }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-2">
      <span className="inline-flex min-h-11 items-center gap-2 text-base text-ink">
        <Icon name="map" size={18} className="shrink-0 text-ink-muted" />
        {label}
      </span>
      <Button variant="ghost" aria-label={`${label} 연결 해제`} disabled={disabled} onClick={onClear}>
        연결 해제
      </Button>
    </div>
  );
}
