# admin-api Rules

- **Nền tảng**: Java 11, Spring Boot `2.7.11`, Maven (`.\mvnw.cmd`), groupId `com.evoucher`.
- **Cơ sở dữ liệu & Test**: MariaDB ở runtime, có sẵn **H2** (`scope=test`) cho unit/slice test. Tránh N+1 query JPA trên các màn hình tìm kiếm CMS (`CmsSearchController`, `CampaignController`, `PublishController`).
- **Tác động sang CMS**: `admin-api` phục vụ trực tiếp `cms-ui`. Mọi thay đổi field request/response, phân trang, hoặc mã lỗi phải đối chiếu với `cms-ui/src/data/` và `cms-ui/src/types/`.
- **Tích hợp nhà cung cấp**: Chú ý giữ tách biệt rõ các controller/service theo provider (`VnptEPay`, `VnptProvider`, `XPayProvider`, `GiftPop`, `UrBox`, `Watane`).
- **Kiểm chứng**: Chạy `.\mvnw.cmd test-compile` và `.\mvnw.cmd test` trong `admin-api/`.
