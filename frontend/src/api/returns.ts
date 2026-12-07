import { http } from "./http";
import type { ApiResponse, PageResponse, ReturnOrder, ReturnReason, ReturnStatus } from "../types/api";

function idempotencyKey(): string {
  return crypto.randomUUID();
}

export async function listReturns(params: {
  keyword?: string;
  status?: ReturnStatus;
  reason?: ReturnReason;
  page?: number;
  size?: number;
}): Promise<PageResponse<ReturnOrder>> {
  const { data } = await http.get<ApiResponse<PageResponse<ReturnOrder>>>("/returns", { params });
  return data.data;
}

export async function getReturn(id: string): Promise<ReturnOrder> {
  const { data } = await http.get<ApiResponse<ReturnOrder>>(`/returns/${id}`);
  return data.data;
}

export async function createReturn(payload: {
  salesOrderId?: string;
  reason: ReturnReason;
  quarantineLocationId?: string;
  note?: string;
  items?: { productId: string; batchId?: string; returnedQty: number }[];
}): Promise<ReturnOrder> {
  const { data } = await http.post<ApiResponse<ReturnOrder>>("/returns", payload, {
    headers: { "Idempotency-Key": idempotencyKey() },
  });
  return data.data;
}

export async function inspectReturn(
  id: string,
  items: { itemId: string; goodQty: number; damagedQty: number; restockLocationId?: string }[],
): Promise<ReturnOrder> {
  const { data } = await http.post<ApiResponse<ReturnOrder>>(
    `/returns/${id}/inspect`,
    { items },
    { headers: { "Idempotency-Key": idempotencyKey() } },
  );
  return data.data;
}
