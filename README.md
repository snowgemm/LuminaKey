<div align="center">

<a href="https://snowgemm.github.io/LuminaKey/">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-dark.jpg">
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero-light.jpg">
    <img alt="LuminaKey — Bàn phím tiếng Việt cho Android" src="docs/assets/hero-dark.jpg" width="100%">
  </picture>
</a>

<br />
<br />

# LuminaKey

**Bàn phím tiếng Việt cho Android, viết bằng Kotlin và Jetpack Compose.**<br />
Gõ Telex và VNI chuẩn từng vần khó, ảnh nền sắc nét, không theo dõi ô mật khẩu.

<br />

**Tiếng Việt** &nbsp;·&nbsp; [English](README.en.md)

<br />

<p>
  <a href="https://github.com/snowgemm/LuminaKey/releases/latest">
    <img src="https://img.shields.io/github/v/release/snowgemm/LuminaKey?style=for-the-badge&color=FFC27A&labelColor=0C1312&label=T%E1%BA%A3i%20APK" alt="Phiên bản mới nhất" />
  </a>
  <a href="https://snowgemm.github.io/LuminaKey/">
    <img src="https://img.shields.io/badge/Trang%20ch%E1%BB%A7-snowgemm.github.io%2FLuminaKey-19211F?style=for-the-badge&labelColor=0C1312&color=26302D" alt="Trang giới thiệu LuminaKey" />
  </a>
  <a href="https://github.com/snowgemm/LuminaKey/actions/workflows/build-release-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/snowgemm/LuminaKey/build-release-apk.yml?style=for-the-badge&labelColor=0C1312&label=Build" alt="Trạng thái Build" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/Gi%E1%BA%A5y%20ph%C3%A9p-Apache%202.0-19211F?style=for-the-badge&labelColor=0C1312&color=26302D" alt="Giấy phép Apache 2.0" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-7.0%20%E2%80%93%2016%20(API%2024%2B)-19211F?style=flat-square&logo=android&logoColor=FFC27A" alt="Android 7.0 đến 16" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-19211F?style=flat-square&logo=kotlin&logoColor=FFC27A" alt="Kotlin và Jetpack Compose" />
  <img src="https://img.shields.io/badge/Ki%E1%BB%83m%20ch%E1%BB%A9ng%20b%E1%BB%99%20g%C3%B5-681%2F681%20t%E1%BB%AB%20%C4%91i%E1%BB%83n-19211F?style=flat-square&color=19211F&labelColor=0C1312" alt="681/681 từ điển tiếng Việt" />
  <a href="https://github.com/snowgemm/LuminaKey/actions/workflows/test-firestore-rules.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/snowgemm/LuminaKey/test-firestore-rules.yml?style=flat-square&label=Firestore%20Rules" alt="Kiểm thử luật Firestore" />
  </a>
  <img src="https://img.shields.io/badge/Ri%C3%AAng%20t%C6%B0-Kh%C3%B4ng%20c%E1%BA%A7n%20%C4%91%C4%83ng%20nh%E1%BA%ADp-19211F?style=flat-square" alt="Không cần đăng nhập" />
</p>

<p>
  <a href="https://snowgemm.github.io/LuminaKey/">Xem trang giới thiệu</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="https://github.com/snowgemm/LuminaKey/releases/latest">Tải APK mới nhất</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#cài-đặt-trong-3-bước">Hướng dẫn cài</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#dành-cho-người-phát-triển">Tự biên dịch</a>
</p>

</div>

---

## Giao diện thực tế

Ảnh chụp trực tiếp toàn bộ màn hình chính, bảng công cụ, chế độ sáng/tối và **10 ảnh nền tích hợp** chia theo 5 nhóm màu (**Lục**, **Vàng**, **Xanh**, **Hồng**, **Đen**). Mọi hàng chữ gợi ý và hàng số đều tự tính độ tương phản trên nền ảnh để giữ chữ rõ ràng trên mọi màn hình.

<div align="center">
  <img src="docs/ref/ui-sheet.png" alt="Giao diện LuminaKey trên 10 bộ ảnh nền thật" width="100%" />
</div>

---

## Điểm nổi bật

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Bộ gõ tiếng Việt &amp; Từ điển 10 ngôn ngữ tích hợp sẵn</h3>
      <p>Hỗ trợ <strong>Telex</strong> và <strong>VNI</strong> với bỏ dấu tự do mọi vị trí, dấu kiểu mới (<code>hoà</code>, <code>thuỷ</code>) và cũ (<code>hòa</code>, <code>thủy</code>), không nhảy dấu trên tiếng Anh/URL/email. Nâng cấp trọn bộ <strong>10 ngôn ngữ</strong> (Việt, Anh, Pinyin Trung, Romaji Nhật, Hangul Hàn, Pháp, Đức, Tây Ban Nha, Nga, Thái) với <strong>hơn 1,1 triệu từ điển ngoại tuyến</strong> (~5,8 MB dùng ngay), <strong>350+ từ viết tắt đa ngữ cảnh</strong>, tính nhanh tiền Việt (<code>125k*3= → 375.000đ</code>) và chèn ngày giờ (<code>homnay</code>, <code>baygio</code>).</p>
    </td>
    <td width="50%" valign="top">
      <h3>Tùy biến ảnh nền thật &amp; Cộng đồng 1:1</h3>
      <p>10 ảnh nền tích hợp hoặc ảnh riêng từ máy, kết hợp <strong>120 bảng màu</strong>, <strong>8 dáng phím × 6 kiểu đổ nền</strong>, <strong>32 font chữ</strong> (kèm tệp font riêng), bo góc, độ trong, viền và âm chạm phím. Xem trước giao diện cộng đồng chuẩn 1:1 kèm ảnh nền và màu nhấn thực tế, xuất/nhập trọn bộ qua một tệp <code>.zip</code>.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Bảng nhớ Masonry gọn nhẹ, vuốt để xóa &amp; OTP ngân hàng</h3>
      <p>Bảng nhớ dạng lưới <strong>Masonry</strong> gọn gàng (ưu tiên <strong>Gần đây</strong> phía trên <strong>Đã ghim</strong>) cho cả chữ lẫn ảnh chụp màn hình, lưu tới <strong>200 mục gần đây + 100 mục ghim tách biệt</strong>, <strong>vuốt trái/phải để xóa nhanh</strong> và dán nhanh mã <strong>OTP</strong>. Từ gõ tắt và từ đã học được sao lưu nguyên tử trên máy, hỗ trợ đồng bộ Firebase hoặc sao lưu tệp <code>.json</code>.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Xóa 4 cấp độ, Hoàn tác giữa thanh &amp; Chế độ thi an toàn</h3>
      <p>Hỗ trợ một tay, <strong>tách đôi cân bằng 5-5</strong>, xoay ngang phím lớn tự né lỗ camera và <strong>phím nổi kéo 4 góc</strong>. Xóa thông minh 4 cấp độ (từng ký tự → từng từ khi giữ lâu → vuốt xóa cả đoạn) kèm nút <strong>Hoàn tác / Làm lại đơn giữa thanh kiểu Gboard</strong> và bàn rê <strong>Trackpad con trỏ</strong> đổi HOA/thường (<code>Aa</code>). <strong>Chế độ thi an toàn</strong> tự nhận diện 15+ app thi (OLM, Azota, Shub, VioEdu, K12Online, Classroom, Teams…), khóa AI/dịch/bảng nhớ/giọng nói/gợi ý và đếm thời gian thi.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Kho Biểu cảm 5 tab &amp; Dự đoán Emoji theo cụm từ</h3>
      <p>Trọn bộ <strong>Unicode 17.0 Emoji</strong> (tông da đơn &amp; đôi chuẩn ZWJ), hơn <strong>113.000 cặp Google Emoji Kitchen</strong> kèm thanh trộn trực tiếp, <strong>115+ GIF động Noto gắn nhãn tiếng Việt</strong>, <strong>70+ meme sticker</strong>, <strong>1.037 Kaomoji</strong>, <strong>1.712 Ký hiệu</strong> với <strong>tìm kiếm nội tuyến bằng phím chữ</strong> ở cả 5 tab và thay nhanh cụm 1–3 từ bằng emoji. Kèm bảng phím số, hàng lập trình, viết tay tiếng Việt, quét chữ bằng máy ảnh và nhập giọng nói có nút Dừng đỏ.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Dịch và viết lại câu (tùy chọn)</h3>
      <p>Dùng khóa OpenRouter của chính bạn để dịch nhanh, sửa lỗi hoặc viết lại câu theo văn phong lịch sự, ngắn gọn hay <strong>Tự nhiên</strong> ngay trên thanh cố định không nhảy layout. Tắt mục này hoặc bật <strong>Không dùng mạng</strong> thì không một ký tự nào rời khỏi máy.</p>
    </td>
  </tr>
</table>

---

## Kiểm chứng chất lượng bộ gõ

Bộ gõ `VietnameseInputEngine` được kiểm thử tự động trong mỗi lần build CI trên toàn bộ từ điển và gần 90 vần khó tiếng Việt:

| Hạng mục kiểm chứng | Kết quả | Chi tiết |
| :--- | :---: | :--- |
| Từ điển tiếng Việt (Telex cuối từ và giữa từ) | **681 / 681** | Đạt cả viết thường, viết hoa đầu từ, IN HOA và xóa giữa từ |
| Từ điển tiếng Việt (VNI cuối từ và giữa từ) | **681 / 681** | Xử lý chuẩn `ươ`, `uơ`, `uă`, `oă`, `ưa`, `ưu` ở mọi vị trí gõ |
| Vần ba và cụm chữ khó ngoài từ điển | **100%** | `ngoèo`, `ngoẹo`, `ngoáo`, `khoèo`, `giường`, `giếng`, `khuỷu`, `rượu`, `hươu`, `quốc`, `quyết` |
| Tiếng Anh và chuỗi kỹ thuật (song ngữ VI–EN) | **Không nhảy dấu** | Bỏ `w → ư` đứng riêng (`www`, `was`, `two`, `win` giữ nguyên), tự bỏ dấu trong URL, email, đường dẫn và mã có `_` |
| Phím hoàn tác Telex và thanh dấu nhanh | **Đạt chuẩn** | `aaa → aa`, `ddd → dd`, `uww → uw`, `aww → aw`, chạm lại nút dấu để gỡ dấu |

---

## Cam kết riêng tư

Mọi dòng dưới đây phản ánh trực tiếp hành vi trong mã nguồn ứng dụng:

| Hạng mục | Hành vi thực tế của LuminaKey |
| :--- | :--- |
| **Ô mật khẩu** | Không học từ, không lưu bảng nhớ, không hiện gợi ý |
| **Chế độ ẩn danh và Không dùng mạng** | Tự bật ẩn danh ở tab riêng tư; khi bật Không dùng mạng, khóa mọi cuộc gọi mạng cho dịch và viết lại |
| **Dữ liệu gửi ra ngoài** | Chỉ gửi khi bạn chủ động bấm **Dịch**, **Viết lại**, **Quét chữ** hoặc nhập giọng nói của hệ thống; tự khóa khi bật **Không dùng mạng** hoặc **Chế độ thi** |
| **Điều khoản & Chính sách** | Tích hợp sẵn ngoại tuyến **10 ngôn ngữ** trong app, tự hiển thị đúng ngôn ngữ máy và yêu cầu xác nhận trước khi sử dụng lần đầu |
| **Tài khoản & Đồng bộ** | Dùng đầy đủ không cần đăng nhập; đăng nhập Google chỉ là tùy chọn để đồng bộ cài đặt, từ gõ tắt, từ đã học (có nút bật/tắt riêng) hoặc chia sẻ giao diện cộng đồng |
| **Khóa AI và bảng nhớ** | Khóa AI và bảng nhớ (kèm `clipboard_images/`) luôn nằm gọn trên máy trong `luminakey_sensitive_local.xml`, loại hoàn toàn khỏi Google Auto Backup và không bao giờ đồng bộ đám mây |
| **Chế độ thi an toàn** | Chỉ đọc tên gói ứng dụng đang mở từ `EditorInfo.packageName` chuẩn của Android (0 quyền nhạy cảm, không dùng Accessibility hay `QUERY_ALL_PACKAGES`) |

---

## Cài đặt trong 3 bước

Yêu cầu **Android 7.0 (API 24) trở lên**, đã kiểm tra tương thích tới **Android 16**.

1. **Tải tệp APK** mới nhất từ [GitHub Releases](https://github.com/snowgemm/LuminaKey/releases/latest) hoặc [trang chủ LuminaKey](https://snowgemm.github.io/LuminaKey/) và cài vào máy.
2. **Mở LuminaKey & đồng ý điều khoản**: Xác nhận Điều khoản và Chính sách bảo mật (hiển thị theo ngôn ngữ máy), rồi đi qua **quy trình thiết lập 5 bước** để bật bàn phím, chọn Telex/VNI, xem trước giao diện và chạm thử độ rung ngay trên tay.
3. **Chọn LuminaKey làm bàn phím mặc định** và bắt đầu gõ tiếng Việt ngay ở mọi ứng dụng.

> [!NOTE]
> Khi bật bàn phím mới, Android luôn hiển thị cảnh báo chung rằng bàn phím có thể đọc chữ bạn gõ. Hệ thống hiện thông báo này với mọi bàn phím cài thêm.

### Cập nhật trực tiếp, sao lưu và khóa AI (không bắt buộc)

- **Cập nhật và cài đặt ngay trong ứng dụng**: Khi có bản mới trên GitHub Releases (`snowgemm/LuminaKey`), ứng dụng hiện hộp thoại cập nhật kèm nhật ký phân nhóm (**Thêm mới**, **Cập nhật**, **Loại bỏ**, **Thay đổi khác**), thanh tiến trình tải và nút **Cài đặt ngay** mở trực tiếp trình cài APK của Android (tự hướng dẫn cấp quyền cài đặt nếu máy chưa bật).
- **Sao lưu và khôi phục bằng tệp**: Lưu toàn bộ cài đặt gõ, gõ tắt, chủ đề đã lưu và từ đã học thành một tệp sao lưu trên máy (không cần quyền bộ nhớ) để chuyển sang máy mới.
- **Dịch và viết lại bằng AI**: Dán khóa lấy miễn phí hoặc trả phí tại [openrouter.ai/keys](https://openrouter.ai/keys) vào **Cài đặt → Dịch và trợ lý viết → Tùy chọn khác**.
- **Trang quản trị Web**: Quản trị viên có thể mở `site/admin.html` (xác thực hai lớp kết hợp tài khoản Google có trong `/admins/{uid}` trên Firestore) để phát thông báo khi mở app, quản lý khóa OpenRouter dùng chung, bật/tắt tính năng từ xa và kiểm duyệt cộng đồng.

---

## Dành cho người phát triển

<details>
<summary><strong>Lệnh build, chạy kiểm thử và kiến trúc mã nguồn</strong></summary>

```bash
# Chạy toàn bộ unit test và đóng gói APK debug
scripts/check.sh

# Chạy riêng kiểm chứng toàn diện bộ gõ tiếng Việt
./gradlew :app:testDebugUnitTest --tests "com.example.VietnameseExhaustiveVerificationTest"

# Xuất ảnh chụp màn hình giao diện vào app/build/shots
./gradlew :app:testDebugUnitTest -Pshots --tests com.example.ShotTest
```

- Tệp APK đầu ra: `app/build/outputs/apk/debug/app-debug.apk`
- Bản đồ mã nguồn và quy tắc phát triển: [`AGENTS.md`](AGENTS.md)
- Đặc tả thiết kế, sản phẩm và câu chữ: [`docs/DESIGN.md`](docs/DESIGN.md), [`docs/spec/product.md`](docs/spec/product.md), [`docs/spec/copy.md`](docs/spec/copy.md)

</details>

<details>
<summary><strong>GitHub Actions (Release APK, Kiểm thử Firestore và GitHub Pages)</strong></summary>

Kho mã nguồn có bốn quy trình tự động trong `.github/workflows/`:

1. **`ci.yml`**: Chạy kiểm thử unit test, Android Lint, kiểm tra cú pháp JS và build Debug APK trên mỗi Pull Request.
2. **`build-release-apk.yml`**: Tự tính số phiên bản (theo tag `v*`, ô `release_tag` khi chạy tay, hoặc tự tăng trên nhánh chính), chạy toàn bộ unit test, tạo nhật ký thay đổi phân nhóm (`Added`, `Updated`, `Removed`, `Other Changes`) kèm mã SHA-256 của APK, ký và đăng GitHub Release.
3. **`test-firestore-rules.yml`**: Chạy tự động bộ kiểm thử `firestore.test.js` trên Firestore Emulator mỗi khi sửa luật bảo mật hoặc tệp kiểm thử.
4. **`deploy-pages.yml`**: Kiểm tra cú pháp JS và tự động triển khai website giới thiệu cùng trang quản trị trong thư mục `site/` lên GitHub Pages mỗi khi cập nhật `site/` trên nhánh chính.

| Secret | Cần khi | Nội dung |
| :--- | :--- | :--- |
| `KEYSTORE_BASE64` | Ký bản Release | Tệp khóa `.jks` mã hóa Base64 một dòng |
| `STORE_PASSWORD`, `KEY_PASSWORD` | Ký bản Release | Mật khẩu kho khóa và mật khẩu khóa |
| `KEY_ALIAS` | Alias khác `upload` | Tên alias trong keystore |
| `GOOGLE_SERVICES_JSON_BASE64` | Đăng nhập và đồng bộ | Tệp `app/google-services.json` mã hóa Base64 |

Nếu chưa cấu hình khóa ký, workflow tự đóng gói bản Debug có thể cài trực tiếp. Với bản Release có đăng nhập Google, sao chép mã **SHA-1** và **SHA-256** (in trong phần Summary của lần chạy) vào Firebase Console.

> [!CAUTION]
> Không bao giờ đưa tệp keystore, `google-services.json` thật hay `.env` vào kho mã nguồn công khai.

</details>

---

## Giấy phép

Phát hành theo giấy phép **[Apache License 2.0](LICENSE)**.

<div align="center">
  <sub>Viết bằng Kotlin và Jetpack Compose cho việc gõ tiếng Việt hằng ngày · <a href="https://snowgemm.github.io/LuminaKey/">Website</a> · <a href="https://github.com/snowgemm/LuminaKey/releases">Releases</a> · <a href="LICENSE">Apache 2.0</a> · <a href="https://github.com/snowgemm/LuminaKey/issues">Báo lỗi</a></sub>
</div>
