import { http } from "./http";
import type {
  ApiResponse,
  GoodsReceipt,
  PageResponse,
  PurchaseOrder,
  PurchaseOrderStatus,
  PutawayTask,
  PutawayTaskStatus,
} from "../types/api";

function idempotencyKey(): string {
  return crypto.randomUUID();
}

export async function listPurchaseOrders(params: {
  keyword?: string;
  status?: PurchaseOrderStatus;
  page?: number;
  size?: number;
}): Promise<PageResponse<PurchaseOrder>> {
  const { data } = await http.get<ApiResponse<PageResponse<PurchaseOrder>>>("/purchase-orders", { params });
  return data.data;
}

export async function getPurchaseOrder(id: string): Promise<PurchaseOrder> {
  const { data } = await http.get<ApiResponse<PurchaseOrder>>(`/purchase-orders/${id}`);
  return data.data;
}

export async function createPurchaseOrder(payload: {
  supplierName: string;
  expectedDate?: string;
  note?: string;
  items: { productId: string; orderedQty: number }[];
}): Promise<PurchaseOrder> {
  const { data } = await http.post<ApiResponse<PurchaseOrder>>("/purchase-orders", payload);
  return data.data;
}

export async function confirmPurchaseOrder(id: string): Promise<PurchaseOrder> {
  const { data } = await http.post<ApiResponse<PurchaseOrder>>(`/purchase-orders/${id}/confirm`);
  return data.data;
}

export async function cancelPurchaseOrder(id: string): Promise<PurchaseOrder> {
  const { data } = await http.post<ApiResponse<PurchaseOrder>>(`/purchase-orders/${id}/cancel`);
  return data.data;
}

export async function listGoodsReceipts(params: {
  keyword?: string;
  page?: number;
  size?: number;
}): Promise<PageResponse<GoodsReceipt>> {
  const { data } = await http.get<ApiResponse<PageResponse<GoodsReceipt>>>("/goods-receipts", { params });
  return data.data;
}

export async function getGoodsReceipt(id: string): Promise<GoodsReceipt> {
  const { data } = await http.get<ApiResponse<GoodsReceipt>>(`/goods-receipts/${id}`);
  return data.data;
}

export async function createGoodsReceipt(payload: {
  purchaseOrderId: string;
  receivingLocationId: string;
  note?: string;
  items: {
    purchaseOrderItemId: string;
    receivedQty: number;
    batchNumber?: string;
    manufactureDate?: string;
    expiryDate?: string;
  }[];
}): Promise<GoodsReceipt> {
  const { data } = await http.post<ApiResponse<GoodsReceipt>>("/goods-receipts", payload, {
    headers: { "Idempotency-Key": idempotencyKey() },
  });
  return data.data;
}

export async function listPutawayTasks(params: {
  status?: PutawayTaskStatus;
  keyword?: string;
  page?: number;
  size?: number;
}): Promise<PageResponse<PutawayTask>> {
  const { data } = await http.get<ApiResponse<PageResponse<PutawayTask>>>("/putaway-tasks", { params });
  return data.data;
}

export async function confirmPutaway(id: string, actualLocationId?: string): Promise<PutawayTask> {
  const { data } = await http.post<ApiResponse<PutawayTask>>(
    `/putaway-tasks/${id}/confirm`,
    { actualLocationId },
    { headers: { "Idempotency-Key": idempotencyKey() } },
  );
  return data.data;
}
