import { useEffect, useRef, useState } from 'react';

type State<T> =
  | { status: 'loading' }
  | { status: 'error'; error: string }
  | { status: 'ok'; data: T };

/**
 * Like useAsync, but re-fetches on an interval while `shouldPoll(data)` returns true.
 * Stops polling once the predicate turns false. Cleans up on unmount.
 */
export function usePolledAsync<T>(
  fn: () => Promise<T>,
  deps: ReadonlyArray<unknown>,
  shouldPoll: (data: T) => boolean,
  intervalMs = 4000,
): State<T> & { refresh: () => void } {
  const [state, setState] = useState<State<T>>({ status: 'loading' });
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const aliveRef = useRef(true);

  function clearTimer() {
    if (timerRef.current) {
      clearTimeout(timerRef.current);
      timerRef.current = null;
    }
  }

  async function runOnce() {
    try {
      const data = await fn();
      if (!aliveRef.current) return;
      setState({ status: 'ok', data });
      if (shouldPoll(data)) {
        timerRef.current = setTimeout(runOnce, intervalMs);
      }
    } catch (e) {
      if (!aliveRef.current) return;
      setState({ status: 'error', error: (e as Error).message });
    }
  }

  useEffect(() => {
    aliveRef.current = true;
    setState({ status: 'loading' });
    runOnce();
    return () => {
      aliveRef.current = false;
      clearTimer();
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  return { ...state, refresh: () => { clearTimer(); runOnce(); } };
}
