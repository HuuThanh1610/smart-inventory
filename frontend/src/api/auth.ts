import { http } from "./http";
import type { ApiResponse, AuthPayload, UserSummary } from "../types/api";

export async function login(username: string, password: string): Promise<AuthPayload> {
  const { data } = await http.post<ApiResponse<AuthPayload>>("/auth/login", { username, password });
  return data.data;
}

export async function fetchMe(): Promise<UserSummary> {
  const { data } = await http.get<ApiResponse<UserSummary>>("/auth/me");
  return data.data;
}
