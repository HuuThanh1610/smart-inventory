import { http } from "./http";
import type { ApiResponse, Location, LocationStatus, PageResponse } from "../types/api";

export async function listLocations(
  warehouseId: string,
  params: { zoneId?: string; keyword?: string; status?: LocationStatus; page?: number; size?: number } = {},
): Promise<PageResponse<Location>> {
  const { data } = await http.get<ApiResponse<PageResponse<Location>>>(
    `/warehouses/${warehouseId}/locations`,
    { params },
  );
  return data.data;
}

export async function createLocation(warehouseId: string, payload: Partial<Location>): Promise<Location> {
  const { data } = await http.post<ApiResponse<Location>>(`/warehouses/${warehouseId}/locations`, payload);
  return data.data;
}

export async function updateLocation(
  warehouseId: string,
  id: string,
  payload: Partial<Location>,
): Promise<Location> {
  const { data } = await http.put<ApiResponse<Location>>(
    `/warehouses/${warehouseId}/locations/${id}`,
    payload,
  );
  return data.data;
}

export async function deleteLocation(warehouseId: string, id: string): Promise<void> {
  await http.delete(`/warehouses/${warehouseId}/locations/${id}`);
}

export async function bulkCreateLocations(
  warehouseId: string,
  payload: {
    zoneId: string;
    aisle: string;
    rack: string;
    shelfCount: number;
    binCount: number;
    maxCapacity?: number;
  },
): Promise<Location[]> {
  const { data } = await http.post<ApiResponse<Location[]>>(
    `/warehouses/${warehouseId}/locations/bulk`,
    payload,
  );
  return data.data;
}
