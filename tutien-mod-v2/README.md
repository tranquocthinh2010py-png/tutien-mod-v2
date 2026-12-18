# Tu Tiên Mod v2 (Fabric 1.20.1)

## Phím mặc định
| Phím | Chức năng |
|------|-----------|
| R | Độn Quang – hoá chùm sáng bay ~3.5 giây (bấm lần nữa để dừng), tốn 10 linh khí |
| V | Thiền hấp thụ linh khí – trận pháp, gợn sóng, tia sáng xoáy, xoáy mặt đất. Bấm WASD/Space để thoát |
| G | Thần Thức – xoáy xanh lan 64 block tới chân trời, đếm sinh vật/dân làng/quái vật, camera bay lên trời |
| B | Đổi màu linh khí (Thanh Ngọc / Lục / Kim / Tử) |
| X | Đổi chế độ camera 1/3 – 3/3 (1 = tắt, 2 = quỹ đạo + đuổi theo, 3 = thêm nhìn từ trên trời) |

## Cách tạo file .jar (mình chưa build được vì sandbox không có mạng)
**Cách A – GitHub (không cần cài gì):**
1. Tạo repo GitHub, upload toàn bộ thư mục này (giữ nguyên `.github/workflows/build.yml`).
2. Vào tab **Actions** → chờ job `build` chạy xong → tải artifact `tutien-mod` → trong đó là file `.jar`.

**Cách B – máy cá nhân:** cài JDK 17 + Gradle 8.8, mở terminal trong thư mục này, chạy `gradle build`.
File jar nằm ở `build/libs/tutien-mod-2.0.0.jar` (KHÔNG lấy file `-sources`).

## Cài vào game
1. Fabric Loader 0.15.11+ cho Minecraft 1.20.1
2. Fabric API `0.92.2+1.20.1`
3. Bỏ `tutien-mod-2.0.0.jar` vào thư mục `mods` (cài ở cả server nếu chơi multiplayer)
4. Để có ánh sáng/sương/bóng đổ như video: cài Iris + một shader pack (video trông giống Complementary hoặc BSL)

## Chưa làm được so với video
- Ánh sáng, sương mù, phản chiếu nước: đó là shader pack, không phải mod.
- Nhân vật ngồi thiền xếp bằng, mắt phát sáng xanh: cần skin/model riêng.
- Video quay bằng camera điện ảnh (Replay Mod hoặc tương tự); X chỉ mô phỏng quỹ đạo và nhìn từ trên trời.
