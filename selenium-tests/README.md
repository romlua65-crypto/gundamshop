# Selenium UI Test – GundamShop (Y4)

Bộ 30 test case Selenium 4 + TestNG + Page Object Model:

| Nhóm | Test case | Số lượng |
|---|---|---|
| Đăng ký | UI_AUTH_001 – UI_AUTH_008 | 8 |
| Đăng nhập | UI_AUTH_009 – UI_AUTH_016 | 8 |
| CRUD sản phẩm | UI_PRD_001 – UI_PRD_014 | 14 |

Nhóm `smoke`: UI_AUTH_001, UI_AUTH_009, UI_PRD_001, UI_PRD_009, UI_PRD_013.

## 1. Yêu cầu

- JDK 21 trở lên, Maven 3.9 trở lên, Chrome.
- Ứng dụng chạy tại `http://localhost:8080`.
- SQL Server có database `project_gundam`, đã chạy `DB/project_gundam.sql`.
- Tài khoản mẫu `admin/123456`, `customer1/123456`, `locked_user/123456`.

## 2. Cấu hình

Sửa `src/test/resources/config.properties` nếu môi trường khác. Có thể ghi đè bằng `-Dbase.url`, `-Dbrowser`, `-Dheadless`.

## 3. Chạy

```bash
mvn clean test
mvn test -Dgroups=smoke
mvn test -Dgroups=regression
mvn test -Dheadless=false
```

Windows: `run-all.bat`, `run-smoke.bat`, `run-visible.bat`.

## 4. Báo cáo

- Surefire/TestNG: `target/surefire-reports/`
- Extent Report: `target/extent-report/index.html`
- Ảnh lỗi: `target/extent-report/screenshots/`

## 5. Dữ liệu test

`DbCleaner` xóa tài khoản `sv_ui%`, xóa sản phẩm tên `UI Test%` và khôi phục sản phẩm mẫu id 4, 5, 7 trước và sau khi chạy. Đặt `db.cleanup=false` nếu muốn tự khôi phục database.

## 6. Cấu trúc

```text
selenium-tests/
├── pom.xml
├── testng.xml
├── run-all.bat
├── run-smoke.bat
├── run-visible.bat
└── src/test/
    ├── java/com/devhobby/selenium/
    │   ├── config/Config.java
    │   ├── core/BaseTest.java
    │   ├── core/DriverFactory.java
    │   ├── core/DbCleaner.java
    │   ├── core/TestListener.java
    │   ├── pages/BasePage.java
    │   ├── pages/RegisterPage.java
    │   ├── pages/LoginPage.java
    │   ├── pages/AdminProductPage.java
    │   └── tests/
    │       ├── RegisterTest.java
    │       ├── LoginTest.java
    │       └── AdminProductTest.java
    └── resources/config.properties
```

## 7. Ghi chú

- UI_AUTH_002 và UI_AUTH_003: một trường vi phạm cả `@NotBlank` và `@Size`, nên ô lỗi hiển thị hai thông báo.
- UI_PRD_007: template không render `th:errors` cho `description`; chỉ có banner lỗi chung.
- Test CRUD thay đổi dữ liệu mẫu; `DbCleaner` khôi phục trước và sau khi chạy.
- Không dùng `Thread.sleep`; mọi chờ dùng `WebDriverWait`.
