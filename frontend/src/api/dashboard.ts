import { http } from "./http";
import type { ApiResponse, DashboardOverview } from "../types/api";

export async function getDashboardOverview(days = 30, deadStockDays = 30): Promise<DashboardOverview> {
  const { data } = await http.get<ApiResponse<DashboardOverview>>("/dashboard/overview", {
    params: { days, deadStockDays },
  });
  return data.data;
}

export async function downloadReport(path: string, filename: string): Promise<void> {
  const response = await http.get<Blob>(path, { responseType: "blob" });
  const blob = new Blob([response.data]);
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}
