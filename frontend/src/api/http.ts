import axios, { type AxiosError, type InternalAxiosRequestConfig } from "axios";
import { useAuthStore } from "../store/auth-store";
import type { ApiResponse, AuthPayload } from "../types/api";

const baseURL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api/v1";

export const http = axios.create({
  baseURL,
  timeout: 15000,
});

let refreshing: Promise<string | null> | null = null;

http.interceptors.request.use((config) => {
  const { accessToken, selectedWarehouseId } = useAuthStore.getState();
  config.headers = config.headers ?? {};
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  if (selectedWarehouseId) {
    config.headers["X-Warehouse-Id"] = selectedWarehouseId;
  }
  return config;
});

http.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    const status = error.response?.status;

    if (status === 401 && original && !original._retry && !original.url?.includes("/auth/login")) {
      original._retry = true;
      const newToken = await refreshAccessToken();
      if (newToken) {
        original.headers = original.headers ?? {};
        original.headers.Authorization = `Bearer ${newToken}`;
        const warehouseId = useAuthStore.getState().selectedWarehouseId;
        if (warehouseId) {
          original.headers["X-Warehouse-Id"] = warehouseId;
        }
        return http(original);
      }
      useAuthStore.getState().clear();
      if (window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }
    return Promise.reject(error);
  },
);

async function refreshAccessToken(): Promise<string | null> {
  if (!refreshing) {
    refreshing = (async () => {
      const { refreshToken } = useAuthStore.getState();
      if (!refreshToken) {
        return null;
      }
      try {
        const { data } = await axios.post<ApiResponse<AuthPayload>>(`${baseURL}/auth/refresh`, {
          refreshToken,
        });
        const payload = data.data;
        useAuthStore.getState().setSession(payload.accessToken, payload.refreshToken, payload.user);
        return payload.accessToken;
      } catch {
        return null;
      } finally {
        refreshing = null;
      }
    })();
  }
  return refreshing;
}

export function extractError(error: unknown, fallback = "Đã xảy ra lỗi"): string {
  if (axios.isAxiosError(error)) {
    const body = error.response?.data as ApiResponse<unknown> | undefined;
    if (body?.message) {
      return body.message;
    }
  }
  return fallback;
}
