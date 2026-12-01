#!/usr/bin/env python3
"""
INT261 Mock Final Exam Automated Grader
Zero external Python dependencies (uses stdlib + /usr/bin/openssl).
"""

import argparse
import base64
import json
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

GRADER_DIR = Path(__file__).resolve().parent
PRIVATE_KEY = GRADER_DIR / "private.pem"
WRONG_KEY = GRADER_DIR / "wrong_private.pem"


def b64url(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def sign_jwt(payload: dict, key_path: Path = PRIVATE_KEY, kid: str = "exam-key-1") -> str:
    header = {"alg": "RS256", "typ": "JWT", "kid": kid}
    signing_input = (
        f"{b64url(json.dumps(header, separators=(',', ':')).encode())}."
        f"{b64url(json.dumps(payload, separators=(',', ':')).encode())}"
    ).encode("ascii")

    proc = subprocess.run(
        ["/usr/bin/openssl", "dgst", "-sha256", "-sign", str(key_path)],
        input=signing_input,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        check=True,
    )
    return f"{signing_input.decode('ascii')}.{b64url(proc.stdout)}"


def build_token(
    sub: str,
    authorities: list[str],
    *,
    exp_offset_seconds: int = 3600,
    key_path: Path = PRIVATE_KEY,
    aud: str = "int261-api",
    iss: str = "http://exam-auth.sit.int261",
) -> str:
    now = int(time.time())
    payload = {
        "sub": sub,
        "iss": iss,
        "aud": aud,
        "iat": now,
        "exp": now + exp_offset_seconds,
        "authorities": [{"authority": a} for a in authorities],
    }
    return sign_jwt(payload, key_path=key_path)


def http_request(
    base_url: str,
    method: str,
    path: str,
    *,
    token: str | None = None,
    body: dict | None = None,
) -> tuple[int, dict | list | str | None]:
    url = base_url.rstrip("/") + path
    headers = {"Accept": "application/json"}
    data = None
    if token is not None:
        headers["Authorization"] = f"Bearer {token}"
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode("utf-8")

    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=5) as resp:
            raw = resp.read().decode("utf-8")
            return resp.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as err:
        raw = err.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(raw) if raw else None
        except json.JSONDecodeError:
            parsed = raw
        return err.code, parsed
    except urllib.error.URLError as exc:
        raise ConnectionError(f"Cannot connect to {url}: {exc.reason}") from exc


def extract_page_info(data: object) -> tuple[list[dict], int]:
    if not isinstance(data, dict) or "content" not in data:
        raise AssertionError(f"Expected Page JSON with 'content', got: {type(data).__name__}")
    content = data["content"]
    total = data.get("totalElements")
    if total is None and isinstance(data.get("page"), dict):
        total = data["page"].get("totalElements")
    if total is None:
        total = len(content)
    return content, int(total)


def codes_from(content: list[dict]) -> list[str]:
    return [item.get("productCode") for item in content]


def run_test(name: str, points: int, fn) -> tuple[int, int]:
    try:
        fn()
        print(f"  [PASS] ({points:2d}/{points:2d}) {name}")
        return points, points
    except Exception as exc:
        print(f"  [FAIL] ( 0/{points:2d}) {name}")
        print(f"         -> {exc}")
        return 0, points


def run_part1(base_url: str) -> tuple[int, int]:
    print("\n=== Part 1: Data Filtering (JPA Specification, No Auth Required) ===")
    earned = 0
    possible = 0

    def assert_products(path: str, expected_codes: set[str], expected_total: int | None = None):
        status, data = http_request(base_url, "GET", path)
        assert status == 200, f"Expected 200, got {status} ({data})"
        content, total = extract_page_info(data)
        got = set(codes_from(content))
        assert got == expected_codes, f"Expected codes {sorted(expected_codes)}, got {sorted(got)}"
        if expected_total is not None:
            assert total == expected_total, f"Expected totalElements={expected_total}, got {total}"

    tests = [
        ("No filters returns all 10 products (no NPE)", 5, lambda: assert_products(
            "/api/products?size=20",
            {"S10_1949", "S12_1099", "S18_1129", "S10_1678", "S10_2016",
             "S18_1662", "S24_1785", "S700_1691", "S18_3029", "S700_2610"},
            expected_total=10,
        )),
        ("keyword=alpine matches productName", 5, lambda: assert_products(
            "/api/products?keyword=alpine", {"S10_1949"}
        )),
        ("keyword=min%20lin matches productVendor (case-insensitive)", 5, lambda: assert_products(
            "/api/products?keyword=" + urllib.parse.quote("min lin"),
            {"S10_1678", "S700_1691", "S18_3029"},
        )),
        ("productLine=Planes filters via ProductLine JOIN", 5, lambda: assert_products(
            "/api/products?productLine=Planes",
            {"S18_1662", "S24_1785", "S700_1691"},
        )),
        ("minPrice=80 (min-only filter)", 5, lambda: assert_products(
            "/api/products?minPrice=80",
            {"S10_1949", "S12_1099", "S18_1129"},
        )),
        ("maxPrice=52 (max-only filter)", 5, lambda: assert_products(
            "/api/products?maxPrice=52",
            {"S10_1678", "S700_1691", "S18_3029", "S700_2610"},
        )),
        ("minPrice=50&maxPrice=70 (range filter)", 5, lambda: assert_products(
            "/api/products?minPrice=50&maxPrice=70",
            {"S10_2016", "S24_1785", "S700_1691", "S18_3029"},
        )),
        ("minStock=6000 (quantityInStock >= minStock)", 5, lambda: assert_products(
            "/api/products?minStock=6000",
            {"S10_1949", "S10_1678", "S10_2016", "S700_2610"},
        )),
    ]

    for label, pts, fn in tests:
        e, p = run_test(label, pts, fn)
        earned += e
        possible += p

    def test_combined_sort_page():
        q = urllib.parse.urlencode({
            "productLine": "Classic Cars",
            "minPrice": "80",
            "minStock": "1000",
            "sort": "buyPrice,desc",
            "page": "0",
            "size": "2",
        })
        status, data = http_request(base_url, "GET", f"/api/products?{q}")
        assert status == 200, f"Expected 200, got {status}"
        content, total = extract_page_info(data)
        got = codes_from(content)
        assert got == ["S10_1949", "S18_1129"], f"Expected ['S10_1949', 'S18_1129'], got {got}"
        assert total == 2, f"Expected totalElements=2, got {total}"

    e, p = run_test("Combined filters + sort=buyPrice,desc + pagination", 5, test_combined_sort_page)
    earned += e
    possible += p

    def test_product_detail():
        s1, d1 = http_request(base_url, "GET", "/api/products/S10_1949")
        assert s1 == 200 and isinstance(d1, dict) and d1.get("productCode") == "S10_1949", (
            f"Expected 200 with productCode S10_1949, got {s1} {d1}"
        )
        s2, _ = http_request(base_url, "GET", "/api/products/NOT_EXIST")
        assert s2 == 404, f"Expected 404 for unknown productCode, got {s2}"

    e, p = run_test("GET /api/products/{code} (200 found, 404 not found)", 5, test_product_detail)
    earned += e
    possible += p

    return earned, possible


def run_part2(base_url: str) -> tuple[int, int]:
    print("\n=== Part 2: Authentication & Authorization (JWT RS256 + RBAC) ===")
    earned = 0
    possible = 0

    sales_token = build_token(
        "sales-a",
        ["ROLE_SALES_REP", "product:read", "customer:read", "order:read", "order:cancel"],
    )
    finance_token = build_token(
        "finance-f",
        ["ROLE_FINANCE", "product:read", "customer:read", "payment:read", "customer:credit:update"],
    )
    admin_token = build_token(
        "admin-1",
        ["ROLE_ADMIN", "user:manage"],
    )
    expired_token = build_token(
        "sales-a",
        ["ROLE_SALES_REP", "customer:read"],
        exp_offset_seconds=-3600,
    )
    wrong_key_token = build_token(
        "sales-a",
        ["ROLE_SALES_REP", "customer:read"],
        key_path=WRONG_KEY,
    )
    wrong_aud_token = build_token(
        "sales-a",
        ["ROLE_SALES_REP", "customer:read"],
        aud="wrong-api",
    )

    def expect_status(method: str, path: str, expected: int, token: str | None = None, body: dict | None = None):
        status, data = http_request(base_url, method, path, token=token, body=body)
        assert status == expected, f"{method} {path}: expected {expected}, got {status} ({data})"
        return data

    tests = [
        ("No token on GET /api/customers -> 401", 3, lambda: expect_status("GET", "/api/customers", 401)),
        ("Expired token on GET /api/customers -> 401", 3, lambda: expect_status("GET", "/api/customers", 401, token=expired_token)),
        ("Wrong-key forged token on GET /api/customers -> 401", 3, lambda: expect_status("GET", "/api/customers", 401, token=wrong_key_token)),
        ("Wrong-audience token on GET /api/customers -> 401", 3, lambda: expect_status("GET", "/api/customers", 401, token=wrong_aud_token)),
        ("SALES_REP GET /api/customers -> 200", 3, lambda: expect_status("GET", "/api/customers", 200, token=sales_token)),
        ("SALES_REP GET /api/orders -> 200", 3, lambda: expect_status("GET", "/api/orders", 200, token=sales_token)),
    ]

    for label, pts, fn in tests:
        e, p = run_test(label, pts, fn)
        earned += e
        possible += p

    def test_cancel_in_process():
        data = expect_status("POST", "/api/orders/5001/cancel", 200, token=sales_token)
        assert isinstance(data, dict) and data.get("status") == "Cancelled", (
            f"Expected order status 'Cancelled', got {data}"
        )

    e, p = run_test("SALES_REP POST /api/orders/5001/cancel (In Process) -> 200", 4, test_cancel_in_process)
    earned += e
    possible += p

    more_tests = [
        ("SALES_REP POST /api/orders/5002/cancel (Shipped) -> 409 Conflict", 4,
         lambda: expect_status("POST", "/api/orders/5002/cancel", 409, token=sales_token)),
        ("SALES_REP GET /api/customers/101/payments -> 403", 3,
         lambda: expect_status("GET", "/api/customers/101/payments", 403, token=sales_token)),
        ("SALES_REP PATCH /api/customers/101/credit-limit -> 403", 3,
         lambda: expect_status("PATCH", "/api/customers/101/credit-limit", 403, token=sales_token, body={"creditLimit": 99999.00})),
    ]
    for label, pts, fn in more_tests:
        e, p = run_test(label, pts, fn)
        earned += e
        possible += p

    def test_finance_payments():
        data = expect_status("GET", "/api/customers/101/payments", 200, token=finance_token)
        assert isinstance(data, list) and len(data) == 2, f"Expected 2 payments for customer 101, got {data}"

    def test_finance_credit_update():
        data = expect_status(
            "PATCH", "/api/customers/101/credit-limit", 200,
            token=finance_token, body={"creditLimit": 55000.00},
        )
        assert isinstance(data, dict) and float(data.get("creditLimit", -1)) == 55000.0, (
            f"Expected creditLimit 55000.0, got {data}"
        )

    e, p = run_test("FINANCE GET /api/customers/101/payments -> 200 (2 items)", 3, test_finance_payments)
    earned += e
    possible += p

    e, p = run_test("FINANCE PATCH /api/customers/101/credit-limit -> 200", 4, test_finance_credit_update)
    earned += e
    possible += p

    e, p = run_test("FINANCE GET /api/orders -> 403", 3,
                    lambda: expect_status("GET", "/api/orders", 403, token=finance_token))
    earned += e
    possible += p

    def test_admin_boundaries():
        expect_status("GET", "/api/admin/users", 200, token=admin_token)
        expect_status("GET", "/api/orders", 403, token=admin_token)
        expect_status("GET", "/api/customers", 403, token=admin_token)

    e, p = run_test("ADMIN GET /api/admin/users -> 200, but business routes -> 403", 4, test_admin_boundaries)
    earned += e
    possible += p

    e, p = run_test("Deny by default: ADMIN GET /api/internal/health -> 403", 4,
                    lambda: expect_status("GET", "/api/internal/health", 403, token=admin_token))
    earned += e
    possible += p

    return earned, possible


def print_sample_tokens() -> None:
    tokens = {
        "SALES_REP": build_token("sales-a", ["ROLE_SALES_REP", "product:read", "customer:read", "order:read", "order:cancel"]),
        "FINANCE": build_token("finance-f", ["ROLE_FINANCE", "product:read", "customer:read", "payment:read", "customer:credit:update"]),
        "ADMIN": build_token("admin-1", ["ROLE_ADMIN", "user:manage"]),
    }
    for name, tok in tokens.items():
        print(f"\n--- {name} ---")
        print(tok)


def main() -> int:
    parser = argparse.ArgumentParser(description="INT261 Mock Final Exam Grader")
    parser.add_argument("--base-url", default="http://localhost:8080", help="Base URL of starter-api")
    parser.add_argument("--part", choices=["1", "2", "all"], default="all", help="Which part to grade")
    parser.add_argument("--print-tokens", action="store_true", help="Print sample RS256 tokens and exit")
    args = parser.parse_args()

    if args.print_tokens:
        print_sample_tokens()
        return 0

    total_earned = 0
    total_possible = 0
    p1_score = None
    p2_score = None

    try:
        if args.part in ("1", "all"):
            e1, m1 = run_part1(args.base_url)
            p1_score = (e1, m1)
            total_earned += e1
            total_possible += m1
        if args.part in ("2", "all"):
            e2, m2 = run_part2(args.base_url)
            p2_score = (e2, m2)
            total_earned += e2
            total_possible += m2
    except ConnectionError as exc:
        print(f"\n[ERROR] เชื่อมต่อเซิร์ฟเวอร์ไม่ได้ ({exc})")
        print("กรุณาสตาร์ท starter-api ให้รันอยู่ที่พอร์ต 8080 ก่อนแล้วค่อยรัน test_exam.py ใหม่ครับ")
        return 2

    print("\n================ SCORE SUMMARY ================")
    if p1_score:
        print(f"  Part 1 (Data Filtering): {p1_score[0]:3d} / {p1_score[1]}")
    if p2_score:
        print(f"  Part 2 (Auth & RBAC):    {p2_score[0]:3d} / {p2_score[1]}")
    print(f"  TOTAL:                   {total_earned:3d} / {total_possible}")
    print("===============================================")
    return 0 if total_earned == total_possible else 1


if __name__ == "__main__":
    sys.exit(main())
