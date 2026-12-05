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

export type PurchaseOrderStatus =
  | "DRAFT"
  | "CONFIRMED"
  | "PARTIALLY_RECEIVED"
  | "RECEIVED"
  | "CANCELLED";
export type GoodsReceiptStatus = "COMPLETED";
export type PutawayTaskStatus = "PENDING" | "IN_PROGRESS" | "COMPLETED" | "CANCELLED";

export interface PurchaseOrderItem {
  id: string;
  productId: string;
  sku: string;
  productName: string;
  trackingType: TrackingType;
  orderedQty: number;
  receivedQty: number;
  remainingQty: number;
}

export interface PurchaseOrder {
  id: string;
  warehouseId: string;
  poNumber: string;
  supplierName: string;
  expectedDate?: string;
  status: PurchaseOrderStatus;
  note?: string;
  items: PurchaseOrderItem[];
  createdAt: string;
  updatedAt: string;
}

export interface GoodsReceiptItem {
  id: string;
  purchaseOrderItemId: string;
  productId: string;
  sku: string;
  productName: string;
  batchId?: string;
  batchNumber?: string;
  expiryDate?: string;
  receivedQty: number;
}

export interface GoodsReceipt {
  id: string;
  warehouseId: string;
  purchaseOrderId: string;
  poNumber: string;
  grnNumber: string;
  receivingLocationId: string;
  receivingLocationCode: string;
  receivedBy?: string;
  receivedAt: string;
  status: GoodsReceiptStatus;
  note?: string;
  items: GoodsReceiptItem[];
}

export interface PutawayTask {
  id: string;
  warehouseId: string;
  goodsReceiptId: string;
  grnNumber: string;
  productId: string;
  sku: string;
  productName: string;
  batchId?: string;
  batchNumber?: string;
  fromLocationId: string;
  fromLocationCode: string;
  suggestedLocationId?: string;
  suggestedLocationCode?: string;
  actualLocationId?: string;
  actualLocationCode?: string;
  quantity: number;
  status: PutawayTaskStatus;
  assignedTo?: string;
  completedAt?: string;
  createdAt: string;
}
