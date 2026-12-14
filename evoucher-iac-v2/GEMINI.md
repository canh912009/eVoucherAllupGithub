# evoucher-iac-v2 Rules (Kubernetes & Monitoring)

- **Cấu trúc**:
  - `base/monitoring/`: Stack giám sát tập trung (`fluentd`, `grafana`, `prometheus`, `namespace.yaml`).
  - `base/services/`: Manifest cho `admin-api`, `cms-ui`, `evoucher-service-be`.
- **Quy tắc thay đổi**:
  - Khi sửa `prometheus-configmap.yaml`, `fluentd-configmap.yaml`, hoặc `grafana-datasource-configmap.yaml`, kiểm tra kỹ cú pháp YAML, scrape target, và namespace để không làm gián đoạn thu thập log/metric.
  - Không commit plaintext secret/credential vào manifest.
