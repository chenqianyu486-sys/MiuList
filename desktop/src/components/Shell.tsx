import { useEffect } from 'react';
import { useAppStore } from '../core/store';
import { TasksView } from '../views/TasksView';
import { Overview } from '../views/Overview';
import { TimetableView } from '../views/TimetableView';
import { MobileNav } from './MobileNav';
import { Sidebar } from './Sidebar';
import { Topbar } from './Topbar';

export function Shell() {
  const view = useAppStore((s) => s.view);
  const pinned = useAppStore((s) => s.sidebarPinned);

  useEffect(() => {
    const reduce =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    window.scrollTo({ top: 0, behavior: reduce ? 'auto' : 'smooth' });
  }, [view]);

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey) return;
      const target = event.target as HTMLElement | null;
      const tag = target?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || target?.isContentEditable) {
        return;
      }
      const s = useAppStore.getState();
      if (s.syncOpen || s.editorOpen || s.detail) return;

      const key = event.key;
      if (key === 'n' || key === 'N') {
        event.preventDefault();
        s.openTaskEditor();
      } else if (key === '1') {
        event.preventDefault();
        s.setView('today');
      } else if (key === '2') {
        event.preventDefault();
        s.setView('week');
      } else if (key === '3') {
        event.preventDefault();
        s.setView('tasks');
      } else if (key === '/') {
        event.preventDefault();
        s.setView('tasks');
        window.setTimeout(() => window.dispatchEvent(new CustomEvent('miulist:focus-search')), 20);
      } else if (s.view === 'week' && s.weekTab === 'week' && s.snapshot.timetable) {
        const tt = s.snapshot.timetable;
        const current = s.selectedWeek || tt.currentWeek || 1;
        if (key === 'ArrowLeft' && current > 1) {
          event.preventDefault();
          s.setSelectedWeek(current - 1);
        } else if (key === 'ArrowRight' && current < (tt.totalWeeks || 1)) {
          event.preventDefault();
          s.setSelectedWeek(current + 1);
        } else if ((key === 't' || key === 'T') && tt.currentWeek) {
          event.preventDefault();
          s.setSelectedWeek(tt.currentWeek);
        }
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  return (
    <div className={`shell${pinned ? ' is-pinned' : ''}`}>
      <Sidebar />
      <main className="main">
        <Topbar />
        <div className="view" key={view}>
          {view === 'today' ? <Overview /> : view === 'week' ? <TimetableView /> : <TasksView />}
        </div>
      </main>
      <MobileNav />
    </div>
  );
}
