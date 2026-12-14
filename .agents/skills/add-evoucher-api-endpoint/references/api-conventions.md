# evoucher-api Conventions Reference

## Cấu trúc package (`asia.castis.evoucher.api`)
- `controller/version1/` & `controller/version2/`: REST endpoints (`/v2/vouchers`, `/v2/bulk-vouchers`, v.v.)
- `service/` & `service/version2/`: Nghiệp vụ cốt lõi
- `dto/request/`, `dto/response/`, `dto/otpservice/`: Request/Response DTO
- `entity/`, `repository/`: Spring Data JPA (MariaDB)
- `mapper/`: MapStruct mappers
- `elastic/`: Elasticsearch documents & enums
- `publishrequest/`: Tương tác RabbitMQ cho luồng phát hành
- `exception/`:
  - `ControllerAdvisor`: `@RestControllerAdvice` xử lý `MethodArgumentNotValidException`, `ApplicationException`, `HttpMessageNotReadableException`, `Exception`
  - `ErrorResponse(code, message)`
  - `ApplicationException`, `InvalidException`
- `interceptor/`, `config/`, `utils/`, `common/enums/`: Cấu hình bảo mật, interceptor, hằng số (`Constant.gson`)

## Pattern Controller V2 chuẩn (tham chiếu `VoucherControllerV2.java`)
- Annotation lớp: `@Slf4j`, `@RestController`, `@RequestMapping("/v2/...")`, `@RequiredArgsConstructor`.
- Validate đầu vào bằng `@Valid @RequestBody`.
- Kiểu trả về chuẩn:
  - Đơn lẻ: `ResponseData<T>` thông qua `ResponseData.ok(payload)`
  - Phân trang: `ResponseData<PageResponse<T>>`
- Lưu ý Maven:
  - Có 2 thư viện `scope=system` nằm tại `evoucher-api/src/main/resources/lib/urlybud.jar` và `json-simple-1.1.1.jar`.
