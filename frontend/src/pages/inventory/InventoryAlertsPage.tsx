import { Select, Table, Tabs, Tag, Typography, message } from "antd";
import { useEffect, useState } from "react";
import { getInventoryAlerts } from "../../api/inventory";
import { extractError } from "../../api/http";
import { useAuthStore } from "../../store/auth-store";
import type { ExpiringBatch, LowStockItem } from "../../types/api";

export function InventoryAlertsPage() {
  const warehouseId = useAuthStore((state) => state.selectedWarehouseId);
  const [expiryDays, setExpiryDays] = useState(30);
  const [lowStock, setLowStock] = useState<LowStockItem[]>([]);
  const [expiring, setExpiring] = useState<ExpiringBatch[]>([]);
  const [loading, setLoading] = useState(false);

  async function load(days = expiryDays) {
    if (!warehouseId) return;
    setLoading(true);
    try {
      const data = await getInventoryAlerts(days);
      setLowStock(data.lowStockItems);
      setExpiring(data.expiringBatches);
    } catch (error) {
      message.error(extractError(error, "Không tải được cảnh báo kho"));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void load(expiryDays);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [warehouseId]);

  if (!warehouseId) {
    return <Typography.Paragraph>Chọn kho trước khi xem cảnh báo tồn kho.</Typography.Paragraph>;
  }

  return (
    <section>
      <div className="mb-4">
        <Typography.Title level={3} className="!mb-1">
          Cảnh báo kho
        </Typography.Title>
        <Typography.Paragraph type="secondary" className="!mb-0">
          Low stock theo `min_stock_level`. Hết hạn theo `expiry_date` của lô còn tồn.
        </Typography.Paragraph>
      </div>
      <Tabs
        items={[
          {
            key: "low",
            label: `Sắp hết hàng (${lowStock.length})`,
            children: (
              <Table
                rowKey="productId"
                loading={loading}
                dataSource={lowStock}
                pagination={false}
                columns={[
                  { title: "SKU", dataIndex: "sku", render: (v: string) => <span className="font-mono">{v}</span> },
                  { title: "Tên", dataIndex: "productName" },
                  { title: "Available", dataIndex: "totalAvailable" },
                  { title: "Min", dataIndex: "minStockLevel" },
                  { title: "Đơn vị", dataIndex: "unitOfMeasure" },
                ]}
              />
            ),
          },
          {
            key: "expiry",
            label: `Sắp hết hạn / Đã hết hạn (${expiring.length})`,
            children: (
              <div>
                <Select
                  className="mb-4"
                  value={expiryDays}
                  style={{ width: 220 }}
                  onChange={(value) => {
                    setExpiryDays(value);
                    void load(value);
                  }}
                  options={[7, 15, 30, 60].map((value) => ({ value, label: `${value} ngày` }))}
                />
                <Table
                  rowKey="batchId"
                  loading={loading}
                  dataSource={expiring}
                  pagination={false}
                  columns={[
                    { title: "SKU", dataIndex: "sku", render: (v: string) => <span className="font-mono">{v}</span> },
                    { title: "Tên", dataIndex: "productName" },
                    { title: "Lô", dataIndex: "batchNumber", render: (v: string) => <span className="font-mono">{v}</span> },
                    { title: "Hết hạn", dataIndex: "expiryDate" },
                    { title: "On hand", dataIndex: "quantityOnHand" },
                    {
                      title: "Còn lại",
                      dataIndex: "daysUntilExpiry",
                      render: (days: number) =>
                        days < 0 ? <Tag color="red">Hết hạn {Math.abs(days)} ngày</Tag> : <Tag color="gold">{days} ngày</Tag>,
                    },
                  ]}
                />
              </div>
            ),
          },
        ]}
      />
    </section>
  );
}
