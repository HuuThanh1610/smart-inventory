import { http } from "./http";
import type { ApiResponse, PageResponse, Warehouse, WarehouseStatus } from "../types/api";

export async function listWarehouses(params: {
  keyword?: string;
  status?: WarehouseStatus;
  page?: number;
  size?: number;
}): Promise<PageResponse<Warehouse>> {
  const { data } = await http.get<ApiResponse<PageResponse<Warehouse>>>("/warehouses", { params });
  return data.data;
}

export async function createWarehouse(payload: Partial<Warehouse>): Promise<Warehouse> {
  const { data } = await http.post<ApiResponse<Warehouse>>("/warehouses", payload);
  return data.data;
}

export async function updateWarehouse(id: string, payload: Partial<Warehouse>): Promise<Warehouse> {
  const { data } = await http.put<ApiResponse<Warehouse>>(`/warehouses/${id}`, payload);
  return data.data;
}

export async function deleteWarehouse(id: string): Promise<void> {
  await http.delete(`/warehouses/${id}`);
}
