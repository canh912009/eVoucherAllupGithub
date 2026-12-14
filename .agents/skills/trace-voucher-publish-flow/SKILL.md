---
name: trace-voucher-publish-flow
description: >-
  Use this skill when investigating bugs, failed deliveries, webhook errors, or
  status mismatches in the eVoucher publish and delivery lifecycle across
  cms-ui, admin-api, publish-service, push-agent, evoucher-api,
  sms-callback-receive, zalo-callback-receive, or web-hook.
---

# Quy trình truy vết lỗi phát hành eVoucher (End-to-End)

## Bước 1: Khoanh vùng điểm đứt gãy trên bản đồ luồng
1. Đọc bản đồ các service tại [service-map.md](./references/service-map.md).
2. Thu thập (hoặc hỏi người dùng nếu thiếu):
   - Mã định danh: `campaignId`, `publishId`, `voucherCode` / `serialNumber`, hoặc `requestId`.
   - Triệu chứng: trạng thái cuối cùng trên `cms-ui`, log lỗi, hoặc loại kênh gửi (SMS / Zalo / Email / External PIN / Provider như VNPT, UrBox, Watane, GiftPop, XPay).

## Bước 2: Kiểm tra lần lượt theo đúng chiều dữ liệu
1. **CMS -> Admin API**: Kiểm tra payload từ `cms-ui/src/data/delivery.ts` hoặc `campaign.ts` sang `admin-api` (`PublishController.java`, `CampaignController.java`).
2. **Hàng đợi & Worker (`publish-service`, `push-agent`)**:
   - Kiểm tra `publish-service/src/main/java/com/castis/publishservice/` (`consumer/`, `producer/`, `queue/`, `job/`, `service/`, `status/`).
   - Đối chiếu cấu hình RabbitMQ (exchange, queue, routing key, DLQ, retry) trong `application*.properties` / `application*.yml`.
   - Nếu liên quan nhà cung cấp bên thứ 3, kiểm tra thư mục tương ứng (`ur_box/`, `watane/`, `external_pin/`, `client/`).
3. **Callback & Webhook (`sms-callback-receive`, `zalo-callback-receive`, `web-hook`)**:
   - Kiểm tra mapping mã trạng thái từ nhà cung cấp về enum nội bộ.
   - Kiểm tra xử lý idempotency (callback đến lặp lại hoặc đến trước khi transaction gốc commit).
4. **Redeem / Hiển thị (`evoucher-api`, `evoucher-service-fe`, `frontend-ui`, `pos-api`)**:
   - Kiểm tra cache Redis, trạng thái đồng bộ Elasticsearch, và điều kiện hết hạn/kích hoạt.

## Bước 3: Báo cáo chẩn đoán chuẩn hóa
Luôn trình bày kết quả điều tra theo 4 mục rõ ràng:
1. **Root Cause**: File, class, phương thức và nguyên nhân gốc.
2. **Blast Radius**: Các service/luồng khác có thể chịu ảnh hưởng tương tự.
3. **Phương án sửa an toàn**: Ưu tiên tương thích ngược, không làm gãy message đang nằm trong RabbitMQ queue.
4. **Kiểm chứng & Phòng tái diễn**: Test case cần thêm + đề xuất log/metric để lần sau phát hiện sớm hơn.
