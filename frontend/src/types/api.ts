export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type UserRole = "SUPER_ADMIN" | "WAREHOUSE_MANAGER" | "WAREHOUSE_STAFF";
export type WarehouseStatus = "ACTIVE" | "INACTIVE";
export type ZoneType = "RECEIVING" | "STORAGE" | "PACKING" | "SHIPPING" | "QUARANTINE";
export type ZoneStatus = "ACTIVE" | "INACTIVE";
export type LocationStatus = "AVAILABLE" | "FULL" | "LOCKED";
export type TrackingType = "NONE" | "BATCH" | "SERIAL";
export type ProductStatus = "ACTIVE" | "INACTIVE";

export interface WarehouseBrief {
  id: string;
  code: string;
  name: string;
  status: WarehouseStatus;
}

export interface UserSummary {
  id: string;
  username: string;
  email: string;
  fullName: string;
  role: UserRole;
  warehouseIds: string[];
  warehouses: WarehouseBrief[];
}

export interface AuthPayload {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  user: UserSummary;
}

export interface Warehouse {
  id: string;
  code: string;
  name: string;
  address?: string;
  status: WarehouseStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Zone {
  id: string;
  warehouseId: string;
  code: string;
  name: string;
  type: ZoneType;
  status: ZoneStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Location {
  id: string;
  warehouseId: string;
  zoneId: string;
  zoneCode: string;
  code: string;
  aisle?: string;
  rack?: string;
  shelf?: string;
  bin?: string;
  maxCapacity?: number;
  status: LocationStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Product {
  id: string;
  sku: string;
  barcode: string;
  name: string;
  description?: string;
  unitOfMeasure: string;
  trackingType: TrackingType;
  minStockLevel: number;
  status: ProductStatus;
  createdAt: string;
  updatedAt: string;
}
