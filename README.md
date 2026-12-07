# Hệ Thống Ứng Dụng Sổ Danh Bạ Trên Console (Java)

Đồ án kết thúc học phần **Lập trình Java** — Trường Đại học Điện lực (Khoa Công nghệ Thông tin, lớp **D19CNPM5**, Khóa 2024–2029).

- **Giảng viên hướng dẫn:** TS. Hoàng Xuân Hiển
- **Nhóm thực hiện (Nhóm 22):**
  - **Đặng Gia Huy** — MSV: `24810310418` (Nhóm trưởng — `Contact.java`, `ContactManager.java`, `Cypher.java`)
  - **Đỗ Trung Hiếu** — MSV: `24810310484` (`ConsoleUI.java`, `Main.java`, `language/`)
  - **Đoàn Thái Bình Dương** — MSV: `24810310445` (Thư ký — `User.java`, `ConfigManager.java`, GitHub & Báo cáo)

---

## Tính năng nổi bật

- **Đa người dùng & Bảo mật cục bộ:** Đăng ký / Đăng nhập / Đăng xuất tách biệt danh bạ theo từng tài khoản; mật khẩu được băm một chiều **SHA-256**, toàn bộ tệp trong `savedata/` được mã hóa đối xứng **AES/Base64**.
- **Quản lý danh bạ chuẩn CRUD:** Thêm, xem bảng ASCII phân trang, chỉnh sửa từng trường (nhấn Enter để giữ nguyên giá trị cũ), xóa có xác nhận (`Y/N`).
- **Chuẩn hóa & Kiểm tra dữ liệu:** Kiểm tra số điện thoại Việt Nam (`0...` hoặc `+84...` đủ 10 số) và Email bằng **Regex**, tự động chống trùng lặp số điện thoại.
- **Tìm kiếm không dấu tiếng Việt, Lọc & Sắp xếp:** Chuẩn hóa chuỗi Unicode (`Normalizer NFD`) giúp gõ không dấu vẫn tìm chính xác; lọc theo Nhóm / Yêu thích (`*`); sắp xếp theo Tên A–Z, Z–A hoặc Mới nhất; bảng thống kê tỷ lệ theo nhóm.
- **Nhập / Xuất CSV chuẩn Excel:** Xuất tệp `.csv` có **UTF-8 BOM** vào `exports/` để mở trực tiếp trên Microsoft Excel không lỗi dấu tiếng Việt; nhập hàng loạt từ `.csv` tự bỏ qua bản ghi trùng SĐT và sai định dạng.
- **Đa ngôn ngữ (VI / EN) & Cấu hình `.cfg`:** Tách rời bộ từ điển `language/vi.lang`, `language/en.lang` và tự động lưu tùy chọn cá nhân vào `config/settings.cfg`.

---

## Cấu trúc thư mục dự án

```text
java-contact-book/
├── .vscode/
│   └── settings.json         # Cấu hình chạy Java & UTF-8 trên VS Code
├── config/
│   └── settings.cfg          # Tệp cấu hình ngôn ngữ, sắp xếp, số dòng/trang
├── language/
│   ├── vi.lang               # Bộ từ điển Tiếng Việt
│   └── en.lang               # Bộ từ điển Tiếng Anh
├── savedata/
│   └── .gitkeep              # Lưu tài khoản & danh bạ mã hóa AES (.dat)
├── exports/
│   └── .gitkeep              # Lưu tệp xuất danh bạ chuẩn Excel (.csv)
├── src/
│   ├── ConfigManager.java    # Đọc / ghi tệp cấu hình .cfg
│   ├── ConsoleUI.java        # Giao diện Console, bảng ASCII & đa ngôn ngữ
│   ├── Contact.java          # Lớp thực thể Liên hệ (Model)
│   ├── ContactManager.java   # Nghiệp vụ CRUD, Regex, Tìm kiếm, Sắp xếp, CSV
│   ├── Cypher.java           # Băm SHA-256 và mã hóa / giải mã AES
│   ├── Main.java             # Điểm khởi chạy & điều phối luồng chính
│   └── User.java             # Quản lý tài khoản đăng ký / đăng nhập
├── .gitignore                # Loại trừ tệp .class và dữ liệu chạy thử
└── README.md                 # Tài liệu mô tả và hướng dẫn chạy
```

---

## Hướng dẫn biên dịch và chạy chương trình

**Yêu cầu môi trường:** Java Development Kit (**JDK 17** trở lên). Không cần cài đặt thư viện ngoài hay hệ quản trị cơ sở dữ liệu.

### Trên Windows (Command Prompt / PowerShell)

```cmd
chcp 65001
mkdir out
javac -encoding UTF-8 -d out src\*.java
java -Dfile.encoding=UTF-8 -cp out Main
```

### Trên macOS / Linux

```bash
mkdir -p out
javac -encoding UTF-8 -d out src/*.java
java -Dfile.encoding=UTF-8 -cp out Main
```

### Chạy bằng Visual Studio Code

1. Cài đặt tiện ích **Extension Pack for Java**.
2. Mở đúng thư mục gốc `java-contact-book/`.
3. Mở `src/Main.java` và bấm nút **Run** phía trên hàm `main`.
