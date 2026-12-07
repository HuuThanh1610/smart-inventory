import { Alert, Button, Input, Progress, Select, Space, Table, Tag, Typography, message } from "antd";
import type { InputRef } from "antd";
import { useEffect, useMemo, useRef, useState } from "react";
import {
  completePackOrder,
  getPackOrder,
  listPackOrders,
  listSalesOrders,
  scanPackOrder,
  startPackOrder,
} from "../../api/outbound";
import { extractError } from "../../api/http";
import { useAuthStore } from "../../store/auth-store";
import type { PackOrder, PackOrderStatus, SalesOrder, SalesOrderItem } from "../../types/api";

const statusColor: Record<PackOrderStatus, string> = {
  IN_PROGRESS: "gold",
  COMPLETED: "green",
};

export function PackingPage() {
  const warehouseId = useAuthStore((state) => state.selectedWarehouseId);
  const scanRef = useRef<InputRef>(null);
  const [pickedOrders, setPickedOrders] = useState<SalesOrder[]>([]);
  const [rows, setRows] = useState<PackOrder[]>([]);
  const [active, setActive] = useState<PackOrder | null>(null);
  const [scanValue, setScanValue] = useState("");
  const [scanError, setScanError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function loadLists() {
    if (!warehouseId) return;
    setLoading(true);
    try {
      const [picked, packing] = await Promise.all([
        listSalesOrders({ status: "PICKED", size: 50 }),
        listPackOrders({ size: 20 }),
      ]);
      setPickedOrders(picked.items);
      setRows(packing.items);
    } catch (error) {
      message.error(extractError(error, "Không tải được danh sách đóng gói"));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadLists();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [warehouseId]);

  useEffect(() => {
    if (active?.status === "IN_PROGRESS") {
      scanRef.current?.focus();
    }
  }, [active]);

  const progressItems = useMemo(() => active?.items ?? [], [active]);
  const fullyPacked = Boolean(active?.fullyPacked);

  async function start(salesOrderId: string) {
    try {
      const pack = await startPackOrder(salesOrderId);
      setActive(pack);
      setScanError(null);
      setScanValue("");
      message.success("Đã bắt đầu đóng gói");
      void loadLists();
      requestAnimationFrame(() => scanRef.current?.focus());
    } catch (error) {
      message.error(extractError(error, "Không bắt đầu được đóng gói"));
    }
  }

  async function scan() {
    if (!active || !scanValue.trim()) return;
    try {
      const next = await scanPackOrder(active.id, scanValue.trim(), 1);
      setActive(next);
      setScanError(null);
      setScanValue("");
      requestAnimationFrame(() => scanRef.current?.focus());
    } catch (error) {
      setScanError(extractError(error, "Quét không hợp lệ"));
      setScanValue("");
      requestAnimationFrame(() => scanRef.current?.focus());
    }
  }

  if (!warehouseId) {
    return <Typography.Paragraph>Chọn kho trước khi đóng gói.</Typography.Paragraph>;
  }

  return (
    <section>
      <div className="mb-4">
        <Typography.Title level={3} className="!mb-1">
          Đóng gói — Scan-to-Pack
        </Typography.Title>
        <Typography.Paragraph type="secondary" className="!mb-0">
          Quét barcode/SKU để chống giao nhầm. Nút hoàn tất chỉ bật khi đủ 100%.
        </Typography.Paragraph>
      </div>

      <Space className="mb-4" wrap>
        <Select
          showSearch
          optionFilterProp="label"
          placeholder="Chọn đơn PICKED"
          style={{ minWidth: 360 }}
          options={pickedOrders.map((order) => ({
            value: order.id,
            label: `${order.soNumber} · ${order.customerName}`,
          }))}
          onChange={(value) => void start(value)}
        />
        <Button
          onClick={() => {
            const inProgress = rows.find((row) => row.status === "IN_PROGRESS");
            if (!inProgress) {
              message.info("Không có phiếu đóng gói đang mở");
              return;
            }
            void getPackOrder(inProgress.id).then(setActive);
          }}
        >
          Mở phiếu đang dở
        </Button>
      </Space>

      {active && (
        <div className="mb-6 border border-[var(--border)] bg-[var(--bg)] p-5">
          <div className="mb-4 flex items-center justify-between gap-4">
            <div>
              <p className="m-0 font-mono text-lg">{active.packNumber}</p>
              <p className="m-0 mt-1 text-sm text-[var(--muted)]">
                {active.soNumber} · {active.customerName}{" "}
                <Tag color={statusColor[active.status]}>{active.status}</Tag>
              </p>
            </div>
            <Button
              type="primary"
              disabled={!fullyPacked || active.status === "COMPLETED"}
              onClick={async () => {
                try {
                  const done = await completePackOrder(active.id);
                  setActive(done);
                  message.success("Đã hoàn tất đóng gói");
                  void loadLists();
                } catch (error) {
                  message.error(extractError(error, "Chưa đủ hàng để hoàn tất"));
                }
              }}
            >
              Hoàn tất đóng gói
            </Button>
          </div>

          {active.status === "IN_PROGRESS" && (
            <form
              className="mb-4"
              onSubmit={(event) => {
                event.preventDefault();
                void scan();
              }}
            >
              <label className="mb-1 block text-sm text-[var(--muted)]" htmlFor="scan-input">
                Quét mã vạch / nhập SKU
              </label>
              <Input
                id="scan-input"
                ref={scanRef}
                autoFocus
                value={scanValue}
                onChange={(event) => setScanValue(event.target.value)}
                placeholder="Nhấn Enter để ghi nhận 1 đơn vị"
                className="font-mono"
              />
            </form>
          )}

          {scanError && (
            <Alert className="mb-4" type="error" showIcon message={scanError} />
          )}

          <Table
            rowKey="id"
            pagination={false}
            size="small"
            loading={loading}
            dataSource={progressItems}
            columns={[
              { title: "SKU", dataIndex: "sku", render: (v: string) => <span className="font-mono">{v}</span> },
              { title: "Sản phẩm", dataIndex: "productName" },
              {
                title: "Đã quét / Cần quét",
                render: (_, item: SalesOrderItem) => `${item.packedQty} / ${item.orderedQty}`,
              },
              {
                title: "Tiến độ",
                render: (_, item: SalesOrderItem) => {
                  const percent = item.orderedQty === 0 ? 0 : Math.round((item.packedQty / item.orderedQty) * 100);
                  return <Progress percent={percent} size="small" status={percent >= 100 ? "success" : "active"} />;
                },
              },
            ]}
          />
        </div>
      )}

      <Typography.Title level={5}>Phiếu đóng gói gần đây</Typography.Title>
      <Table
        rowKey="id"
        loading={loading}
        dataSource={rows}
        pagination={false}
        columns={[
          { title: "Số pack", dataIndex: "packNumber", render: (v: string) => <span className="font-mono">{v}</span> },
          { title: "Đơn", dataIndex: "soNumber", render: (v: string) => <span className="font-mono">{v}</span> },
          { title: "Khách", dataIndex: "customerName" },
          {
            title: "Trạng thái",
            dataIndex: "status",
            render: (value: PackOrderStatus) => <Tag color={statusColor[value]}>{value}</Tag>,
          },
          {
            title: "",
            render: (_, record) => (
              <Button size="small" onClick={() => void getPackOrder(record.id).then(setActive)}>
                Mở
              </Button>
            ),
          },
        ]}
      />
    </section>
  );
}
