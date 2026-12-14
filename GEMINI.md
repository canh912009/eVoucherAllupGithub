# eVoucherAllupGithub — Workspace Rules

## 1. Kiến trúc tổng thể (19 modules)
- **Java 11 / Spring Boot 2.7.x (Maven `./mvnw.cmd`)**:
  - Core APIs: `evoucher-api` (`asia.castis.evoucher.api`), `admin-api` (`com.evoucher`), `pos-api`, `external-service-api`
  - Async / Messaging / Integrations: `publish-service` (`com.castis.publishservice`), `push-agent`, `otp-service`, `partner-service`, `web-hook`
  - Service layer & Callbacks: `evoucher-service-be`, `evoucher-service-fe`, `sms-callback-receive`, `zalo-callback-receive`
- **Frontend & Node.js / TypeScript**:
  - `cms-ui`: Next.js 13.2 (Pages Router) + TypeScript 5 + Tailwind CSS + React Query v3 + React Hook Form + Yup + next-i18next (`yarn`)
  - `frontend-ui`: React 18 (CRA) + MUI + AntD
  - `evoucher-image-server`: NestJS 9 + TypeScript + Jest
- **Hạ tầng & Tiện ích**:
  - `evoucher-iac` (`base/` + `overlays/dev`, `overlays/prod`) & `evoucher-iac-v2` (`base/monitoring/` gồm Prometheus, Grafana, Fluentd; `base/services/`)
  - `shortlink-service`

## 2. Quy tắc bắt buộc toàn dự án
1. **Đúng phiên bản nền tảng**: Các service Java chạy **Java 11 + Spring Boot 2.7.x** — luôn dùng `javax.*` (VD: `javax.validation.Valid`), KHÔNG tự ý chuyển sang `jakarta.*`.
2. **An toàn cấu hình & Secret**: Không hardcode mật khẩu/token/API key. Không tự ý sửa `evoucher-iac/overlays/prod/**`, `.env.production`, `sa.json`, `ss.json` khi chưa có xác nhận rõ ràng của người dùng.
3. **Kiểm tra chéo Contract API**: Khi thay đổi DTO, URL, mã lỗi, hoặc RabbitMQ message ở một backend service (`admin-api`, `evoucher-api`, `publish-service`), bắt buộc rà soát các service tiêu thụ (`cms-ui`, `frontend-ui`, `pos-api`, `external-service-api`, callback services).
4. **Kiểm chứng trước khi báo xong**: Luôn chạy lệnh build/test phù hợp ở module đã sửa (hoặc nêu rõ lý do môi trường nếu không thể chạy) trước khi kết luận hoàn thành.
5. **Tài liệu release**: Nhắc cập nhật `changelog.md` / `Release_notes.md` của module tương ứng khi có tính năng mới hoặc hotfix ảnh hưởng vận hành.

## 3. Tài nguyên AI có sẵn trong repo
- **Skills** (`.agents/skills/`): `add-evoucher-api-endpoint`, `add-cms-feature`, `trace-voucher-publish-flow`, `triage-k8s-monitoring-alert`
- **Workflows đa agent** (`.agents/workflows/`): `cross_service_impact.py`, `multi_service_pr_review.py`
- **Hooks bảo vệ** (`.agents/hooks.json`): chặn lệnh nguy hiểm, yêu cầu xác nhận khi sửa prod/secret, và nhắc verify test trước khi dừng.
