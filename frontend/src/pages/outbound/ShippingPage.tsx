import { Button, Form, Input, Modal, Select, Table, Tag, Typography, message } from "antd";
import { useEffect, useState } from "react";
import { createShipment, listSalesOrders, listShipments } from "../../api/outbound";
import { extractError } from "../../api/http";
import { useAuthStore } from "../../store/auth-store";
import type { Carrier, SalesOrder, Shipment } from "../../types/api";

const carrierLabel: Record<Carrier, string> = {
  GHN: "GHN",
  GHTK: "GHTK",
  SPX: "SPX",
  VIETTEL_POST: "Viettel Post",
  SELF: "Self",
};

export function ShippingPage() {
  const warehouseId = useAuthStore((state) => state.selectedWarehouseId);
  const [packed, setPacked] = useState<SalesOrder[]>([]);
  const [shipments, setShipments] = useState<Shipment[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [carrier, setCarrier] = useState<Carrier | undefined>();
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [selected, setSelected] = useState<SalesOrder | null>(null);
  const [form] = Form.useForm();

  async function load(nextPage = page, nextCarrier = carrier) {
    if (!warehouseId) return;
    setLoading(true);
    try {
      const [ready, history] = await Promise.all([
        listSalesOrders({ status: "PACKED", size: 50 }),
        listShipments({ carrier: nextCarrier, page: nextPage - 1, size: 10 }),
      ]);
      setPacked(ready.items);
      setShipments(history.items);
      setTotal(history.totalElements);
    } catch (error) {
      message.error(extractError(error, "Không tải được vận đơn"));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    setPage(1);
    void load(1, carrier);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [warehouseId]);

  if (!warehouseId) {
    return <Typography.Paragraph>Chọn kho trước khi xuất hàng.</Typography.Paragraph>;
  }

  return (
    <section>
      <div className="mb-4">
        <Typography.Title level={3} className="!mb-1">
          Xuất kho & Vận đơn
        </Typography.Title>
        <Typography.Paragraph type="secondary" className="!mb-0">
          Đơn PACKED chờ xuất. Tạo vận đơn sẽ trừ tồn allocated tại PACKING.
        </Typography.Paragraph>
      </div>

      <Typography.Title level={5}>Chờ xuất</Typography.Title>
      <Table
        rowKey="id"
        loading={loading}
        dataSource={packed}
        pagination={false}
        className="mb-8"
        columns={[
          { title: "Số SO", dataIndex: "soNumber", render: (v: string) => <span className="font-mono">{v}</span> },
          { title: "Khách", dataIndex: "customerName" },
          { title: "Kênh", dataIndex: "channel" },
          {
            title: "",
            render: (_, record) => (
              <Button
                size="small"
                type="primary"
                onClick={() => {
                  setSelected(record);
                  form.resetFields();
                  form.setFieldsValue({ carrier: "GHN" });
                  setOpen(true);
                }}
              >
                Tạo vận đơn & Xuất kho
              </Button>
            ),
          },
        ]}
      />

      <div className="mb-4 flex items-center justify-between gap-4">
        <Typography.Title level={5} className="!mb-0">
          Lịch sử vận đơn
        </Typography.Title>
        <Select
          allowClear
          placeholder="Đơn vị vận chuyển"
          style={{ width: 220 }}
          value={carrier}
          onChange={(value) => {
            setCarrier(value);
            setPage(1);
            void load(1, value);
          }}
          options={Object.entries(carrierLabel).map(([value, label]) => ({ value, label }))}
        />
      </div>
      <Table
        rowKey="id"
        loading={loading}
        dataSource={shipments}
        pagination={{
          current: page,
          total,
          pageSize: 10,
          onChange: (next) => {
            setPage(next);
            void load(next, carrier);
          },
        }}
        columns={[
          { title: "Số SHP", dataIndex: "shipmentNumber", render: (v: string) => <span className="font-mono">{v}</span> },
          { title: "Đơn", dataIndex: "soNumber", render: (v: string) => <span className="font-mono">{v}</span> },
          { title: "Khách", dataIndex: "customerName" },
          {
            title: "Carrier",
            dataIndex: "carrier",
            render: (value: Carrier) => <Tag>{carrierLabel[value]}</Tag>,
          },
          { title: "Mã vận đơn", dataIndex: "trackingNumber", render: (v: string) => <span className="font-mono">{v}</span> },
          { title: "Xuất lúc", dataIndex: "shippedAt" },
        ]}
      />

      <Modal
        title={selected ? `Xuất ${selected.soNumber}` : "Tạo vận đơn"}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => form.submit()}
        destroyOnClose
      >
        <Form
          form={form}
          layout="vertical"
          onFinish={async (values: { carrier: Carrier; trackingNumber: string }) => {
            if (!selected) return;
            try {
              await createShipment({
                salesOrderId: selected.id,
                carrier: values.carrier,
                trackingNumber: values.trackingNumber,
              });
              message.success("Đã xuất kho");
              setOpen(false);
              void load(page, carrier);
            } catch (error) {
              message.error(extractError(error, "Không xuất được kho"));
            }
          }}
        >
          <Form.Item name="carrier" label="Đơn vị vận chuyển" rules={[{ required: true }]}>
            <Select options={Object.entries(carrierLabel).map(([value, label]) => ({ value, label }))} />
          </Form.Item>
          <Form.Item name="trackingNumber" label="Mã vận đơn" rules={[{ required: true }]}>
            <Input className="font-mono" />
          </Form.Item>
        </Form>
      </Modal>
    </section>
  );
}
