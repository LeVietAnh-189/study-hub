# StudyHub — Ứng dụng hỏi đáp tài liệu học tập

Bài tập lớn môn Android — nhóm 5 người.

StudyHub giúp sinh viên chia sẻ tài liệu học tập, hỏi đáp cộng đồng theo môn học, hỏi AI trên tài liệu và nhắn tin 1-1 với người đăng bài.

> **Giai đoạn hiện tại: khung dự án (skeleton).** Mỗi tính năng có Screen khung, ViewModel, interface Repository và bản fake với dữ liệu mẫu để 5 thành viên code song song, không ai chờ ai. Nghiệp vụ thật (Firebase/Cloudinary) sẽ thay dần các bản fake, giữ nguyên interface.

## Công nghệ

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- MVVM: Screen → ViewModel (StateFlow + Coroutines) → Repository
- DI thủ công qua `AppContainer` (không dùng thư viện DI)
- Firebase Auth (email/password), Cloud Firestore, Firebase AI Logic (Gemini)
- Cloudinary (unsigned upload) cho PDF/ảnh, bọc sau interface `StorageRepository`
- Xem PDF: `PdfRenderer` (framework); tải ảnh: Coil 3
- minSdk 26, targetSdk 36, compileSdk 37.2, package `com.example.studyhub`
- Version quản lý tập trung tại `gradle/libs.versions.toml` (AGP 9.5.3 — built-in Kotlin, Gradle 9.6, Kotlin/Compose compiler 2.5.0, Compose BOM 2026.12.00, Firebase BOM 35.2.0)

## Phân công

| #   | Tính năng | Phạm vi                                                                     | Thư mục             | Thành viên         |
| --- | --------- | --------------------------------------------------------------------------- | ------------------- | ------------------ |
| 1   | auth      | Đăng ký, đăng nhập, đăng xuất, hồ sơ người dùng                             | `feature/auth`      | Nguyễn Văn Hải     |
| 2   | documents | Tải lên, phân loại theo môn, tìm kiếm, xem PDF, yêu thích                   | `feature/documents` | Vũ Minh Đức        |
| 3   | forum     | Đăng câu hỏi, trả lời, vote, chọn đáp án đúng, lọc theo môn                 | `feature/forum`     |                    |
| 4   | ai        | Chọn tài liệu, hỏi đáp trên tài liệu, lịch sử chat, đăng câu hỏi sang forum | `feature/ai`        | Khúc Xuân Tuấn Anh |
| 5   | chat      | Nhắn tin realtime 1-1, mở từ hồ sơ người đăng bài                           | `feature/chat`      |                    |

Phần dùng chung (`core/`, `navigation/`) cả nhóm cùng thống nhất qua `CONVENTION.md` trước khi sửa.

## Yêu cầu môi trường

- Android Studio bản mới nhất (hỗ trợ AGP 9.x)
- JDK 17
- Android SDK: platform 37.2 (compileSdk), build-tools 36.0.0
- Gradle 9.6 (tự tải qua wrapper, không cần cài sẵn)
- Thiết bị/emulator Android 8.0 (API 26) trở lên

## Cài đặt Firebase

1. Tạo project trên [Firebase Console](https://console.firebase.google.com).
2. Thêm app Android với package `com.example.studyhub`, tải `google-services.json` đặt vào thư mục `app/` (file này đã nằm trong `.gitignore` — mỗi thành viên tự tải về máy mình).
   - Máy dựng khung hiện có sẵn `app/google-services.json` placeholder để build được ngay; **phải thay bằng file thật** trước khi chạy nghiệp vụ Firebase. Thành viên khác clone về nếu chưa có file thật thì tự tạo placeholder cùng cấu trúc (package `com.example.studyhub`) để build.
3. Bật **Authentication → Sign-in method → Email/Password**.
4. Tạo **Cloud Firestore** (chế độ production), dán nội dung `firestore.rules` vào tab Rules và publish.
5. Bật **Firebase AI Logic** (Gemini) trong console để thành viên ai phát triển tính năng hỏi đáp.
6. Cấu trúc collection Firestore (đã ghi chú trong từng model ở `core/model/`):

```
users/{uid}                          displayName, email, avatarUrl, bio, createdAt
users/{uid}/favorites/{documentId}   (yêu thích tài liệu)
documents/{docId}                    title, description, subject, ownerId, ownerName,
                                     fileUrl, publicId, fileType, createdAt
questions/{qid}                      title, body, subject, authorId, authorName, createdAt,
                                     voteCount, answerCount, acceptedAnswerId
questions/{qid}/answers/{aid}        body, authorId, authorName, createdAt, voteCount
questions/{qid}/votes/{uid}          value ∈ {-1, +1}   (tương tự answers/{aid}/votes/{uid})
aiChats/{chatId}                     ownerId, documentId, title, createdAt
aiChats/{chatId}/messages/{msgId}    role ("user"|"model"), content, createdAt
chats/{chatId}                       members[2 uid], lastMessage, lastSenderId, updatedAt
chats/{chatId}/messages/{msgId}      senderId, text, createdAt
```

Quy ước: `chatId` của hội thoại 1-1 = hai uid sắp xếp tăng dần nối bằng `_` (xem `Chat.idFor`). Đáp án đúng xác định qua `questions.acceptedAnswerId`, không lưu cờ riêng trong answer.

### Đăng nhập Google (Credential Manager)

1. **Authentication → Sign-in method → Add new provider → Google** → Enable → Save.
2. **Project settings → Your apps → app Android → Add fingerprint** → dán SHA-1 của debug keystore:
   `C5:5A:74:F6:FD:5B:13:CC:35:55:5D:BB:F8:D4:EA:BF:A9:80:0E:51`
   (máy khác tự lấy: `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`).
3. **Authentication → Sign-in method → Google → Web SDK configuration** → copy **Web client ID**
   → điền vào `GOOGLE_WEB_CLIENT_ID` trong `.env`.

## Cài đặt Cloudinary

1. Tạo tài khoản [Cloudinary](https://cloudinary.com), lấy **Cloud name** trong dashboard.
2. Tạo **Upload preset** chế độ **Unsigned** (Settings → Upload → Upload presets):
   - đặt tên preset (vd `studyhub_unsigned`),
   - giới hạn định dạng cho phép (pdf, jpg, png…), dung lượng tối đa,
   - cho phép `resource_type = raw` (PDF upload dạng raw).
3. **Bật cho phép phân phối PDF**: Settings → Security → tích **"Allow delivery of PDF and ZIP files"** (mặc định Cloudinary chặn trả file PDF/ZIP qua URL).
4. Tạo `.env` ở thư mục gốc từ khuôn mẫu (`.env` không được commit; `.env.example` được commit):

```bash
cp .env.example .env
```

```properties
CLOUDINARY_CLOUD_NAME=<cloud name của bạn>
CLOUDINARY_UPLOAD_PRESET=<tên preset unsigned>
```

Giá trị được nạp vào `BuildConfig` lúc build (`app/build.gradle.kts`), không hardcode trong code. `AppContainer.storageRepository` đã dùng `CloudinaryStorageRepository`; nếu `.env` chưa điền, upload trả lỗi "Chưa cấu hình Cloudinary" (app không crash).

## Cách chạy

```bash
# Lần đầu mở bằng Android Studio: File → Open → chọn thư mục repo, để Gradle sync.
# Hoặc chạy lệnh:
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

- APK debug: `app/build/outputs/apk/debug/app-debug.apk`.
- Mọi feature đã nối thật: Auth, storage (Cloudinary), documents (Firestore `documents`, `users/{uid}/favorites`, màn đăng/sửa/xoá tài liệu), forum (Firestore `questions`, `answers`, `votes`, màn đặt câu hỏi), chat 1-1 (Firestore `chats`, `chats/{chatId}/messages`, realtime) và ai (Gemini qua Firebase AI Logic, lịch sử lưu Firestore `aiChats`). Cần `app/google-services.json` thật + bật Email/Password + Firestore + Firebase AI Logic + deploy `firestore.rules` + điền `.env` Cloudinary. Hỏi AI tải file từ `fileUrl` của tài liệu, nên cần tài liệu đã đăng thật qua màn đăng tài liệu. Các bản `Fake*Repository` còn trong code nhưng `AppContainer` không dùng nữa.

### Chạy trên máy ảo (emulator Android Studio)

1. Mở **Tools → Device Manager** (biểu tượng điện thoại ở thanh bên phải).
2. **Create Virtual Device** → chọn cấu hình (vd Pixel 7) → Next.
3. Chọn system image **API 26 trở lên** (khuyến nghị API 34–36, bản có Play Store nếu cần), bấm Download nếu chưa có → Next → Finish.
4. Bấm ▶ khởi động emulator, chờ vào hẳn màn hình chính.
5. Chọn emulator ở ô device cạnh nút **Run** trong Android Studio → bấm **Run 'app'** (Shift+F10).
   - Hoặc bằng lệnh: `./gradlew installDebug` rồi mở app StudyHub trên emulator.

### Chạy trên điện thoại thật

1. Trên điện thoại: **Cài đặt → Thông tin điện thoại → bấm 7 lần vào Số hiệu bản tạo (Build number)** để bật Tùy chọn nhà phát triển.
2. **Cài đặt → Tùy chọn nhà phát triển → bật "Gỡ lỗi USB" (USB debugging)**.
3. Cắm cáp USB vào máy tính, chọn chế độ **Truyền file (MTP)**; khi điện thoại hỏi "Cho phép gỡ lỗi USB?" → bấm **Cho phép** (nên tích "Luôn cho phép từ máy tính này").
4. Kiểm tra máy tính nhận thiết bị:
   ```bash
   adb devices        # adb nằm trong <SDK>/platform-tools; phải thấy thiết bị ở trạng thái "device"
   ```
   - Nếu hiện `unauthorized`: mở khóa điện thoại và bấm lại "Cho phép gỡ lỗi USB".
   - Windows nếu không nhận: cài driver USB của hãng (Samsung/Xiaomi/OPPO…).
5. Chọn thiết bị ở ô device trong Android Studio → **Run 'app'**, hoặc `./gradlew installDebug`.
6. Cách không cần cáp: copy `app/build/outputs/apk/debug/app-debug.apk` vào điện thoại và mở để cài (phải bật "Cài ứng dụng không rõ nguồn gốc").

> Lưu ý: app cần mạng để tải ảnh/Cloudinary/Firebase sau này; bản khung hiện tại chạy offline hoàn toàn với dữ liệu fake.

## Cấu trúc thư mục

```
app/src/main/java/com/example/studyhub/
├── StudyHubApp.kt            # Application, khởi tạo AppContainer
├── MainActivity.kt
├── navigation/               # Routes, StudyHubNavHost (cổng đăng nhập + bottom bar 5 tab)
├── core/
│   ├── model/                # User, Document, Question, Answer, AiMessage, AiChat, Chat, Message, Subjects
│   ├── data/                 # AppContainer (DI), SampleData, StorageRepository + Cloudinary/Fake
│   ├── ui/                   # Theme M3, Loading/Error/Empty, helper tạo ViewModel
│   └── util/                 # format thời gian
└── feature/
    ├── auth/                 # Login/Register/Profile/UserProfile + AuthViewModel + AuthRepository + Fake
    ├── documents/            # DocumentList/DocumentDetail + DocumentsViewModel + Repo + Fake
    ├── forum/                # Forum/QuestionDetail + ForumViewModel + Repo + Fake
    ├── ai/                   # AiChatScreen + AiViewModel + Repo + Fake
    └── chat/                 # ChatList/ChatScreen + ChatViewModel + Repo + Fake
```

Thanh điều hướng: **Diễn đàn · Tài liệu · Hỏi AI · Tin nhắn · Cá nhân**. Chưa đăng nhập chỉ vào được màn Đăng nhập/Đăng ký.

## Quy trình nhánh Git

- `main`: nhánh ổn định, chỉ merge qua pull request.
- Nhánh tính năng: `feature/<tên>-<mô-tả-ngắn>` (vd `feature/auth-login`, `feature/documents-upload`).
- Mỗi commit một ý, message rõ ràng: `auth: thêm validate form đăng ký`.
- Quy trình: tạo nhánh từ `main` mới nhất → code → push → mở PR vào `main` → ít nhất 1 thành viên khác review → merge.
- Không commit `google-services.json`, `.env`, `local.properties`, thư mục `build/`.
- Sửa phần dùng chung (`core/`, `navigation/`, `libs.versions.toml`) phải báo cả nhóm trước.

## Tài liệu khác

- `CONVENTION.md` — quy ước nhóm (khung đề mục, tự bổ sung).
- `firestore.rules` — rules bảo mật Firestore, dán lên console.