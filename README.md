# Hay Day Bot — ứng dụng Android

Bot tự động hóa Hay Day trên Android, không cần root. Ứng dụng dùng:

- **AccessibilityService** để thực hiện thao tác chạm và vuốt
- **MediaProjection** để chụp màn hình
- **OpenCV** để nhận diện thành phần trò chơi bằng ảnh mẫu

## Tính năng

| Tác vụ | Mô tả |
|---|---|
| 🌽 Cây trồng | Thu hoạch ô đất chín và gieo trồng theo thứ tự ưu tiên |
| 🐄 Vật nuôi | Thu sản phẩm và cho vật nuôi ăn |
| 🏭 Nhà máy | Thu sản phẩm hoàn thành và tự xếp hàng sản xuất |
| 📦 Đơn hàng | Xử lý đơn xe tải và bổ sung hàng cho cửa hàng ven đường |
| 🚢 Thuyền | Thu thưởng Boat Voyage Track, chọn điểm đến và phần thưởng theo cấu hình |
| 🎣 Câu cá | Thu cá Angus, trai/ngọc trai và nhận thưởng Fishing Skill/Fishing Book |
| 🤝 Farm Together | Chọn chế độ, đóng góp theo danh sách ưu tiên và giới hạn hằng ngày |
| 🚚 Truck Track | Tự nhận các mốc thưởng đã mở khóa |
| ⏱️ Nhịp thao tác | Có độ trễ ngẫu nhiên giữa các thao tác và thời gian nghỉ định kỳ |

Các tác vụ Boat, Fishing và Farm Together được tắt mặc định. Bật chúng trong ứng dụng sau khi chuẩn bị ảnh mẫu tương ứng. Fishing tự thu cá do Angus đánh bắt và trai; bot không tự dùng Special Lures.

## Yêu cầu để build

- Android Studio Hedgehog trở lên
- JDK 17
- Android SDK 34

## Build APK

Mở thư mục dự án bằng Android Studio, chờ Gradle đồng bộ, sau đó chọn **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

Hoặc dùng Gradle Wrapper nếu dự án có sẵn:

```bash
./gradlew assembleDebug
```

APK debug được tạo tại `app/build/outputs/apk/debug/app-debug.apk`. Có thể cài APK lên thiết bị Android để thử nghiệm.

## Thiết lập lần đầu trên điện thoại

### 1. Cấp quyền

Mở ứng dụng và cấp các quyền sau:

| Quyền | Cách cấp |
|---|---|
| Trợ năng | Cài đặt → Trợ năng → Hay Day Bot → Bật |
| Chụp màn hình | Nhấn nút trong ứng dụng và chấp thuận hộp thoại |

### 2. Thêm ảnh mẫu

Bot nhận diện thành phần trò chơi bằng cách so sánh ảnh chụp màn hình với các ảnh mẫu. Ảnh mẫu cần được chụp từ thiết bị của bạn vì vị trí và kích thước giao diện có thể khác nhau.

Nếu có bộ công cụ Python đi kèm:

```bash
python main.py --capture
python main.py --crop crops harvest_ready 120 340 48 48
```

Sao chép thư mục `templates/` vào:

```text
/sdcard/Android/data/com.haydaybot/files/templates/
```

Ứng dụng ưu tiên ảnh mẫu trong thư mục riêng trên điện thoại (`/sdcard/Android/data/com.haydaybot/files/templates/`), sau đó mới dùng ảnh đóng gói tại `assets/templates/<nhóm>/<tên>.png`. Bạn có thể thay hoặc bổ sung ảnh mẫu trên thiết bị mà không cần build lại APK.

Các ảnh mẫu tối thiểu:

| Thư mục | Tên tệp | Thành phần cần chụp |
|---|---|---|
| `crops` | `harvest_ready.png` | Ô đất sẵn sàng thu hoạch |
| `crops` | `plot_empty.png` | Ô đất trống đã cày |
| `crops` | `seed_wheat.png` | Biểu tượng hạt giống lúa mì |
| `crops` | `harvest_btn.png` | Nút thu hoạch |
| `animals` | `feed_bubble.png` | Bong bóng báo vật nuôi đói |
| `animals` | `collect_ready.png` | Sản phẩm sẵn sàng thu |
| `animals` | `feed_btn.png` | Nút cho ăn |
| `factory` | `bakery_done.png` | Dấu hiệu lò bánh hoàn thành |
| `factory` | `bakery_make.png` | Biểu tượng chọn sản xuất |
| `factory` | `bread.png` | Biểu tượng bánh mì |
| `orders` | `order_board.png` | Bảng đơn hàng |
| `orders` | `order_slot.png` | Một thẻ đơn hàng |
| `orders` | `order_fill_btn.png` | Nút giao hàng |
| `orders` | `truck_track_entry.png`, `truck_track_reward_ready.png` | Mở Truck Track và nhận mốc thưởng |
| `boat` | `boat_entry.png`, `destination_easy.png` | Nút vào bến và điểm đến ưu tiên |
| `boat` | `reward_voucher.png`, `confirm_destination.png`, `send_boat.png` | Phần thưởng và nút gửi thuyền |
| `fishing` | `angus_catch_ready.png`, `mussel_ready.png`, `pearls_ready.png` | Cá do Angus đánh bắt, trai và ngọc trai |
| `fishing` | `skill_reward_ready.png`, `fishing_book_reward_ready.png` | Thưởng Fishing Skill/Fishing Book |
| `farm_together` | `event_entry.png`, `request_wheat.png`, `item_wheat.png` | Sự kiện và ví dụ yêu cầu/sản phẩm |
| `farm_together` | `donate_confirm.png`, `donation_complete.png` | Xác nhận và xác minh đóng góp |

Boat cần thêm ảnh cho các mức `destination_normal.png`, `destination_hard.png` và phần thưởng muốn chọn (`reward_choice_crate.png`, `reward_puzzle_piece.png`). Farm Together cần cặp `request_<sản_phẩm>.png` và `item_<sản_phẩm>.png` cho từng sản phẩm ưu tiên, cùng `mode_solo.png`/`mode_team.png` nếu màn hình yêu cầu chọn chế độ. Đặt chúng vào đúng thư mục con dưới `templates/`.

### 3. Chạy bot

1. Mở Hay Day.
2. Quay lại Hay Day Bot.
3. Chọn các tác vụ muốn bật.
4. Nhấn **Bắt đầu bot** rồi quay lại trò chơi.

Thông báo thường trực cho phép dừng bot. Android có thể dừng dịch vụ nền tùy theo phiên bản hệ điều hành và cài đặt pin của thiết bị.

## Cấu trúc dự án

```text
HayDayBot/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/haydaybot/
│   │   ├── ui/MainActivity.kt
│   │   ├── service/
│   │   │   ├── BotAccessibilityService.kt
│   │   │   ├── BotForegroundService.kt
│   │   │   ├── ScreenshotService.kt
│   │   │   ├── InputController.kt
│   │   │   └── VisionEngine.kt
│   │   ├── tasks/
│   │   │   ├── BaseTask.kt
│   │   │   ├── CropTask.kt
│   │   │   ├── AnimalTask.kt
│   │   │   ├── FactoryTask.kt
│   │   │   ├── OrdersTask.kt
│   │   │   ├── BoatTask.kt
│   │   │   ├── FishingTask.kt
│   │   │   └── FarmTogetherTask.kt
│   │   └── utils/
│   │       ├── BotConfig.kt
│   │       ├── BotLogger.kt
│   │       └── BotStats.kt
│   └── res/
│       ├── layout/
│       ├── xml/
│       └── values/
├── build.gradle
└── settings.gradle
```

## Tùy chỉnh

Các giá trị mặc định nằm trong `BotConfig.kt`, ví dụ:

```kotlin
val cropList = listOf("wheat", "corn", "soybean")
val actionDelayMinMs = 400L
val cropCycleMs = 300_000L
val boatDestination = "easy" // easy, normal, hard
val boatRewardPriority = listOf("voucher", "choice_crate", "puzzle_piece")
val farmTogetherMode = "solo" // solo hoặc team; vào team sẽ khóa đội đến hết sự kiện
val farmTogetherProductPriority = listOf("wheat", "corn", "bread", "cream")
val farmTogetherDailyLimit = 5
```

Đóng góp Farm Together có giới hạn theo ngày và chỉ được tính sau khi ảnh `donation_complete.png` xác nhận thành công. Nếu không có ảnh mẫu phù hợp, tác vụ sẽ dừng thay vì đoán vị trí nút.

> **Cảnh báo:** Việc sử dụng bot có thể vi phạm Điều khoản dịch vụ của Supercell và dẫn đến hạn chế hoặc mất tài khoản. Bạn tự chịu rủi ro khi sử dụng.
