import { act } from 'react';
import { createRoot } from 'react-dom/client';
import type { Root } from 'react-dom/client';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { useResource } from './useResource';
import type { ResourceHandle, ResourceKey } from './useResource';

Object.assign(globalThis, { IS_REACT_ACT_ENVIRONMENT: true });

type Request = {
  id: string;
  signal: AbortSignal;
  resolve: (value: string) => void;
  reject: (reason: unknown) => void;
};

describe('useResource', () => {
  let container: HTMLDivElement;
  let root: Root;
  let latest: ResourceHandle<string>;
  let requests: Request[];

  function Probe({ id, enabled = true }: { id: string; enabled?: boolean }) {
    const key: ResourceKey | null = enabled ? [id] : null;
    latest = useResource(key, (signal) => {
      return new Promise<string>((resolve, reject) => {
        requests.push({ id, signal, resolve, reject });
      });
    });
    return null;
  }

  const render = (id: string, enabled = true) => act(async () => root.render(<Probe id={id} enabled={enabled} />));
  const lastRequest = (): Request => {
    const request = requests[requests.length - 1];
    if (!request) throw new Error('요청이 없어요');
    return request;
  };

  beforeEach(() => {
    container = document.createElement('div');
    root = createRoot(container);
    requests = [];
  });

  afterEach(() => act(() => root.unmount()));

  it('응답이 오기 전에는 loading이고 응답이 오면 ready가 된다', async () => {
    await render('A');
    expect(latest.state).toEqual({ status: 'loading' });

    await act(async () => lastRequest().resolve('가'));

    expect(latest.state).toEqual({ status: 'ready', data: '가' });
  });

  it('요청이 실패하면 error 상태에 원인을 담는다', async () => {
    await render('A');
    const cause = new Error('네트워크 오류');

    await act(async () => lastRequest().reject(cause));

    expect(latest.state).toEqual({ status: 'error', error: cause });
  });

  it('언마운트하면 진행 중인 요청을 abort한다', async () => {
    await render('A');
    const { signal } = lastRequest();

    await act(async () => root.unmount());

    expect(signal.aborted).toBe(true);
    root = createRoot(container);
  });

  it('key가 바뀌면 이전 요청을 abort하고 늦게 온 이전 응답은 무시한다', async () => {
    await render('A');
    const first = lastRequest();
    await render('B');
    const second = lastRequest();

    expect(first.signal.aborted).toBe(true);
    expect(latest.state).toEqual({ status: 'loading' });

    await act(async () => first.resolve('A의 응답'));
    expect(latest.state).toEqual({ status: 'loading' });

    await act(async () => second.resolve('B의 응답'));
    expect(latest.state).toEqual({ status: 'ready', data: 'B의 응답' });
  });

  it('key가 바뀌면 이전 key의 데이터는 보이지 않는다', async () => {
    await render('A');
    await act(async () => lastRequest().resolve('A의 응답'));

    await render('B');

    expect(latest.state).toEqual({ status: 'loading' });
  });

  it('key가 null이면 요청하지 않는다', async () => {
    await render('A', false);

    expect(requests).toHaveLength(0);
    expect(latest.state).toEqual({ status: 'loading' });

    await render('A', true);
    expect(requests).toHaveLength(1);
  });

  it('reload는 loading으로 돌아가 다시 불러오고 진행 중이던 이전 요청의 응답은 무시한다', async () => {
    await render('A');
    const first = lastRequest();

    await act(async () => latest.reload());
    expect(first.signal.aborted).toBe(true);
    expect(requests).toHaveLength(2);

    await act(async () => first.resolve('늦게 온 처음'));
    expect(latest.state).toEqual({ status: 'loading' });

    await act(async () => lastRequest().resolve('다시'));
    expect(latest.state).toEqual({ status: 'ready', data: '다시' });
  });

  it('ready에서 reload하면 응답이 올 때까지 loading이고 그동안 update는 아무것도 하지 않는다', async () => {
    await render('A');
    await act(async () => lastRequest().resolve('처음'));

    await act(async () => latest.reload());
    await act(async () => latest.update((data) => `${data}!`));
    expect(latest.state).toEqual({ status: 'loading' });

    await act(async () => lastRequest().resolve('다시'));
    expect(latest.state).toEqual({ status: 'ready', data: '다시' });
  });

  it('key가 A에서 B로 갔다가 응답 전에 A로 돌아오면 이전 A의 데이터를 보이지 않고 새로 불러온다', async () => {
    await render('A');
    await act(async () => lastRequest().resolve('A의 옛 응답'));
    await render('B');
    await render('A');

    expect(latest.state).toEqual({ status: 'loading' });
    expect(requests).toHaveLength(3);

    await act(async () => lastRequest().resolve('A의 새 응답'));
    expect(latest.state).toEqual({ status: 'ready', data: 'A의 새 응답' });
  });

  it('key가 null이었다가 돌아오면 이전 데이터를 보이지 않고 새로 불러온다', async () => {
    await render('A');
    await act(async () => lastRequest().resolve('옛 응답'));
    await render('A', false);
    await render('A', true);

    expect(latest.state).toEqual({ status: 'loading' });
    expect(requests).toHaveLength(2);
  });

  it('refresh는 응답이 올 때까지 지금 데이터를 그대로 둔다', async () => {
    await render('A');
    await act(async () => lastRequest().resolve('처음'));

    await act(async () => latest.refresh());
    expect(latest.state).toEqual({ status: 'ready', data: '처음' });
    expect(requests).toHaveLength(2);

    await act(async () => lastRequest().resolve('새로'));
    expect(latest.state).toEqual({ status: 'ready', data: '새로' });
  });

  it('update는 ready인 데이터만 고친다', async () => {
    await render('A');
    await act(async () => latest.update((data) => `${data}!`));
    expect(latest.state).toEqual({ status: 'loading' });

    await act(async () => lastRequest().resolve('가'));
    await act(async () => latest.update((data) => `${data}!`));

    expect(latest.state).toEqual({ status: 'ready', data: '가!' });
  });
});
