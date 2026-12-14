# Bộ Khung AI Chuẩn Cho `eVoucherAllupGithub`

Thư mục `.agents/` và các file `GEMINI.md` được cấu hình để chuẩn hóa việc phát triển tính năng, maintain, và giám sát an toàn bằng AI trong toàn bộ monorepo.

## 1. Rules (`GEMINI.md`) — Tự động nạp theo thư mục
- Gốc dự án: `GEMINI.md` (bản đồ 19 module, quy tắc Java 11 / Spring Boot 2.7, bảo mật, contract chéo).
- Cục bộ theo module:
  - `evoucher-api/GEMINI.md`
  - `admin-api/GEMINI.md`
  - `cms-ui/GEMINI.md`
  - `evoucher-iac/GEMINI.md`
  - `evoucher-iac-v2/GEMINI.md`

## 2. Skills (`.agents/skills/`) — Tự kích hoạt khi đúng ngữ cảnh
| Skill | Mục đích | Khi nào gọi |
| :--- | :--- | :--- |
| `add-evoucher-api-endpoint` | Thêm/sửa REST API v2 chuẩn trong `evoucher-api` | Phát triển tính năng API voucher |
| `add-cms-feature` | Thêm/sửa màn hình, bảng, form, React Query & i18n ở `cms-ui` | Phát triển tính năng CMS |
| `trace-voucher-publish-flow` | Truy vết lỗi phát hành xuyên service (CMS -> Admin -> MQ -> Publish -> Callback) | Debug / Maintain luồng phát hành |
| `triage-k8s-monitoring-alert` | Chẩn đoán alert/log từ Prometheus, Grafana, Fluentd và K8s manifests | Xử lý sự cố vận hành |

## 3. Workflows đa agent (`.agents/workflows/`)
Yêu cầu AI chạy bằng `run_workflow`:
- `cross_service_impact.py`: Quét song song nhiều service để đánh giá tác động và lập kế hoạch triển khai.
- `multi_service_pr_review.py`: Review song song theo 3 góc nhìn (Security, Performance/Concurrency, Contract Compatibility).

## 4. Guardrail Hooks (`.agents/hooks.json`)
- **`protect-prod-and-dangerous-cmd` (`PreToolUse`)**:
  - Tự động **chặn (`deny`)** các lệnh nguy hiểm (`git push --force`, `DROP TABLE`, `kubectl delete`, ...).
  - Yêu cầu **xác nhận trực tiếp (`force_ask`)** khi AI định sửa `overlays/prod/**`, `.env.production`, `sa.json`, `ss.json`.
- **`require-verify-before-stop` (`Stop`)**:
  - Nhắc AI kiểm chứng build/test nếu phát hiện có file `.java`/`.ts`/`.tsx`/`.js` đang thay đổi trong workspace (tự động bỏ qua khi `continuationActive=true` để tránh lặp vô hạn).

> Có thể tạm tắt bất kỳ hook nào bằng cách đổi `"enabled": false` trong `.agents/hooks.json`.

## 5. Gợi ý quy trình hằng ngày
1. **Tính năng mới phức tạp**: Dùng `/grill-me` -> `/plan` -> chạy `cross_service_impact.py` -> triển khai theo Skill -> review bằng `multi_service_pr_review.py`.
2. **Maintain / Bugfix**: Dán log/alert -> dùng Skill `trace-voucher-publish-flow` hoặc `triage-k8s-monitoring-alert` -> viết test tái hiện -> sửa gọn -> chạy `/learn` để lưu lại bài học mới.
3. **Giám sát định kỳ**: Dùng `/automation` để tạo cron job kiểm tra git log/changelog/rủi ro hạ tầng mỗi sáng (lưu ở `~/.gemini/config/sidecars/`).
