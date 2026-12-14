# Bản đồ luồng Microservices — eVoucherAllupGithub

## 1. Luồng Quản trị & Phát hành Voucher
`cms-ui` (Next.js)
  -> `admin-api` (`CampaignController`, `PublishController`, `ExternalPinUploadController`, `GoodsController`, `StockController`)
  -> RabbitMQ / Service call
  -> `publish-service` (`com.castis.publishservice`: `consumer`, `producer`, `queue`, `job`, `ur_box`, `watane`, `external_pin`)
  -> `push-agent` (gửi tin SMS/Zalo/Notification)
  -> `sms-callback-receive` / `zalo-callback-receive` / `web-hook` (nhận kết quả giao tin & cập nhật trạng thái)

## 2. Luồng Người dùng cuối & Sử dụng Voucher (Redeem)
`frontend-ui` (React) / `pos-api` / `external-service-api` / `partner-service`
  -> `evoucher-api` (`asia.castis.evoucher.api`: `VoucherControllerV2`, `BulkVoucherControllerV2`, `ChoiceVoucherControllerV2`, `VnptVoucherControllerV2`, `PreCheckController`, `PublishController`)
  -> `otp-service` (xác thực OTP)
  -> `evoucher-service-be` / `evoucher-service-fe`
  -> MariaDB + Redis/Redisson + Elasticsearch + `evoucher-image-server` (NestJS) + `shortlink-service`

## 3. Hạ tầng & Giám sát
- `evoucher-iac/base/` & `evoucher-iac/overlays/{dev,prod}/`
- `evoucher-iac-v2/base/monitoring/`: `prometheus/`, `grafana/`, `fluentd/`
- `evoucher-iac-v2/base/services/`: `admin-api/`, `cms-ui/`, `evoucher-service-be/`
