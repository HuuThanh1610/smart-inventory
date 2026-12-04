import { http } from "./http";
import type { ApiResponse, PageResponse, Product, TrackingType } from "../types/api";

export async function listProducts(params: {
  keyword?: string;
  sku?: string;
  barcode?: string;
  trackingType?: TrackingType;
  page?: number;
  size?: number;
}): Promise<PageResponse<Product>> {
  const { data } = await http.get<ApiResponse<PageResponse<Product>>>("/products", { params });
  return data.data;
}

export async function createProduct(payload: Partial<Product>): Promise<Product> {
  const { data } = await http.post<ApiResponse<Product>>("/products", payload);
  return data.data;
}

export async function updateProduct(id: string, payload: Partial<Product>): Promise<Product> {
  const { data } = await http.put<ApiResponse<Product>>(`/products/${id}`, payload);
  return data.data;
}

export async function deleteProduct(id: string): Promise<void> {
  await http.delete(`/products/${id}`);
}
