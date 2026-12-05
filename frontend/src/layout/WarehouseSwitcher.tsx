import { Select } from "antd";
import { useAuthStore } from "../store/auth-store";

export function WarehouseSwitcher() {
  const user = useAuthStore((state) => state.user);
  const selectedWarehouseId = useAuthStore((state) => state.selectedWarehouseId);
  const setSelectedWarehouseId = useAuthStore((state) => state.setSelectedWarehouseId);

  const options = (user?.warehouses ?? []).map((warehouse) => ({
    value: warehouse.id,
    label: `${warehouse.code} · ${warehouse.name}`,
  }));

  return (
    <Select
      aria-label="Kho đang làm việc"
      value={selectedWarehouseId ?? undefined}
      onChange={setSelectedWarehouseId}
      options={options}
      placeholder="Chọn kho"
      style={{ minWidth: 280 }}
      notFoundContent="Không có kho được gán"
    />
  );
}
