import { useEffect, useState } from 'react';

/**
 * 轻量定时时钟：让页面常驻跨分钟 / 跨零点或从后台切回时自动刷新
 * 「正在上」徽标、问候语、日期与逾期状态。
 */
export function useClockTick(intervalMs = 30_000): number {
  const [nowMs, setNowMs] = useState(() => Date.now());

  useEffect(() => {
    const tick = () => setNowMs(Date.now());
    const timer = window.setInterval(tick, intervalMs);
    const onVisible = () => {
      if (document.visibilityState === 'visible') tick();
    };
    document.addEventListener('visibilitychange', onVisible);
    return () => {
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', onVisible);
    };
  }, [intervalMs]);

  return nowMs;
}
