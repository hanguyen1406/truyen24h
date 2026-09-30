import { AntiBotStats, ChapterSessionResponse, MangaDto } from "@/types";

const API_BASE = typeof window !== 'undefined' ? '' : (process.env.BACKEND_INTERNAL_URL || 'http://localhost:8080');

export async function fetchAllMangas(): Promise<MangaDto[]> {
  const res = await fetch(`${API_BASE}/api/manga`, { cache: 'no-store' });
  if (!res.ok) throw new Error('Failed to fetch mangas');
  return res.json();
}

export async function fetchFeaturedMangas(): Promise<MangaDto[]> {
  const res = await fetch(`${API_BASE}/api/manga/featured`, { cache: 'no-store' });
  if (!res.ok) throw new Error('Failed to fetch featured mangas');
  return res.json();
}

export async function fetchLatestMangas(): Promise<MangaDto[]> {
  const res = await fetch(`${API_BASE}/api/manga/latest`, { cache: 'no-store' });
  if (!res.ok) throw new Error('Failed to fetch latest mangas');
  return res.json();
}

export async function fetchMangaBySlug(slug: string): Promise<MangaDto> {
  const res = await fetch(`${API_BASE}/api/manga/${slug}`, { cache: 'no-store' });
  if (!res.ok) throw new Error('Failed to fetch manga detail');
  return res.json();
}

export async function fetchAntiBotStats(): Promise<AntiBotStats> {
  const res = await fetch(`${API_BASE}/api/admin/antibot/stats`, { cache: 'no-store' });
  if (!res.ok) throw new Error('Failed to fetch antibot stats');
  return res.json();
}

/**
 * Handshake with Backend using the Bytecode Virtual Machine.
 * Passes the signed request to /api/reader/verify-session.
 */
export async function verifyChapterSessionWithVM(chapterId: string | number): Promise<ChapterSessionResponse> {
  // Check if VM runtime is loaded in window
  const vmCore = (window as any).__TRUYEN24H_VM_CORE__;
  if (!vmCore) {
    throw new Error('Máy ảo bảo mật Truyen24h VM chưa được tải vào trình duyệt!');
  }

  // 1. Gather browser device fingerprint inside bytecode VM
  const fpInfo = vmCore.getFingerprint();

  // 2. Sign the request inside bytecode VM
  const now = Date.now();
  const nonce = 'nonce-' + Math.random().toString(36).substring(2) + '-' + now;
  const signed = vmCore.signRequest(String(chapterId), now, nonce, fpInfo);

  // 3. Post signed verification payload to Backend
  const payload = {
    chapterId: String(chapterId),
    timestamp: signed.timestamp,
    nonce: signed.nonce,
    fingerprint: signed.fingerprint,
    botScore: signed.botScore,
    flags: signed.flags,
    signature: signed.signature,
  };

  const res = await fetch('/api/reader/verify-session', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });

  const data: ChapterSessionResponse = await res.json();
  if (!res.ok || !data.verified) {
    throw new Error(data.message || 'Xác thực bảo mật máy ảo thất bại');
  }

  return data;
}
