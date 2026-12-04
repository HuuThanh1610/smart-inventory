import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { UserSummary } from "../types/api";

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: UserSummary | null;
  selectedWarehouseId: string | null;
  setSession: (accessToken: string, refreshToken: string, user: UserSummary) => void;
  setSelectedWarehouseId: (id: string | null) => void;
  clear: () => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      accessToken: null,
      refreshToken: null,
      user: null,
      selectedWarehouseId: null,
      setSession: (accessToken, refreshToken, user) => {
        const current = get().selectedWarehouseId;
        const stillValid = current && user.warehouseIds.includes(current);
        set({
          accessToken,
          refreshToken,
          user,
          selectedWarehouseId: stillValid ? current : (user.warehouseIds[0] ?? null),
        });
      },
      setSelectedWarehouseId: (id) => set({ selectedWarehouseId: id }),
      clear: () =>
        set({
          accessToken: null,
          refreshToken: null,
          user: null,
          selectedWarehouseId: null,
        }),
    }),
    { name: "sis-auth" },
  ),
);
