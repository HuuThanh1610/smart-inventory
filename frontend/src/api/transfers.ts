import { http } from "./http";
import type { ApiResponse, PageResponse, StockTransfer, TransferStatus, TransferType } from "../types/api";

function idempotencyKey(): string {
  return crypto.randomUUID();
}

export async function listTransfers(params: {
  keyword?: string;
  status?: TransferStatus;
  transferType?: TransferType;
  page?: number;
  size?: number;
}): Promise<PageResponse<StockTransfer>> {
  const { data } = await http.get<ApiResponse<PageResponse<StockTransfer>>>("/transfers", { params });
  return data.data;
}

export async function getTransfer(id: string): Promise<StockTransfer> {
  const { data } = await http.get<ApiResponse<StockTransfer>>(`/transfers/${id}`);
  return data.data;
}

export async function createBinToBinTransfer(payload: {
  productId: string;
  batchId?: string;
  fromLocationId: string;
  toLocationId: string;
  quantity: number;
  note?: string;
}): Promise<StockTransfer> {
  const { data } = await http.post<ApiResponse<StockTransfer>>("/transfers/bin-to-bin", payload, {
    headers: { "Idempotency-Key": idempotencyKey() },
  });
  return data.data;
}

export async function createWarehouseTransfer(payload: {
  toWarehouseId: string;
  note?: string;
  items: {
    productId: string;
    batchId?: string;
    fromLocationId: string;
    toLocationId?: string;
    quantity: number;
  }[];
}): Promise<StockTransfer> {
  const { data } = await http.post<ApiResponse<StockTransfer>>("/transfers/warehouse", payload);
  return data.data;
}

export async function shipTransfer(id: string): Promise<StockTransfer> {
  const { data } = await http.post<ApiResponse<StockTransfer>>(
    `/transfers/${id}/ship`,
    {},
    { headers: { "Idempotency-Key": idempotencyKey() } },
  );
  return data.data;
}

export async function receiveTransfer(
  id: string,
  items?: { itemId: string; toLocationId: string }[],
): Promise<StockTransfer> {
  const { data } = await http.post<ApiResponse<StockTransfer>>(
    `/transfers/${id}/receive`,
    { items },
    { headers: { "Idempotency-Key": idempotencyKey() } },
  );
  return data.data;
}

export async function cancelTransfer(id: string): Promise<StockTransfer> {
  const { data } = await http.post<ApiResponse<StockTransfer>>(`/transfers/${id}/cancel`);
  return data.data;
}
