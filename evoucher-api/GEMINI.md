# evoucher-api Rules

- **Nền tảng**: Java 11, Spring Boot `2.7.11`, Maven (`.\mvnw.cmd`), package gốc `asia.castis.evoucher.api`.
- **Phiên bản API**: Ưu tiên phát triển endpoint mới trong `controller/version2/` và `service/version2/` với prefix `/v2/...`. Chỉ sửa `version1/` khi có yêu cầu tương thích ngược rõ ràng.
- **Chuẩn Controller & Response**:
  - Dùng `@Slf4j`, `@RestController`, `@RequiredArgsConstructor`, và `@Valid @RequestBody`.
  - Trả kết quả qua `ResponseData.ok(...)` (hoặc `PageResponse<T>` cho danh sách phân trang) trừ khi endpoint hiện hữu quy ước khác.
  - Xử lý lỗi bằng `ApplicationException` / `InvalidException` để `ControllerAdvisor` trả chuẩn `ErrorResponse`.
- **Dữ liệu & Đồng thời**:
  - Dùng **MapStruct** (`mapper/`) cho chuyển đổi Entity <-> DTO, **Lombok** cho boilerplate.
  - Thao tác nhạy cảm cạnh tranh (activate/redeem/trừ tồn kho) cần kiểm tra cơ chế lock **Redisson** và tính idempotent.
  - Lưu ý 2 system-scope jar trong `src/main/resources/lib/` (`urlybud.jar`, `json-simple-1.1.1.jar`) khi chạy Maven.
- **Kiểm chứng**: Chạy `.\mvnw.cmd test-compile` và `.\mvnw.cmd test` (hoặc `-Dtest=<TestClass>`) trong `evoucher-api/`.
