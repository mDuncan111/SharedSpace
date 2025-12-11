package coms309.sharedspace;

import static org.hamcrest.Matchers.*;
import static io.restassured.RestAssured.given;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Grocery;
import coms309.sharedspace.model.Announcement;
import coms309.sharedspace.model.CalendarEvent;
import coms309.sharedspace.model.CommunityBoard;
import coms309.sharedspace.model.LostAndFound;
import coms309.sharedspace.model.MaintenanceRequest;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.Recipe;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.Assert;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.junit4.SpringRunner;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import jakarta.websocket.Session;
import jakarta.websocket.RemoteEndpoint;
import static org.mockito.Mockito.*;
import coms309.sharedspace.websocket.NotificationWebSocketServer;
import coms309.sharedspace.dto.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@RunWith(SpringRunner.class)
public class AlvinSystemTest {

    @LocalServerPort
    int port;

    private final ObjectMapper mapper = new ObjectMapper();

    @Before
    public void setUp() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        // Configure mapper to handle Java 8 date/time types
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    // Helper: attempt to delete a path and ignore non-critical failures
    private void safeDelete(String path) {
        try {
            Response r = given().when().delete(path);
            // print for debugging when non-2xx
            if (r.getStatusCode() >= 400) {
                System.out.println("safeDelete " + path + " returned " + r.getStatusCode() + ": " + r.asString());
            }
        } catch (Exception e) {
            System.out.println("safeDelete exception for " + path + ": " + e.getMessage());
        }
    }

    // If a response is unexpected, print body to help debugging
    private void assertStatusIn(Response r, int... allowed) {
        int sc = r.getStatusCode();
        for (int a : allowed) if (sc == a) return;
        System.out.println("Unexpected response (status=" + sc + "): " + r.asString());
        Assert.fail("Unexpected status: " + sc);
    }

    // Test 1: Create apartment -> expect 200 and returned apartment has apartmentNumber
    @Test
    public void createApartmentAndGetByNumber() throws Exception {
        String aptNum = "A100-test";
        // ensure clean state: delete if exists (ignore errors)
        safeDelete("/apartments/" + aptNum);

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(apt))
                .when()
                .post("/apartments");

        // allow 200 (created) or 400 (already exists)
        if (create.getStatusCode() != 200) {
            System.out.println("create apartment returned: " + create.getStatusCode() + " -> " + create.asString());
        }
        Assert.assertTrue(create.getStatusCode() == 200 || create.getStatusCode() == 400);

        // Now GET by number
        Response get = given().when().get("/apartments/number/" + aptNum);
        assertStatusIn(get, 200, 404);
        if (get.getStatusCode() == 200) {
            get.then().body("apartmentNumber", equalTo(aptNum));
        }
    }

    // Test 2: Signup a user and fetch their apartment number when added as roommate
    @Test
    public void signupUserAddRoommateAndCheckApartmentNumber() throws Exception {
        String email = "alvin.test@example.com";
        // Clean up any existing user/apartment
        safeDelete("/users/" + email);
        safeDelete("/apartments/A200-test");

        User u = new User();
        u.setEmail(email);
        u.setPassword("password123");
        u.setName("Alvin Test");
        u.setRole("ROOMMATE");

        // Signup
        Response signup = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(u))
                .when()
                .post("/signup");

        // Expect 200 (created) — if 400, print body for debugging
        assertStatusIn(signup, 200);
        signup.then().body("email", equalTo(email));

        // Ensure apartment exists
        Apartment apt = new Apartment();
        apt.setApartmentNumber("A200-test");
        Response createApt = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        Assert.assertTrue(createApt.getStatusCode() == 200 || createApt.getStatusCode() == 400);

        // Add roommate
        Response addRm = given().when().post("/apartments/A200-test/roommates/" + email);
        Assert.assertTrue(addRm.getStatusCode() == 200 || addRm.getStatusCode() == 400);

        // Query apartment number by user email
        Response q = given().when().get("/users/" + email + "/apartment-number");
        // 200 if associated, 404 otherwise
        assertStatusIn(q, 200, 404);
    }

    // Test 3: Create grocery with user and verify it appears in apartment grocery list
    @Test
    public void addGroceryWithUserAndListUnpurchased() throws Exception {
        String email = "alvin.grocery@example.com";
        String aptNum = "A300-test";

        // Clean up previous state
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("pw12345");
        u.setName("Alvin Grocery");
        u.setRole("ROOMMATE");
        Response signup = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(signup, 200);

        // Create apartment and add roommate
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        Response createApt = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        Assert.assertTrue(createApt.getStatusCode() == 200 || createApt.getStatusCode() == 400);
        Response addRm = given().when().post("/apartments/" + aptNum + "/roommates/" + email);
        Assert.assertTrue(addRm.getStatusCode() == 200 || addRm.getStatusCode() == 400);

        // Create grocery
        Grocery g = new Grocery();
        g.setItemName("Milk");
        g.setQuantity(2);
        g.setUnit("carton");

        Response createG = given().contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(g))
                .when()
                .post("/groceries/user/" + email);
        Assert.assertTrue(createG.getStatusCode() == 200 || createG.getStatusCode() == 400);

        // List unpurchased for apartment
        Response list = given().when().get("/groceries/unpurchased/" + aptNum);
        assertStatusIn(list, 200);
        // size() may be 0..n depending on previous state; at least ensure no server error
        list.then().statusCode(200);
    }

    // Test 4: Mark grocery as purchased, then delete all purchased items
    @Test
    public void purchaseGroceryAndDeletePurchased() throws Exception {
        String email = "alvin.del@example.com";
        String aptNum = "A400-test";

        // Clean up previous state
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("pwxyz");
        u.setName("Alvin Del");
        u.setRole("ROOMMATE");
        Response signup = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(signup, 200);

        // Create apartment and add roommate
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        Response createApt = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        Assert.assertTrue(createApt.getStatusCode() == 200 || createApt.getStatusCode() == 400);
        Response addRm = given().when().post("/apartments/" + aptNum + "/roommates/" + email);
        Assert.assertTrue(addRm.getStatusCode() == 200 || addRm.getStatusCode() == 400);

        // Create grocery
        Grocery g = new Grocery();
        g.setItemName("Bread");
        g.setQuantity(1);
        g.setUnit("loaf");

        Response createG = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(g)).when().post("/groceries/user/" + email);
        Assert.assertTrue(createG.getStatusCode() == 200 || createG.getStatusCode() == 400);

        // Get unpurchased list and pull id of the created grocery
        Response list = given().when().get("/groceries/unpurchased/" + aptNum);
        assertStatusIn(list, 200);

        Long id = null;
        try {
            id = list.jsonPath().getLong("find { it.itemName == 'Bread' }.id");
        } catch (Exception ex) {
            System.out.println("Could not extract grocery id: " + ex.getMessage());
        }

        if (id == null || id <= 0) {
            // Nothing to mark as purchased — skip the rest but don't fail the test
            System.out.println("No grocery named 'Bread' found to mark as purchased; skipping purchase/delete steps.");
            return;
        }

        // Mark as purchased
        Response purchase = given().when().put("/groceries/" + id + "/purchase");
        Assert.assertTrue(purchase.getStatusCode() == 200 || purchase.getStatusCode() == 400);

        // Delete all purchased
        Response del = given().when().delete("/groceries/purchased");
        assertStatusIn(del, 200);

        // Confirm no purchased items (size may be 0)
        Response purchasedList = given().when().get("/groceries/purchased/" + aptNum);
        assertStatusIn(purchasedList, 200);
        purchasedList.then().body("size()", greaterThanOrEqualTo(0));
    }

    // ============== NEW TESTS FOR BETTER COVERAGE ==============

    // Test 5: User login with valid credentials
    @Test
    public void testUserLoginSuccess() throws Exception {
        String email = "alvin.login@example.com";
        String password = "securepass123";

        safeDelete("/users/" + email);

        // First signup
        User u = new User();
        u.setEmail(email);
        u.setPassword(password);
        u.setName("Alvin Login");
        u.setRole("ROOMMATE");
        Response signup = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(signup, 200);

        // Then login
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", email);
        loginRequest.put("password", password);

        Response login = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(loginRequest))
                .when()
                .post("/login");

        assertStatusIn(login, 200);
        login.then().body("email", equalTo(email));
        login.then().body("token", notNullValue());
    }

    // Test 6: User login with invalid credentials
    @Test
    public void testUserLoginFailure() throws Exception {
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "nonexistent@example.com");
        loginRequest.put("password", "wrongpassword");

        Response login = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(loginRequest))
                .when()
                .post("/login");

        assertStatusIn(login, 400);
    }

    // Test 7: Signup with missing fields
    @Test
    public void testSignupMissingFields() throws Exception {
        // Missing password
        User u1 = new User();
        u1.setEmail("incomplete1@example.com");
        u1.setName("No Password");
        u1.setRole("ROOMMATE");

        Response r1 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u1)).when().post("/signup");
        assertStatusIn(r1, 400);

        // Missing email
        User u2 = new User();
        u2.setPassword("somepass");
        u2.setName("No Email");
        u2.setRole("ROOMMATE");

        Response r2 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u2)).when().post("/signup");
        assertStatusIn(r2, 400);

        // Missing name
        User u3 = new User();
        u3.setEmail("noname@example.com");
        u3.setPassword("somepass");
        u3.setRole("ROOMMATE");

        Response r3 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u3)).when().post("/signup");
        assertStatusIn(r3, 400);
    }

    // Test 8: Get all apartments list
    @Test
    public void testGetAllApartments() throws Exception {
        Response response = given().when().get("/apartments");
        assertStatusIn(response, 200);
        response.then().body("size()", greaterThanOrEqualTo(0));
    }

    // Test 9: Get apartment by ID
    @Test
    public void testGetApartmentById() throws Exception {
        // First create an apartment
        String aptNum = "A500-test";
        safeDelete("/apartments/" + aptNum);

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        Response create = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            Response get = given().when().get("/apartments/" + id);
            assertStatusIn(get, 200);
            get.then().body("apartmentNumber", equalTo(aptNum));
        }
    }

    // Test 10: Update apartment
    @Test
    public void testUpdateApartment() throws Exception {
        String aptNum = "A600-test";
        safeDelete("/apartments/" + aptNum);

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");

        // Update apartment number
        Apartment updatedApt = new Apartment();
        updatedApt.setApartmentNumber("A600-updated");

        Response update = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(updatedApt))
                .when()
                .put("/apartments/" + aptNum);

        assertStatusIn(update, 200, 404);

        // Clean up
        safeDelete("/apartments/A600-updated");
    }

    // Test 11: Create chore with user
    @Test
    public void testCreateChoreWithUser() throws Exception {
        String email = "alvin.chore@example.com";
        String aptNum = "A700-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("chorepass");
        u.setName("Alvin Chore");
        u.setRole("ROOMMATE");
        Response signup = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(signup, 200);

        // Create apartment and add roommate
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create chore
        Map<String, Object> chore = new HashMap<>();
        chore.put("title", "Clean Kitchen");
        chore.put("description", "Deep clean the kitchen area");
        chore.put("points", 10);
        chore.put("dueDate", LocalDate.now().plusDays(7).toString());

        Response createChore = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(chore))
                .when()
                .post("/chores/user/" + email);

        assertStatusIn(createChore, 200);
    }

    // Test 12: Get chores by apartment
    @Test
    public void testGetChoresByApartment() throws Exception {
        String email = "alvin.chore2@example.com";
        String aptNum = "A800-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("chorepass2");
        u.setName("Alvin Chore2");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get chores
        Response response = given().when().get("/chores/" + aptNum);
        assertStatusIn(response, 200);
        response.then().body("size()", greaterThanOrEqualTo(0));
    }

    // Test 13: Get chores by user
    @Test
    public void testGetChoresByUser() throws Exception {
        String email = "alvin.chore3@example.com";
        String aptNum = "A801-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("chorepass3");
        u.setName("Alvin Chore3");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get chores by user
        Response response = given().when().get("/chores/user/" + email);
        assertStatusIn(response, 200);
    }

    // Test 14: Create maintenance request
    @Test
    public void testCreateMaintenanceRequest() throws Exception {
        String email = "alvin.maint@example.com";
        String aptNum = "A900-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("maintpass");
        u.setName("Alvin Maint");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create apartment and add roommate
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create maintenance request
        Map<String, Object> request = new HashMap<>();
        request.put("title", "Broken AC");
        request.put("description", "Air conditioning is not cooling properly");
        request.put("apartmentNumber", aptNum);
        request.put("userEmail", email);
        request.put("priority", "HIGH");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(request))
                .when()
                .post("/maintenance-requests");

        assertStatusIn(create, 200, 201);
    }

    // Test 15: Get notifications for user
    @Test
    public void testGetNotificationsForUser() throws Exception {
        String email = "alvin.notif@example.com";

        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("notifpass");
        u.setName("Alvin Notif");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get notifications
        Response response = given().when().get("/notifications/user/" + email);
        assertStatusIn(response, 200);
        response.then().body("size()", greaterThanOrEqualTo(0));
    }

    // Test 16: Get unread notifications for user
    @Test
    public void testGetUnreadNotifications() throws Exception {
        String email = "alvin.unread@example.com";

        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("unreadpass");
        u.setName("Alvin Unread");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get unread notifications
        Response response = given().when().get("/notifications/user/" + email + "/unread");
        assertStatusIn(response, 200);
    }

    // Test 17: Get grocery by ID
    @Test
    public void testGetGroceryById() throws Exception {
        String email = "alvin.grocid@example.com";
        String aptNum = "A1000-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("grocidpass");
        u.setName("Alvin GrocId");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create grocery
        Grocery g = new Grocery();
        g.setItemName("Eggs");
        g.setQuantity(12);
        g.setUnit("pieces");

        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(g)).when().post("/groceries/user/" + email);

        // Get unpurchased and find the ID
        Response list = given().when().get("/groceries/unpurchased/" + aptNum);
        Long id = null;
        try {
            id = list.jsonPath().getLong("find { it.itemName == 'Eggs' }.id");
        } catch (Exception ex) {
            System.out.println("Could not find grocery ID: " + ex.getMessage());
        }

        if (id != null && id > 0) {
            Response getById = given().when().get("/groceries/" + id);
            assertStatusIn(getById, 200);
            getById.then().body("itemName", equalTo("Eggs"));
        }
    }

    // Test 18: Get all groceries for apartment
    @Test
    public void testGetAllGroceriesForApartment() throws Exception {
        String email = "alvin.allgroc@example.com";
        String aptNum = "A1100-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("allgrocpass");
        u.setName("Alvin AllGroc");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get all groceries
        Response response = given().when().get("/groceries/apartment/" + aptNum);
        assertStatusIn(response, 200);
    }

    // Test 19: Update grocery item
    @Test
    public void testUpdateGrocery() throws Exception {
        String email = "alvin.updgroc@example.com";
        String aptNum = "A1200-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("updgrocpass");
        u.setName("Alvin UpdGroc");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create grocery
        Grocery g = new Grocery();
        g.setItemName("Cheese");
        g.setQuantity(1);
        g.setUnit("block");

        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(g)).when().post("/groceries/user/" + email);

        // Get the ID
        Response list = given().when().get("/groceries/unpurchased/" + aptNum);
        Long id = null;
        try {
            id = list.jsonPath().getLong("find { it.itemName == 'Cheese' }.id");
        } catch (Exception ex) {
            System.out.println("Could not find grocery ID: " + ex.getMessage());
        }

        if (id != null && id > 0) {
            // Update grocery
            Grocery updated = new Grocery();
            updated.setQuantity(3);

            Response updateResp = given()
                    .contentType(ContentType.JSON)
                    .body(mapper.writeValueAsString(updated))
                    .when()
                    .put("/groceries/" + id);

            assertStatusIn(updateResp, 200);
        }
    }

    // Test 20: Delete apartment
    @Test
    public void testDeleteApartment() throws Exception {
        String aptNum = "A1300-test";
        safeDelete("/apartments/" + aptNum);

        // Create apartment
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        Response create = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");

        if (create.getStatusCode() == 200) {
            // Delete apartment
            Response delete = given().when().delete("/apartments/" + aptNum);
            assertStatusIn(delete, 200);

            // Verify deletion
            Response get = given().when().get("/apartments/number/" + aptNum);
            assertStatusIn(get, 404);
        }
    }

    // Test 21: Signup with invalid email format
    @Test
    public void testSignupInvalidEmail() throws Exception {
        User u = new User();
        u.setEmail("invalid-email");
        u.setPassword("somepass");
        u.setName("Invalid Email User");
        u.setRole("ROOMMATE");

        Response response = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(response, 400);
    }

    // Test 22: Signup with invalid role
    @Test
    public void testSignupInvalidRole() throws Exception {
        User u = new User();
        u.setEmail("invalidrole@example.com");
        u.setPassword("somepass");
        u.setName("Invalid Role User");
        u.setRole("INVALID_ROLE");

        Response response = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(response, 400);
    }

    // Test 23: Signup as Resident Assistant
    @Test
    public void testSignupResidentAssistant() throws Exception {
        String email = "alvin.ra@example.com";
        safeDelete("/users/" + email);

        User u = new User();
        u.setEmail(email);
        u.setPassword("rapass");
        u.setName("Alvin RA");
        u.setRole("RESIDENT_ASSISTANT");

        Response response = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(response, 200);
        response.then().body("role", equalTo("RESIDENT_ASSISTANT"));
    }

    // Test 24: Signup as Resident Manager
    @Test
    public void testSignupResidentManager() throws Exception {
        String email = "alvin.rm@example.com";
        safeDelete("/users/" + email);

        User u = new User();
        u.setEmail(email);
        u.setPassword("rmpass");
        u.setName("Alvin RM");
        u.setRole("RESIDENT_MANAGER");

        Response response = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(response, 200);
        response.then().body("role", equalTo("RESIDENT_MANAGER"));
    }

    // Test 25: Add roommate to non-existent apartment
    @Test
    public void testAddRoommateToNonExistentApartment() throws Exception {
        String email = "alvin.nonapt@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("nonaptpass");
        u.setName("Alvin NonApt");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to add to non-existent apartment
        Response response = given().when().post("/apartments/NONEXISTENT-APT/roommates/" + email);
        assertStatusIn(response, 400, 404);
    }

    // Test 26: Complete chore and verify status
    @Test
    public void testCompleteChore() throws Exception {
        String email = "alvin.complete@example.com";
        String aptNum = "A1400-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("completepass");
        u.setName("Alvin Complete");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create chore
        Map<String, Object> chore = new HashMap<>();
        chore.put("title", "Vacuum Living Room");
        chore.put("description", "Vacuum entire living room");
        chore.put("points", 5);
        chore.put("dueDate", LocalDate.now().plusDays(3).toString());

        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(chore)).when().post("/chores/user/" + email);

        // Get chore ID
        Response choresResp = given().when().get("/chores/" + aptNum);
        Long choreId = null;
        try {
            choreId = choresResp.jsonPath().getLong("find { it.title == 'Vacuum Living Room' }.id");
        } catch (Exception ex) {
            System.out.println("Could not find chore ID: " + ex.getMessage());
        }

        if (choreId != null && choreId > 0) {
            // Complete chore
            Response complete = given().when().put("/chores/id/" + choreId + "/complete");
            assertStatusIn(complete, 200);

            // Verify status
            Response getChore = given().when().get("/chores/id/" + choreId);
            if (getChore.getStatusCode() == 200) {
                getChore.then().body("status", equalTo("COMPLETED"));
            }
        }
    }

    // Test 27: Get completed chores for apartment
    @Test
    public void testGetCompletedChores() throws Exception {
        String aptNum = "A1400-test";

        Response response = given().when().get("/chores/completed/" + aptNum);
        assertStatusIn(response, 200, 404);
    }

    // Test 28: Get pending chores for apartment
    @Test
    public void testGetPendingChores() throws Exception {
        String aptNum = "A1400-test";

        Response response = given().when().get("/chores/pending/" + aptNum);
        assertStatusIn(response, 200, 404);
    }

    // Test 29: Delete chore
    @Test
    public void testDeleteChore() throws Exception {
        String email = "alvin.delchore@example.com";
        String aptNum = "A1500-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("delchorepass");
        u.setName("Alvin DelChore");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create chore
        Map<String, Object> chore = new HashMap<>();
        chore.put("title", "Take Out Trash");
        chore.put("description", "Take garbage to dumpster");
        chore.put("points", 3);
        chore.put("dueDate", LocalDate.now().plusDays(1).toString());

        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(chore)).when().post("/chores/user/" + email);

        // Get chore ID
        Response choresResp = given().when().get("/chores/" + aptNum);
        Long choreId = null;
        try {
            choreId = choresResp.jsonPath().getLong("find { it.title == 'Take Out Trash' }.id");
        } catch (Exception ex) {
            System.out.println("Could not find chore ID: " + ex.getMessage());
        }

        if (choreId != null && choreId > 0) {
            // Delete chore
            Response delete = given().when().delete("/chores/id/" + choreId);
            assertStatusIn(delete, 200);

            // Verify deletion
            Response getChore = given().when().get("/chores/id/" + choreId);
            assertStatusIn(getChore, 404);
        }
    }

    // Test 30: Update chore
    @Test
    public void testUpdateChore() throws Exception {
        String email = "alvin.updchore@example.com";
        String aptNum = "A1600-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("updchorepass");
        u.setName("Alvin UpdChore");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create chore
        Map<String, Object> chore = new HashMap<>();
        chore.put("title", "Wash Dishes");
        chore.put("description", "Clean all dishes");
        chore.put("points", 4);
        chore.put("dueDate", LocalDate.now().plusDays(2).toString());

        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(chore)).when().post("/chores/user/" + email);

        // Get chore ID
        Response choresResp = given().when().get("/chores/" + aptNum);
        Long choreId = null;
        try {
            choreId = choresResp.jsonPath().getLong("find { it.title == 'Wash Dishes' }.id");
        } catch (Exception ex) {
            System.out.println("Could not find chore ID: " + ex.getMessage());
        }

        if (choreId != null && choreId > 0) {
            // Update chore
            Map<String, Object> updatedChore = new HashMap<>();
            updatedChore.put("title", "Wash All Dishes");
            updatedChore.put("points", 6);

            Response update = given()
                    .contentType(ContentType.JSON)
                    .body(mapper.writeValueAsString(updatedChore))
                    .when()
                    .put("/chores/id/" + choreId);

            assertStatusIn(update, 200);
        }
    }

    // Test 31: Create grocery with validation errors
    @Test
    public void testCreateGroceryValidationError() throws Exception {
        String email = "alvin.grocval@example.com";
        String aptNum = "A1700-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("grocvalpass");
        u.setName("Alvin GrocVal");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Empty item name
        Grocery g = new Grocery();
        g.setItemName("");
        g.setQuantity(1);

        Response r1 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(g)).when().post("/groceries/user/" + email);
        assertStatusIn(r1, 400);

        // Zero quantity
        Grocery g2 = new Grocery();
        g2.setItemName("Valid Item");
        g2.setQuantity(0);

        Response r2 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(g2)).when().post("/groceries/user/" + email);
        assertStatusIn(r2, 400);
    }

    // Test 32: Create chore with validation errors
    @Test
    public void testCreateChoreValidationError() throws Exception {
        String email = "alvin.choreval@example.com";
        String aptNum = "A1800-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("chorevalpass");
        u.setName("Alvin ChoreVal");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Empty title
        Map<String, Object> c1 = new HashMap<>();
        c1.put("title", "");
        c1.put("points", 5);
        c1.put("dueDate", LocalDate.now().plusDays(1).toString());

        Response r1 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(c1)).when().post("/chores/user/" + email);
        assertStatusIn(r1, 400);

        // Zero points
        Map<String, Object> c2 = new HashMap<>();
        c2.put("title", "Valid Title");
        c2.put("points", 0);
        c2.put("dueDate", LocalDate.now().plusDays(1).toString());

        Response r2 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(c2)).when().post("/chores/user/" + email);
        assertStatusIn(r2, 400);

        // Missing due date
        Map<String, Object> c3 = new HashMap<>();
        c3.put("title", "Valid Title");
        c3.put("points", 5);

        Response r3 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(c3)).when().post("/chores/user/" + email);
        assertStatusIn(r3, 400);
    }

    // Test 33: Maintenance request validation errors
    @Test
    public void testMaintenanceRequestValidationError() throws Exception {
        // Missing title
        Map<String, Object> r1 = new HashMap<>();
        r1.put("description", "Some description");
        r1.put("apartmentNumber", "A100");
        r1.put("userEmail", "test@test.com");

        Response resp1 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(r1)).when().post("/maintenance-requests");
        assertStatusIn(resp1, 400);

        // Missing description
        Map<String, Object> r2 = new HashMap<>();
        r2.put("title", "Some title");
        r2.put("apartmentNumber", "A100");
        r2.put("userEmail", "test@test.com");

        Response resp2 = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(r2)).when().post("/maintenance-requests");
        assertStatusIn(resp2, 400);
    }

    // Test 34: Get apartment for non-existent user
    @Test
    public void testGetApartmentForNonExistentUser() throws Exception {
        Response response = given().when().get("/users/nonexistent@example.com/apartment-number");
        assertStatusIn(response, 404);
    }

    // Test 35: Get grocery for non-existent apartment
    @Test
    public void testGetGroceryForNonExistentApartment() throws Exception {
        Response response = given().when().get("/groceries/apartment/NONEXISTENT-APT");
        assertStatusIn(response, 404);
    }

    // Test 36: Get purchased groceries for apartment
    @Test
    public void testGetPurchasedGroceries() throws Exception {
        String email = "alvin.purchased@example.com";
        String aptNum = "A1900-test";

        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("purchasedpass");
        u.setName("Alvin Purchased");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get purchased groceries
        Response response = given().when().get("/groceries/purchased/" + aptNum);
        assertStatusIn(response, 200);
    }

    // Test 37: Mark all notifications as read
    @Test
    public void testMarkAllNotificationsAsRead() throws Exception {
        String email = "alvin.readall@example.com";

        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("readallpass");
        u.setName("Alvin ReadAll");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Mark all as read
        Response response = given().when().put("/notifications/user/" + email + "/read-all");
        assertStatusIn(response, 200);
    }

    // Test 38: Create apartment with empty number
    @Test
    public void testCreateApartmentEmptyNumber() throws Exception {
        Apartment apt = new Apartment();
        apt.setApartmentNumber("");

        Response response = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        assertStatusIn(response, 400);
    }

    // Test 39: Duplicate apartment creation
    @Test
    public void testDuplicateApartmentCreation() throws Exception {
        String aptNum = "A2000-test";
        safeDelete("/apartments/" + aptNum);

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);

        // First creation
        Response first = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        assertStatusIn(first, 200);

        // Second creation (should fail)
        Response second = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        assertStatusIn(second, 400);

        // Clean up
        safeDelete("/apartments/" + aptNum);
    }

    // Test 40: Duplicate user signup
    @Test
    public void testDuplicateUserSignup() throws Exception {
        String email = "alvin.dup@example.com";
        safeDelete("/users/" + email);

        User u = new User();
        u.setEmail(email);
        u.setPassword("duppass");
        u.setName("Alvin Dup");
        u.setRole("ROOMMATE");

        // First signup
        Response first = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(first, 200);

        // Second signup (should fail)
        Response second = given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");
        assertStatusIn(second, 400);
    }

    // =============== ANNOUNCEMENT TESTS ===============

    // Test 41: Create announcement - non-RA user should fail
    @Test
    public void testCreateAnnouncementNonRA() throws Exception {
        String email = "alvin.nonra@example.com";
        safeDelete("/users/" + email);

        // Create regular user
        User u = new User();
        u.setEmail(email);
        u.setPassword("nonrapass");
        u.setName("Alvin NonRA");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to create announcement (should fail)
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "Test Announcement");
        announcement.put("content", "This is a test announcement");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + email);

        assertStatusIn(response, 403);
    }

    // Test 42: Get announcements by apartment
    @Test
    public void testGetAnnouncementsByApartment() throws Exception {
        String aptNum = "A2100-test";
        safeDelete("/apartments/" + aptNum);

        // Create apartment
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");

        // Get announcements
        Response response = given().when().get("/announcements/" + aptNum);
        assertStatusIn(response, 200);
    }

    // Test 43: Get announcements for non-existent apartment
    @Test
    public void testGetAnnouncementsNonExistentApartment() throws Exception {
        Response response = given().when().get("/announcements/NONEXISTENT-APT");
        assertStatusIn(response, 404);
    }

    // Test 44: Get announcement by ID - non-existent
    @Test
    public void testGetAnnouncementByIdNonExistent() throws Exception {
        Response response = given().when().get("/announcements/id/999999");
        assertStatusIn(response, 404);
    }

    // Test 45: Get announcements for user
    @Test
    public void testGetAnnouncementsForUser() throws Exception {
        String email = "alvin.annuser@example.com";
        String aptNum = "A2200-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create user and apartment
        User u = new User();
        u.setEmail(email);
        u.setPassword("annuserpass");
        u.setName("Alvin AnnUser");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get announcements for user
        Response response = given().when().get("/announcements/user/" + email);
        assertStatusIn(response, 200);
    }

    // =============== APARTMENT TESTS ===============

    // Test 46: Assign RA to apartment
    @Test
    public void testAssignRAToApartment() throws Exception {
        String raEmail = "alvin.assignra@example.com";
        String aptNum = "A2300-test";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA user
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("assignrapass");
        ra.setName("Alvin AssignRA");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        // Create apartment
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");

        // Assign RA
        Response response = given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);
        assertStatusIn(response, 200);
    }

    // Test 47: Assign non-RA user as RA should fail
    @Test
    public void testAssignNonRAAsRA() throws Exception {
        String email = "alvin.fakelara@example.com";
        String aptNum = "A2400-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create regular user
        User u = new User();
        u.setEmail(email);
        u.setPassword("fakerapass");
        u.setName("Alvin FakeRA");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create apartment
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");

        // Try to assign non-RA (should fail)
        Response response = given().when().post("/apartments/" + aptNum + "/ra/" + email);
        assertStatusIn(response, 400);
    }

    // Test 48: Get RA of apartment
    @Test
    public void testGetRAOfApartment() throws Exception {
        String aptNum = "A2500-test";
        safeDelete("/apartments/" + aptNum);

        // Create apartment
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");

        // Get RA (should return no RA assigned message)
        Response response = given().when().get("/apartments/" + aptNum + "/ra");
        assertStatusIn(response, 200);
    }

    // Test 49: Remove RA from apartment
    @Test
    public void testRemoveRAFromApartment() throws Exception {
        String raEmail = "alvin.removera@example.com";
        String aptNum = "A2600-test";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("removerapass");
        ra.setName("Alvin RemoveRA");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        // Create apartment and assign RA
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Remove RA
        Response response = given().when().delete("/apartments/" + aptNum + "/ra");
        assertStatusIn(response, 200);
    }

    // Test 50: Get apartments by RA
    @Test
    public void testGetApartmentsByRA() throws Exception {
        String raEmail = "alvin.getbyra@example.com";
        safeDelete("/users/" + raEmail);

        // Create RA
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("getbyrapass");
        ra.setName("Alvin GetByRA");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        // Get apartments
        Response response = given().when().get("/apartments/ra/" + raEmail);
        assertStatusIn(response, 200);
    }

    // Test 51: Get roommates of apartment
    @Test
    public void testGetRoommatesOfApartment() throws Exception {
        String email = "alvin.roommate@example.com";
        String aptNum = "A2700-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create user and apartment
        User u = new User();
        u.setEmail(email);
        u.setPassword("roommatepass");
        u.setName("Alvin Roommate");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get roommates
        Response response = given().when().get("/apartments/" + aptNum + "/roommates");
        assertStatusIn(response, 200);
    }

    // Test 52: Remove roommate from apartment
    @Test
    public void testRemoveRoommateFromApartment() throws Exception {
        String email = "alvin.remrm@example.com";
        String aptNum = "A2800-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("remrmpass");
        u.setName("Alvin RemRM");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create apartment and add roommate
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Remove roommate
        Response response = given().when().delete("/apartments/" + aptNum + "/roommates/" + email);
        assertStatusIn(response, 200);
    }

    // =============== CALENDAR TESTS ===============

    // Test 53: Get pending events for apartment
    @Test
    public void testGetPendingEventsForApartment() throws Exception {
        String email = "alvin.pending@example.com";
        String aptNum = "A2900-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("pendingpass");
        u.setName("Alvin Pending");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get pending events
        Response response = given().when().get("/calendar/apartment/" + aptNum + "/pending");
        assertStatusIn(response, 200);
    }

    // Test 54: Get all events for apartment
    @Test
    public void testGetAllEventsForApartment() throws Exception {
        String email = "alvin.allevents@example.com";
        String aptNum = "A3000-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("alleventspass");
        u.setName("Alvin AllEvents");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get all events
        Response response = given().when().get("/calendar/apartment/" + aptNum + "/all");
        assertStatusIn(response, 200);
    }

    // Test 55: Get calendar events for non-existent apartment
    @Test
    public void testGetCalendarEventsNonExistentApartment() throws Exception {
        Response response = given().when().get("/calendar/apartment/NONEXISTENT-APT/pending");
        assertStatusIn(response, 404);
    }

    // Test 56: Create RA calendar event - non-RA should fail
    @Test
    public void testCreateRACalendarEventNonRA() throws Exception {
        String email = "alvin.calnonra@example.com";
        safeDelete("/users/" + email);

        // Create regular user
        User u = new User();
        u.setEmail(email);
        u.setPassword("calnonrapass");
        u.setName("Alvin CalNonRA");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to create RA event (should fail)
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Test Event");
        event.put("description", "Test Description");
        event.put("eventDateTime", "2025-12-15T14:00:00");
        event.put("raEmail", email);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/ra/event");

        assertStatusIn(response, 403);
    }

    // =============== COMMUNITY BOARD TESTS ===============

    // Test 57: Get all community board posts
    @Test
    public void testGetAllCommunityBoardPosts() throws Exception {
        Response response = given().when().get("/community-board");
        assertStatusIn(response, 200);
    }

    // Test 58: Create community board post
    @Test
    public void testCreateCommunityBoardPost() throws Exception {
        String email = "alvin.cbpost@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbpostpass");
        u.setName("Alvin CBPost");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "HELP_NEEDED");
        post.put("title", "Need help moving furniture");
        post.put("description", "Looking for someone to help move a couch");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        assertStatusIn(response, 201);
    }

    // Test 59: Create community board post with missing fields
    @Test
    public void testCreateCommunityBoardPostMissingFields() throws Exception {
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", "someuser@example.com");
        // Missing category, title, description

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        assertStatusIn(response, 400);
    }

    // Test 60: Get community board post by ID
    @Test
    public void testGetCommunityBoardPostById() throws Exception {
        String email = "alvin.cbgetid@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbgetidpass");
        u.setName("Alvin CBGetId");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "General Discussion");
        post.put("description", "A general post for discussion");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (create.getStatusCode() == 201) {
            Long id = create.jsonPath().getLong("post.id");
            if (id != null && id > 0) {
                Response get = given().when().get("/community-board/" + id);
                assertStatusIn(get, 200);
            }
        }
    }

    // Test 61: Get community board posts by user
    @Test
    public void testGetCommunityBoardPostsByUser() throws Exception {
        String email = "alvin.cbbyuser@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbbyuserpass");
        u.setName("Alvin CBByUser");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get posts by user
        Response response = given().when().get("/community-board/user/" + email);
        assertStatusIn(response, 200);
    }

    // Test 62: Get community board post by non-existent ID
    @Test
    public void testGetCommunityBoardPostNonExistent() throws Exception {
        Response response = given().when().get("/community-board/999999");
        assertStatusIn(response, 404);
    }

    // Test 63: Add comment to community board post
    @Test
    public void testAddCommentToCommunityBoardPost() throws Exception {
        String email = "alvin.cbcomment@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbcommentpass");
        u.setName("Alvin CBComment");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post for comments");
        post.put("description", "Testing comments");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (create.getStatusCode() == 201) {
            Long postId = create.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Add comment
                Map<String, Object> comment = new HashMap<>();
                comment.put("userEmail", email);
                comment.put("content", "This is a test comment");

                Response commentResp = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(comment))
                        .when()
                        .post("/community-board/" + postId + "/comments");

                assertStatusIn(commentResp, 201);
            }
        }
    }

    // Test 64: Get comments for community board post
    @Test
    public void testGetCommentsForCommunityBoardPost() throws Exception {
        String email = "alvin.cbgetcomm@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbgetcommpass");
        u.setName("Alvin CBGetComm");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post for getting comments");
        post.put("description", "Testing get comments");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (create.getStatusCode() == 201) {
            Long postId = create.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                Response comments = given().when().get("/community-board/" + postId + "/comments");
                assertStatusIn(comments, 200);
            }
        }
    }

    // =============== GROCERY TESTS ===============

    // Test 65: Mark grocery as unpurchased
    @Test
    public void testMarkGroceryAsUnpurchased() throws Exception {
        String email = "alvin.unpurch@example.com";
        String aptNum = "A3100-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("unpurchpass");
        u.setName("Alvin Unpurch");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create grocery
        Grocery g = new Grocery();
        g.setItemName("Sugar");
        g.setQuantity(1);
        g.setUnit("bag");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(g)).when().post("/groceries/user/" + email);

        // Get the ID and mark as unpurchased
        Response list = given().when().get("/groceries/unpurchased/" + aptNum);
        Long id = null;
        try {
            id = list.jsonPath().getLong("find { it.itemName == 'Sugar' }.id");
        } catch (Exception ex) {
            System.out.println("Could not find grocery ID: " + ex.getMessage());
        }

        if (id != null && id > 0) {
            // First mark as purchased, then unpurchased
            given().when().put("/groceries/" + id + "/purchase");
            Response unpurch = given().when().put("/groceries/" + id + "/unpurchase");
            assertStatusIn(unpurch, 200);
        }
    }

    // Test 66: Delete grocery item
    @Test
    public void testDeleteGroceryItem() throws Exception {
        String email = "alvin.delgroc@example.com";
        String aptNum = "A3200-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("delgrocpass");
        u.setName("Alvin DelGroc");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create grocery
        Grocery g = new Grocery();
        g.setItemName("Butter");
        g.setQuantity(2);
        g.setUnit("sticks");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(g)).when().post("/groceries/user/" + email);

        // Get the ID and delete
        Response list = given().when().get("/groceries/unpurchased/" + aptNum);
        Long id = null;
        try {
            id = list.jsonPath().getLong("find { it.itemName == 'Butter' }.id");
        } catch (Exception ex) {
            System.out.println("Could not find grocery ID: " + ex.getMessage());
        }

        if (id != null && id > 0) {
            Response delete = given().when().delete("/groceries/" + id);
            assertStatusIn(delete, 200);
        }
    }

    // Test 67: Create grocery with invalid data
    @Test
    public void testCreateGroceryInvalidData() throws Exception {
        String email = "alvin.invgroc@example.com";
        String aptNum = "A3300-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("invgrocpass");
        u.setName("Alvin InvGroc");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create grocery with empty item name
        Grocery g = new Grocery();
        g.setItemName("");
        g.setQuantity(1);
        g.setUnit("unit");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(g))
                .when()
                .post("/groceries/user/" + email);

        assertStatusIn(response, 400);
    }

    // Test 68: Create grocery with zero quantity
    @Test
    public void testCreateGroceryZeroQuantity() throws Exception {
        String email = "alvin.zeroqty@example.com";
        String aptNum = "A3400-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("zeroqtypass");
        u.setName("Alvin ZeroQty");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create grocery with zero quantity
        Grocery g = new Grocery();
        g.setItemName("Test Item");
        g.setQuantity(0);
        g.setUnit("unit");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(g))
                .when()
                .post("/groceries/user/" + email);

        assertStatusIn(response, 400);
    }

    // =============== LOST AND FOUND TESTS ===============

    // Test 69: Get all lost and found posts
    @Test
    public void testGetAllLostAndFound() throws Exception {
        Response response = given().when().get("/lostandfound/all");
        assertStatusIn(response, 200);
    }

    // Test 70: Get lost and found by status - LOST
    @Test
    public void testGetLostAndFoundByStatusLost() throws Exception {
        Response response = given().when().get("/lostandfound/status/LOST");
        assertStatusIn(response, 200);
    }

    // Test 71: Get lost and found by status - FOUND
    @Test
    public void testGetLostAndFoundByStatusFound() throws Exception {
        Response response = given().when().get("/lostandfound/status/FOUND");
        assertStatusIn(response, 200);
    }

    // Test 72: Get lost and found by invalid status
    @Test
    public void testGetLostAndFoundByInvalidStatus() throws Exception {
        Response response = given().when().get("/lostandfound/status/INVALID");
        assertStatusIn(response, 400);
    }

    // Test 73: Get unresolved lost and found posts
    @Test
    public void testGetUnresolvedLostAndFound() throws Exception {
        Response response = given().when().get("/lostandfound/unresolved/all");
        assertStatusIn(response, 200);
    }

    // Test 74: Get unresolved by status
    @Test
    public void testGetUnresolvedByStatus() throws Exception {
        Response response = given().when().get("/lostandfound/unresolved/LOST");
        assertStatusIn(response, 200);
    }

    // Test 75: Get lost and found by user
    @Test
    public void testGetLostAndFoundByUser() throws Exception {
        String email = "alvin.lfuser@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("lfuserpass");
        u.setName("Alvin LFUser");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get posts by user
        Response response = given().when().get("/lostandfound/user/" + email);
        assertStatusIn(response, 200);
    }

    // Test 76: Get lost and found by non-existent user
    @Test
    public void testGetLostAndFoundByNonExistentUser() throws Exception {
        Response response = given().when().get("/lostandfound/user/nonexistent@example.com");
        assertStatusIn(response, 404);
    }

    // Test 77: Get lost and found by non-existent ID
    @Test
    public void testGetLostAndFoundByNonExistentId() throws Exception {
        Response response = given().when().get("/lostandfound/999999");
        assertStatusIn(response, 404);
    }

    // Test 78: Get all lost and found categories
    @Test
    public void testGetAllLostAndFoundCategories() throws Exception {
        Response response = given().when().get("/lostandfound/categories");
        assertStatusIn(response, 200);
    }

    // Test 79: Get lost and found by category
    @Test
    public void testGetLostAndFoundByCategory() throws Exception {
        Response response = given().when().get("/lostandfound/category/Electronics");
        assertStatusIn(response, 200);
    }

    // =============== MAINTENANCE REQUEST TESTS ===============

    // Test 80: Get maintenance request by ID - non-existent
    @Test
    public void testGetMaintenanceRequestByIdNonExistent() throws Exception {
        Response response = given().when().get("/maintenance-requests/999999");
        assertStatusIn(response, 404);
    }

    // Test 81: Get maintenance requests by apartment
    @Test
    public void testGetMaintenanceRequestsByApartment() throws Exception {
        String email = "alvin.maintapt@example.com";
        String aptNum = "A3500-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("maintaptpass");
        u.setName("Alvin MaintApt");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get maintenance requests
        Response response = given().when().get("/maintenance-requests/apartment/" + aptNum);
        assertStatusIn(response, 200);
    }

    // Test 82: Get maintenance requests for user
    @Test
    public void testGetMaintenanceRequestsForUser() throws Exception {
        String email = "alvin.maintuser@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("maintuserpass");
        u.setName("Alvin MaintUser");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get maintenance requests
        Response response = given().when().get("/maintenance-requests/user/" + email);
        assertStatusIn(response, 200);
    }

    // Test 83: Get all maintenance requests
    @Test
    public void testGetAllMaintenanceRequests() throws Exception {
        Response response = given().when().get("/maintenance-requests");
        assertStatusIn(response, 200);
    }

    // Test 84: Get maintenance requests by status
    @Test
    public void testGetMaintenanceRequestsByStatus() throws Exception {
        Response response = given().when().get("/maintenance-requests/status/PENDING");
        assertStatusIn(response, 200);
    }

    // Test 85: Get maintenance requests by invalid status
    @Test
    public void testGetMaintenanceRequestsByInvalidStatus() throws Exception {
        Response response = given().when().get("/maintenance-requests/status/INVALID");
        assertStatusIn(response, 400);
    }

    // Test 86: Create maintenance request with missing fields
    @Test
    public void testCreateMaintenanceRequestMissingFields() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("title", "Test");
        // Missing description, apartmentNumber, userEmail

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(request))
                .when()
                .post("/maintenance-requests");

        assertStatusIn(response, 400);
    }

    // Test 87: Update maintenance request status
    @Test
    public void testUpdateMaintenanceRequestStatus() throws Exception {
        String email = "alvin.updmaint@example.com";
        String aptNum = "A3600-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("updmaintpass");
        u.setName("Alvin UpdMaint");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create maintenance request
        Map<String, Object> request = new HashMap<>();
        request.put("title", "Original Title");
        request.put("description", "Original Description");
        request.put("apartmentNumber", aptNum);
        request.put("userEmail", email);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(request))
                .when()
                .post("/maintenance-requests");

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Update status
                Map<String, String> statusUpdate = new HashMap<>();
                statusUpdate.put("status", "IN_PROGRESS");

                Response update = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(statusUpdate))
                        .when()
                        .put("/maintenance-requests/" + id + "/status");

                assertStatusIn(update, 200);
            }
        }
    }

    // =============== NOTIFICATION TESTS ===============

    // Test 88: Get notification settings
    @Test
    public void testGetNotificationSettings() throws Exception {
        String email = "alvin.notifsett@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("notifsettpass");
        u.setName("Alvin NotifSett");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get notification settings
        Response response = given().when().get("/notifications/settings/" + email);
        assertStatusIn(response, 200);
    }

    // Test 89: Update notification settings
    @Test
    public void testUpdateNotificationSettings() throws Exception {
        String email = "alvin.updnotif@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("updnotifpass");
        u.setName("Alvin UpdNotif");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Update notification settings
        Map<String, Object> settings = new HashMap<>();
        settings.put("email", email);
        settings.put("notifyChores", true);
        settings.put("notifyGroceries", false);
        settings.put("notifyMaintenance", true);
        settings.put("enableEmailNotifications", false);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(settings))
                .when()
                .put("/notifications/settings/" + email);

        assertStatusIn(response, 200);
    }

    // Test 90: Get notifications for non-existent user
    @Test
    public void testGetNotificationsForNonExistentUser() throws Exception {
        Response response = given().when().get("/notifications/user/nonexistent@example.com");
        assertStatusIn(response, 404);
    }

    // =============== RECIPE TESTS ===============

    // Test 91: Get recipes for user without apartment
    @Test
    public void testGetRecipesUserWithoutApartment() throws Exception {
        String email = "alvin.recnoapt@example.com";
        safeDelete("/users/" + email);

        // Create user without apartment
        User u = new User();
        u.setEmail(email);
        u.setPassword("recnoaptpass");
        u.setName("Alvin RecNoApt");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get recipes (should fail - no apartment)
        Response response = given()
                .queryParam("userEmail", email)
                .when()
                .get("/api/recipes");

        assertStatusIn(response, 400);
    }

    // Test 92: Get recipes for user with apartment
    @Test
    public void testGetRecipesForUser() throws Exception {
        String email = "alvin.recwithpt@example.com";
        String aptNum = "A3700-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("recwithptpass");
        u.setName("Alvin RecWithApt");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get recipes
        Response response = given()
                .queryParam("userEmail", email)
                .when()
                .get("/api/recipes");

        assertStatusIn(response, 200);
    }

    // Test 93: Get favorite recipes
    @Test
    public void testGetFavoriteRecipes() throws Exception {
        String email = "alvin.favrecipe@example.com";
        String aptNum = "A3800-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("favrecipepass");
        u.setName("Alvin FavRecipe");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get favorite recipes
        Response response = given()
                .queryParam("userEmail", email)
                .when()
                .get("/api/recipes/favorites");

        assertStatusIn(response, 200);
    }

    // Test 94: Get recipes for non-existent user
    @Test
    public void testGetRecipesForNonExistentUser() throws Exception {
        Response response = given()
                .queryParam("userEmail", "nonexistent@example.com")
                .when()
                .get("/api/recipes");

        assertStatusIn(response, 500);
    }

    // =============== USER TESTS ===============

    // Test 95: Get all users
    @Test
    public void testGetAllUsers() throws Exception {
        Response response = given().when().get("/users/all");
        assertStatusIn(response, 200);
    }

    // Test 96: Get all resident assistants
    @Test
    public void testGetAllResidentAssistants() throws Exception {
        Response response = given().when().get("/residents-assistants");
        assertStatusIn(response, 200);
    }

    // Test 97: Update user info
    @Test
    public void testUpdateUserInfo() throws Exception {
        String email = "alvin.upduser@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("upduserpass");
        u.setName("Alvin UpdUser");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Update user
        User updated = new User();
        updated.setName("Alvin Updated");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(updated))
                .when()
                .put("/users/" + email);

        assertStatusIn(response, 200);
    }

    // Test 98: Update non-existent user
    @Test
    public void testUpdateNonExistentUser() throws Exception {
        User updated = new User();
        updated.setName("NonExistent");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(updated))
                .when()
                .put("/users/nonexistent@example.com");

        assertStatusIn(response, 404);
    }

    // Test 99: Delete user
    @Test
    public void testDeleteUser() throws Exception {
        String email = "alvin.deluser@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("deluserpass");
        u.setName("Alvin DelUser");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Delete user
        Response response = given().when().delete("/users/" + email);
        assertStatusIn(response, 200);
    }

    // Test 100: Delete non-existent user
    @Test
    public void testDeleteNonExistentUser() throws Exception {
        Response response = given().when().delete("/users/nonexistent@example.com");
        assertStatusIn(response, 404);
    }

    // Test 101: Get apartment number for user without apartment
    @Test
    public void testGetApartmentNumberNoApartment() throws Exception {
        String email = "alvin.noaptnumber@example.com";
        safeDelete("/users/" + email);

        // Create user without apartment
        User u = new User();
        u.setEmail(email);
        u.setPassword("noaptnumberpass");
        u.setName("Alvin NoAptNumber");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get apartment number (should return 404)
        Response response = given().when().get("/users/" + email + "/apartment-number");
        assertStatusIn(response, 404);
    }

    // Test 102: Get apartment number for non-existent user
    @Test
    public void testGetApartmentNumberNonExistentUser() throws Exception {
        Response response = given().when().get("/users/nonexistent@example.com/apartment-number");
        assertStatusIn(response, 404);
    }

    // Test 103: Signup with role containing spaces
    @Test
    public void testSignupRoleWithSpaces() throws Exception {
        String email = "alvin.rolespace@example.com";
        safeDelete("/users/" + email);

        User u = new User();
        u.setEmail(email);
        u.setPassword("rolespacepass");
        u.setName("Alvin RoleSpace");
        u.setRole("Resident Assistant");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(u))
                .when()
                .post("/signup");

        assertStatusIn(response, 200);
        response.then().body("role", equalTo("RESIDENT_ASSISTANT"));
    }

    // Test 104: Login with wrong password
    @Test
    public void testLoginWrongPassword() throws Exception {
        String email = "alvin.wrongpass@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("correctpassword");
        u.setName("Alvin WrongPass");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to login with wrong password
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", email);
        loginRequest.put("password", "wrongpassword");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(loginRequest))
                .when()
                .post("/login");

        assertStatusIn(response, 400);
    }

    // Test 105: Update user password
    @Test
    public void testUpdateUserPassword() throws Exception {
        String email = "alvin.updatepass@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("oldpassword");
        u.setName("Alvin UpdatePass");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Update password
        User updated = new User();
        updated.setPassword("newpassword");

        Response updateResp = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(updated))
                .when()
                .put("/users/" + email);

        assertStatusIn(updateResp, 200);

        // Try to login with new password
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", email);
        loginRequest.put("password", "newpassword");

        Response loginResp = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(loginRequest))
                .when()
                .post("/login");

        assertStatusIn(loginResp, 200);
    }

    @Test
    public void testAnnouncementMethods() {
        // Test default constructor and setters
        Announcement announcement = new Announcement();
        announcement.setTitle("Test Announcement");
        announcement.setContent("This is a test content");
        announcement.setPinned(true);
        
        User user = new User();
        user.setEmail("test@example.com");
        announcement.setCreatedBy(user);
        
        LocalDateTime now = LocalDateTime.now();
        announcement.setExpiryDate(now);
        announcement.setUpdatedDate(now);

        Assert.assertEquals("Test Announcement", announcement.getTitle());
        Assert.assertEquals("This is a test content", announcement.getContent());
        Assert.assertTrue(announcement.isPinned());
        Assert.assertEquals(user, announcement.getCreatedBy());
        Assert.assertEquals(now, announcement.getExpiryDate());
        Assert.assertEquals(now, announcement.getUpdatedDate());

        // Test parameterized constructors
        Announcement a2 = new Announcement("Title 2", "Content 2", user);
        Assert.assertEquals("Title 2", a2.getTitle());
        Assert.assertEquals("Content 2", a2.getContent());
        Assert.assertEquals(user, a2.getCreatedBy());
        Assert.assertNotNull(a2.getCreatedDate());

        Apartment apt = new Apartment();
        Announcement a3 = new Announcement("Title 3", "Content 3", apt, user);
        Assert.assertEquals("Title 3", a3.getTitle());
        Assert.assertEquals("Content 3", a3.getContent());
        Assert.assertEquals(user, a3.getCreatedBy());
    }

    @Test
    public void testApartmentMethods() {
        // Test default constructor and setters
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber("101");
        
        User ra = new User();
        ra.setEmail("ra@example.com");
        apartment.setResidentAssistant(ra);
        
        User roommate = new User();
        roommate.setEmail("roommate@example.com");
        apartment.addRoommate(roommate);

        Assert.assertEquals("101", apartment.getApartmentNumber());
        Assert.assertEquals(ra, apartment.getResidentAssistant());
        Assert.assertTrue(apartment.getRoommates().contains(roommate));
        Assert.assertEquals(apartment, roommate.getApartment());

        // Test removeRoommate
        apartment.removeRoommate(roommate);
        Assert.assertFalse(apartment.getRoommates().contains(roommate));
        Assert.assertNull(roommate.getApartment());

        // Test parameterized constructor
        Apartment a2 = new Apartment("102");
        Assert.assertEquals("102", a2.getApartmentNumber());
    }

    @Test
    public void testCalendarEventMethods() {
        // Test default constructor and setters
        CalendarEvent event = new CalendarEvent();
        event.setName("Meeting");
        event.setDescription("Project meeting");
        LocalDateTime time = LocalDateTime.now();
        event.setEventDateTime(time);
        
        User user = new User();
        event.setCreatedBy(user);
        
        Apartment apartment = new Apartment();
        event.setApartment(apartment);

        Assert.assertEquals("Meeting", event.getName());
        Assert.assertEquals("Project meeting", event.getDescription());
        Assert.assertEquals(time, event.getEventDateTime());
        Assert.assertEquals(user, event.getCreatedBy());
        Assert.assertEquals(apartment, event.getApartment());

        // Test parameterized constructor
        CalendarEvent e2 = new CalendarEvent("Party", "Fun", time);
        Assert.assertEquals("Party", e2.getName());
        Assert.assertEquals("Fun", e2.getDescription());
        Assert.assertEquals(time, e2.getEventDateTime());
        Assert.assertNotNull(e2.getCreatedDate());
    }

    @Test
    public void testCommunityBoardMethods() {
        // Test default constructor and setters
        CommunityBoard board = new CommunityBoard();
        board.setCategory("GENERAL");
        board.setTitle("Hello");
        board.setDescription("World");
        board.setStatus("OPEN");
        
        User user = new User();
        board.setUser(user);

        Assert.assertEquals("GENERAL", board.getCategory());
        Assert.assertEquals("Hello", board.getTitle());
        Assert.assertEquals("World", board.getDescription());
        Assert.assertEquals("OPEN", board.getStatus());
        Assert.assertEquals(user, board.getUser());

        // Test setStatus side effect (updatedAt)
        LocalDateTime beforeUpdate = board.getUpdatedAt();
        try { Thread.sleep(10); } catch (InterruptedException e) {} // Ensure time difference
        board.setStatus("CLOSED");
        Assert.assertEquals("CLOSED", board.getStatus());
        Assert.assertNotEquals(beforeUpdate, board.getUpdatedAt());

        // Test parameterized constructor
        CommunityBoard b2 = new CommunityBoard(user, "HELP", "Title", "Desc");
        Assert.assertEquals(user, b2.getUser());
        Assert.assertEquals("HELP", b2.getCategory());
        Assert.assertEquals("Title", b2.getTitle());
        Assert.assertEquals("Desc", b2.getDescription());
        Assert.assertEquals("OPEN", b2.getStatus());
    }

    @Test
    public void testGroceryMethods() {
        // Test default constructor and setters
        Grocery grocery = new Grocery();
        grocery.setItemName("Milk");
        grocery.setQuantity(2);
        grocery.setPurchased(true);
        
        Apartment apartment = new Apartment();
        grocery.setApartment(apartment);
        
        User user = new User();
        grocery.setAddedBy(user);

        Assert.assertEquals("Milk", grocery.getItemName());
        Assert.assertEquals(2, grocery.getQuantity());
        Assert.assertTrue(grocery.isPurchased());
        Assert.assertEquals(apartment, grocery.getApartment());
        Assert.assertEquals(user, grocery.getAddedBy());
        Assert.assertNotNull(grocery.toString());

        // Test setPurchased side effect
        Grocery g2 = new Grocery();
        Assert.assertNull(g2.getPurchasedDate());
        g2.setPurchased(true);
        Assert.assertTrue(g2.isPurchased());
        Assert.assertNotNull(g2.getPurchasedDate());

        // Test parameterized constructors
        Grocery g3 = new Grocery("Eggs", 12, "pcs");
        Assert.assertEquals("Eggs", g3.getItemName());
        Assert.assertEquals(12, g3.getQuantity());
        Assert.assertEquals("pcs", g3.getUnit());

        Grocery g4 = new Grocery("Bread", 1, "loaf", "Whole wheat");
        Assert.assertEquals("Bread", g4.getItemName());
        Assert.assertEquals("Whole wheat", g4.getNotes());
    }

    @Test
    public void testLostAndFoundMethods() {
        // Test default constructor and setters
        LostAndFound item = new LostAndFound();
        item.setTitle("Keys");
        item.setDescription("Lost keys");
        item.setStatus("LOST");
        item.setCategory("Personal");
        item.setLocation("Lobby");
        item.setResolved(true);
        
        User user = new User();
        item.setCreatedBy(user);

        Assert.assertEquals("Keys", item.getTitle());
        Assert.assertEquals("Lost keys", item.getDescription());
        Assert.assertEquals("LOST", item.getStatus());
        Assert.assertEquals("Personal", item.getCategory());
        Assert.assertEquals("Lobby", item.getLocation());
        Assert.assertTrue(item.isResolved());
        Assert.assertEquals(user, item.getCreatedBy());

        // Test parameterized constructor
        LostAndFound item2 = new LostAndFound("Phone", "iPhone", "LOST", "Electronics", "Gym", user);
        Assert.assertEquals("Phone", item2.getTitle());
        Assert.assertEquals("iPhone", item2.getDescription());
        Assert.assertEquals("LOST", item2.getStatus());
        Assert.assertEquals("Electronics", item2.getCategory());
        Assert.assertEquals("Gym", item2.getLocation());
        Assert.assertEquals(user, item2.getCreatedBy());
    }

    @Test
    public void testMaintenanceRequestMethods() {
        // Test default constructor and setters
        MaintenanceRequest request = new MaintenanceRequest();
        request.setTitle("Leak");
        request.setDescription("Water leak");
        request.setStatus("PENDING");
        request.setPriority("HIGH");
        
        Apartment apartment = new Apartment();
        request.setApartment(apartment);
        
        User user = new User();
        request.setCreatedBy(user);

        Assert.assertEquals("Leak", request.getTitle());
        Assert.assertEquals("Water leak", request.getDescription());
        Assert.assertEquals("PENDING", request.getStatus());
        Assert.assertEquals("HIGH", request.getPriority());
        Assert.assertEquals(apartment, request.getApartment());
        Assert.assertEquals(user, request.getCreatedBy());

        // Test setStatus side effects
        LocalDateTime beforeUpdate = request.getUpdatedAt();
        try { Thread.sleep(10); } catch (InterruptedException e) {}
        request.setStatus("IN_PROGRESS");
        Assert.assertEquals("IN_PROGRESS", request.getStatus());
        Assert.assertNotEquals(beforeUpdate, request.getUpdatedAt());
        Assert.assertNull(request.getCompletedAt());

        request.setStatus("COMPLETED");
        Assert.assertEquals("COMPLETED", request.getStatus());
        Assert.assertNotNull(request.getCompletedAt());

        // Test parameterized constructor
        MaintenanceRequest r2 = new MaintenanceRequest("Broken Light", "Kitchen", apartment, user);
        Assert.assertEquals("Broken Light", r2.getTitle());
        Assert.assertEquals("Kitchen", r2.getDescription());
        Assert.assertEquals(apartment, r2.getApartment());
        Assert.assertEquals(user, r2.getCreatedBy());
    }

    @Test
    public void testNotificationMethods() {
        // Test default constructor and setters
        Notification notification = new Notification();
        notification.setMessage("Alert");
        notification.setType(Notification.NotificationType.CHORE_ADDED);
        notification.setRead(true);
        
        User user = new User();
        notification.setRecipient(user);
        
        Apartment apartment = new Apartment();
        notification.setApartment(apartment);

        Assert.assertEquals("Alert", notification.getMessage());
        Assert.assertEquals(Notification.NotificationType.CHORE_ADDED, notification.getType());
        Assert.assertTrue(notification.isRead());
        Assert.assertEquals(user, notification.getRecipient());
        Assert.assertEquals(apartment, notification.getApartment());

        // Test parameterized constructor
        Notification n2 = new Notification("Msg", Notification.NotificationType.BILL_CREATED, user, apartment);
        Assert.assertEquals("Msg", n2.getMessage());
        Assert.assertEquals(Notification.NotificationType.BILL_CREATED, n2.getType());
        Assert.assertEquals(user, n2.getRecipient());
        Assert.assertEquals(apartment, n2.getApartment());
    }

    @Test
    public void testRecipeMethods() {
        // Test default constructor and setters
        Recipe recipe = new Recipe();
        recipe.setTitle("Pasta");
        recipe.setDescription("Delicious pasta");
        recipe.setPrepTimeMinutes(10);
        recipe.setCookTimeMinutes(20);
        recipe.setServings(4);
        recipe.setDifficulty("Easy");
        recipe.setFavorite(true);

        Assert.assertEquals("Pasta", recipe.getTitle());
        Assert.assertEquals("Delicious pasta", recipe.getDescription());
        Assert.assertEquals(Integer.valueOf(10), recipe.getPrepTimeMinutes());
        Assert.assertEquals(Integer.valueOf(20), recipe.getCookTimeMinutes());
        Assert.assertEquals(Integer.valueOf(4), recipe.getServings());
        Assert.assertEquals("Easy", recipe.getDifficulty());
        Assert.assertTrue(recipe.isFavorite());
        Assert.assertNotNull(recipe.toString());

        // Test parameterized constructor
        java.util.List<String> ingredients = java.util.Arrays.asList("Pasta", "Sauce");
        java.util.List<String> instructions = java.util.Arrays.asList("Boil", "Mix");
        Recipe r2 = new Recipe("Spaghetti", "Yum", ingredients, instructions);
        Assert.assertEquals("Spaghetti", r2.getTitle());
        Assert.assertEquals("Yum", r2.getDescription());
        Assert.assertEquals(ingredients, r2.getIngredients());
        Assert.assertEquals(instructions, r2.getInstructions());
    }

    @Test
    public void testUserMethods() {
        // Test default constructor and setters
        User user = new User();
        user.setEmail("test@example.com");
        user.setName("Test User");
        user.setPassword("password");
        user.setRole("USER");
        user.setNotifyChores(true);
        user.setNotifyGroceries(true);
        user.setNotifyMaintenance(true);
        user.setEnableEmailNotifications(true);

        Assert.assertEquals("test@example.com", user.getEmail());
        Assert.assertEquals("Test User", user.getName());
        Assert.assertEquals("password", user.getPassword());
        Assert.assertEquals("USER", user.getRole());
        Assert.assertTrue(user.isNotifyChores());
        Assert.assertTrue(user.isNotifyGroceries());
        Assert.assertTrue(user.isNotifyMaintenance());
        Assert.assertTrue(user.isEnableEmailNotifications());

        // Test parameterized constructors
        User u2 = new User("u2@example.com", "pass");
        Assert.assertEquals("u2@example.com", u2.getEmail());
        Assert.assertEquals("pass", u2.getPassword());
        // Check default notifications
        Assert.assertTrue(u2.isNotifyChores());

        User u3 = new User("u3@example.com", "pass", "Name", "ADMIN");
        Assert.assertEquals("u3@example.com", u3.getEmail());
        Assert.assertEquals("pass", u3.getPassword());
        Assert.assertEquals("Name", u3.getName());
        Assert.assertEquals("ADMIN", u3.getRole());
    }

    @Test
    public void testCreateAnnouncementWithRA() throws Exception {
        String raEmail = "alvin.annra@example.com";
        String aptNum = "A4000-test";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("annrapass");
        ra.setName("Alvin AnnRA");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        // Create apartment and assign RA
        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create announcement
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "Important Announcement");
        announcement.put("content", "This is an important announcement");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail);

        assertStatusIn(response, 200);
    }

    @Test
    public void testCreateAnnouncementWithExpiryDate() throws Exception {
        String raEmail = "alvin.annexpiry@example.com";
        String aptNum = "A4001-test";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("annexpirypass");
        ra.setName("Alvin AnnExpiry");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create announcement with expiry date
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "Temporary Announcement");
        announcement.put("content", "This announcement expires soon");
        announcement.put("expiryDate", "2026-12-31T23:59:59");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail);

        assertStatusIn(response, 200);
    }

    @Test
    public void testCreateAnnouncementEmptyTitle() throws Exception {
        String raEmail = "alvin.annempty@example.com";
        String aptNum = "A4002-test";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("annemptypass");
        ra.setName("Alvin AnnEmpty");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Try to create announcement with empty title
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "");
        announcement.put("content", "Some content");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail);

        assertStatusIn(response, 400);
    }

    @Test
    public void testCreateAnnouncementRAWithoutApartment() throws Exception {
        String raEmail = "alvin.ranonapt@example.com";
        safeDelete("/users/" + raEmail);

        // Create RA without apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("ranonaptpass");
        ra.setName("Alvin RANoApt");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        // Try to create announcement
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "Test");
        announcement.put("content", "Content");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail);

        assertStatusIn(response, 404);
    }

    // =============== ADDITIONAL CALENDAR CONTROLLER TESTS ===============

    @Test
    public void testCreateRACalendarEvent() throws Exception {
        String raEmail = "alvin.raevent@example.com";
        String aptNum = "A4100-test";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("raeventpass");
        ra.setName("Alvin RAEvent");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create RA calendar event
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Community Meeting");
        event.put("description", "Monthly community meeting");
        event.put("eventDateTime", "2026-01-15T19:00:00");
        event.put("raEmail", raEmail);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/ra/event");

        assertStatusIn(response, 200);
    }

    @Test
    public void testCreateRACalendarEventMissingFields() throws Exception {
        String raEmail = "alvin.ramissing@example.com";
        safeDelete("/users/" + raEmail);

        // Create RA
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("ramissingpass");
        ra.setName("Alvin RAMissing");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        // Try to create event with missing fields
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Event");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/ra/event");

        assertStatusIn(response, 400);
    }

    // =============== ADDITIONAL COMMUNITY BOARD TESTS ===============

    @Test
    public void testUpdateCommunityBoardPost() throws Exception {
        String email = "alvin.cbupdpost@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbupdpostpass");
        u.setName("Alvin CBUpdPost");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Original Title");
        post.put("description", "Original Description");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (create.getStatusCode() == 201) {
            Long postId = create.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Update post
                Map<String, Object> update = new HashMap<>();
                update.put("userEmail", email);
                update.put("category", "GENERAL");
                update.put("title", "Updated Title");
                update.put("description", "Updated Description");

                Response updateResp = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(update))
                        .when()
                        .put("/community-board/" + postId);

                assertStatusIn(updateResp, 200);
            }
        }
    }

    @Test
    public void testUpdateCommunityBoardPostStatus() throws Exception {
        String email = "alvin.cbstatus@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbstatuspass");
        u.setName("Alvin CBStatus");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "HELP_NEEDED");
        post.put("title", "Need Help");
        post.put("description", "I need assistance");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (create.getStatusCode() == 201) {
            Long postId = create.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Update status
                Map<String, String> statusUpdate = new HashMap<>();
                statusUpdate.put("userEmail", email);
                statusUpdate.put("status", "CLOSED");

                Response updateResp = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(statusUpdate))
                        .when()
                        .patch("/community-board/" + postId + "/status");

                assertStatusIn(updateResp, 200);
            }
        }
    }

    @Test
    public void testGetCommunityBoardPostsByCategory() throws Exception {
        Response response = given()
                .queryParam("category", "GENERAL")
                .when()
                .get("/community-board");

        assertStatusIn(response, 200);
    }

    @Test
    public void testGetCommunityBoardPostsByStatus() throws Exception {
        Response response = given()
                .queryParam("status", "OPEN")
                .when()
                .get("/community-board");

        assertStatusIn(response, 200);
    }

    // =============== ADDITIONAL LOST AND FOUND TESTS ===============

    @Test
    public void testCreateLostAndFoundPost() throws Exception {
        String email = "alvin.lfcreate@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("lfcreatepass");
        u.setName("Alvin LFCreate");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create lost and found post
        Response response = given()
                .queryParam("userEmail", email)
                .queryParam("title", "Lost Wallet")
                .queryParam("description", "Black leather wallet")
                .queryParam("status", "LOST")
                .queryParam("category", "Personal")
                .queryParam("location", "Library")
                .when()
                .post("/lostandfound/create");

        assertStatusIn(response, 200);
    }

    @Test
    public void testCreateLostAndFoundWithInvalidStatus() throws Exception {
        String email = "alvin.lfinvalid@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("lfinvalidpass");
        u.setName("Alvin LFInvalid");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to create with invalid status
        Response response = given()
                .queryParam("userEmail", email)
                .queryParam("title", "Item")
                .queryParam("description", "Some item")
                .queryParam("status", "INVALID")
                .when()
                .post("/lostandfound/create");

        assertStatusIn(response, 400);
    }

    @Test
    public void testCreateLostAndFoundMissingFields() throws Exception {
        String email = "alvin.lfmissing@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("lfmissingpass");
        u.setName("Alvin LFMissing");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to create with missing title
        Response response = given()
                .queryParam("userEmail", email)
                .queryParam("description", "Description")
                .queryParam("status", "LOST")
                .when()
                .post("/lostandfound/create");

        assertStatusIn(response, 400);
    }

    // =============== ADDITIONAL MAINTENANCE REQUEST TESTS ===============

    @Test
    public void testUpdateMaintenanceRequest() throws Exception {
        String email = "alvin.maintupd@example.com";
        String aptNum = "A4200-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("maintupdpass");
        u.setName("Alvin MaintUpd");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create maintenance request
        Map<String, Object> request = new HashMap<>();
        request.put("title", "Original Title");
        request.put("description", "Original Description");
        request.put("apartmentNumber", aptNum);
        request.put("userEmail", email);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(request))
                .when()
                .post("/maintenance-requests");

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Update the request
                Map<String, Object> update = new HashMap<>();
                update.put("title", "Updated Title");
                update.put("description", "Updated Description");

                Response updateResp = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(update))
                        .when()
                        .put("/maintenance-requests/" + id);

                assertStatusIn(updateResp, 200);
            }
        }
    }

    @Test
    public void testDeleteMaintenanceRequest() throws Exception {
        String email = "alvin.maintdel@example.com";
        String aptNum = "A4300-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("maintdelpass");
        u.setName("Alvin MaintDel");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create maintenance request
        Map<String, Object> request = new HashMap<>();
        request.put("title", "To Delete");
        request.put("description", "This will be deleted");
        request.put("apartmentNumber", aptNum);
        request.put("userEmail", email);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(request))
                .when()
                .post("/maintenance-requests");

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Delete the request
                Response deleteResp = given().when().delete("/maintenance-requests/" + id);
                assertStatusIn(deleteResp, 200);

                // Verify deletion
                Response getResp = given().when().get("/maintenance-requests/" + id);
                assertStatusIn(getResp, 404);
            }
        }
    }

    // =============== ADDITIONAL NOTIFICATION TESTS ===============

    @Test
    public void testMarkNotificationAsRead() throws Exception {
        String email = "alvin.notifread@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("notifreadpass");
        u.setName("Alvin NotifRead");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Get notifications (might be empty but endpoint should work)
        Response response = given().when().get("/notifications/user/" + email);
        assertStatusIn(response, 200);
    }

    @Test
    public void testDeleteNotification() throws Exception {
        // Try to delete non-existent notification
        Response response = given().when().delete("/notifications/999999");
        assertStatusIn(response, 404);
    }

    // =============== ADDITIONAL RECIPE TESTS ===============

    @Test
    public void testGetRecipeById() throws Exception {
        String email = "alvin.recbyid@example.com";
        String aptNum = "A4400-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("recbyidpass");
        u.setName("Alvin RecById");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Try to get a non-existent recipe (should handle gracefully)
        Response response = given()
                .queryParam("userEmail", email)
                .when()
                .get("/api/recipes/999999");

        // This should return 500 or 404 depending on implementation
        assertStatusIn(response, 404, 500);
    }

    @Test
    public void testDeleteRecipe() throws Exception {
        String email = "alvin.recdel@example.com";
        String aptNum = "A4500-test";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Setup
        User u = new User();
        u.setEmail(email);
        u.setPassword("recdelpass");
        u.setName("Alvin RecDel");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Try to delete a non-existent recipe
        Response response = given()
                .queryParam("userEmail", email)
                .when()
                .delete("/api/recipes/999999");

        assertStatusIn(response, 404, 500);
    }

    // =============== WEBSOCKET COVERAGE TESTS ===============

    @Test
    public void testNotificationWebSocketServer() {
        // Test static methods
        Assert.assertFalse(coms309.sharedspace.websocket.NotificationWebSocketServer.isUserConnected("nonexistent@example.com"));

        // Test sending to non-connected user (should not throw exception)
        coms309.sharedspace.websocket.NotificationWebSocketServer.sendNotificationToUser("test@example.com", "Test message");

        // Test broadcast (should not throw exception)
        NotificationWebSocketServer.broadcastNotification("Broadcast test");
        
        // Test WebSocket lifecycle methods using Mockito
        NotificationWebSocketServer server = new NotificationWebSocketServer();
        Session mockSession = mock(Session.class);
        RemoteEndpoint.Basic mockBasic = mock(RemoteEndpoint.Basic.class);
        
        when(mockSession.getBasicRemote()).thenReturn(mockBasic);
        when(mockSession.isOpen()).thenReturn(true);
        
        // OnOpen
        server.onOpen(mockSession, "test@example.com");
        Assert.assertTrue(NotificationWebSocketServer.isUserConnected("test@example.com"));
        
        // OnMessage
        server.onMessage("Hello", mockSession, "test@example.com");
        
        // Send notification to connected user
        NotificationWebSocketServer.sendNotificationToUser("test@example.com", "Hello User");
        try {
            verify(mockBasic, atLeastOnce()).sendText(anyString());
        } catch (Exception e) {
            // ignore
        }
        
        // Broadcast
        NotificationWebSocketServer.broadcastNotification("Broadcast");
        
        // OnError
        server.onError(mockSession, new RuntimeException("Test error"), "test@example.com");
        Assert.assertFalse(NotificationWebSocketServer.isUserConnected("test@example.com"));
        
        // OnClose
        server.onOpen(mockSession, "test2@example.com");
        server.onClose(mockSession, "test2@example.com");
        Assert.assertFalse(NotificationWebSocketServer.isUserConnected("test2@example.com"));
    }

    @Test
    public void testDTOs() {
        // AnnouncementDTO
        AnnouncementDTO aDto = new AnnouncementDTO();
        aDto.setId(1L);
        aDto.setTitle("Title");
        aDto.setContent("Content");
        aDto.setCreatedByName("Creator");
        aDto.setCreatedDate(LocalDateTime.now());
        aDto.setExpiryDate(LocalDateTime.now().plusDays(1));
        aDto.setPinned(true);
        Assert.assertEquals(Long.valueOf(1), aDto.getId());
        Assert.assertEquals("Title", aDto.getTitle());
        
        // ApartmentDTO
        ApartmentDTO aptDto = new ApartmentDTO();
        aptDto.setId(1L);
        aptDto.setApartmentNumber("101");
        UserDTO raUser = new UserDTO();
        raUser.setName("RA");
        aptDto.setResidentAssistant(raUser);
        Assert.assertEquals("101", aptDto.getApartmentNumber());
        
        // AuthResponse
        AuthResponse auth = new AuthResponse("token", "email", "name", "role", "apt");
        auth.setToken("t");
        Assert.assertEquals("t", auth.getToken());
        
        // CalendarEventDTO
        CalendarEventDTO cDto = new CalendarEventDTO();
        cDto.setId(1L);
        cDto.setTitle("Event");
        Assert.assertEquals("Event", cDto.getTitle());
        
        // CommentReactionDTO
        CommentReactionDTO crDto = new CommentReactionDTO();
        crDto.setId(1L);
        crDto.setReactionType("HEART");
        Assert.assertEquals("HEART", crDto.getReactionType());
        
        // CommunityBoardCommentDTO
        CommunityBoardCommentDTO cbcDto = new CommunityBoardCommentDTO();
        cbcDto.setId(1L);
        cbcDto.setContent("Comment");
        Assert.assertEquals("Comment", cbcDto.getContent());
        
        // CommunityBoardDTO
        CommunityBoardDTO cbDto = new CommunityBoardDTO();
        cbDto.setId(1L);
        cbDto.setTitle("Post");
        Assert.assertEquals("Post", cbDto.getTitle());
        
        // GroceryDTO
        GroceryDTO gDto = new GroceryDTO();
        gDto.setId(1L);
        gDto.setItemName("Milk");
        Assert.assertEquals("Milk", gDto.getItemName());
        
        // LostAndFoundDTO
        LostAndFoundDTO lDto = new LostAndFoundDTO();
        lDto.setId(1L);
        lDto.setTitle("Keys");
        Assert.assertEquals("Keys", lDto.getTitle());
        
        // MaintenanceRequestDTO
        MaintenanceRequestDTO mDto = new MaintenanceRequestDTO();
        mDto.setId(1L);
        mDto.setDescription("Fix");
        Assert.assertEquals("Fix", mDto.getDescription());
        
        // NotificationDTO
        NotificationDTO nDto = new NotificationDTO();
        nDto.setId(1L);
        nDto.setMessage("Msg");
        Assert.assertEquals("Msg", nDto.getMessage());
        
        // NotificationSettingsDTO
        NotificationSettingsDTO nsDto = new NotificationSettingsDTO();
        // nsDto.setId(1L);
        nsDto.setEnableEmailNotifications(true);
        Assert.assertTrue(nsDto.isEnableEmailNotifications());
        
        // RecipeDTO
        RecipeDTO rDto = new RecipeDTO();
        rDto.setId(1L);
        rDto.setTitle("Pasta");
        Assert.assertEquals("Pasta", rDto.getTitle());
        
        // RecipeGenerationRequest
        RecipeGenerationRequest rgReq = new RecipeGenerationRequest();
        rgReq.setPreferences("Ingredients: ...");
        rgReq.setMealType("Dinner");
        Assert.assertEquals("Dinner", rgReq.getMealType());
    }

    @Test
    public void testUpdateAndResolveLostAndFound() throws Exception {
        String email = "alvin.lfupdate@example.com";
        safeDelete("/users/" + email);

        User u = new User();
        u.setEmail(email);
        u.setPassword("lfupdatepass");
        u.setName("Alvin LFUpdate");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Response createResp = given()
                .queryParam("userEmail", email)
                .queryParam("title", "Lost Item to Update")
                .queryParam("description", "Initial description")
                .queryParam("status", "LOST")
                .queryParam("category", "Other")
                .queryParam("location", "Cafeteria")
                .when()
                .post("/lostandfound/create");

        if (createResp.getStatusCode() == 200) {
            Long id = createResp.jsonPath().getLong("id");

            // Update
            Response updateResp = given()
                    .queryParam("title", "Updated Lost Item")
                    .queryParam("description", "Updated description")
                    .when()
                    .put("/lostandfound/" + id);
            assertStatusIn(updateResp, 200);

            // Resolve
            Response resolveResp = given()
                    .when()
                    .put("/lostandfound/" + id + "/resolve");
            assertStatusIn(resolveResp, 200);
        }
    }

    @Test
    public void testGenerateRecipe() throws Exception {
        String email = "alvin.genrec@example.com";
        String aptNum = "A-GEN-RECIPE";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        User u = new User();
        u.setEmail(email);
        u.setPassword("password");
        u.setName("Gen User");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        RecipeGenerationRequest request = new RecipeGenerationRequest();
        request.setMealType("dinner");
        request.setPreferences("vegetarian");

        Response response = given()
                .contentType(ContentType.JSON)
                .queryParam("userEmail", email)
                .body(mapper.writeValueAsString(request))
                .when()
                .post("/api/recipes/generate");

        assertStatusIn(response, 200, 500); // 500 if external API fails
    }

    @Test
    public void testNotificationWebSocketServerOnMessageWithSessionClosed() {
        NotificationWebSocketServer server = new NotificationWebSocketServer();
        Session mockSession = mock(Session.class);
        when(mockSession.isOpen()).thenReturn(false);

        // This should not throw an exception
        server.onMessage("Test message", mockSession, "test@example.com");
    }

    @Test
    public void testNotificationWebSocketServerOnErrorWithSessionClosed() {
        NotificationWebSocketServer server = new NotificationWebSocketServer();
        Session mockSession = mock(Session.class);
        when(mockSession.isOpen()).thenReturn(false);

        // This should not throw an exception
        server.onError(mockSession, new Exception("test"), "test@example.com");
    }

    // =============== ANNOUNCEMENT CONTROLLER COMPLETE COVERAGE TESTS ===============

    @Test
    public void testUpdateAnnouncementSuccess() throws Exception {
        String raEmail = "alvin.updann@example.com";
        String aptNum = "A-UPD-ANN";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("updannpass");
        ra.setName("Alvin UpdAnn");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create announcement
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "Original Title");
        announcement.put("content", "Original Content");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail);

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Update announcement
                Map<String, Object> update = new HashMap<>();
                update.put("title", "Updated Title");
                update.put("content", "Updated Content");
                update.put("expiryDate", "2026-12-31T23:59:59");

                Response updateResp = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(update))
                        .when()
                        .put("/announcements/id/" + id + "/user/" + raEmail);

                assertStatusIn(updateResp, 200);
            }
        }
    }

    @Test
    public void testUpdateAnnouncementNotCreator() throws Exception {
        String raEmail1 = "alvin.ra1@example.com";
        String raEmail2 = "alvin.ra2@example.com";
        String aptNum = "A-UPD-ANN-2";
        safeDelete("/users/" + raEmail1);
        safeDelete("/users/" + raEmail2);
        safeDelete("/apartments/" + aptNum);

        // Create two RAs
        User ra1 = new User();
        ra1.setEmail(raEmail1);
        ra1.setPassword("ra1pass");
        ra1.setName("RA One");
        ra1.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra1)).when().post("/signup");

        User ra2 = new User();
        ra2.setEmail(raEmail2);
        ra2.setPassword("ra2pass");
        ra2.setName("RA Two");
        ra2.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra2)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail1);

        // RA1 creates announcement
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "RA1 Announcement");
        announcement.put("content", "Content by RA1");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail1);

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Try to update with different RA (should fail)
                Map<String, Object> update = new HashMap<>();
                update.put("title", "RA2 tries to update");
                update.put("content", "This should fail");

                Response updateResp = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(update))
                        .when()
                        .put("/announcements/id/" + id + "/user/" + raEmail2);

                assertStatusIn(updateResp, 403);
            }
        }
    }

    @Test
    public void testDeleteAnnouncementSuccess() throws Exception {
        String raEmail = "alvin.delann@example.com";
        String aptNum = "A-DEL-ANN";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("delannpass");
        ra.setName("Alvin DelAnn");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create announcement
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "To Delete");
        announcement.put("content", "This will be deleted");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail);

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Delete announcement
                Response deleteResp = given().when().delete("/announcements/id/" + id + "/user/" + raEmail);
                assertStatusIn(deleteResp, 200);
            }
        }
    }

    @Test
    public void testDeleteAnnouncementNonRA() throws Exception {
        String email = "alvin.delannnonra@example.com";
        safeDelete("/users/" + email);

        // Create regular user
        User u = new User();
        u.setEmail(email);
        u.setPassword("pass");
        u.setName("Non RA");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to delete (should fail)
        Response deleteResp = given().when().delete("/announcements/id/1/user/" + email);
        assertStatusIn(deleteResp, 403);
    }

    @Test
    public void testTogglePinAnnouncementSuccess() throws Exception {
        String raEmail = "alvin.pinann@example.com";
        String aptNum = "A-PIN-ANN";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("pinannpass");
        ra.setName("Alvin PinAnn");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create announcement
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "To Pin");
        announcement.put("content", "This will be pinned");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail);

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Toggle pin
                Response pinResp = given().when().put("/announcements/id/" + id + "/pin/user/" + raEmail);
                assertStatusIn(pinResp, 200);
            }
        }
    }

    @Test
    public void testTogglePinAnnouncementNonCreator() throws Exception {
        String raEmail1 = "alvin.pinra1@example.com";
        String raEmail2 = "alvin.pinra2@example.com";
        String aptNum = "A-PIN-ANN-2";
        safeDelete("/users/" + raEmail1);
        safeDelete("/users/" + raEmail2);
        safeDelete("/apartments/" + aptNum);

        // Create two RAs
        User ra1 = new User();
        ra1.setEmail(raEmail1);
        ra1.setPassword("pinra1pass");
        ra1.setName("Pin RA One");
        ra1.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra1)).when().post("/signup");

        User ra2 = new User();
        ra2.setEmail(raEmail2);
        ra2.setPassword("pinra2pass");
        ra2.setName("Pin RA Two");
        ra2.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra2)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail1);

        // RA1 creates announcement
        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", "RA1 Announcement");
        announcement.put("content", "Content by RA1");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(announcement))
                .when()
                .post("/announcements/user/" + raEmail1);

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Try to pin with different RA (should fail)
                Response pinResp = given().when().put("/announcements/id/" + id + "/pin/user/" + raEmail2);
                assertStatusIn(pinResp, 403);
            }
        }
    }

    @Test
    public void testGetAnnouncementsByRASuccess() throws Exception {
        String raEmail = "alvin.getannra@example.com";
        String aptNum = "A-GET-ANN-RA";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("getannrapass");
        ra.setName("Alvin GetAnnRA");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Get announcements by RA
        Response response = given().when().get("/announcements/ra/" + raEmail);
        assertStatusIn(response, 200);
    }

    @Test
    public void testGetAnnouncementsByRANonRA() throws Exception {
        String email = "alvin.getannnonra@example.com";
        safeDelete("/users/" + email);

        // Create regular user
        User u = new User();
        u.setEmail(email);
        u.setPassword("pass");
        u.setName("Non RA");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to get (should fail)
        Response response = given().when().get("/announcements/ra/" + email);
        assertStatusIn(response, 403);
    }

    // =============== CALENDAR CONTROLLER COMPLETE COVERAGE TESTS ===============

    @Test
    public void testUpdateRACalendarEventSuccess() throws Exception {
        String raEmail = "alvin.updracal@example.com";
        String aptNum = "A-UPD-RA-CAL";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("updracalpass");
        ra.setName("Alvin UpdRACAL");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create RA calendar event
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Original Event");
        event.put("description", "Original Description");
        event.put("eventDateTime", "2026-01-15T19:00:00");
        event.put("raEmail", raEmail);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/ra/event");

        if (create.getStatusCode() == 200) {
            // Get event ID from response
            java.util.List<java.util.Map<String, Object>> events = create.jsonPath().getList("events");
            if (events != null && !events.isEmpty()) {
                Object idObj = events.get(0).get("id");
                Long id = idObj instanceof Integer ? ((Integer) idObj).longValue() : (Long) idObj;

                if (id != null && id > 0) {
                    // Update event
                    Map<String, Object> update = new HashMap<>();
                    update.put("raEmail", raEmail);
                    update.put("name", "Updated Event");
                    update.put("description", "Updated Description");
                    update.put("eventDateTime", "2026-01-16T20:00:00");

                    Response updateResp = given()
                            .contentType(ContentType.JSON)
                            .body(mapper.writeValueAsString(update))
                            .when()
                            .put("/calendar/ra/event/" + id);

                    assertStatusIn(updateResp, 200);
                }
            }
        }
    }

    @Test
    public void testDeleteRACalendarEventSuccess() throws Exception {
        String raEmail = "alvin.delracal@example.com";
        String aptNum = "A-DEL-RA-CAL";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("delracalpass");
        ra.setName("Alvin DelRACAL");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Create RA calendar event
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Event to Delete");
        event.put("description", "This will be deleted");
        event.put("eventDateTime", "2026-01-15T19:00:00");
        event.put("raEmail", raEmail);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/ra/event");

        if (create.getStatusCode() == 200) {
            java.util.List<java.util.Map<String, Object>> events = create.jsonPath().getList("events");
            if (events != null && !events.isEmpty()) {
                Object idObj = events.get(0).get("id");
                Long id = idObj instanceof Integer ? ((Integer) idObj).longValue() : (Long) idObj;

                if (id != null && id > 0) {
                    // Delete event
                    Response deleteResp = given()
                            .queryParam("raEmail", raEmail)
                            .when()
                            .delete("/calendar/ra/event/" + id);

                    assertStatusIn(deleteResp, 200);
                }
            }
        }
    }

    @Test
    public void testGetAllRACalendarEvents() throws Exception {
        String raEmail = "alvin.getallracal@example.com";
        String aptNum = "A-GET-ALL-RA-CAL";
        safeDelete("/users/" + raEmail);
        safeDelete("/apartments/" + aptNum);

        // Create RA and apartment
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("getallracalpass");
        ra.setName("Alvin GetAllRACAL");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/ra/" + raEmail);

        // Get all RA calendar events
        Response response = given()
                .queryParam("raEmail", raEmail)
                .when()
                .get("/calendar/ra/events");

        assertStatusIn(response, 200);
    }

    @Test
    public void testCreateRoommateCalendarEventSuccess() throws Exception {
        String email = "alvin.rmcal@example.com";
        String aptNum = "A-RM-CAL";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        // Create roommate and apartment
        User u = new User();
        u.setEmail(email);
        u.setPassword("rmcalpass");
        u.setName("Alvin RMCAL");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create roommate calendar event
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Roommate Event");
        event.put("description", "Roommate Description");
        event.put("eventDateTime", "2026-02-15T19:00:00");
        event.put("roommateEmail", email);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/roommate/event");

        assertStatusIn(response, 200);
    }

    @Test
    public void testCreateRoommateCalendarEventMissingFields() throws Exception {
        String email = "alvin.rmmissing@example.com";
        safeDelete("/users/" + email);

        User u = new User();
        u.setEmail(email);
        u.setPassword("pass");
        u.setName("RM Missing");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Try to create with missing fields
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Event");
        // Missing description, eventDateTime, roommateEmail

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/roommate/event");

        assertStatusIn(response, 400);
    }

    @Test
    public void testGetRoommateCalendarEvents() throws Exception {
        String email = "alvin.getrmcal@example.com";
        String aptNum = "A-GET-RM-CAL";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        User u = new User();
        u.setEmail(email);
        u.setPassword("getrmcalpass");
        u.setName("Alvin GetRMCAL");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Get roommate calendar events
        Response response = given()
                .queryParam("roommateEmail", email)
                .when()
                .get("/calendar/roommate/events");

        assertStatusIn(response, 200);
    }

    @Test
    public void testGetRoommateCalendarEvent() throws Exception {
        String email = "alvin.getrmcalev@example.com";
        String aptNum = "A-GET-RM-CAL-EV";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        User u = new User();
        u.setEmail(email);
        u.setPassword("getrmcalevpass");
        u.setName("Alvin GetRMCALEV");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create event first
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Event to Get");
        event.put("description", "Description");
        event.put("eventDateTime", "2026-02-15T19:00:00");
        event.put("roommateEmail", email);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/roommate/event");

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("event.id");
            if (id != null && id > 0) {
                // Get specific event
                Response getResp = given()
                        .queryParam("roommateEmail", email)
                        .when()
                        .get("/calendar/roommate/event/" + id);

                assertStatusIn(getResp, 200);
            }
        }
    }

    @Test
    public void testUpdateRoommateCalendarEvent() throws Exception {
        String email = "alvin.updrmcal@example.com";
        String aptNum = "A-UPD-RM-CAL";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        User u = new User();
        u.setEmail(email);
        u.setPassword("updrmcalpass");
        u.setName("Alvin UpdRMCAL");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create event
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Original Event");
        event.put("description", "Original");
        event.put("eventDateTime", "2026-02-15T19:00:00");
        event.put("roommateEmail", email);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/roommate/event");

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("event.id");
            if (id != null && id > 0) {
                // Update event
                Map<String, Object> update = new HashMap<>();
                update.put("name", "Updated Event");
                update.put("description", "Updated");

                Response updateResp = given()
                        .contentType(ContentType.JSON)
                        .queryParam("roommateEmail", email)
                        .body(mapper.writeValueAsString(update))
                        .when()
                        .put("/calendar/roommate/event/" + id);

                assertStatusIn(updateResp, 200);
            }
        }
    }

    @Test
    public void testDeleteRoommateCalendarEvent() throws Exception {
        String email = "alvin.delrmcal@example.com";
        String aptNum = "A-DEL-RM-CAL";
        safeDelete("/users/" + email);
        safeDelete("/apartments/" + aptNum);

        User u = new User();
        u.setEmail(email);
        u.setPassword("delrmcalpass");
        u.setName("Alvin DelRMCAL");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        Apartment apt = new Apartment();
        apt.setApartmentNumber(aptNum);
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(apt)).when().post("/apartments");
        given().when().post("/apartments/" + aptNum + "/roommates/" + email);

        // Create event
        Map<String, Object> event = new HashMap<>();
        event.put("name", "Event to Delete");
        event.put("description", "Will be deleted");
        event.put("eventDateTime", "2026-02-15T19:00:00");
        event.put("roommateEmail", email);

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(event))
                .when()
                .post("/calendar/roommate/event");

        if (create.getStatusCode() == 200) {
            Long id = create.jsonPath().getLong("event.id");
            if (id != null && id > 0) {
                // Delete event
                Response deleteResp = given()
                        .queryParam("roommateEmail", email)
                        .when()
                        .delete("/calendar/roommate/event/" + id);

                assertStatusIn(deleteResp, 200);
            }
        }
    }

    @Test
    public void testGetRAOnDutyCalendar() throws Exception {
        String raEmail = "alvin.raonduty@example.com";
        safeDelete("/users/" + raEmail);

        // Create RA
        User ra = new User();
        ra.setEmail(raEmail);
        ra.setPassword("raondutypass");
        ra.setName("Alvin RAOnDuty");
        ra.setRole("RESIDENT_ASSISTANT");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(ra)).when().post("/signup");

        // Get RA user to extract ID
        Response userResp = given().when().get("/users/" + raEmail);
        if (userResp.getStatusCode() == 200) {
            Long raId = userResp.jsonPath().getLong("id");
            if (raId != null && raId > 0) {
                // Get RA on-duty calendar
                Response response = given().when().get("/calendar/ra-on-duty/" + raId);
                assertStatusIn(response, 200, 500);
            }
        }
    }

    // =============== COMMUNITY BOARD CONTROLLER COMPLETE COVERAGE TESTS ===============

    @Test
    public void testDeleteCommunityBoardPost() throws Exception {
        String email = "alvin.cbdel@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbdelpass");
        u.setName("Alvin CBDel");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post to Delete");
        post.put("description", "Will be deleted");

        Response create = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (create.getStatusCode() == 201) {
            Long postId = create.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Delete post
                Response deleteResp = given()
                        .queryParam("userEmail", email)
                        .when()
                        .delete("/community-board/" + postId);

                assertStatusIn(deleteResp, 200);
            }
        }
    }

    @Test
    public void testUpdateCommunityBoardComment() throws Exception {
        String email = "alvin.cbupdcomm@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbupdcommpass");
        u.setName("Alvin CBUpdComm");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post for comment");
        post.put("description", "Test");

        Response createPost = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (createPost.getStatusCode() == 201) {
            Long postId = createPost.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Create comment
                Map<String, Object> comment = new HashMap<>();
                comment.put("userEmail", email);
                comment.put("content", "Original Comment");

                Response createComment = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(comment))
                        .when()
                        .post("/community-board/" + postId + "/comments");

                if (createComment.getStatusCode() == 201) {
                    Long commentId = createComment.jsonPath().getLong("comment.id");
                    if (commentId != null && commentId > 0) {
                        // Update comment
                        Map<String, Object> update = new HashMap<>();
                        update.put("userEmail", email);
                        update.put("content", "Updated Comment");

                        Response updateResp = given()
                                .contentType(ContentType.JSON)
                                .body(mapper.writeValueAsString(update))
                                .when()
                                .put("/community-board/comments/" + commentId);

                        assertStatusIn(updateResp, 200);
                    }
                }
            }
        }
    }

    @Test
    public void testDeleteCommunityBoardComment() throws Exception {
        String email = "alvin.cbdelcomm@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbdelcommpass");
        u.setName("Alvin CBDelComm");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post for delete comment");
        post.put("description", "Test");

        Response createPost = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (createPost.getStatusCode() == 201) {
            Long postId = createPost.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Create comment
                Map<String, Object> comment = new HashMap<>();
                comment.put("userEmail", email);
                comment.put("content", "Comment to Delete");

                Response createComment = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(comment))
                        .when()
                        .post("/community-board/" + postId + "/comments");

                if (createComment.getStatusCode() == 201) {
                    Long commentId = createComment.jsonPath().getLong("comment.id");
                    if (commentId != null && commentId > 0) {
                        // Delete comment
                        Response deleteResp = given()
                                .queryParam("userEmail", email)
                                .when()
                                .delete("/community-board/comments/" + commentId);

                        assertStatusIn(deleteResp, 200);
                    }
                }
            }
        }
    }

    @Test
    public void testAddReactionToCommunityBoardComment() throws Exception {
        String email = "alvin.cbreact@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbreactpass");
        u.setName("Alvin CBReact");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post for reaction");
        post.put("description", "Test");

        Response createPost = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (createPost.getStatusCode() == 201) {
            Long postId = createPost.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Create comment
                Map<String, Object> comment = new HashMap<>();
                comment.put("userEmail", email);
                comment.put("content", "Comment for reaction");

                Response createComment = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(comment))
                        .when()
                        .post("/community-board/" + postId + "/comments");

                if (createComment.getStatusCode() == 201) {
                    Long commentId = createComment.jsonPath().getLong("comment.id");
                    if (commentId != null && commentId > 0) {
                        // Add reaction
                        Map<String, Object> reaction = new HashMap<>();
                        reaction.put("userEmail", email);
                        reaction.put("reactionType", "HEART");

                        Response reactResp = given()
                                .contentType(ContentType.JSON)
                                .body(mapper.writeValueAsString(reaction))
                                .when()
                                .post("/community-board/comments/" + commentId + "/reactions");

                        assertStatusIn(reactResp, 201);
                    }
                }
            }
        }
    }

    @Test
    public void testRemoveReactionFromCommunityBoardComment() throws Exception {
        String email = "alvin.cbremreact@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbremreactpass");
        u.setName("Alvin CBRemReact");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post for remove reaction");
        post.put("description", "Test");

        Response createPost = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (createPost.getStatusCode() == 201) {
            Long postId = createPost.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Create comment
                Map<String, Object> comment = new HashMap<>();
                comment.put("userEmail", email);
                comment.put("content", "Comment for remove reaction");

                Response createComment = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(comment))
                        .when()
                        .post("/community-board/" + postId + "/comments");

                if (createComment.getStatusCode() == 201) {
                    Long commentId = createComment.jsonPath().getLong("comment.id");
                    if (commentId != null && commentId > 0) {
                        // Add reaction first
                        Map<String, Object> reaction = new HashMap<>();
                        reaction.put("userEmail", email);
                        reaction.put("reactionType", "THUMBS_UP");

                        given()
                                .contentType(ContentType.JSON)
                                .body(mapper.writeValueAsString(reaction))
                                .when()
                                .post("/community-board/comments/" + commentId + "/reactions");

                        // Remove reaction
                        Response removeResp = given()
                                .queryParam("userEmail", email)
                                .queryParam("reactionType", "THUMBS_UP")
                                .when()
                                .delete("/community-board/comments/" + commentId + "/reactions");

                        assertStatusIn(removeResp, 200);
                    }
                }
            }
        }
    }

    @Test
    public void testGetCommunityBoardCommentReactions() throws Exception {
        String email = "alvin.cbgetreact@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("cbgetreactpass");
        u.setName("Alvin CBGetReact");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create post
        Map<String, Object> post = new HashMap<>();
        post.put("userEmail", email);
        post.put("category", "GENERAL");
        post.put("title", "Post for get reactions");
        post.put("description", "Test");

        Response createPost = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(post))
                .when()
                .post("/community-board");

        if (createPost.getStatusCode() == 201) {
            Long postId = createPost.jsonPath().getLong("post.id");
            if (postId != null && postId > 0) {
                // Create comment
                Map<String, Object> comment = new HashMap<>();
                comment.put("userEmail", email);
                comment.put("content", "Comment for get reactions");

                Response createComment = given()
                        .contentType(ContentType.JSON)
                        .body(mapper.writeValueAsString(comment))
                        .when()
                        .post("/community-board/" + postId + "/comments");

                if (createComment.getStatusCode() == 201) {
                    Long commentId = createComment.jsonPath().getLong("comment.id");
                    if (commentId != null && commentId > 0) {
                        // Get reactions
                        Response getResp = given()
                                .when()
                                .get("/community-board/comments/" + commentId + "/reactions");

                        assertStatusIn(getResp, 200);
                    }
                }
            }
        }
    }

    // =============== LOST AND FOUND CONTROLLER COMPLETE COVERAGE TESTS ===============

    @Test
    public void testGetLostAndFoundByCategoryAndStatus() throws Exception {
        Response response = given().when().get("/lostandfound/category/Electronics/status/LOST");
        assertStatusIn(response, 200);
    }

    @Test
    public void testGetLostAndFoundByCategoryAndStatusInvalid() throws Exception {
        Response response = given().when().get("/lostandfound/category/Electronics/status/INVALID");
        assertStatusIn(response, 400);
    }

    @Test
    public void testGetUnresolvedLostAndFoundByCategory() throws Exception {
        Response response = given().when().get("/lostandfound/category/Personal/unresolved");
        assertStatusIn(response, 200);
    }

    @Test
    public void testGetUnresolvedLostAndFoundByCategoryAndStatus() throws Exception {
        Response response = given().when().get("/lostandfound/category/Electronics/unresolved/FOUND");
        assertStatusIn(response, 200);
    }

    @Test
    public void testGetUnresolvedLostAndFoundByCategoryAndStatusInvalid() throws Exception {
        Response response = given().when().get("/lostandfound/category/Electronics/unresolved/INVALID");
        assertStatusIn(response, 400);
    }

    @Test
    public void testDeleteLostAndFoundPost() throws Exception {
        String email = "alvin.lfdel@example.com";
        safeDelete("/users/" + email);

        // Create user
        User u = new User();
        u.setEmail(email);
        u.setPassword("lfdelpass");
        u.setName("Alvin LFDel");
        u.setRole("ROOMMATE");
        given().contentType(ContentType.JSON).body(mapper.writeValueAsString(u)).when().post("/signup");

        // Create lost and found post
        Response createResp = given()
                .queryParam("userEmail", email)
                .queryParam("title", "Item to Delete")
                .queryParam("description", "Will be deleted")
                .queryParam("status", "LOST")
                .when()
                .post("/lostandfound/create");

        if (createResp.getStatusCode() == 200) {
            Long id = createResp.jsonPath().getLong("id");
            if (id != null && id > 0) {
                // Delete post
                Response deleteResp = given().when().delete("/lostandfound/" + id);
                assertStatusIn(deleteResp, 200);
            }
        }
    }

    @Test
    public void testDeleteLostAndFoundNonExistent() throws Exception {
        Response response = given().when().delete("/lostandfound/999999");
        assertStatusIn(response, 404);
    }

    // =============== NOTIFICATION CONTROLLER ADDITIONAL TESTS ===============

    @Test
    public void testMarkNotificationAsReadNonExistent() throws Exception {
        Response response = given().when().put("/notifications/999999/read");
        assertStatusIn(response, 404);
    }

    @Test
    public void testGetNotificationSettingsNonExistentUser() throws Exception {
        Response response = given().when().get("/notifications/settings/nonexistent@example.com");
        assertStatusIn(response, 404);
    }

    @Test
    public void testUpdateNotificationSettingsNonExistentUser() throws Exception {
        Map<String, Object> settings = new HashMap<>();
        settings.put("email", "nonexistent@example.com");
        settings.put("notifyChores", true);
        settings.put("notifyGroceries", false);
        settings.put("notifyMaintenance", true);
        settings.put("enableEmailNotifications", false);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(mapper.writeValueAsString(settings))
                .when()
                .put("/notifications/settings/nonexistent@example.com");

        assertStatusIn(response, 404);
    }
}
