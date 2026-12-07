import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { UserSummary } from "../types/api";

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: UserSummary | null;
  selectedWarehouseId: string | null;
  hasHydrated: boolean;
  setSession: (accessToken: string, refreshToken: string, user: UserSummary) => void;
  setSelectedWarehouseId: (id: string | null) => void;
  setHasHydrated: (value: boolean) => void;
  clear: () => void;
}

function allowedWarehouseIds(user: UserSummary): string[] {
  if (user.warehouseIds.length > 0) {
    return user.warehouseIds;
  }
  return user.warehouses.map((warehouse) => warehouse.id);
}

function resolveWarehouse(current: string | null, user: UserSummary | null): string | null {
  if (!user) {
    return null;
  }
  const ids = allowedWarehouseIds(user);
  if (current && ids.includes(current)) {
    return current;
  }
  return ids[0] ?? null;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      accessToken: null,
      refreshToken: null,
      user: null,
      selectedWarehouseId: null,
      hasHydrated: false,
      setSession: (accessToken, refreshToken, user) => {
        set({
          accessToken,
          refreshToken,
          user,
          selectedWarehouseId: resolveWarehouse(get().selectedWarehouseId, user),
        });
      },
      setSelectedWarehouseId: (id) => set({ selectedWarehouseId: id }),
      setHasHydrated: (value) => set({ hasHydrated: value }),
      clear: () =>
        set({
          accessToken: null,
          refreshToken: null,
          user: null,
          selectedWarehouseId: null,
        }),
    }),
    {
      name: "sis-auth",
      partialize: (state) => ({
        accessToken: state.accessToken,
        refreshToken: state.refreshToken,
        user: state.user,
        selectedWarehouseId: state.selectedWarehouseId,
      }),
      onRehydrateStorage: () => (state, error) => {
        if (error || !state) {
          useAuthStore.setState({ hasHydrated: true });
          return;
        }
        const selectedWarehouseId = resolveWarehouse(state.selectedWarehouseId, state.user);
        useAuthStore.setState({ selectedWarehouseId, hasHydrated: true });
      },
    },
  ),
);
