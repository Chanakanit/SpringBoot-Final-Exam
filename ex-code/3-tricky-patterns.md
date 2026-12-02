# 3. โค้ดสำคัญที่ยังไม่ค่อยได้เขียน (เผื่อออกสอบจริง)

---

## 3.1 อ่าน User จาก JWT & เช็กสิทธิ์ราย Object (Data Scope / Ownership)

ใช้เมื่อโจทย์สั่ง เช่น *"`SALES_REP` ดู/ยกเลิกได้เฉพาะ Order ของลูกค้าตัวเอง ถ้าไม่ใช่ของตัวเองให้คืน `403 Forbidden`"*

```java
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

// แบบที่ 1: รับใน Controller
@GetMapping("/api/me")
public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
    return Map.of(
            "sub", jwt.getSubject(),
            "role", jwt.getClaimAsString("role"),
            "claims", jwt.getClaims()
    );
}

// แบบที่ 2: ดึงใน Service (เช็กเจ้าของข้อมูลก่อนคืนค่าหรือแก้ไข)
public Order findOrderForCurrentUser(Integer orderNumber) {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    String currentUser = auth.getName(); // ค่า "sub" จาก JWT
    boolean isManager = auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_SALES_MANAGER"));

    Order order = orderRepository.findById(orderNumber)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

    if (!isManager && !currentUser.equals(order.getCustomer().getSalesRepUsername())) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your customer's order");
    }
    return order;
}

// แบบที่ 3: กรอง List / Page ด้วย Specification ตามคนที่ล็อกอิน
public static Specification<Order> ownedBy(String username) {
    return (root, query, cb) -> {
        if (username == null || username.isBlank()) return null;
        return cb.equal(root.join("customer").get("salesRepUsername"), username);
    };
}
```

---

## 3.2 `JwtAuthenticationConverter` แบบครอบจักรวาล

ใช้เมื่อไม่รู้ว่าข้อสอบจริงส่ง claim ชื่อ `"authorities"`, `"roles"`, `"role"`, หรือ `"scope"` (แถมรองรับทั้งแบบไม่มี/มี `ROLE_` prefix)

```java
@Bean
JwtAuthenticationConverter jwtAuthenticationConverter() {
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(jwt -> {
        List<GrantedAuthority> result = new ArrayList<>();
        for (String claim : List.of("authorities", "roles", "role", "scope", "scp")) {
            Object raw = jwt.getClaim(claim);
            if (raw == null) continue;

            if (raw instanceof String s) {
                for (String token : s.split("[,\\s]+")) {
                    if (!token.isBlank()) result.add(new SimpleGrantedAuthority(token.trim()));
                }
            } else if (raw instanceof Collection<?> list) {
                for (Object item : list) {
                    if (item instanceof String s && !s.isBlank()) {
                        result.add(new SimpleGrantedAuthority(s.trim()));
                    } else if (item instanceof Map<?, ?> map) {
                        Object val = map.get("authority") != null ? map.get("authority") : map.get("role");
                        if (val != null && !val.toString().isBlank()) {
                            result.add(new SimpleGrantedAuthority(val.toString().trim()));
                        }
                    }
                }
            }
        }
        return result;
    });
    return converter;
}
```

---

## 3.3 Custom `JwtDecoder` & Custom JSON 401/403 (เมื่อ Config ปกติไม่พอ)

```java
// 1) Custom JwtDecoder (ใช้เมื่อต้องตรวจ RS256 + iss + aud เองในโค้ด)
@Bean
JwtDecoder jwtDecoder(@Value("${app.jwt.public-key}") RSAPublicKey publicKey) {
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey)
            .signatureAlgorithm(SignatureAlgorithm.RS256)
            .build();
    OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer("http://exam-auth.sit.int261");
    OAuth2TokenValidator<Jwt> withAud = new JwtClaimValidator<List<String>>(
            JwtClaimNames.AUD, aud -> aud != null && aud.contains("int261-api"));
    decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer, withAud));
    return decoder;
}

// 2) Custom JSON response ตอน 401 / 403 (ใส่ใน SecurityFilterChain)
.exceptionHandling(ex -> ex
        .authenticationEntryPoint((req, res, e) -> {
            res.setStatus(401);
            res.setContentType("application/json");
            res.getWriter().write("{\"error\":\"UNAUTHORIZED\"}");
        })
        .accessDeniedHandler((req, res, e) -> {
            res.setStatus(403);
            res.setContentType("application/json");
            res.getWriter().write("{\"error\":\"FORBIDDEN\"}");
        })
)
```

---

## 3.4 ท่า JOIN & Filter ที่ยังไม่ค่อยได้เขียนใน `Specification`

```java
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.format.annotation.DateTimeFormat;

// 1) JOIN ซ้อนหลายชั้น: Order -> Customer -> country
public static Specification<Order> hasCustomerCountry(String country) {
    return (root, query, cb) -> {
        if (country == null || country.isBlank()) return null;
        Join<Order, Customer> c = root.join("customer", JoinType.INNER);
        return cb.equal(cb.lower(c.get("country")), country.trim().toLowerCase());
    };
}

// 2) @OneToMany JOIN (ต้องใส่ query.distinct(true) กันแถวซ้ำ!)
public static Specification<Customer> hasOrderStatus(String status) {
    return (root, query, cb) -> {
        if (status == null || status.isBlank()) return null;
        if (query != null) query.distinct(true);
        Join<Customer, Order> o = root.join("orders", JoinType.INNER);
        return cb.equal(cb.lower(o.get("status")), status.trim().toLowerCase());
    };
}

// 3) กรองช่วงวันที่ LocalDate (ใน DTO ใส่ @DateTimeFormat(iso = DateTimeFormat.ISO.DATE))
public static Specification<Order> orderDateBetween(LocalDate from, LocalDate to) {
    return (root, query, cb) -> {
        if (from == null && to == null) return null;
        if (from != null && to != null) return cb.between(root.get("orderDate"), from, to);
        if (from != null) return cb.greaterThanOrEqualTo(root.get("orderDate"), from);
        return cb.lessThanOrEqualTo(root.get("orderDate"), to);
    };
}

// 4) IN หลายค่า (เช่น ?statuses=In Process&statuses=Shipped)
public static Specification<Order> hasStatusIn(List<String> statuses) {
    return (root, query, cb) -> {
        if (statuses == null || statuses.isEmpty()) return null;
        List<String> lower = statuses.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(s -> s.trim().toLowerCase())
                .toList();
        return lower.isEmpty() ? null : cb.lower(root.get("status")).in(lower);
    };
}

// 5) Boolean flag (เช่น ?inStockOnly=true)
public static Specification<Product> inStockOnly(Boolean flag) {
    return (root, query, cb) -> Boolean.TRUE.equals(flag)
            ? cb.gt(root.get("quantityInStock"), 0)
            : null;
}

// 6) รวมหลายเงื่อนไขด้วย List<Predicate> + แปลง Page เป็น DTO
public static Specification<Order> dynamicFilter(OrderQueryDto dto) {
    return (root, query, cb) -> {
        if (dto == null) return null;
        List<Predicate> list = new ArrayList<>();
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            list.add(cb.equal(cb.lower(root.get("status")), dto.getStatus().trim().toLowerCase()));
        }
        if (dto.getFromDate() != null) {
            list.add(cb.greaterThanOrEqualTo(root.get("orderDate"), dto.getFromDate()));
        }
        return cb.and(list.toArray(new Predicate[0]));
    };
}
// ใน Service: return repository.findAll(spec, pageable).map(mapper::toDto);
```

---

## 3.5 JPA Nested Derived Query & แกะ JWT ใน Terminal (ไม่ง้อเน็ต)

```java
// 1) Entity Payment มี field "private Customer customer;" -> ใน Customer มี "customerNumber"
List<Payment> findByCustomerCustomerNumber(Integer customerNumber);
// ❌ ห้ามเขียน findByCustomerNumber (พังตอน boot!)
```

```bash
# 2) แกะดู Header + Payload ของ JWT ใน Terminal (เช็ก aud, iss, authorities)
python3 -c '
import sys, base64, json
for k, p in zip(["HEADER", "PAYLOAD"], sys.argv[1].split(".")[:2]):
    print(f"=== {k} ==="); print(json.dumps(json.loads(base64.urlsafe_b64decode(p + "=" * (-len(p) % 4))), indent=2))
' "วาง_TOKEN_ตรงนี้"
```
