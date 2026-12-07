import { Button, Form, Input, Typography, message } from "antd";
import { useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { login } from "../api/auth";
import { extractError } from "../api/http";
import { useAuthStore } from "../store/auth-store";

export function LoginPage() {
  const navigate = useNavigate();
  const accessToken = useAuthStore((state) => state.accessToken);
  const hasHydrated = useAuthStore((state) => state.hasHydrated);
  const setSession = useAuthStore((state) => state.setSession);
  const [loading, setLoading] = useState(false);

  if (!hasHydrated) {
    return null;
  }

  if (accessToken) {
    return <Navigate to="/" replace />;
  }

  return (
    <div className="grid min-h-screen lg:grid-cols-[minmax(0,1fr)_420px]">
      <aside className="hidden bg-[var(--sidebar)] px-16 py-16 text-[var(--sidebar-ink)] lg:flex lg:flex-col lg:justify-between">
        <div>
          <p className="font-mono text-xs tracking-[0.2em] text-white/55">MULTI-WAREHOUSE WMS</p>
          <h1 className="mt-4 max-w-md text-balance text-4xl font-semibold leading-tight">
            FastKho — chọn đúng kho, làm đúng việc.
          </h1>
          <p className="mt-6 max-w-sm text-base text-white/70">
            Đăng nhập để quản lý kho, zone, bin location và master data sản phẩm trong phạm vi được gán.
          </p>
        </div>
        <p className="font-mono text-xs text-white/45">FastKho · Tồn kho realtime · Chuyển kệ / liên kho</p>
      </aside>
      <main className="flex items-center justify-center bg-[var(--bg)] px-8 py-16">
        <div className="w-full max-w-sm">
          <Typography.Title level={3} className="!mb-1">
            Đăng nhập
          </Typography.Title>
          <Typography.Paragraph type="secondary">
            Dùng tài khoản vận hành. SUPER_ADMIN thấy mọi kho; manager chỉ thấy kho được gán.
          </Typography.Paragraph>
          <Form
            layout="vertical"
            requiredMark={false}
            onFinish={async (values: { username: string; password: string }) => {
              setLoading(true);
              try {
                const payload = await login(values.username, values.password);
                setSession(payload.accessToken, payload.refreshToken, payload.user);
                message.success("Đăng nhập thành công");
                navigate("/");
              } catch (error) {
                message.error(extractError(error, "Sai tài khoản hoặc mật khẩu"));
              } finally {
                setLoading(false);
              }
            }}
          >
            <Form.Item name="username" label="Tên đăng nhập" rules={[{ required: true, message: "Nhập username" }]}>
              <Input autoComplete="username" size="large" />
            </Form.Item>
            <Form.Item name="password" label="Mật khẩu" rules={[{ required: true, message: "Nhập mật khẩu" }]}>
              <Input.Password autoComplete="current-password" size="large" />
            </Form.Item>
            <Button type="primary" htmlType="submit" size="large" block loading={loading}>
              Vào hệ thống
            </Button>
          </Form>
          <p className="mt-6 font-mono text-xs text-[var(--muted)]">
            admin / Admin@123 · manager_hcm / Manager@123
          </p>
        </div>
      </main>
    </div>
  );
}
