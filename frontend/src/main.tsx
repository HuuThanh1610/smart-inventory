import React from "react";
import ReactDOM from "react-dom/client";
import { ConfigProvider } from "antd";
import App from "./App";
import "./index.css";

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <ConfigProvider
      theme={{
        token: {
          colorPrimary: "oklch(0.500 0.185 13.5)",
          colorText: "oklch(0.220 0.020 13.5)",
          colorBgLayout: "oklch(1.000 0.000 0)",
          fontFamily: '"IBM Plex Sans", system-ui, sans-serif',
          borderRadius: 6,
        },
      }}
    >
      <App />
    </ConfigProvider>
  </React.StrictMode>,
);
