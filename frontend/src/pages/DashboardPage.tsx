import { Button, Progress, Segmented, Space, Table, Tag, Typography, message } from "antd";
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { downloadReport, getDashboardOverview } from "../api/dashboard";
import { extractError } from "../api/http";
import { useAuthStore } from "../store/auth-store";
import type { DashboardOverview, SalesChannel } from "../types/api";

const channelLabel: Record<SalesChannel, string> = {
  MANUAL: "Manual",
  SHOPEE: "Shopee",
  TIKTOK: "TikTok",
  LAZADA: "Lazada",
  FACEBOOK: "Facebook",
};

export function DashboardPage() {
  const warehouseId = useAuthStore((state) => state.selectedWarehouseId);
  const navigate = useNavigate();
  const [days, setDays] = useState(30);
  const [loading, setLoading] = useState(false);
  const [data, setData] = useState<DashboardOverview | null>(null);

  async function load(nextDays = days) {
    if (!warehouseId) return;
    setLoading(true);
    try {
      setData(await getDashboardOverview(nextDays, nextDays));
    } catch (error) {
      message.error(extractError(error, "Không tải được dashboard"));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void load(days);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [warehouseId]);

  if (!warehouseId) {
    return <Typography.Paragraph>Chọn kho trên thanh trên cùng trước khi xem dashboard.</Typography.Paragraph>;
  }

  const pending = data?.pendingTasks;
  const channelChart = (data?.ordersByChannel ?? []).map((item) => ({
    name: channelLabel[item.channel],
    don: item.orderCount,
  }));

  return (
    <section className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <Typography.Title level={3} className="!mb-1">
            Dashboard
          </Typography.Title>
          <Typography.Paragraph type="secondary" className="!mb-0">
            KPI theo kho đang chọn. Tồn chết giúp shop lên kế hoạch xả hàng.
          </Typography.Paragraph>
        </div>
        <Space wrap>
          <Segmented
            value={days}
            onChange={(value) => {
              const next = Number(value);
              setDays(next);
              void load(next);
            }}
            options={[
              { label: "7 ngày", value: 7 },
              { label: "30 ngày", value: 30 },
              { label: "90 ngày", value: 90 },
            ]}
          />
          <Button onClick={() => void load(days)} loading={loading}>
            Tải lại
          </Button>
        </Space>
      </div>

      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Kpi title="Tồn khả dụng" value={fmt(data?.totalAvailable)} hint={`${fmt(data?.totalOnHand)} on-hand · ${fmt(data?.totalAllocated)} giữ`} />
        <div className="border border-[var(--border)] bg-[var(--bg)] p-4">
          <p className="m-0 text-xs uppercase tracking-wide text-[var(--muted)]">Tỷ lệ lấp đầy STORAGE</p>
          <p className="m-0 mt-2 font-mono text-2xl font-semibold">{fmt(data?.warehouseUtilizationPercent)}%</p>
          <Progress
            className="!mb-0 mt-3"
            percent={Number(data?.warehouseUtilizationPercent ?? 0)}
            showInfo={false}
            strokeColor="var(--primary)"
          />
        </div>
        <button
          type="button"
          className="border border-[var(--border)] bg-[var(--bg)] p-4 text-left"
          onClick={() => navigate("/inventory/alerts")}
        >
          <p className="m-0 text-xs uppercase tracking-wide text-[var(--muted)]">Cảnh báo</p>
          <p className="m-0 mt-2 font-mono text-2xl font-semibold">
            {data?.lowStockCount ?? 0} / {data?.expiringBatchCount ?? 0}
          </p>
          <p className="m-0 mt-2 text-sm text-[var(--muted)]">Sắp hết / sắp hết hạn — mở alerts</p>
        </button>
        <div className="border border-[var(--border)] bg-[var(--bg)] p-4">
          <p className="m-0 text-xs uppercase tracking-wide text-[var(--muted)]">Việc cần xử lý</p>
          <p className="m-0 mt-2 text-sm">
            Put-away {pending?.putawayPending ?? 0} · Pick {pending?.pickPending ?? 0}
          </p>
          <p className="m-0 mt-1 text-sm">
            Pack {pending?.packInProgress ?? 0} · Hoàn {pending?.returnPending ?? 0} · Kiểm kê {pending?.cycleCountPendingApproval ?? 0}
          </p>
        </div>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="border border-[var(--border)] bg-[var(--bg)] p-4">
          <Typography.Title level={5}>Nhập vs Xuất theo ngày</Typography.Title>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data?.inboundOutboundTrend ?? []}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Legend />
                <Bar dataKey="inboundQty" name="Nhập" fill="oklch(0.450 0.110 150)" />
                <Bar dataKey="outboundQty" name="Xuất" fill="oklch(0.500 0.185 13.5)" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
        <div className="border border-[var(--border)] bg-[var(--bg)] p-4">
          <Typography.Title level={5}>Đơn theo kênh bán</Typography.Title>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={channelChart} layout="vertical" margin={{ left: 24 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
                <XAxis type="number" allowDecimals={false} />
                <YAxis type="category" dataKey="name" width={80} />
                <Tooltip />
                <Bar dataKey="don" name="Đơn" fill="oklch(0.400 0.080 245)" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="border border-[var(--border)] bg-[var(--bg)] p-4">
          <Typography.Title level={5}>Top 5 hàng bán chạy</Typography.Title>
          <Table
            rowKey="productId"
            size="small"
            pagination={false}
            loading={loading}
            dataSource={data?.topMovingSkus ?? []}
            columns={[
              { title: "SKU", dataIndex: "sku", render: (v: string) => <span className="font-mono">{v}</span> },
              { title: "Tên", dataIndex: "productName" },
              { title: "Đã xuất", dataIndex: "shippedQty" },
            ]}
          />
        </div>
        <div className="border border-[var(--border)] bg-[var(--bg)] p-4">
          <div className="mb-3 flex items-center justify-between gap-3">
            <Typography.Title level={5} className="!mb-0">
              Hàng tồn chết
            </Typography.Title>
            <Button
              size="small"
              onClick={async () => {
                try {
                  await downloadReport(`/reports/dead-stock/export?format=xlsx&days=${days}`, `dead-stock-${days}d.xlsx`);
                } catch (error) {
                  message.error(extractError(error, "Không xuất được Excel"));
                }
              }}
            >
              Xuất Excel Dead Stock
            </Button>
          </div>
          <Table
            rowKey="productId"
            size="small"
            pagination={false}
            loading={loading}
            dataSource={data?.deadStock ?? []}
            columns={[
              { title: "SKU", dataIndex: "sku", render: (v: string) => <span className="font-mono">{v}</span> },
              { title: "Tên", dataIndex: "productName" },
              { title: "Tồn", dataIndex: "totalOnHand" },
              {
                title: "Xuất gần nhất",
                dataIndex: "lastShippedAt",
                render: (value?: string | null) => value ? value.slice(0, 10) : <Tag>Chưa xuất</Tag>,
              },
            ]}
          />
        </div>
      </div>
    </section>
  );
}

function Kpi({ title, value, hint }: { title: string; value: string; hint: string }) {
  return (
    <div className="border border-[var(--border)] bg-[var(--bg)] p-4">
      <p className="m-0 text-xs uppercase tracking-wide text-[var(--muted)]">{title}</p>
      <p className="m-0 mt-2 font-mono text-2xl font-semibold">{value}</p>
      <p className="m-0 mt-2 text-sm text-[var(--muted)]">{hint}</p>
    </div>
  );
}

function fmt(value?: number) {
  if (value == null) return "0";
  return Number(value).toLocaleString("vi-VN");
}
