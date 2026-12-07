import { http } from "./http";
import type {
  ApiResponse,
  Carrier,
  PackOrder,
  PackOrderStatus,
  PageResponse,
  PickList,
  PickListStatus,
  SalesChannel,
  SalesOrder,
  SalesOrderStatus,
  Shipment,
} from "../types/api";

function idempotencyKey(): string {
  return crypto.randomUUID();
}

export async function listSalesOrders(params: {
  keyword?: string;
  status?: SalesOrderStatus;
  channel?: SalesChannel;
  page?: number;
  size?: number;
}): Promise<PageResponse<SalesOrder>> {
  const { data } = await http.get<ApiResponse<PageResponse<SalesOrder>>>("/sales-orders", { params });
  return data.data;
}

export async function getSalesOrder(id: string): Promise<SalesOrder> {
  const { data } = await http.get<ApiResponse<SalesOrder>>(`/sales-orders/${id}`);
  return data.data;
}

export async function createSalesOrder(payload: {
  channel: SalesChannel;
  customerName: string;
  customerPhone?: string;
  shippingAddress?: string;
  note?: string;
  items: { productId: string; orderedQty: number }[];
}): Promise<SalesOrder> {
  const { data } = await http.post<ApiResponse<SalesOrder>>("/sales-orders", payload);
  return data.data;
}

export async function confirmSalesOrder(id: string): Promise<SalesOrder> {
  const { data } = await http.post<ApiResponse<SalesOrder>>(`/sales-orders/${id}/confirm`);
  return data.data;
}

export async function cancelSalesOrder(id: string): Promise<SalesOrder> {
  const { data } = await http.post<ApiResponse<SalesOrder>>(`/sales-orders/${id}/cancel`);
  return data.data;
}

export async function listPickLists(params: {
  status?: PickListStatus;
  page?: number;
  size?: number;
}): Promise<PageResponse<PickList>> {
  const { data } = await http.get<ApiResponse<PageResponse<PickList>>>("/pick-lists", { params });
  return data.data;
}

export async function getPickList(id: string): Promise<PickList> {
  const { data } = await http.get<ApiResponse<PickList>>(`/pick-lists/${id}`);
  return data.data;
}

export async function completePickList(id: string, toLocationId?: string): Promise<PickList> {
  const { data } = await http.post<ApiResponse<PickList>>(
    `/pick-lists/${id}/complete`,
    { toLocationId },
    { headers: { "Idempotency-Key": idempotencyKey() } },
  );
  return data.data;
}

export async function listPackOrders(params: {
  status?: PackOrderStatus;
  page?: number;
  size?: number;
}): Promise<PageResponse<PackOrder>> {
  const { data } = await http.get<ApiResponse<PageResponse<PackOrder>>>("/pack-orders", { params });
  return data.data;
}

export async function getPackOrder(id: string): Promise<PackOrder> {
  const { data } = await http.get<ApiResponse<PackOrder>>(`/pack-orders/${id}`);
  return data.data;
}

export async function startPackOrder(salesOrderId: string): Promise<PackOrder> {
  const { data } = await http.post<ApiResponse<PackOrder>>("/pack-orders/start", { salesOrderId });
  return data.data;
}

export async function scanPackOrder(id: string, barcodeOrSku: string, quantity = 1): Promise<PackOrder> {
  const { data } = await http.post<ApiResponse<PackOrder>>(`/pack-orders/${id}/scan`, { barcodeOrSku, quantity });
  return data.data;
}

export async function completePackOrder(id: string): Promise<PackOrder> {
  const { data } = await http.post<ApiResponse<PackOrder>>(`/pack-orders/${id}/complete`);
  return data.data;
}

export async function listShipments(params: {
  carrier?: Carrier;
  keyword?: string;
  page?: number;
  size?: number;
}): Promise<PageResponse<Shipment>> {
  const { data } = await http.get<ApiResponse<PageResponse<Shipment>>>("/shipments", { params });
  return data.data;
}

export async function createShipment(payload: {
  salesOrderId: string;
  carrier: Carrier;
  trackingNumber: string;
}): Promise<Shipment> {
  const { data } = await http.post<ApiResponse<Shipment>>("/shipments", payload, {
    headers: { "Idempotency-Key": idempotencyKey() },
  });
  return data.data;
}
