# evoucher-iac Rules (Kubernetes / Kustomize)

- **Cấu trúc**:
  - `base/`: Manifest chung cho tất cả microservices và stack monitoring (`fluentd`, `grafana`, `prometheus`, `kube-state-metrics`, `metrics-server`).
  - `overlays/dev/`: Cấu hình môi trường phát triển/staging.
  - `overlays/prod/`: Cấu hình **Production** — KHÔNG tự ý chỉnh sửa nếu người dùng chưa yêu cầu và xác nhận rõ ràng.
- **Quy tắc thay đổi**:
  - Mọi thay đổi config/resource/image tag nên áp dụng và kiểm tra trước ở `overlays/dev/` trước khi đề xuất lên `overlays/prod/`.
  - Không commit plaintext secret vào ConfigMap/Deployment YAML.
  - Kiểm tra YAML hợp lệ và đối chiếu với `evoucher-iac-v2/` nếu service đã được quản lý ở v2.
