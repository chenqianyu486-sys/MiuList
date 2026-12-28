import { useEffect, useRef } from 'react';
import { CalendarDays, ExternalLink, Info, RotateCcw } from 'lucide-react';
import { useShallow } from 'zustand/react/shallow';
import { CourseCard } from '../components/CourseCard';
import { ExamCard } from '../components/ExamCard';
import { Button, EmptyState, cx } from '../components/ui';
import { useClockTick } from '../core/clock';
import { examDay, resolveToday } from '../core/format';
import { useAppStore } from '../core/store';
import { syncConfigPull } from '../core/sync';
import { renderWeekGrid } from '../core/timetable';
import type { Course, Exam, TimetableExam } from '../core/types';

type WeekTab = 'week' | 'courses' | 'exams';

export function TimetableView() {
  const nowMs = useClockTick();
  const state = useAppStore(
    useShallow((s) => ({
      snapshot: s.snapshot,
      selectedWeek: s.selectedWeek,
      weekTab: s.weekTab,
      phoneReachable: s.phoneReachable,
      secret: s.secret,
      deviceId: s.deviceId,
      syncing: s.syncing,
      setSelectedWeek: s.setSelectedWeek,
      setWeekTab: s.setWeekTab,
      openSync: s.openSync,
      openDetail: s.openDetail,
    })),
  );
  const canPullConfig = Boolean(state.secret && state.deviceId && state.phoneReachable);
  const snapshot = state.snapshot;
  const timetable = snapshot.timetable || null;
  const offset = snapshot.utcOffsetMinutes ?? 480;
  const today = resolveToday(snapshot, nowMs);
  const week = state.selectedWeek || timetable?.currentWeek || 1;
  const tab = state.weekTab;
  const hostRef = useRef<HTMLDivElement | null>(null);
  const setSelectedWeek = state.setSelectedWeek;
  const setWeekTab = state.setWeekTab;
  const openSync = state.openSync;
  const openDetail = state.openDetail;

  useEffect(() => {
    const host = hostRef.current;
    if (!host || tab !== 'week' || !timetable) return;
    const prevPicker = host.querySelector<HTMLElement>('.week-picker');
    const wasPickerOpen = Boolean(prevPicker && !prevPicker.hidden);
    renderWeekGrid(host, {
      timetable,
      courses: snapshot.courses || [],
      tasks: snapshot.tasks || [],
      today,
      week,
      onSelectWeek: (next: number) => setSelectedWeek(next),
      onOpenCourse: (course: unknown) => openDetail({ kind: 'course', course: course as Course }),
      onOpenExam: (exam: unknown) => {
        const item = exam as TimetableExam;
        const candidates = (snapshot.exams || []).filter(
          (candidate: Exam) => candidate.courseName === item.courseName,
        );
        const known =
          candidates.find(
            (c: Exam) =>
              (item.kind ? c.kind === item.kind : true) &&
              (item.startMinute !== undefined && c.startMinute !== undefined
                ? c.startMinute === item.startMinute
                : true) &&
              (item.classroom ? c.classroom === item.classroom : true),
          ) ||
          candidates.find((c: Exam) => item.kind && c.kind === item.kind) ||
          candidates[0];
        openDetail({
          kind: 'exam',
          exam: known || {
            courseName: item.courseName,
            classroom: item.classroom,
            seat: item.seat,
            colorHex: item.colorHex,
            whenText: `第 ${item.startPeriod}-${item.endPeriod} 节`,
          },
        });
      },
    });
    if (wasPickerOpen) {
      const nextPicker = host.querySelector<HTMLElement>('.week-picker');
      if (nextPicker) nextPicker.hidden = false;
    }
  }, [
    timetable,
    snapshot.courses,
    snapshot.tasks,
    snapshot.exams,
    today,
    week,
    tab,
    setSelectedWeek,
    openDetail,
  ]);

  useEffect(() => {
    if (tab !== 'week') return;
    const onDocClick = (event: MouseEvent) => {
      const host = hostRef.current;
      if (!host) return;
      const target = event.target as HTMLElement | null;
      if (!target) return;
      if (target.closest('.week-title')) return;
      const picker = host.querySelector<HTMLElement>('.week-picker');
      if (picker && !picker.hidden && !picker.contains(target)) picker.hidden = true;
    };
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key !== 'Escape') return;
      const picker = hostRef.current?.querySelector<HTMLElement>('.week-picker');
      if (picker && !picker.hidden) {
        event.stopPropagation();
        picker.hidden = true;
      }
    };
    document.addEventListener('click', onDocClick);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('click', onDocClick);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [tab]);

  const courses = snapshot.courses || [];
  const exams = [...(snapshot.exams || [])].sort((a, b) =>
    examDay(a, offset) < examDay(b, offset) ? -1 : 1,
  );
  return (
    <div className="timetable-view">
      <div className="week-tabs-row">
        <div className="segmented segmented--glass" role="tablist" aria-label="课表视图">
          {(
            [
              ['week', '周视图', 0],
              ['courses', '课程', courses.length],
              ['exams', '考试', exams.length],
            ] as const
          ).map(([id, label, count]) => (
            <button
              key={id}
              type="button"
              role="tab"
              aria-selected={tab === id}
              className={cx('segment', tab === id && 'is-active')}
              onClick={() => setWeekTab(id as WeekTab)}
            >
              {label}
              {count ? <span className="segment-count">{count}</span> : null}
            </button>
          ))}
        </div>
        <div className="week-legend">
          {tab === 'week' && timetable && timetable.currentWeek && week !== timetable.currentWeek ? (
            <button
              type="button"
              className="week-today-btn"
              onClick={() => setSelectedWeek(timetable.currentWeek)}
            >
              <RotateCcw size={12} /> 回到本周
            </button>
          ) : null}
          <span>
            <i className="legend-swatch is-deep" />有未完成待办
          </span>
          <span>
            <i className="legend-swatch is-light" />已结清
          </span>
        </div>
      </div>

      {tab === 'week' ? (
        <section className="week-panel glass">
          {timetable ? (
            <div className="week-scroll">
              <div className="week-host week-grid" ref={hostRef} />
            </div>
          ) : (
            <EmptyState
              icon={CalendarDays}
              title="这台电脑还没有周课表"
              text={
                canPullConfig
                  ? '课表不会自动同步，点一下即可从手机搬入课表与考试。'
                  : '课表不会自动同步。到「同步 → 连接」里搬一份，或导入备份。'
              }
              action={
                canPullConfig ? (
                  <Button
                    variant="primary"
                    loading={state.syncing}
                    onClick={() => void syncConfigPull()}
                  >
                    从手机搬入课表
                  </Button>
                ) : (
                  <Button variant="primary" icon={ExternalLink} onClick={() => openSync('connection')}>
                    去搬课表
                  </Button>
                )
              }
            />
          )}
          {timetable ? (
            <p className="week-footnote">
              <Info size={13} /> 深浅两档表示这门课有没有未完成待办；点课程格可看详情。
            </p>
          ) : null}
        </section>
      ) : null}

      {tab === 'courses' ? (
        <section className="section">
          {courses.length ? (
            <div className="courses-grid">
              {courses.map((course) => (
                <CourseCard
                  key={course.key}
                  course={course}
                  onClick={(item) => openDetail({ kind: 'course', course: item })}
                />
              ))}
            </div>
          ) : (
            <EmptyState
              icon={CalendarDays}
              title="还没有课程"
              text="课表是独立的：到「同步 → 连接」里搬过来，或导入备份。"
            />
          )}
        </section>
      ) : null}

      {tab === 'exams' ? (
        <section className="section">
          {exams.length ? (
            <div className="exams-list">
              {exams.map((exam, index) => (
                <ExamCard
                  key={exam.id || `${exam.courseName}-${index}`}
                  exam={exam}
                  today={today}
                  onClick={(item) => openDetail({ kind: 'exam', exam: item })}
                />
              ))}
            </div>
          ) : (
            <EmptyState
              icon={CalendarDays}
              title="还没有考试安排"
              text="考试随课表一起搬过来：先在这台电脑上有一份，再点「用手机的课表和考试」。"
            />
          )}
        </section>
      ) : null}
    </div>
  );
}
