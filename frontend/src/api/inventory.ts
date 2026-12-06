import { http } from "./http";
import type {
  ApiResponse,
  InventoryAlerts,
  InventoryStock,
  InventorySummary,
  MovementType,
  PageResponse,
  ReferenceType,
  StockMovement,
} from "../types/api";

export async function listInventoryStocks(params: {
  keyword?: string;
  zoneId?: string;
  locationId?: string;
  batchNumber?: string;
  onlyAvailable?: boolean;
  page?: number;
  size?: number;
}): Promise<PageResponse<InventoryStock>> {
  const { data } = await http.get<ApiResponse<PageResponse<InventoryStock>>>("/inventory/stocks", { params });
  return data.data;
}

export async function listInventorySummary(params: {
  keyword?: string;
  page?: number;
  size?: number;
}): Promise<PageResponse<InventorySummary>> {
  const { data } = await http.get<ApiResponse<PageResponse<InventorySummary>>>("/inventory/summary", { params });
  return data.data;
}

export async function listStockMovements(params: {
  productId?: string;
  movementType?: MovementType;
  referenceType?: ReferenceType;
  fromDate?: string;
  toDate?: string;
  page?: number;
  size?: number;
  sort?: string;
}): Promise<PageResponse<StockMovement>> {
  const { data } = await http.get<ApiResponse<PageResponse<StockMovement>>>("/inventory/movements", {
    params: { sort: "createdAt,desc", ...params },
  });
  return data.data;
}

export async function getInventoryAlerts(expiryDays = 30): Promise<InventoryAlerts> {
  const { data } = await http.get<ApiResponse<InventoryAlerts>>("/inventory/alerts", {
    params: { expiryDays },
  });
  return data.data;
}
