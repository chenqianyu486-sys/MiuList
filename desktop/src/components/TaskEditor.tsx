import { useEffect, useState, type FormEvent } from 'react';
import { CalendarClock, ListPlus, Star } from 'lucide-react';
import { parseDay, resolveToday, toDueInput } from '../core/format';
import { useAppStore } from '../core/store';
import { addTask, updateTask } from '../core/sync';
import { taskTypeOf, taskTypeOptions } from '../core/taskTypes';
import type { TaskDraft } from '../core/types';
import { Sheet } from './Sheet';
import { Button, cx } from './ui';

function addDaysToDay(day: string, days: number): string {
  const ms = parseDay(day);
  if (ms === null) return day;
  const d = new Date(ms + days * 86400000);
  const p = (n: number) => String(n).padStart(2, '0');
  return `${d.getUTCFullYear()}-${p(d.getUTCMonth() + 1)}-${p(d.getUTCDate())}`;
}

export function TaskEditor() {
  const open = useAppStore((s) => s.editorOpen);
  const task = useAppStore((s) => s.editingTask);
  const taskTypes = useAppStore((s) => s.snapshot.taskTypes);
  const courses = useAppStore((s) => s.snapshot.courses);
  const today = useAppStore((s) => resolveToday(s.snapshot));
  const close = useAppStore((s) => s.closeTaskEditor);
  const options = taskTypeOptions(taskTypes);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [typeName, setTypeName] = useState('');
  const [courseKey, setCourseKey] = useState('');
  const [due, setDue] = useState('');
  const [starred, setStarred] = useState(false);

  useEffect(() => {
    if (!open) return;
    if (task) {
      setTitle(task.title || '');
      setDescription(task.description || '');
      setTypeName(taskTypeOf(task, taskTypes).name || '');
      setCourseKey(task.courseKey || '');
      setDue(toDueInput(task));
      setStarred(task.priority === 'STAR');
    } else {
      setTitle('');
      setDescription('');
      setTypeName('');
      setCourseKey('');
      setDue('');
      setStarred(false);
    }
    // 只在打开 / 换一条待办时重置；同步回来的 taskTypes 不应覆盖正在编辑的草稿。
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, task?.syncUid]);

  const submitDraft = () => {
    if (!title.trim()) return;
    const draft: TaskDraft = {
      title,
      description,
      taskTypeName: typeName,
      courseKey,
      dueLocal: due,
      starred,
    };
    const result = task ? updateTask(task.syncUid, draft) : addTask(draft);
    if (result) close();
  };

  const submit = (event: FormEvent) => {
    event.preventDefault();
    submitDraft();
  };

  const setQuickDue = (kind: 'today' | 'tomorrow' | 'sunday' | 'clear') => {
    if (kind === 'clear') {
      setDue('');
      return;
    }
    if (kind === 'today') {
      setDue(`${today}T23:59`);
      return;
    }
    if (kind === 'tomorrow') {
      setDue(`${addDaysToDay(today, 1)}T23:59`);
      return;
    }
    const ms = parseDay(today);
    const dow = ms === null ? 0 : new Date(ms).getUTCDay(); // 0=周日
    const daysToSunday = dow === 0 ? 0 : 7 - dow;
    setDue(`${addDaysToDay(today, daysToSunday)}T23:59`);
  };

  return (
    <Sheet
      open={open}
      onClose={close}
      title={task ? '编辑待办' : '新建待办'}
      subtitle={
        task
          ? '修改会先保存在本机，连上手机后自动同步。'
          : '先写下来；连上手机后会自动同步过去。'
      }
    >
      <form className="editor-form" onSubmit={submit}>
        <label className="field">
          <span>标题</span>
          <input
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            placeholder="要做什么？"
            autoFocus
            required
            maxLength={120}
          />
        </label>

        <div className="editor-grid">
          <label className="field">
            <span>类别</span>
            <select value={typeName} onChange={(event) => setTypeName(event.target.value)}>
              <option value="">不分类</option>
              {options.map((option) => (
                <option key={option.name || option.label} value={option.name}>
                  {option.label}
                </option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>
              <CalendarClock size={13} /> 截止时间
            </span>
            <input
              type="datetime-local"
              value={due}
              onChange={(event) => setDue(event.target.value)}
            />
          </label>
        </div>

        <div className="quick-due-row" role="group" aria-label="快捷截止时间">
          <button type="button" className="quick-due-pill" onClick={() => setQuickDue('today')}>
            今天
          </button>
          <button type="button" className="quick-due-pill" onClick={() => setQuickDue('tomorrow')}>
            明天
          </button>
          <button type="button" className="quick-due-pill" onClick={() => setQuickDue('sunday')}>
            本周日
          </button>
          {due ? (
            <button type="button" className="quick-due-pill is-clear" onClick={() => setQuickDue('clear')}>
              清除
            </button>
          ) : null}
        </div>

        {courses.length > 0 ? (
          <label className="field">
            <span>关联课程</span>
            <select value={courseKey} onChange={(event) => setCourseKey(event.target.value)}>
              <option value="">不关联课程</option>
              {courses.map((course) => (
                <option key={course.key} value={course.key}>
                  {course.name}
                  {course.teacher ? `（${course.teacher}）` : ''}
                </option>
              ))}
            </select>
          </label>
        ) : null}

        <label className="field">
          <span>备注</span>
          <textarea
            value={description}
            onChange={(event) => setDescription(event.target.value)}
            onKeyDown={(event) => {
              if ((event.ctrlKey || event.metaKey) && event.key === 'Enter') {
                event.preventDefault();
                submitDraft();
              }
            }}
            placeholder="可选的补充说明（Ctrl/Cmd + Enter 保存）"
            rows={3}
          />
        </label>

        <button
          type="button"
          className={cx('star-toggle', starred && 'is-on')}
          aria-pressed={starred}
          onClick={() => setStarred((value) => !value)}
        >
          <Star size={17} fill={starred ? 'currentColor' : 'none'} />
          <span>{starred ? '已星标' : '加星标'}</span>
        </button>

        <p className="field-hint">
          截止时间可以不填；修改会在下次同步时更新手机上的同一条待办。
        </p>

        <div className="editor-actions">
          <Button variant="ghost" onClick={close}>
            取消
          </Button>
          <Button variant="primary" type="submit" icon={ListPlus} disabled={!title.trim()}>
            {task ? '保存修改' : '加入清单'}
          </Button>
        </div>
      </form>
    </Sheet>
  );
}
