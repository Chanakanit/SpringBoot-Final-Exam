package exam.mobile.s67130500006;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ExamApiIntegrationTest {

    private static final String BASE = "/api/v1/67130500006";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Set<String> fieldNames(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    private void assertErrorSchema(MvcResult res, int expectedStatus, String expectedCode, String expectedPath) throws Exception {
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        assertEquals(Set.of("status", "code", "message", "path", "fieldErrors"), fieldNames(root));
        assertEquals(expectedStatus, root.get("status").asInt());
        assertEquals(expectedCode, root.get("code").asText());
        assertEquals(expectedPath, root.get("path").asText());
        assertFalse(root.get("message").asText().isBlank());
        assertTrue(root.get("fieldErrors").isArray());
    }

    @Test
    void seedReadCustomersAndOrders() throws Exception {
        MvcResult custRes = mockMvc.perform(get(BASE + "/customers"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();
        JsonNode customers = objectMapper.readTree(custRes.getResponse().getContentAsString());
        assertTrue(customers.isArray());
        assertEquals(30, customers.size());
        long prevId = 0;
        for (JsonNode c : customers) {
            assertEquals(Set.of("id", "name", "email", "phone", "address"), fieldNames(c));
            assertTrue(c.get("id").isIntegralNumber());
            long id = c.get("id").asLong();
            assertTrue(id > prevId);
            prevId = id;
        }
        assertTrue(customers.get(2).has("address"));
        assertTrue(customers.get(2).get("address").isNull());

        mockMvc.perform(get(BASE + "/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.email", is("customer01@example.test")));

        MvcResult ordRes = mockMvc.perform(get(BASE + "/orders"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();
        JsonNode orders = objectMapper.readTree(ordRes.getResponse().getContentAsString());
        assertTrue(orders.isArray());
        assertEquals(6, orders.size());
        prevId = 0;
        for (JsonNode o : orders) {
            assertEquals(Set.of("id", "customer", "items", "total"), fieldNames(o));
            assertEquals(Set.of("id", "name", "email"), fieldNames(o.get("customer")));
            assertTrue(o.get("total").isNumber());
            long id = o.get("id").asLong();
            assertTrue(id > prevId);
            prevId = id;
            for (JsonNode item : o.get("items")) {
                assertEquals(Set.of("productId", "sku", "name", "quantity", "unitPrice", "lineTotal"), fieldNames(item));
                assertTrue(item.get("unitPrice").isNumber());
                assertTrue(item.get("lineTotal").isNumber());
            }
        }

        mockMvc.perform(get(BASE + "/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.customer.id", is(1)))
                .andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void orderFilteringValidAndInvalid() throws Exception {
        mockMvc.perform(get(BASE + "/orders").param("customerId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id", is(3)))
                .andExpect(jsonPath("$[1].id", is(4)));

        mockMvc.perform(get(BASE + "/orders").param("minTotal", "10000.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        // Boundary inclusive check: order 4 has total 11980.18
        mockMvc.perform(get(BASE + "/orders").param("customerId", "2").param("minTotal", "11980.18"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get(BASE + "/orders").param("customerId", "2").param("minTotal", "10000.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get(BASE + "/orders").param("minTotal", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)));

        mockMvc.perform(get(BASE + "/orders").param("customerId", "999"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        // Unknown query parameter should be ignored by Spring
        mockMvc.perform(get(BASE + "/orders").param("customerId", "2").param("unknownParam", "abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        String[] badQueries = {
                "?customerId=",
                "?customerId=0",
                "?customerId=-1",
                "?customerId=abc",
                "?customerId=1&customerId=2",
                "?minTotal=",
                "?minTotal=-1",
                "?minTotal=10.123",
                "?minTotal=abc"
        };
        for (String q : badQueries) {
            MvcResult res = mockMvc.perform(get(BASE + "/orders" + q))
                    .andExpect(status().isBadRequest())
                    .andReturn();
            assertErrorSchema(res, 400, "INVALID_REQUEST", BASE + "/orders");
            JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
            assertEquals(0, root.get("fieldErrors").size());
        }
    }

    @Test
    void customerCrudLifecycleAndValidations() throws Exception {
        String email = "TestUser_" + UUID.randomUUID().toString().substring(0, 8) + "@EXAMPLE.TEST";
        String createBody = """
                {
                  "id": 9999,
                  "name": "  Alice Exam  ",
                  "email": "  %s  ",
                  "phone": " 0812345678 ",
                  "address": "  123 Street  "
                }
                """.formatted(email);

        MvcResult createRes = mockMvc.perform(post(BASE + "/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long id = created.get("id").asLong();
        assertNotEquals(9999L, id);
        assertEquals("Alice Exam", created.get("name").asText());
        assertEquals(email.toLowerCase(), created.get("email").asText());
        assertEquals("0812345678", created.get("phone").asText());
        assertEquals("  123 Street  ", created.get("address").asText());

        String location = createRes.getResponse().getHeader("Location");
        assertNotNull(location);
        assertTrue(location.endsWith(BASE + "/customers/" + id));

        mockMvc.perform(get(BASE + "/customers/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alice Exam")))
                .andExpect(jsonPath("$.email", is(email.toLowerCase())));

        // Duplicate email check (case + surrounding spaces)
        String dupBody = """
                {
                  "name": "Another",
                  "email": "  %s  ",
                  "phone": "0899999999"
                }
                """.formatted(email.toUpperCase());
        MvcResult dupRes = mockMvc.perform(post(BASE + "/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupBody))
                .andExpect(status().isConflict())
                .andReturn();
        assertErrorSchema(dupRes, 409, "DUPLICATE_EMAIL", BASE + "/customers");

        // PUT full replace: omit address -> null, keep own email
        String putSameEmail = """
                {
                  "name": "Alice Updated",
                  "email": "%s",
                  "phone": "0822223333"
                }
                """.formatted(email.toUpperCase());
        mockMvc.perform(put(BASE + "/customers/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putSameEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)))
                .andExpect(jsonPath("$.name", is("Alice Updated")))
                .andExpect(jsonPath("$.email", is(email.toLowerCase())))
                .andExpect(jsonPath("$.address", nullValue()));

        // Idempotent repeat PUT
        mockMvc.perform(put(BASE + "/customers/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putSameEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alice Updated")));

        // PUT with another customer's email -> 409 DUPLICATE_EMAIL and does not mutate name
        String putConflictEmail = """
                {
                  "name": "MUST NOT SAVE",
                  "email": "customer01@example.test",
                  "phone": "0822223333"
                }
                """;
        MvcResult putDupRes = mockMvc.perform(put(BASE + "/customers/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putConflictEmail))
                .andExpect(status().isConflict())
                .andReturn();
        assertErrorSchema(putDupRes, 409, "DUPLICATE_EMAIL", BASE + "/customers/" + id);

        mockMvc.perform(get(BASE + "/customers/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alice Updated")));

        // PUT non-existent customer checked BEFORE email duplicate
        MvcResult putNotFound = mockMvc.perform(put(BASE + "/customers/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putConflictEmail))
                .andExpect(status().isNotFound())
                .andReturn();
        assertErrorSchema(putNotFound, 404, "CUSTOMER_NOT_FOUND", BASE + "/customers/999999");

        // DELETE customer 1 who has orders -> 409 CUSTOMER_HAS_ORDERS
        MvcResult delHasOrders = mockMvc.perform(delete(BASE + "/customers/1"))
                .andExpect(status().isConflict())
                .andReturn();
        assertErrorSchema(delHasOrders, 409, "CUSTOMER_HAS_ORDERS", BASE + "/customers/1");
        mockMvc.perform(get(BASE + "/customers/1")).andExpect(status().isOk());

        // DELETE newly created customer -> 204 empty body, then 404
        mockMvc.perform(delete(BASE + "/customers/" + id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        MvcResult getDeleted = mockMvc.perform(get(BASE + "/customers/" + id))
                .andExpect(status().isNotFound())
                .andReturn();
        assertErrorSchema(getDeleted, 404, "CUSTOMER_NOT_FOUND", BASE + "/customers/" + id);

        MvcResult delAgain = mockMvc.perform(delete(BASE + "/customers/" + id))
                .andExpect(status().isNotFound())
                .andReturn();
        assertErrorSchema(delAgain, 404, "CUSTOMER_NOT_FOUND", BASE + "/customers/" + id);
    }

    @Test
    void orderCrudCalculationAtomicityAndValidations() throws Exception {
        int initialCount = objectMapper.readTree(
                mockMvc.perform(get(BASE + "/orders")).andReturn().getResponse().getContentAsString()
        ).size();

        // Client tries to spoof total, unitPrice, lineTotal
        String orderBody = """
                {
                  "id": 999,
                  "customerId": 1,
                  "total": 1.00,
                  "items": [
                    { "productId": 1, "quantity": 2, "unitPrice": 0.01, "lineTotal": 0.02 },
                    { "productId": 6, "quantity": 3, "unitPrice": 0.01, "lineTotal": 0.03 }
                  ]
                }
                """;
        MvcResult createRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long orderId = created.get("id").asLong();
        assertNotEquals(999L, orderId);
        assertTrue(createRes.getResponse().getHeader("Location").endsWith(BASE + "/orders/" + orderId));
        assertEquals(0, new BigDecimal("42979.97").compareTo(created.get("total").decimalValue()));
        assertEquals(1, created.get("items").get(0).get("productId").asInt());
        assertEquals(6, created.get("items").get(1).get("productId").asInt());
        assertEquals(0, new BigDecimal("39980.00").compareTo(created.get("items").get(0).get("lineTotal").decimalValue()));
        assertEquals(0, new BigDecimal("2999.97").compareTo(created.get("items").get(1).get("lineTotal").decimalValue()));

        // Nested validation: quantity out of range -> items[0].quantity
        String badQty = """
                {
                  "customerId": 1,
                  "items": [ { "productId": 1, "quantity": 21 } ]
                }
                """;
        MvcResult badQtyRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badQty))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertErrorSchema(badQtyRes, 400, "VALIDATION_ERROR", BASE + "/orders");
        assertEquals("items[0].quantity",
                objectMapper.readTree(badQtyRes.getResponse().getContentAsString())
                        .get("fieldErrors").get(0).get("field").asText());

        // Null item -> field must be items[0]
        String nullItem = """
                {
                  "customerId": 1,
                  "items": [ null ]
                }
                """;
        MvcResult nullItemRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nullItem))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertErrorSchema(nullItemRes, 400, "VALIDATION_ERROR", BASE + "/orders");
        assertEquals("items[0]",
                objectMapper.readTree(nullItemRes.getResponse().getContentAsString())
                        .get("fieldErrors").get(0).get("field").asText());

        // Duplicate productId -> field must be items
        String dupProd = """
                {
                  "customerId": 1,
                  "items": [
                    { "productId": 1, "quantity": 1 },
                    { "productId": 1, "quantity": 2 }
                  ]
                }
                """;
        MvcResult dupProdRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupProd))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertErrorSchema(dupProdRes, 400, "VALIDATION_ERROR", BASE + "/orders");
        assertEquals("items",
                objectMapper.readTree(dupProdRes.getResponse().getContentAsString())
                        .get("fieldErrors").get(0).get("field").asText());

        // Float quantity -> 400 INVALID_REQUEST
        String floatQty = """
                {
                  "customerId": 1,
                  "items": [ { "productId": 1, "quantity": 1.5 } ]
                }
                """;
        MvcResult floatQtyRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(floatQty))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertErrorSchema(floatQtyRes, 400, "INVALID_REQUEST", BASE + "/orders");

        // Missing customer -> 404 CUSTOMER_NOT_FOUND
        String missingCust = """
                {
                  "customerId": 999999,
                  "items": [ { "productId": 1, "quantity": 1 } ]
                }
                """;
        MvcResult missingCustRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingCust))
                .andExpect(status().isNotFound())
                .andReturn();
        assertErrorSchema(missingCustRes, 404, "CUSTOMER_NOT_FOUND", BASE + "/orders");

        // Last item missing product -> 404 PRODUCT_NOT_FOUND and atomic rollback
        String missingLastProd = """
                {
                  "customerId": 1,
                  "items": [
                    { "productId": 1, "quantity": 1 },
                    { "productId": 999999, "quantity": 1 }
                  ]
                }
                """;
        MvcResult missingProdRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingLastProd))
                .andExpect(status().isNotFound())
                .andReturn();
        assertErrorSchema(missingProdRes, 404, "PRODUCT_NOT_FOUND", BASE + "/orders");

        // Last item inactive product (id 11) -> 409 PRODUCT_UNAVAILABLE and atomic rollback
        String inactiveLastProd = """
                {
                  "customerId": 1,
                  "items": [
                    { "productId": 1, "quantity": 1 },
                    { "productId": 11, "quantity": 1 }
                  ]
                }
                """;
        MvcResult inactiveRes = mockMvc.perform(post(BASE + "/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactiveLastProd))
                .andExpect(status().isConflict())
                .andReturn();
        assertErrorSchema(inactiveRes, 409, "PRODUCT_UNAVAILABLE", BASE + "/orders");

        // Verify failed orders left no partial records
        int countAfterFailed = objectMapper.readTree(
                mockMvc.perform(get(BASE + "/orders")).andReturn().getResponse().getContentAsString()
        ).size();
        assertEquals(initialCount + 1, countAfterFailed);

        // DELETE created order -> 204 empty body, repeat GET/DELETE -> 404 ORDER_NOT_FOUND
        mockMvc.perform(delete(BASE + "/orders/" + orderId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        MvcResult getDelOrder = mockMvc.perform(get(BASE + "/orders/" + orderId))
                .andExpect(status().isNotFound())
                .andReturn();
        assertErrorSchema(getDelOrder, 404, "ORDER_NOT_FOUND", BASE + "/orders/" + orderId);

        MvcResult delOrderAgain = mockMvc.perform(delete(BASE + "/orders/" + orderId))
                .andExpect(status().isNotFound())
                .andReturn();
        assertErrorSchema(delOrderAgain, 404, "ORDER_NOT_FOUND", BASE + "/orders/" + orderId);

        // Customer 1 and products remain intact
        mockMvc.perform(get(BASE + "/customers/1")).andExpect(status().isOk());
        mockMvc.perform(get(BASE + "/products")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(12)));
    }

    @Test
    void httpSemanticsInvalidPathsBodiesAndWrongStudentId() throws Exception {
        String[] badIds = {"0", "-1", "abc", "9223372036854775808"};
        for (String bad : badIds) {
            MvcResult custRes = mockMvc.perform(get(BASE + "/customers/" + bad))
                    .andExpect(status().isBadRequest())
                    .andReturn();
            assertErrorSchema(custRes, 400, "INVALID_REQUEST", BASE + "/customers/" + bad);

            MvcResult ordRes = mockMvc.perform(get(BASE + "/orders/" + bad))
                    .andExpect(status().isBadRequest())
                    .andReturn();
            assertErrorSchema(ordRes, 400, "INVALID_REQUEST", BASE + "/orders/" + bad);
        }

        // Malformed JSON and empty body
        MvcResult malformedRes = mockMvc.perform(post(BASE + "/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertErrorSchema(malformedRes, 400, "INVALID_REQUEST", BASE + "/customers");

        MvcResult emptyRes = mockMvc.perform(post(BASE + "/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertErrorSchema(emptyRes, 400, "INVALID_REQUEST", BASE + "/customers");

        // 405 METHOD_NOT_ALLOWED
        MvcResult methodRes = mockMvc.perform(put(BASE + "/orders/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andReturn();
        assertErrorSchema(methodRes, 405, "METHOD_NOT_ALLOWED", BASE + "/orders/1");

        // 415 UNSUPPORTED_MEDIA_TYPE
        MvcResult mediaRes = mockMvc.perform(post(BASE + "/customers")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain"))
                .andExpect(status().isUnsupportedMediaType())
                .andReturn();
        assertErrorSchema(mediaRes, 415, "UNSUPPORTED_MEDIA_TYPE", BASE + "/customers");

        // Wrong student ID -> 404
        mockMvc.perform(get("/api/v1/67130500002/customers"))
                .andExpect(status().isNotFound());
    }
}
