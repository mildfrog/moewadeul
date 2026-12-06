import { act } from 'react';
import { createRoot } from 'react-dom/client';
import type { Root } from 'react-dom/client';
import type { ChangeEvent } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type { ImageUpload } from '../api/types';
import { putImage } from '../api/uploads';
import { createThumbnail } from './createThumbnail';
import { reencodeImage } from './reencodeImage';
import { useImageUploads } from './useImageUploads';
import type { ImageUploads } from './useImageUploads';

vi.mock('../api/uploads', () => ({ putImage: vi.fn() }));
vi.mock('./reencodeImage', () => ({ reencodeImage: vi.fn() }));
vi.mock('./createThumbnail', () => ({ createThumbnail: vi.fn() }));

Object.assign(globalThis, { IS_REACT_ACT_ENVIRONMENT: true });

type Pending = { resolve: (upload: ImageUpload) => void; reject: (error: Error) => void };

describe('useImageUploads', () => {
  let container: HTMLDivElement;
  let root: Root;
  let uploads: ImageUploads;
  let requests: Pending[];
  let putCalls: number;
  let withThumbnail = false;

  const requestUpload = vi.fn(
    () =>
      new Promise<ImageUpload>((resolve, reject) => {
        requests.push({ resolve, reject });
      }),
  );

  const confirmUpload = vi.fn<(imageId: number) => Promise<void>>();

  function Probe() {
    uploads = useImageUploads({ max: 10, requestUpload, confirmUpload, thumbnail: withThumbnail });
    return null;
  }

  function photos(count: number) {
    return Array.from({ length: count }, (_, i) => new File(['x'], `p${i}.jpg`, { type: 'image/jpeg' }));
  }

  async function choose(files: File[]) {
    await act(async () => {
      uploads.handleFiles({ target: { files, value: '' } } as unknown as ChangeEvent<HTMLInputElement>);
    });
  }

  async function finish(index: number) {
    await act(async () => {
      requests[index]!.resolve({ imageId: index + 1 } as ImageUpload);
    });
  }

  beforeEach(() => {
    requests = [];
    putCalls = 0;
    withThumbnail = false;
    requestUpload.mockClear();
    confirmUpload.mockReset();
    confirmUpload.mockResolvedValue(undefined);
    vi.mocked(putImage).mockClear();
    vi.mocked(putImage).mockImplementation(async () => {
      putCalls += 1;
    });
    vi.mocked(createThumbnail).mockReset();
    vi.mocked(reencodeImage).mockReset();
    vi.mocked(reencodeImage).mockImplementation(async (file) => new Blob(['reencoded'], { type: file.type }));
    container = document.createElement('div');
    document.body.appendChild(container);
    root = createRoot(container);
    act(() => root.render(<Probe />));
  });

  afterEach(() => {
    act(() => root.unmount());
    container.remove();
  });

  it('사진을 여러 장 고르면 3장만 업로드 URL을 받고, 한 장이 끝나야 다음 장이 받는다', async () => {
    await choose(photos(5));
    expect(requestUpload).toHaveBeenCalledTimes(3);

    await finish(0);
    expect(requestUpload).toHaveBeenCalledTimes(4);
    expect(putCalls).toBe(1);

    await finish(1);
    expect(requestUpload).toHaveBeenCalledTimes(5);
  });

  it('저장소에 올린 뒤 업로드 완료를 알려야 사진이 끝난 것으로 치고, 알리기 전에는 올리는 중이다', async () => {
    let finishConfirm: () => void = () => {};
    confirmUpload.mockImplementation(() => new Promise<void>((resolve) => (finishConfirm = resolve)));

    await choose(photos(1));
    await finish(0);

    expect(putCalls).toBe(1);
    expect(confirmUpload).toHaveBeenCalledWith(1);
    expect(uploads.images[0]!.status).toBe('uploading');

    await act(async () => finishConfirm());

    expect(uploads.images[0]!.status).toBe('done');
    expect(uploads.imageIds).toEqual([1]);
  });

  it('업로드 완료를 알리지 못하면 실패로 두고 다시 시도하면 처음부터 다시 올린다', async () => {
    confirmUpload.mockRejectedValueOnce(new Error('network'));

    await choose(photos(1));
    await finish(0);

    expect(uploads.images[0]!.status).toBe('failed');
    expect(uploads.imageIds).toEqual([]);

    await act(async () => uploads.retry(uploads.images[0]!));
    await finish(1);

    expect(requestUpload).toHaveBeenCalledTimes(2);
    expect(uploads.images[0]!.status).toBe('done');
  });

  it('올리기에 실패한 사진도 자리를 비워 다음 사진이 이어서 올라간다', async () => {
    await choose(photos(4));
    expect(requestUpload).toHaveBeenCalledTimes(3);

    await act(async () => {
      requests[0]!.reject(new Error('network'));
    });

    expect(requestUpload).toHaveBeenCalledTimes(4);
    expect(uploads.images.map((image) => image.status)).toEqual(['failed', 'uploading', 'uploading', 'uploading']);
  });

  it('기다리는 중에 뺀 사진은 업로드 URL을 받지 않는다', async () => {
    await choose(photos(4));
    const queued = uploads.images[3]!;

    await act(async () => {
      uploads.remove(queued.key);
    });
    await finish(0);

    expect(requestUpload).toHaveBeenCalledTimes(3);
  });

  it('저장소에는 원본 대신 다시 만든 사진을 올리고, 업로드 URL도 다시 만든 사진의 형식과 크기로 받는다', async () => {
    const original = new File(['original-with-exif'], 'p.webp', { type: 'image/webp' });
    const reencoded = new Blob(['jpeg-without-exif-longer'], { type: 'image/jpeg' });
    vi.mocked(reencodeImage).mockResolvedValue(reencoded);

    await choose([original]);
    await finish(0);

    expect(reencodeImage).toHaveBeenCalledWith(original, 5 * 1024 * 1024);
    expect(requestUpload).toHaveBeenCalledWith({ contentType: 'image/jpeg', sizeBytes: reencoded.size });
    expect(putImage).toHaveBeenCalledTimes(1);
    expect(vi.mocked(putImage).mock.calls[0]![1]).toBe(reencoded);
    expect(uploads.images[0]!.status).toBe('done');
  });

  it('사진을 다시 만들지 못하면 원본을 올리지 않고 실패로 둔다', async () => {
    vi.mocked(reencodeImage).mockResolvedValue(null);

    await choose(photos(1));

    expect(requestUpload).not.toHaveBeenCalled();
    expect(putImage).not.toHaveBeenCalled();
    expect(uploads.images[0]!.status).toBe('failed');
    expect(uploads.images[0]!.error).toBe('이 사진은 올릴 수 없어요. 삭제한 뒤 다른 사진을 선택해 주세요.');
    expect(uploads.failed).toBe(true);
  });

  describe('썸네일', () => {
    const thumbnailTarget = {
      uploadUrl: 'https://upload.test/thumb',
      method: 'PUT' as const,
      headers: {},
      expiresAt: '2026-11-08T00:00:00Z',
    };

    function renderWithThumbnail() {
      withThumbnail = true;
      act(() => root.render(<Probe />));
    }

    it('썸네일을 켜면 업로드 URL을 받을 때 썸네일 크기도 보내고, 썸네일을 먼저 올린 뒤 원본을 올린다', async () => {
      const thumbnail = new Blob(['small'], { type: 'image/jpeg' });
      vi.mocked(createThumbnail).mockResolvedValue(thumbnail);
      renderWithThumbnail();

      await choose(photos(1));
      await act(async () => {
        requests[0]!.resolve({
          imageId: 1,
          uploadUrl: 'https://upload.test/original',
          thumbnailUpload: thumbnailTarget,
        } as ImageUpload);
      });

      expect(requestUpload).toHaveBeenCalledWith({
        contentType: 'image/jpeg',
        sizeBytes: expect.any(Number),
        thumbnailSizeBytes: thumbnail.size,
      });
      expect(vi.mocked(putImage).mock.calls.map(([target]) => target.uploadUrl)).toEqual([
        'https://upload.test/thumb',
        'https://upload.test/original',
      ]);
      expect(vi.mocked(putImage).mock.calls[0]![1]).toBe(thumbnail);
      expect(uploads.images[0]!.status).toBe('done');
    });

    it('썸네일을 만들지 못하면 썸네일 크기 없이 원본만 올린다', async () => {
      vi.mocked(createThumbnail).mockResolvedValue(null);
      renderWithThumbnail();

      await choose(photos(1));
      await finish(0);

      expect(requestUpload).toHaveBeenCalledWith({ contentType: 'image/jpeg', sizeBytes: expect.any(Number) });
      expect(putImage).toHaveBeenCalledTimes(1);
      expect(uploads.images[0]!.status).toBe('done');
    });

    it('썸네일을 켜지 않으면 썸네일을 만들지 않는다', async () => {
      await choose(photos(1));
      await finish(0);

      expect(createThumbnail).not.toHaveBeenCalled();
    });
  });
});
