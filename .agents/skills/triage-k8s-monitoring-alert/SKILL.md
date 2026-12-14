---
name: triage-k8s-monitoring-alert
description: >-
  Use this skill when diagnosing production or staging alerts, high CPU/memory,
  pod restarts, slow queries, or error spikes reported from Prometheus, Grafana,
  or Fluentd logs in the eVoucher Kubernetes environment (evoucher-iac /
  evoucher-iac-v2).
---

# Quy trình phân tích sự cố từ Monitoring (Prometheus / Grafana / Fluentd)

## Bước 1: Ánh xạ Alert / Log về đúng Service & Manifest
1. Từ tên pod/deployment/label trong alert hoặc log Fluentd, xác định:
   - Thư mục source code tương ứng ở gốc repo (VD: `evoucher-api`, `admin-api`, `publish-service`, `cms-ui`).
   - Manifest K8s tương ứng trong `evoucher-iac/base/<service>/`, `evoucher-iac/overlays/{dev,prod}/`, hoặc `evoucher-iac-v2/base/services/<service>/`.
2. Nếu alert xuất phát từ rule Prometheus hoặc thiếu log Fluentd, kiểm tra cấu hình trong `evoucher-iac-v2/base/monitoring/` (`prometheus/prometheus-configmap.yaml`, `fluentd/fluentd-configmap.yaml`, `grafana/grafana-datasource-configmap.yaml`).

## Bước 2: Phân loại nhanh nguyên nhân theo triệu chứng
- **OOMKilled / High Memory / CPU Throttling**:
  - Đối chiếu `resources.requests/limits` và `JAVA_OPTS` (`-Xmx`, GC) trong Deployment YAML với tác vụ nặng (export Excel/CSV, bulk voucher, xử lý batch ở `publish-service`).
- **5xx Spike / Timeout / Readiness Probe Fail**:
  - Kiểm tra cấu hình connection pool MariaDB (HikariCP), Redis/Redisson timeout, RabbitMQ consumer concurrency/prefetch, và timeout gọi đối tác ngoài (`VNPT`, `UrBox`, `Watane`, `GiftPop`, `XPay`).
- **Queue Backlog tăng cao**:
  - Kiểm tra `publish-service/consumer/`, tốc độ xử lý downstream (`push-agent`), và lỗi lặp vô hạn do không nack/đẩy vào DLQ.

## Bước 3: Đề xuất hành động 2 tầng (Mitigation + Root Fix)
1. **Giảm thiểu tác động tức thời (Mitigation)**: Các bước an toàn để hệ thống ổn định lại (scale replica, tạm dừng job, điều chỉnh config ở `dev` trước khi áp dụng `prod`).
2. **Sửa lỗi tận gốc (Root Fix)**: Chỉ rõ code/config cần sửa, kèm đề xuất bổ sung metric/alert hoặc test để ngăn sự cố lặp lại.
3. **An toàn Production**: Không tự ý chỉnh sửa `evoucher-iac/overlays/prod/` khi chưa có xác nhận rõ ràng của người dùng.
