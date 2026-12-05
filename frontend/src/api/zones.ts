import { http } from "./http";
import type { ApiResponse, PageResponse, Zone, ZoneType } from "../types/api";

export async function listZones(
  warehouseId: string,
  params: { keyword?: string; type?: ZoneType; page?: number; size?: number } = {},
): Promise<PageResponse<Zone>> {
  const { data } = await http.get<ApiResponse<PageResponse<Zone>>>(
    `/warehouses/${warehouseId}/zones`,
    { params },
  );
  return data.data;
}

export async function createZone(warehouseId: string, payload: Partial<Zone>): Promise<Zone> {
  const { data } = await http.post<ApiResponse<Zone>>(`/warehouses/${warehouseId}/zones`, payload);
  return data.data;
}

export async function updateZone(warehouseId: string, id: string, payload: Partial<Zone>): Promise<Zone> {
  const { data } = await http.put<ApiResponse<Zone>>(`/warehouses/${warehouseId}/zones/${id}`, payload);
  return data.data;
}

export async function deleteZone(warehouseId: string, id: string): Promise<void> {
  await http.delete(`/warehouses/${warehouseId}/zones/${id}`);
}
