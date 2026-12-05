import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { AppLayout } from "./layout/AppLayout";
import { ProtectedRoute } from "./layout/ProtectedRoute";
import { LoginPage } from "./pages/LoginPage";
import { DashboardPage } from "./pages/DashboardPage";
import { WarehousesPage } from "./pages/WarehousesPage";
import { ZonesLocationsPage } from "./pages/ZonesLocationsPage";
import { ProductsPage } from "./pages/ProductsPage";
import { PurchaseOrdersPage } from "./pages/inbound/PurchaseOrdersPage";
import { ReceivingPage } from "./pages/inbound/ReceivingPage";
import { PutawayPage } from "./pages/inbound/PutawayPage";

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route element={<ProtectedRoute />}>
          <Route element={<AppLayout />}>
            <Route path="/" element={<DashboardPage />} />
            <Route path="/warehouses" element={<WarehousesPage />} />
            <Route path="/zones-locations" element={<ZonesLocationsPage />} />
            <Route path="/products" element={<ProductsPage />} />
            <Route path="/inbound/purchase-orders" element={<PurchaseOrdersPage />} />
            <Route path="/inbound/receiving" element={<ReceivingPage />} />
            <Route path="/inbound/putaway" element={<PutawayPage />} />
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
