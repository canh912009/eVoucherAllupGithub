---
name: add-cms-feature
description: >-
  Use this skill when adding or modifying screens, tables, forms, or API
  integrations in cms-ui (Next.js 13 Pages Router, TypeScript, React Query v3,
  React Hook Form + Yup, Tailwind CSS, next-i18next).
---

# Quy trình phát triển tính năng trong `cms-ui`

## Bước 1: Kiểm tra Contract với `admin-api`
1. Xác định endpoint tương ứng trong `admin-api/src/main/java/.../controller/` (VD: `CampaignController`, `PublishController`, `GoodsController`, `StoreController`).
2. Đối chiếu chính xác tên trường JSON, tham số phân trang, và mã lỗi trả về.

## Bước 2: Cập nhật lớp Types & Data Layer
1. **Types (`cms-ui/src/types/`)**: Khai báo interface/type cho entity, query options, paginator, input payload.
2. **Endpoints (`cms-ui/src/data/client/api-endpoints.ts`)**: Thêm hằng số endpoint mới (không hardcode URL trong component).
3. **Client & Hooks (`cms-ui/src/data/<domain>.ts`)**:
   - Tham khảo mẫu [campaign.ts](../../../cms-ui/src/data/campaign.ts) sử dụng `crud-client.ts`.
   - Dùng `useQuery` / `useMutation` từ `react-query` (v3), `mapPaginatorData` (`@/utils/data-mappers-ev`), `queryClient.invalidateQueries(...)` trong `onSettled`, và `toast` từ `react-toastify`.

## Bước 3: Xây dựng UI & i18n
1. **Routes (`cms-ui/src/config/routes.ts`)**: Thêm route nếu tạo trang mới trong `src/pages/`.
2. **Components (`cms-ui/src/components/`)**:
   - Form dùng `react-hook-form` + `@hookform/resolvers/yup` + `yup`.
   - Styling dùng Tailwind CSS theo hệ thống class sẵn có của dự án.
3. **Đa ngôn ngữ (i18n)**:
   - Dùng `const { t } = useTranslation();` cho toàn bộ nhãn, tiêu đề, thông báo toast, và thông báo lỗi validate.
   - Kiểm tra file locale trong `cms-ui/public/locales/` để bổ sung đủ các ngôn ngữ dự án đang hỗ trợ.

## Bước 4: Tự kiểm chứng (Bắt buộc)
1. Không chỉnh sửa `.env.production`, `sa.json`, `ss.json`.
2. Chạy kiểm tra type & build trong `cms-ui/`:
   - `npx tsc --noEmit` (kiểm tra nhanh TypeScript)
   - `yarn build` (kiểm tra build Next.js đầy đủ khi thay đổi lớn hoặc trước khi tạo MR).
