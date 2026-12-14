# cms-ui Rules

- **Nền tảng**: Next.js `13.2.4` (Pages Router trong `src/pages/`), React 18, TypeScript 5, Tailwind CSS 3.
- **Package Manager**: Luôn dùng **`yarn`** (theo `yarn.lock`). Không dùng `npm install` để tránh lệch lockfile.
- **Data Fetching & State**:
  - Dùng `react-query` **v3** (`useQuery`, `useMutation`, `useQueryClient`) theo pattern hiện có trong `src/data/` (VD: `src/data/campaign.ts`, `src/data/client/crud-client.ts`, `src/data/client/api-endpoints.ts`).
  - Dùng `mapPaginatorData` (`@/utils/data-mappers-ev`) cho dữ liệu phân trang.
  - Dùng `react-hook-form` + `yup` cho form, `jotai` cho client state, `react-toastify` cho thông báo.
- **Đa ngôn ngữ (i18n)**: Không hardcode chuỗi UI; dùng `useTranslation()` (`react-i18next` / `next-i18next`) và bổ sung đủ key dịch cho mọi label/thông báo mới.
- **File nhạy cảm**: Không chỉnh sửa hay commit thay đổi vào `.env.production`, `sa.json`, `ss.json`.
- **Kiểm chứng**: Chạy `npx tsc --noEmit` hoặc `yarn build` trong `cms-ui/` sau khi sửa TypeScript.
