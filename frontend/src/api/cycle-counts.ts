import { http } from "./http";
import type { ApiResponse, CycleCountSession, CycleCountStatus, PageResponse } from "../types/api";

function idempotencyKey(): string {
  return crypto.randomUUID();
}

export async function listCycleCounts(params: {
  status?: CycleCountStatus;
  page?: number;
  size?: number;
}): Promise<PageResponse<CycleCountSession>> {
  const { data } = await http.get<ApiResponse<PageResponse<CycleCountSession>>>("/cycle-counts", { params });
  return data.data;
}

export async function getCycleCount(id: string): Promise<CycleCountSession> {
  const { data } = await http.get<ApiResponse<CycleCountSession>>(`/cycle-counts/${id}`);
  return data.data;
}

export async function createCycleCount(payload: {
  zoneId?: string;
  blindCount?: boolean;
  note?: string;
}): Promise<CycleCountSession> {
  const { data } = await http.post<ApiResponse<CycleCountSession>>("/cycle-counts", payload);
  return data.data;
}

export async function submitCycleCount(
  id: string,
  items: { itemId: string; countedQty: number; note?: string }[],
): Promise<CycleCountSession> {
  const { data } = await http.post<ApiResponse<CycleCountSession>>(`/cycle-counts/${id}/submit`, { items });
  return data.data;
}

export async function approveCycleCount(id: string): Promise<CycleCountSession> {
  const { data } = await http.post<ApiResponse<CycleCountSession>>(
    `/cycle-counts/${id}/approve`,
    {},
    { headers: { "Idempotency-Key": idempotencyKey() } },
  );
  return data.data;
}

export async function rejectCycleCount(id: string, reopen = false): Promise<CycleCountSession> {
  const { data } = await http.post<ApiResponse<CycleCountSession>>(`/cycle-counts/${id}/reject`, { reopen });
  return data.data;
}
