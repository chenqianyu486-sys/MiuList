import { FileJson2, Palette } from 'lucide-react';
import { useClockTick } from '../core/clock';
import { formatMonthDay, resolveToday, weekdayLabel, weekdayOf } from '../core/format';
import { useAppStore } from '../core/store';
import { SyncPill } from './SyncPill';
import { IconButton } from './ui';

const PAGE_META = {
  today: { title: '总览', subtitle: '今天的课、待办与考试。' },
  week: { title: '课表', subtitle: '本学期的课，以及考试安排。' },
  tasks: { title: '清单', subtitle: '把要做的事收进一张清单。' },
} as const;

export function Topbar() {
  const nowMs = useClockTick();
  const view = useAppStore((s) => s.view);
  const snapshot = useAppStore((s) => s.snapshot);
  const today = resolveToday(snapshot, nowMs);
  const weekday = (snapshot.today === today && snapshot.weekday) ? snapshot.weekday : weekdayOf(today);
  const openSync = useAppStore((s) => s.openSync);
  const snapshotActive = useAppStore((s) => s.snapshotFile.active);
  const needsPermission = useAppStore((s) => s.snapshotFile.permission === 'prompt');
  const meta = PAGE_META[view];

  return (
    <header className="topbar">
      <div className="page-head">
        <h1 className="page-title">{meta.title}</h1>
        <p className="page-sub">
          {meta.subtitle}
          <span className="topbar-date">
            {formatMonthDay(today)}
            {weekday ? ` · ${weekdayLabel(weekday)}` : ''}
          </span>
        </p>
      </div>
      <div className="top-actions">
        <SyncPill />
        {snapshotActive ? (
          <IconButton
            icon={FileJson2}
            label={needsPermission ? '备份文件需要重新授权' : '备份文件'}
            onClick={() => openSync('snapshot')}
            className={needsPermission ? 'has-file needs-permission' : 'has-file'}
          />
        ) : null}
        <IconButton icon={Palette} label="外观" onClick={() => openSync('appearance')} />
      </div>
    </header>
  );
}
