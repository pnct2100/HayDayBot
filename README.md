# Trợ lý Hay Day cho Android

Ứng dụng Android không cần root, dùng AccessibilityService để thao tác và MediaProjection để nhận ảnh màn hình. OpenCV so khớp mẫu ảnh; ứng dụng không đọc hay sửa dữ liệu nội bộ của trò chơi.

## Tác vụ

- **Cây trồng, vật nuôi, nhà máy, đơn hàng:** thu hoạch, cho ăn, thu sản phẩm, xếp hàng sản xuất, giao đơn xe tải và bổ sung cửa hàng.
- **Tính năng mới v1.70–v1.74:** có công tắc cho Câu cá/bãi trai, Điểm đến thuyền, Khu bảo tồn, Thành thạo máy, Farm Together, Farm Pass, Thung lũng/sự kiện. Các tác vụ này chạy theo chuỗi mẫu ảnh tùy chọn do người dùng tự cấu hình; chúng tắt mặc định và không có hành động nào được định sẵn. Nếu chưa cấu hình chuỗi, ứng dụng sẽ ghi nhật ký và bỏ qua.

Chuỗi mẫu không hiểu ngữ cảnh hoặc tự chọn phần thưởng. Hãy chỉ thêm mẫu cho thao tác bạn muốn cho phép; chuỗi sẽ dừng ngay khi không tìm thấy mẫu ở bước hiện tại. Các màn hình, vật phẩm và bố cục có thể thay đổi theo phiên bản game, kích thước màn hình và tài khoản.

## Cấu hình ảnh mẫu trong ứng dụng

Mở **Cấu hình ảnh mẫu trong ứng dụng**, chọn nhóm tác vụ, rồi nhập các ảnh PNG/JPG nhỏ đã cắt từ màn hình game. Tên file phải khớp với tên mẫu hiển thị trong ứng dụng (không cần tự sửa `BotConfig.kt`). Ảnh được lưu riêng trong dữ liệu ứng dụng.

Với Câu cá, Thuyền, Khu bảo tồn, Thành thạo máy, Farm Together, Farm Pass và Thung lũng/sự kiện, nhập tên ảnh mẫu theo thứ tự thao tác, phân cách bằng dấu phẩy. Ví dụ: `fish_collect, mussel_collect`. Chỉ bật tác vụ sau khi đã nhập ảnh tương ứng và lưu chuỗi.

Các tác vụ Cây trồng, Vật nuôi, Nhà máy và Đơn hàng cũng cần ảnh mẫu có đúng tên được liệt kê trong màn hình cấu hình. Ví dụ, Cây trồng dùng `harvest_ready.png`, `plot_empty.png` và ảnh hạt giống tương ứng. Bot thu hoạch bằng cách chạm trực tiếp vào cây chín; không cần ảnh nút xác nhận thu hoạch. Nếu hiệu ứng sự kiện tạm che màn hình sau khi chạm, bot đợi rồi tìm ô tiếp theo.

Có thể đặt mẫu trong `assets/templates/<category>/` thay cho nhập qua ứng dụng. Các file nhập qua ứng dụng nằm trong:

```text
/sdcard/Android/data/com.haydaybot/files/templates/<category>/<template>.png
```

Hãy dùng ảnh từ chính thiết bị sẽ chạy bot, giữ đúng tỷ lệ/kích thước hiển thị và chỉ cắt vùng đặc trưng nhỏ. Mẫu không khớp sẽ khiến bot bỏ qua bước; mẫu trùng với phần khác trên màn hình có thể khiến bot bấm nhầm.

## Biên dịch

Yêu cầu Android Studio, JDK 17 và Android SDK 34.

1. Mở thư mục dự án trong Android Studio và chờ Gradle đồng bộ.
2. Chạy `./gradlew assembleDebug` hoặc chọn **Build > Build APK(s)**.
3. APK debug nằm tại `app/build/outputs/apk/debug/app-debug.apk`.

## Thiết lập và sử dụng

1. Mở ứng dụng, cấp quyền Trợ năng và quyền chụp màn hình khi được yêu cầu.
2. Mở Hay Day, quay lại ứng dụng và chọn tác vụ muốn bật.
3. Chỉ bật các tác vụ mới sau khi đã cấu hình đúng chuỗi mẫu.
4. Nhấn **Bắt đầu**; dùng thông báo hoặc nút trong ứng dụng để dừng.

## Tinh chỉnh

Các danh sách cây trồng, máy sản xuất, nhịp chạy và độ trễ nằm trong `BotConfig.kt`. Ứng dụng lấy tối đa một ảnh màn hình mỗi 400 ms và tái sử dụng ma trận OpenCV cho cùng một khung hình để giảm cấp phát bộ nhớ và chuyển đổi ảnh lặp lại.

> Việc sử dụng bot có thể vi phạm Điều khoản dịch vụ của Supercell. Tự chịu trách nhiệm khi sử dụng.
