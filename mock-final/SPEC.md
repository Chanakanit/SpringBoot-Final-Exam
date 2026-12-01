# ข้อสอบจำลอง INT261 Final Exam (Mock Final)

**เวลาแนะนำ:** 90 นาที | **คะแนนเต็ม:** 100 คะแนน (Part 1: 50 + Part 2: 50)

> **กติกาสำคัญ:** Part 1 และ Part 2 ถูกออกแบบให้ **แยกอิสระจากกัน (Decoupled)**
> Endpoint ของ Part 1 (`/api/products/**`) เปิดเป็น `permitAll()` เพื่อให้ตรวจ Data Filtering ได้แม้ Part 2 (JWT Auth) ยังทำไม่ผ่าน

---

## โครงสร้างไฟล์

```text
mock-final/
├── SPEC.md                                     # โจทย์ข้อสอบฉบับนี้
├── starter-api/                                # โปรเจกต์ Spring Boot (H2 In-Memory DB, Port 8080)
│   └── src/main/resources/certs/public.pem     # RSA-2048 Public Key (ใช้ตรวจ RS256 Token)
└── grader/
    ├── private.pem                             # กุญแจลับของตัว Test (ห้ามแก้/ห้ามคัดลอกไปใส่ใน starter-api)
    └── test_exam.py                            # สคริปต์ตรวจข้อสอบอัตโนมัติ (Python 3)
```

---

## วิธีรันและวิธีตรวจ

1. **เปิดและรัน `starter-api`** (`MockExamApplication`) ใน IntelliJ (หรือ Maven) — ใช้ H2 ใน memory มีข้อมูลใน `data.sql` พร้อมใช้งานทันที (เวลาจะเทสรอบใหม่ให้กด Restart `MockExamApplication` เพื่อรีเซ็ตข้อมูล H2)
2. **รันตัวตรวจอัตโนมัติ:**
   ```bash
   python3 mock-final/grader/test_exam.py
   ```
   - ตรวจเฉพาะ Part 1: `python3 mock-final/grader/test_exam.py --part 1`
   - ตรวจเฉพาะ Part 2: `python3 mock-final/grader/test_exam.py --part 2`
   - พิมพ์ตัวอย่าง Token ไปลองยิงใน Postman / `jwt.io`: `python3 mock-final/grader/test_exam.py --print-tokens`

---

## Part 1: Data Filtering — JPA Specification (50 คะแนน)

ทำให้ `GET /api/products` และ `GET /api/products/{productCode}` ทำงานตามเงื่อนไขต่อไปนี้ (เปิดเป็น `permitAll()` ไม่ต้องใช้ Token):

### 1.1 `GET /api/products`
รับ Query Parameters ผ่าน `@ModelAttribute ProductQueryDto` และ `Pageable`:

| Parameter | เงื่อนไขการกรอง | หมายเหตุ |
| :--- | :--- | :--- |
| `keyword` | ค้นหาบางส่วนแบบ **case-insensitive** ใน `productName` **หรือ** `productVendor` | ข้ามถ้า `null` หรือ blank |
| `productLine` | กรองตาม `Product -> ProductLine -> productLine` (JOIN, case-insensitive) | ข้ามถ้า `null` หรือ blank |
| `minPrice` | `buyPrice >= minPrice` | รองรับส่งเดี่ยวหรือส่งคู่กับ `maxPrice` |
| `maxPrice` | `buyPrice <= maxPrice` | รองรับส่งเดี่ยวหรือส่งคู่กับ `minPrice` |
| `minStock` | `quantityInStock >= minStock` | ข้ามถ้า `null` |

- **ห้ามเกิด `NullPointerException`** เมื่อไม่ส่ง filter ใด ๆ เลย (ต้องคืนสินค้าทั้งหมดตาม `Pageable`)
- รองรับ pagination และ sorting (เช่น `?page=0&size=2&sort=buyPrice,desc`)

**ไฟล์ที่เกี่ยวข้อง:**
- [ProductSpecifications.java](starter-api/src/main/java/sit/int261/mockexam/specifications/ProductSpecifications.java)

### 1.2 `GET /api/products/{productCode}`
- คืนข้อมูล `Product` (`200 OK`) เมื่อพบ `productCode`
- คืน **`404 Not Found`** เมื่อไม่พบ `productCode`

**ไฟล์ที่เกี่ยวข้อง:**
- [ProductService.java](starter-api/src/main/java/sit/int261/mockexam/services/ProductService.java)

---

## Part 2: Authentication & Authorization — JWT RS256 + RBAC (50 คะแนน)

ตัว Test (`test_exam.py`) จะสร้าง JWT Access Token เซ็นด้วย **RS256** และแนบมาใน Header `Authorization: Bearer <token>` โดยไม่ต้องรัน Auth Server

### รูปแบบ Payload ของ JWT ที่ตัว Test ส่งมา
```json
{
  "sub": "sales-a",
  "iss": "http://exam-auth.sit.int261",
  "aud": "int261-api",
  "iat": 1796140000,
  "exp": 1796143600,
  "authorities": [
    { "authority": "ROLE_SALES_REP" },
    { "authority": "customer:read" },
    { "authority": "order:read" }
  ]
}
```

### 2.1 ตั้งค่า JWT Verification (12 คะแนน)
- แก้ไข `application.properties` ให้ Resource Server ตรวจสอบ Token ด้วย `classpath:certs/public.pem` (`RS256`) และ `audiences=int261-api`
- Token ที่ **ไม่มี / หมดอายุ / เซ็นด้วยคีย์ปลอม / `aud` ผิด** ต้องถูกปฏิเสธด้วย **`401 Unauthorized`**
- เขียน Bean `JwtAuthenticationConverter` ใน `SecurityConfig` เพื่อดึงค่า `"authority"` จาก claim `"authorities"` มาเป็น `GrantedAuthority`

### 2.2 Permission Matrix & Deny by Default (30 คะแนน)
เปิด `@EnableMethodSecurity` และกำหนดสิทธิ์ทั้งใน `SecurityConfig` และ `@PreAuthorize` บน Service/Controller:

| Method & Path | Authority ที่ต้องมี | Role ที่มีสิทธิ์ |
| :--- | :--- | :--- |
| `GET /api/products`, `GET /api/products/**` | *(Public - `permitAll`)* | ทุกคน (Part 1) |
| `GET /api/customers`, `GET /api/customers/{id}` | `customer:read` | `SALES_REP`, `FINANCE` |
| `GET /api/customers/{id}/payments` | `payment:read` | `FINANCE` |
| `PATCH /api/customers/{id}/credit-limit` | `customer:credit:update` | `FINANCE` |
| `GET /api/orders`, `GET /api/orders/{id}` | `order:read` | `SALES_REP` |
| `POST /api/orders/{id}/cancel` | `order:cancel` | `SALES_REP` |
| `GET /api/admin/users` | `user:manage` | `ADMIN` |
| Endpoint อื่น ๆ ที่ไม่ได้ระบุ (เช่น `/api/internal/health`) | `denyAll()` | ไม่มีใครเข้าได้ (`403` เมื่อมี Token / `401` เมื่อไม่มี Token) |

> **ข้อควรระวัง:** `ADMIN` มีสิทธิ์แค่ `user:manage` **ไม่ใช่ superuser ของข้อมูลธุรกิจ** ดังนั้น `ADMIN` ต้องเข้า `/api/orders` และ `/api/customers` ไม่ได้ (`403 Forbidden`)

### 2.3 Business Rule ตอนยกเลิก Order (8 คะแนน)
- `POST /api/orders/{id}/cancel`:
  - ยกเลิกได้เฉพาะ Order ที่ `status` เป็น **`"In Process"`** เท่านั้น -> เปลี่ยนเป็น `"Cancelled"` และคืน `200 OK`
  - ถ้า `status` เป็นอย่างอื่น (เช่น `"Shipped"` หรือ `"Cancelled"`) -> ต้องคืน **`409 Conflict`**
