# CONVENTION — Quy ước nhóm StudyHub

> Áp dụng cho toàn bộ repo. Sửa quy ước này phải mở PR và được cả nhóm đồng ý.
> Quy ước nào chưa rõ → hỏi trong nhóm trước khi code, không tự chế kiểu mới.

## 1. Quy ước đặt tên (package, class, file, hàm, biến)

**Package**
- Chữ thường, không dấu gạch dưới: `com.example.studyhub.feature.documents`.
- Mỗi feature một package: `feature/auth`, `feature/documents`, `feature/forum`, `feature/ai`, `feature/chat`.
- Phần dùng chung: `core/model`, `core/data`, `core/ui`, `core/util`, `navigation`.

**File Kotlin**
- Tên file = tên class/composable chính bên trong, PascalCase: `AuthViewModel.kt`, `LoginScreen.kt`.
- Mỗi file một class public chính. File chỉ chứa interface + data class phụ liên quan thì đặt theo interface: `AuthRepository.kt`.
- File Compose chứa nhiều composable nhỏ private thì đặt theo composable public chính.

**Class / interface / data class**
- PascalCase. Hậu tố bắt buộc theo vai trò:
  - `XxxScreen` — composable màn hình (vd `ForumScreen`).
  - `XxxViewModel` — ViewModel (vd `AiViewModel`).
  - `XxxRepository` — interface repository (vd `ChatRepository`).
  - `FakeXxxRepository` — bản fake dữ liệu mẫu; `FirestoreXxxRepository` — bản impl Firestore thật.
  - `XxxUiState` — data class trạng thái UI (vd `DocumentsUiState`).
- Model dùng chung đặt tên danh từ số ít, không hậu tố: `User`, `Document`, `Question`, `Answer`, `AiMessage`, `AiChat`, `Chat`, `Message`.

**Hàm / biến**
- Hàm thường camelCase, bắt đầu bằng động từ: `loadDocument()`, `sendMessage()`.
- Composable PascalCase như class: `fun QuestionDetailScreen(...)`.
- Callback tham số: `onXxxClick`, `onXxxChange`, `onNavigateToXxx` (vd `onQuestionClick: (String) -> Unit`).
- Handler trong ViewModel: `onEmailChange`, `onSubjectChange`.
- Biến camelCase; hằng số trong `object`/`companion object` viết UPPER_SNAKE: `CURRENT_USER_ID`, `ROLE_USER`.
- Backing field của StateFlow: gạch dưới đầu `_uiState`, bản public `uiState`.

**Resource Android**
- snake_case: `ic_launcher.xml`, `strings.xml`; id/string prefix theo loại: `ic_`, `string_` không bắt buộc nhưng phải nhất quán trong nhóm.

## 2. Cấu trúc thư mục & ranh giới giữa các feature

- Cây chuẩn của một feature (phẳng, không tạo thư mục con khi chưa cần):

```
feature/<tên>/
├── <Tên>Repository.kt        # interface
├── Fake<Tên>Repository.kt    # fake + dữ liệu mẫu
├── <Tên>ViewModel.kt         # ViewModel + UiState
└── <Tên>Screen.kt            # các composable màn hình
```

- **Feature không import Screen/ViewModel của feature khác.** Muốn gọi chéo (vd ai đăng câu hỏi sang forum) thì inject interface Repository của feature kia qua `AppContainer` — như `AiViewModel` nhận `ForumRepository`.
- Không truyền `NavController` vào feature. Screen nhận lambda điều hướng (`onQuestionClick`); việc navigate thuộc về `navigation/`.
- `core/model`: chỉ data class thuần Kotlin, không phụ thuộc Android/UI.
- `core/data`: `AppContainer`, `SampleData`, `StorageRepository` + impl. `core/ui`: theme, composable dùng chung. `core/util`: hàm thuần.
- `navigation/`: chỉ `Routes.kt` và `StudyHubNavHost.kt`. Route mới của feature nào thì thêm vào `Routes` theo mẫu `question/{questionId}` + hàm builder `questionDetail(id)`.
- Sửa `core/`, `navigation/`, `gradle/libs.versions.toml`, `firestore.rules` → báo cả nhóm trước khi sửa.

## 3. Quy ước Git (nhánh, commit message, pull request, review)

- Nhánh:
  - `main` — ổn định, chỉ merge qua PR, không push thẳng.
  - `feature/<feature>-<mô-tả>` — vd `feature/auth-login`, `feature/documents-pdf-viewer`.
  - `fix/<feature>-<mô-tả>` — sửa lỗi; `docs/...` — tài liệu.
- Commit message: `<scope>: <động từ> <nội dung>`, scope là `auth|documents|forum|ai|chat|core|nav|gradle|docs`. Vd: `forum: thêm vote đáp án`, `core: bổ sung model AiChat`.
- Mỗi commit một ý nghĩa trọn vẹn; không commit "wip" cuối ngày rồi để đó.
- Quy trình: `git pull origin main` → tạo nhánh → code → push → mở PR vào `main` → **ít nhất 1 thành viên khác review** → merge. Tự review việc của mình trước khi mở PR.
- Không commit: `google-services.json`, `.env`, `local.properties`, `build/`, file IDE, APK.
- Conflict ở feature nào thì thành viên đó tự giải quyết; conflict ở `core/` thì gọi cả nhóm.

## 4. Quy ước code Kotlin & Jetpack Compose

- Format: 4 spaces, không wildcard import (`import x.*`), không import thừa; theo Kotlin official style (`kotlin.code.style=official`).
- Không dùng `!!`; xử lý null bằng `?.`, `?:`, `let`. Không để warning mới trong code mình viết.
- Composable:
  - Tham số `modifier: Modifier = Modifier` đặt sau các tham số bắt buộc.
  - State đưa lên trên (state hoisting): composable con nhận giá trị + lambda, không tự giữ state nghiệp vụ.
  - Không side-effect trong composition: gọi repo/đổi state trong `LaunchedEffect`, `onClick`, hoặc ViewModel.
  - Collect flow bằng `collectAsStateWithLifecycle()`, không dùng `collectAsState()` thường.
  - `key` cho `items()` của LazyColumn/LazyRow khi có id ổn định.
- Màu/kích thước: dùng `MaterialTheme.colorScheme` / `typography`, không hardcode màu trong Screen (màu định nghĩa ở `core/ui/theme`).
- Icon lấy từ `material-icons-extended`, luôn có `contentDescription`.
- Coroutine: không `GlobalScope`, không `runBlocking` trong UI; dùng `viewModelScope` / `rememberCoroutineScope`.

## 5. Quy ước MVVM (Screen, ViewModel, UiState, StateFlow)

- Luồng một chiều: **Screen → (sự kiện) → ViewModel → Repository → (Flow/Result) → UiState → Screen**. Screen không gọi thẳng Firebase/Cloudinary.
- Mỗi ViewModel một data class `XxxUiState` gộp toàn bộ trạng thái màn hình; expose `val uiState: StateFlow<XxxUiState>` qua `asStateFlow()`, backing `MutableStateFlow` private.
- Cập nhật state bằng `_uiState.update { it.copy(...) }`, không gán `.value` từ nhiều nơi tùy tiện.
- ViewModel nhận **interface** Repository qua constructor, tạo trong Screen bằng `studyHubViewModel { XxxViewModel(it.xxxRepository) }`.
- Hàm repo một lần (one-shot) là `suspend fun ...: Result<T>`; dữ liệu quan sát liên tục là `fun observeXxx(): Flow<...>`.
- Sự kiện một lần (snackbar, điều hướng sau khi lưu): lưu trường thông báo trong UiState + hàm `clearXxx()` sau khi hiển thị (mẫu: `AiUiState.forumPostMessage`).
- Lỗi từ repo: lấy `result.exceptionOrNull()?.message` đưa vào UiState, Screen hiển thị — không nuốt lỗi, không crash.

## 6. Quy ước Repository, DI & chuyển fake sang impl thật

- Interface đặt trong package của feature, là hợp đồng giữa các thành viên: **đổi chữ ký interface phải được cả nhóm đồng ý** (người khác đang code dựa vào nó).
- Impl thật đặt cùng package, tiền tố theo nguồn dữ liệu: `FirestoreForumRepository`, `CloudinaryStorageRepository`.
- Đăng ký repository trong `AppContainer` bằng `by lazy`; chuyển fake → thật đúng một dòng, không sửa Screen/ViewModel.
- Không thêm thư viện DI (Hilt/Koin). Không tạo repository thứ hai cho cùng một nguồn dữ liệu.
- Fake phải trả dữ liệu mẫu từ `SampleData` và mô phỏng được lỗi (trả `Result.failure`) để Screen xử lý nhánh lỗi ngay từ đầu.
- File/ảnh: luôn qua `StorageRepository`, không gọi Cloudinary trực tiếp trong feature.

## 7. Quy ước Firestore (collection, trường, rules)

- Tên collection số nhiều, camelCase, đúng sơ đồ trong README: `users`, `documents`, `questions`, `aiChats`, `chats`; subcollection: `favorites`, `answers`, `votes`, `messages`.
- Trường camelCase; thời gian là **epoch millis (Long)**, tên `createdAt` / `updatedAt`; id là String, trùng tên document id.
- Model Kotlin phải có giá trị mặc định cho mọi trường để `toObject<T>()` hoạt động; thêm trường mới = sửa model + KDoc + README + rules cùng lúc.
- Bộ đếm denormalized (`voteCount`, `answerCount`) chỉ cập nhật qua transaction/batch kèm ghi `votes/{uid}`; không sửa tay trên console.
- Đáp án đúng: chỉ `questions.acceptedAnswerId`, không thêm cờ `isAccepted` vào answer.
- `chatId` 1-1 luôn tạo bằng `Chat.idFor(uid1, uid2)`.
- Mọi thay đổi schema phải đi kèm cập nhật `firestore.rules` và test lại rule trên console (Rules Playground) trước khi merge.

## 8. Quy ước UI/UX & thông báo người dùng

- Toàn bộ chữ hiển thị trên UI là **tiếng Việt**, có dấu, nhất quán thuật ngữ: "tài liệu", "câu hỏi", "trả lời", "đáp án đúng", "yêu thích", "hội thoại".
- Dùng component Material 3 (`Card`, `FilterChip`, `NavigationBar`...), không trộn style Material 2.
- Ba trạng thái bắt buộc của màn danh sách: đang tải (`LoadingScreen`), lỗi (`ErrorScreen`), rỗng (`EmptyScreen`) — lấy từ `core/ui`, không tự vẽ lại.
- Thông báo lỗi cho người dùng: ngắn, nói được việc cần làm (vd "Email và mật khẩu không được để trống"); không lộ stacktrace/technical message ra UI.
- Nút bấm gọi mạng phải disable khi đang xử lý (`isLoading`) để tránh bấm đúp.
- Điều hướng: bottom bar 5 tab cố định thứ tự Diễn đàn · Tài liệu · Hỏi AI · Tin nhắn · Cá nhân; màn chi tiết không hiện bottom bar.

## 9. Quy ước kiểm thử & nghiệm thu

- Trước khi mở PR: `./gradlew assembleDebug` phải xanh; tự chạy thử luồng của mình trên emulator/thiết bị API 26+.
- Unit test (khuyến khích cho logic thật): test ViewModel và Repository impl thật với fake/mock nguồn dữ liệu; đặt trong `app/src/test/java/...` cùng package.
- Test phải xác định (deterministic), không phụ thuộc mạng/máy chủ thật; dùng fake repository có sẵn.
- Mỗi tính năng khi hoàn thiện phải có checklist nghiệm thu thủ công trong mô tả PR: các nhánh đúng/sai/rỗng/lỗi đã chạy.
- Không hạ version thư viện hay né lỗi build bằng cách xóa code người khác; gặp lỗi chung báo cả nhóm.

## 10. Quy ước tài liệu & comment

- KDoc bắt buộc cho: interface Repository (ghi rõ impl thật sẽ dùng nguồn nào), model (ghi đường dẫn collection + trường Firestore), hàm public khó hiểu.
- Comment viết tiếng Việt, giải thích **tại sao**, không lặp lại code; không để comment "tạm", "fix sau" không kèm issue/người chịu trách nhiệm.
- Không commit code chết, hàm thừa, `TODO` không chủ; việc chưa làm phải nằm trong task/issue của nhóm.
- `README.md` cập nhật khi đổi cách cài đặt/chạy; `CONVENTION.md` chỉ sửa qua PR được cả nhóm duyệt.
- Tài liệu nghiệp vụ chi tiết của từng feature đặt trong `docs/` (nếu nhóm tạo thêm), không nhét vào README.