import {
  AppstoreOutlined,
  AuditOutlined,
  DashboardOutlined,
  ExportOutlined,
  InboxOutlined,
  ImportOutlined,
  LogoutOutlined,
  ShopOutlined,
  StockOutlined,
} from "@ant-design/icons";
import { Button, Layout, Menu, Typography } from "antd";
import { Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuthStore } from "../store/auth-store";
import { WarehouseSwitcher } from "./WarehouseSwitcher";

const { Header, Sider, Content } = Layout;

const items = [
  { key: "/", icon: <DashboardOutlined />, label: "Dashboard" },
  { key: "/warehouses", icon: <ShopOutlined />, label: "Warehouses" },
  { key: "/zones-locations", icon: <InboxOutlined />, label: "Zones & Locations" },
  { key: "/products", icon: <AppstoreOutlined />, label: "Products" },
  {
    key: "inbound",
    icon: <ImportOutlined />,
    label: "Inbound",
    children: [
      { key: "/inbound/purchase-orders", label: "Purchase Orders" },
      { key: "/inbound/receiving", label: "Receiving / GRN" },
      { key: "/inbound/putaway", label: "Put-away" },
    ],
  },
  {
    key: "inventory",
    icon: <StockOutlined />,
    label: "Inventory",
    children: [
      { key: "/inventory/stocks", label: "Tồn kho" },
      { key: "/inventory/movements", label: "Sổ cái" },
      { key: "/inventory/transfers", label: "Chuyển kho" },
      { key: "/inventory/alerts", label: "Cảnh báo" },
    ],
  },
  {
    key: "outbound",
    icon: <ExportOutlined />,
    label: "Outbound",
    children: [
      { key: "/outbound/sales-orders", label: "Đơn xuất hàng" },
      { key: "/outbound/picking", label: "Lấy hàng" },
      { key: "/outbound/packing", label: "Đóng gói" },
      { key: "/outbound/shipping", label: "Xuất kho" },
    ],
  },
  {
    key: "returns-audit",
    icon: <AuditOutlined />,
    label: "Hoàn hàng & Kiểm kê",
    children: [
      { key: "/returns", label: "Hàng hoàn / RMA" },
      { key: "/cycle-counts", label: "Kiểm kê kho" },
    ],
  },
];

export function AppLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const user = useAuthStore((state) => state.user);
  const clear = useAuthStore((state) => state.clear);

  return (
    <Layout className="min-h-screen">
      <Sider
        width={240}
        style={{ background: "var(--sidebar)", position: "sticky", top: 0, height: "100vh" }}
      >
        <div className="px-5 py-5 text-[var(--sidebar-ink)]">
          <p className="m-0 font-mono text-xs tracking-wide text-white/60">WMS · SME</p>
          <p className="m-0 mt-1 text-lg font-semibold">FastKho</p>
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          defaultOpenKeys={["inbound", "inventory", "outbound", "returns-audit"]}
          items={items}
          onClick={({ key }) => {
            if (key.startsWith("/")) {
              navigate(key);
            }
          }}
          style={{ background: "transparent", borderInlineEnd: "none" }}
        />
      </Sider>
      <Layout>
        <Header
          className="flex items-center justify-between gap-4 border-b px-6"
          style={{
            background: "var(--bg)",
            borderColor: "var(--border)",
            height: 64,
            lineHeight: "64px",
            paddingInline: 24,
          }}
        >
          <WarehouseSwitcher />
          <div className="flex items-center gap-4">
            <div className="leading-tight text-right">
              <Typography.Text strong>{user?.fullName}</Typography.Text>
              <div className="font-mono text-xs text-[var(--muted)]">{user?.role}</div>
            </div>
            <Button
              icon={<LogoutOutlined />}
              onClick={() => {
                clear();
                navigate("/login");
              }}
            >
              Đăng xuất
            </Button>
          </div>
        </Header>
        <Content className="p-6" style={{ background: "var(--surface)" }}>
          <div className="mx-auto max-w-6xl">
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  );
}
