import { Typography } from "antd";
import { useAuthStore } from "../store/auth-store";

export function DashboardPage() {
  const user = useAuthStore((state) => state.user);
  const selectedWarehouseId = useAuthStore((state) => state.selectedWarehouseId);
  const warehouse = user?.warehouses.find((item) => item.id === selectedWarehouseId);

  return (
    <section>
      <Typography.Title level={3} className="!mb-1">
        Dashboard
      </Typography.Title>
      <Typography.Paragraph type="secondary">
        FastKho theo dõi tồn kho realtime, sổ cái bất biến, chuyển kho và xuất hàng FEFO/FIFO theo kho đang chọn.
      </Typography.Paragraph>
      <div className="mt-6 border border-[var(--border)] bg-[var(--bg)] p-5">
        <p className="m-0 text-sm text-[var(--muted)]">Kho đang chọn</p>
        <p className="m-0 mt-2 font-mono text-2xl font-semibold">
          {warehouse ? `${warehouse.code}` : "Chưa chọn kho"}
        </p>
        <p className="m-0 mt-1 text-base">{warehouse?.name ?? "Chọn kho trên thanh trên cùng."}</p>
        <p className="m-0 mt-4 text-sm text-[var(--muted)]">
          Vai trò: <span className="font-mono text-[var(--ink)]">{user?.role}</span>
        </p>
      </div>
    </section>
  );
}
