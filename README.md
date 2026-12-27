# KHO CỦA TÔI — Android MVP

Ứng dụng Android quản lý hàng hóa cá nhân, lưu dữ liệu cục bộ trên thiết bị.

## Tính năng MVP
- Thêm / sửa / xóa mặt hàng
- Mã hàng duy nhất
- Tên, nhóm hàng, số lượng, đơn vị, vị trí tự do, ghi chú
- Tìm theo tên, mã hoặc vị trí
- Một mã hàng tương ứng một vị trí
- Room/SQLite, dùng offline

## Tạo APK tự động — không cần tự viết code
Gói này có sẵn GitHub Actions workflow tại `.github/workflows/build-apk.yml`.

1. Đăng nhập hoặc tạo tài khoản GitHub.
2. Tạo repository mới, ví dụ `kho-cua-toi`.
3. Giải nén ZIP này trên máy tính.
4. Đưa toàn bộ nội dung bên trong thư mục `KhoCuaToi` lên repository GitHub và commit lên nhánh `main`.
5. Mở tab **Actions** của repository. Chọn workflow **Build KHO CUA TOI APK**.
6. Chọn **Run workflow** nếu workflow chưa tự chạy sau khi push.
7. Chờ workflow hoàn tất thành công. Mở lần chạy đó, kéo xuống **Artifacts**, tải `KHO-CUA-TOI-debug-apk`.
8. Giải nén artifact để lấy `app-debug.apk`, chuyển file sang điện thoại Android và mở để cài đặt.

## Yêu cầu khi cài APK
Android có thể yêu cầu cho phép cài ứng dụng từ nguồn này. Chỉ bật quyền cho ứng dụng quản lý file/trình duyệt mà bạn dùng để mở APK nếu bạn tin cậy nguồn file.

## Cấu hình
- Application ID: `vn.khocuattoi.app`
- Tên hiển thị: `KHO CỦA TÔI`
- Version: `1.0`
- Min Android: Android 7.0 (API 24)
- Build: Debug APK, chưa ký phát hành (release signing).

## Lưu ý quan trọng
- Đây là mã nguồn MVP kèm quy trình build tự động, không phải APK đã biên dịch.
- APK debug phù hợp cài thử cá nhân; chưa phải bản phát hành Play Store.
- Dữ liệu nằm trong vùng lưu trữ riêng của ứng dụng. Gỡ cài đặt hoặc xóa dữ liệu ứng dụng có thể làm mất dữ liệu.
- Chưa có quét mã QR/mã vạch, xuất Excel, sao lưu ngoài thiết bị, hoặc lịch sử nhập xuất.
