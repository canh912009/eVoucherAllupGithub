---
name: add-evoucher-api-endpoint
description: >-
  Use this skill when adding a new REST API endpoint or modifying an existing
  voucher API flow in evoucher-api (Java 11, Spring Boot 2.7, JPA, MapStruct,
  Redisson, RabbitMQ, Elasticsearch).
---

# Quy trình thêm/sửa API trong `evoucher-api`

## Bước 1: Định vị đúng phiên bản & quy ước
1. Đọc quy ước chuẩn của module tại [api-conventions.md](./references/api-conventions.md).
2. Xác định controller mục tiêu trong `evoucher-api/src/main/java/asia/castis/evoucher/api/controller/`:
   - Ưu tiên `version2/` (URL prefix `/v2/...`) cho API mới.
   - Chỉ chỉnh sửa `version1/` nếu yêu cầu nêu rõ cần tương thích với client cũ.
3. Đọc một controller cùng nhóm (VD: `VoucherControllerV2.java` hoặc `BulkVoucherControllerV2.java`) để giữ đồng nhất annotation, logging và response wrapper.

## Bước 2: Triển khai đủ các lớp theo chuẩn package
1. **DTO (`dto/request/`, `dto/response/`)**:
   - Dùng `javax.validation.constraints.*` (`@NotNull`, `@NotBlank`, v.v.) cho trường bắt buộc.
2. **Mapper (`mapper/`)**:
   - Dùng **MapStruct** cho chuyển đổi Entity <-> DTO.
3. **Entity & Repository (`entity/`, `repository/`)**:
   - Kiểm tra query MariaDB để tránh N+1 và đảm bảo có index phù hợp cho các trường lọc phổ biến (như serial, voucher code, phone number).
4. **Service (`service/version2/` hoặc `service/`)**:
   - Nếu xử lý thao tác có tranh chấp đồng thời (activate/redeem/cấp mã), kiểm tra cơ chế distributed lock **Redisson**.
   - Nếu phát sự kiện bất đồng bộ sang `publish-service` hoặc worker khác, tuân theo cấu trúc trong `publishrequest/` và Spring AMQP (RabbitMQ).
   - Nếu dữ liệu ảnh hưởng chức năng tìm kiếm, kiểm tra đồng bộ **Elasticsearch** (`elastic/`).
5. **Exception (`exception/`)**:
   - Ném `ApplicationException` hoặc `InvalidException` để `ControllerAdvisor` trả về `ErrorResponse` nhất quán.

## Bước 3: Rà soát tác động liên service
- Tìm kiếm nhanh trong `admin-api`, `pos-api`, `external-service-api`, `cms-ui`, `frontend-ui` xem có client nào đang gọi endpoint hoặc phụ thuộc vào DTO vừa thay đổi không.

## Bước 4: Tự kiểm chứng (Bắt buộc)
1. Chạy trong thư mục `evoucher-api/`:
   - Biên dịch test: `.\mvnw.cmd test-compile`
   - Chạy unit test liên quan: `.\mvnw.cmd test -Dtest=<TenTestClass>`
2. Kiểm tra lại log không in thông tin nhạy cảm (OTP, PIN bí mật, token).
3. Tóm tắt kết quả gồm: danh sách file thay đổi, ví dụ JSON Request/Response, kết quả build/test, và dòng gợi ý bổ sung vào `evoucher-api/changelog.md`.
