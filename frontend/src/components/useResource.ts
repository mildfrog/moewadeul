import { useCallback, useEffect, useRef, useState } from 'react';

export type Resource<T> = { status: 'loading' } | { status: 'ready'; data: T } | { status: 'error'; error: unknown };

export type ResourceKey = readonly (string | number | boolean | null)[];

export interface ResourceHandle<T> {
  state: Resource<T>;
  // 처음부터 다시 불러온다. 응답이 올 때까지 loading으로 돌아간다.
  reload: () => void;
  // 지금 화면을 그대로 두고 다시 불러온다. 응답이 오면 바뀐다.
  refresh: () => void;
  // 읽어 온 데이터를 서버 호출 없이 고친다. ready가 아니면 아무것도 하지 않는다.
  update: (change: (data: T) => T) => void;
}

type Settled<T> = { key: string; value: Exclude<Resource<T>, { status: 'loading' }> };

const LOADING: Resource<never> = { status: 'loading' };

// load는 key를 두 번째 인자로 받는다. key가 null이면 요청하지 않고 loading으로 둔다. key나 reload가 바뀌면 진행 중인 요청을 abort하고 늦게 온 응답은 버린다.
export function useResource<const K extends ResourceKey, T>(
  key: K | null,
  load: (signal: AbortSignal, key: K) => Promise<T>,
): ResourceHandle<T> {
  const keyText = key === null ? null : JSON.stringify(key);
  const [settled, setSettled] = useState<Settled<T> | null>(null);
  const [attempt, setAttempt] = useState(0);
  const [seenKey, setSeenKey] = useState(keyText);
  const loadRef = useRef(load);
  useEffect(() => {
    loadRef.current = load;
  });

  // key가 바뀌면 이전 key의 응답을 버린다. 되돌아와도 새로 불러온다.
  if (seenKey !== keyText) {
    setSeenKey(keyText);
    setSettled(null);
  }

  useEffect(() => {
    if (keyText === null) return;
    const controller = new AbortController();
    loadRef.current(controller.signal, JSON.parse(keyText) as K).then(
      (data) => {
        if (!controller.signal.aborted) setSettled({ key: keyText, value: { status: 'ready', data } });
      },
      (error: unknown) => {
        if (!controller.signal.aborted) setSettled({ key: keyText, value: { status: 'error', error } });
      },
    );
    return () => controller.abort();
  }, [keyText, attempt]);

  const reload = useCallback(() => {
    setSettled(null);
    setAttempt((value) => value + 1);
  }, []);
  const refresh = useCallback(() => setAttempt((value) => value + 1), []);
  const update = useCallback(
    (change: (data: T) => T) => {
      setSettled((previous) =>
        previous !== null && previous.key === keyText && previous.value.status === 'ready'
          ? { key: previous.key, value: { status: 'ready', data: change(previous.value.data) } }
          : previous,
      );
    },
    [keyText],
  );

  const current = seenKey === keyText && settled !== null && settled.key === keyText ? settled : null;
  return { state: current?.value ?? LOADING, reload, refresh, update };
}
