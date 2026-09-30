# HỆ THỐNG ĐỌC TRUYỆN TRỰC TUYẾN BẢO MẬT NỘI DUNG (TRUYEN24H)
## ĐỒ ÁN TỐT NGHIỆP - KHOA CÔNG NGHỆ THÔNG TIN - ĐẠI HỌC THỦY LỢI

> **Đề tài:** Xây dựng website đọc truyện trực tuyến bảo mật nội dung sử dụng công nghệ mã hóa ma trận hoán vị và mã hóa máy ảo (VM).

---

## 🛡️ KIẾN TRÚC 3 TẦNG BẢO MẬT ĐỘC QUYỀN

Hệ thống được thiết kế đặc thù để **triệt tiêu hoàn toàn nạn cào truyện (scraping), tải ảnh hàng loạt, reup lậu**:

```
[ TRÌNH DUYỆT NGƯỜI DÙNG ]
         │
         ├─── 1. Thu thập vân tay thiết bị (Canvas Hash, WebGL Unmasked GPU, Navigator Traits)
         ├─── 2. Sinh Chữ ký số HMAC-SHA256 bí mật kèm timestamp và nonce bên trong Bytecode VM
         ▼
[ BACKEND SPRING BOOT 3 ]
         │
         ├─── 3. Kiểm định Chống Bot (Chặn Selenium / Puppeteer / Headless, kiểm tra Replay Attack 60s)
         ├─── 4. Cấp phát Phiên đọc & Khóa Seed PRNG ma trận hoán vị
         ▼
[ MINIO OBJECT STORAGE ]
         │
         ├─── 5. Chỉ trả về File Ảnh Nhiễu (Đã hoán vị hàng cột & chuyển vị trên ma trận pixel)
         ▼
[ HTML5 CANVAS READER (CLIENT) ]
         │
         └─── 6. Máy ảo JS Bytecode tính toán ma trận nghịch đảo đổ trực tiếp pixel lên Canvas!
              (Network & DevTools chỉ thấy ảnh nhiễu, mã nguồn JS đã bị ảo hóa thành Bytecode)
```

### 1. Tầng 1: Mã hóa Ma trận Hoán vị 2 Chiều (2D Permutation Matrix Cipher)
- Ảnh gốc $A$ kích thước $H \times W$ (ARGB pixel matrix).
- **Hoán vị hàng:** $A_1 = P_{row} \cdot A$.
- **Chuyển vị:** $A_2 = A_1^T$ (hoán đổi hàng và cột, kích thước thành $W \times H$).
- **Hoán vị cột:** $C = A_2 \cdot P_{col}$.
- Ảnh lưu trên **MinIO / Network** là $C$ (ảnh nhiễu hoàn toàn, không thể xem được nếu thiếu ma trận hoán vị).
- **Giải mã nghịch đảo trong VM:**
  $A_2 = C \cdot P_{col}^T \longrightarrow A_1 = A_2^T \longrightarrow A = P_{row}^T \cdot A_1$. Khôi phục **100% pixel gốc tuyệt đối (PSNR = $\infty$, MSE = 0)**.

### 2. Tầng 2: Máy ảo hóa mã nguồn (JS Bytecode VM Obfuscation)
- Toàn bộ logic giải mã ma trận hoán vị, sinh chữ ký API và gom vân tay thiết bị được viết bằng JS rồi biên dịch qua cây cú pháp trừu tượng AST (Acorn) sang **Bytecode tự định nghĩa**.
- Thực thi thông qua trình thông dịch máy ảo (VM Interpreter) nhúng tại `public/secure-reader-vm.js`.
- Đi kèm tính năng chống debug (Anti-debug timing check, debugger trap loop, fake stack, index pointer dispatch).

### 3. Tầng 3: Chống Bot Vân tay Trình duyệt (Browser Fingerprinting & Anti-Bot)
- Thu thập Canvas Drawing Hash, WebGL Vendor/Renderer, AudioContext, Hardware Concurrency.
- Phát hiện môi trường tự động hóa: `navigator.webdriver`, `window.chrome` consistency, fake user-agents, automation globals (`window.callPhantom`, `__selenium_evaluate`, v.v.).
- Chống tấn công Replay Attack thông qua Nonce Cache và Timestamp Replay Window 60s.
- Bảng điều khiển quản trị viên theo dõi trực tiếp nhật ký bot bị chặn tại `/bao-mat`.

---

## 🚀 HƯỚNG DẪN CHẠY DỰ ÁN

### Cách 1: Chạy đồng thời cả Backend và Frontend bằng 1 lệnh NPM (Tiện lợi nhất)

Tại thư mục gốc dự án (`d:\Code\DATN\truyen24h`):

```bash
# Chạy cả Backend (port 8080) và Frontend (port 3000) cùng lúc:
npm start

# Hoặc chạy chế độ phát triển (Development):
npm run dev
```

*Tập lệnh `run-all.js` sẽ tự động phát hiện nếu chưa đóng gói file JAR Backend để build Maven, đồng thời hiển thị log màu phân biệt `[BACKEND]` (màu xanh cyan) và `[FRONTEND]` (màu tím magenta). Khi nhấn `Ctrl + C`, cả 2 tiến trình sẽ được tắt an toàn.*

---

### Cách 2: Triển khai toàn diện bằng Docker (Khuyên dùng khi nộp bài/deploy)

Yêu cầu: Đã cài Docker & Docker Compose.

```bash
# 1. Khởi động toàn bộ 5 dịch vụ (PostgreSQL + MinIO + Spring Boot Backend + Next.js Frontend)
docker compose up -d --build

# 2. Truy cập ứng dụng:
# - Giao diện Đọc truyện (Frontend): http://localhost:3000
# - Bảng điều khiển Chống Bot:       http://localhost:3000/bao-mat
# - API Backend (Spring Boot):       http://localhost:8080/api/manga
# - MinIO Web Console:               http://localhost:9001 (minioadmin / minioadmin)
```

---

### Cách 3: Chạy từng dịch vụ riêng biệt (Manual)

#### 1. Khởi động Backend (Java Spring Boot 3)
```bash
cd backend
# Biên dịch và khởi chạy máy chủ (Tự động tạo cơ sở dữ liệu mẫu và mã hóa ảnh vào storage)
./mvnw clean package -DskipTests
java -jar target/truyen24h-backend-1.0.0.jar
```
*Backend lắng nghe tại port `8080` (H2 Database Console: `http://localhost:8080/h2-console`).*

#### 2. Khởi động Frontend (Next.js 14)
```bash
cd frontend
npm run dev
```
*Frontend lắng nghe tại `http://localhost:3000`.*

#### 3. Tùy chọn: Biên dịch lại Bytecode Máy ảo VM
Nếu bạn chỉnh sửa thuật toán trong `vm-engine/src-client/secure-reader-core.js`:
```bash
cd vm-engine
npx ts-node compile-secure-vm.ts
# File bytecode VM mới sẽ được xuất ra dist/secure-reader-vm.js
```

---

## 🎯 HƯỚNG DẪN BÁO CÁO & DEMO CHO HỘI ĐỒNG BẢO VỆ

1. **Demo Reader giải mã Canvas:**
   - Truy cập `http://localhost:3000`, chọn truyện và vào đọc 1 chương bất kỳ.
   - Nhấn nút **"So sánh Ảnh Nhiễu / Gốc"**: Hội đồng sẽ thấy rõ ảnh nhận từ Network (MinIO) là ảnh nhiễu ma trận, trong khi Canvas hiển thị ảnh truyện nét 100%.
   - Mở tab **Network (DevTools F12)**: Cho hội đồng thấy file ảnh tải về chỉ là ảnh nhiễu, hoàn toàn không có file ảnh gốc nào được truyền qua mạng!

2. **Demo Giả lập Tấn công Bot bị Chặn:**
   - Vào mục **"Giám sát Chống Bot"** (`/bao-mat`).
   - Nhấn nút **"Thử giả lập Headless Browser"** hoặc **"Thử gửi Chữ ký số Giả mạo (Curl/Postman)"**.
   - Hệ thống ngay lập tức trả về `HTTP 403 Forbidden` và ghi nhật ký thời gian thực vào bảng Audit Logs!
