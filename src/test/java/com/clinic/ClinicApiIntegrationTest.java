package com.clinic;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ClinicApiIntegrationTest {

    record Res(int status, String body) {}
    record Doc(long id, String token) {}
    record Pat(long id, String token) {}

    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    private Environment env;

    private final HttpClient client = HttpClient.newHttpClient();
    private final String monday =
            LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toString();

    // ---------- helpers ----------

    private Res send(String method, String path, String token, String json) throws Exception {
        String port = env.getProperty("local.server.port");
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        b.method(method, json == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json));
        HttpResponse<String> r = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new Res(r.statusCode(), r.body());
    }

    private String find(Res r, String regex) {
        Matcher m = Pattern.compile(regex).matcher(r.body());
        assertTrue(m.find(), "Pattern " + regex + " not found in: " + r.body());
        return m.group(1);
    }

    private int count(String text, String part) {
        int c = 0, i = 0;
        while ((i = text.indexOf(part, i)) != -1) { c++; i += part.length(); }
        return c;
    }

    private String uniqueEmail() {
        return "u" + System.nanoTime() + "_" + SEQ.incrementAndGet() + "@test.com";
    }

    private String creds(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String adminToken() throws Exception {
        Res r = send("POST", "/api/auth/login", null, creds("admin@clinic.com", "admin123"));
        assertEquals(200, r.status(), r.body());
        return find(r, "\"token\":\"([^\"]+)\"");
    }

    private Doc newDoctor() throws Exception {
        String email = uniqueEmail();
        Res reg = send("POST", "/api/auth/register/doctor", adminToken(),
                "{\"name\":\"Dr Test\",\"email\":\"" + email + "\",\"password\":\"secret123\","
                        + "\"specialization\":\"General\",\"experienceYears\":5}");
        assertEquals(201, reg.status(), reg.body());

        Res login = send("POST", "/api/auth/login", null, creds(email, "secret123"));
        assertEquals(200, login.status(), login.body());
        String token = find(login, "\"token\":\"([^\"]+)\"");
        long id = Long.parseLong(find(login, "\"profileId\":(\\d+)"));

        Res av = send("POST", "/api/doctors/" + id + "/availability", token,
                "{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:00\",\"endTime\":\"12:00\",\"slotMinutes\":15}");
        assertEquals(201, av.status(), av.body());
        return new Doc(id, token);
    }

    private Pat newPatient() throws Exception {
        String email = uniqueEmail();
        Res reg = send("POST", "/api/auth/register/patient", null,
                "{\"name\":\"Pat Test\",\"email\":\"" + email + "\",\"password\":\"secret123\","
                        + "\"phone\":\"9876543210\",\"dateOfBirth\":\"2000-01-01\"}");
        assertEquals(201, reg.status(), reg.body());

        Res login = send("POST", "/api/auth/login", null, creds(email, "secret123"));
        assertEquals(200, login.status(), login.body());
        return new Pat(Long.parseLong(find(login, "\"profileId\":(\\d+)")),
                find(login, "\"token\":\"([^\"]+)\""));
    }

    private Res book(Pat p, long doctorId, String time) throws Exception {
        return send("POST", "/api/appointments", p.token(),
                "{\"doctorId\":" + doctorId + ",\"patientId\":" + p.id()
                        + ",\"appointmentDate\":\"" + monday + "\",\"slotTime\":\"" + time + "\"}");
    }

    // ---------- security ----------

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        Res r = send("POST", "/api/auth/login", null, creds("admin@clinic.com", "wrong"));
        assertEquals(401, r.status());
    }

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        assertEquals(401, send("GET", "/api/doctors", null, null).status());
    }

    @Test
    void patientCannotListAllPatients() throws Exception {
        Pat p = newPatient();
        assertEquals(403, send("GET", "/api/patients", p.token(), null).status());
    }

    @Test
    void patientCannotRegisterDoctor() throws Exception {
        Pat p = newPatient();
        Res r = send("POST", "/api/auth/register/doctor", p.token(),
                "{\"name\":\"X\",\"email\":\"" + uniqueEmail() + "\",\"password\":\"secret123\","
                        + "\"specialization\":\"General\",\"experienceYears\":1}");
        assertEquals(403, r.status());
    }

    // ---------- validation ----------

    @Test
    void invalidRegistrationReturns400() throws Exception {
        Res r = send("POST", "/api/auth/register/patient", null,
                "{\"name\":\"\",\"email\":\"abc\",\"password\":\"123\",\"phone\":\"12\"}");
        assertEquals(400, r.status());
        assertTrue(r.body().contains("email"), r.body());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        String email = uniqueEmail();
        String body = "{\"name\":\"Dup\",\"email\":\"" + email + "\",\"password\":\"secret123\","
                + "\"phone\":\"9876543210\",\"dateOfBirth\":\"2000-01-01\"}";
        assertEquals(201, send("POST", "/api/auth/register/patient", null, body).status());
        assertEquals(409, send("POST", "/api/auth/register/patient", null, body).status());
    }

    // ---------- booking rules ----------

    @Test
    void bookingGetsQueueNumbersInOrder() throws Exception {
        Doc doc = newDoctor();
        Res a = book(newPatient(), doc.id(), "09:00:00");
        Res b = book(newPatient(), doc.id(), "09:15:00");
        assertEquals(201, a.status(), a.body());
        assertEquals(201, b.status(), b.body());
        assertTrue(a.body().contains("\"queueNumber\":1"), a.body());
        assertTrue(b.body().contains("\"queueNumber\":2"), b.body());

        Res queue = send("GET", "/api/appointments/queue?doctorId=" + doc.id() + "&date=" + monday,
                doc.token(), null);
        assertEquals(200, queue.status(), queue.body());
        assertEquals(2, count(queue.body(), "\"queueNumber\""));
    }

    @Test
    void doubleBookingSameSlotReturns409() throws Exception {
        Doc doc = newDoctor();
        assertEquals(201, book(newPatient(), doc.id(), "09:00:00").status());
        assertEquals(409, book(newPatient(), doc.id(), "09:00:00").status());
    }

    @Test
    void bookingOutsideAvailabilityReturns400() throws Exception {
        Doc doc = newDoctor();
        Pat p = newPatient();
        assertEquals(400, book(p, doc.id(), "09:07:00").status()); // not on a slot boundary
        assertEquals(400, book(p, doc.id(), "14:00:00").status()); // outside working hours
    }

    @Test
    void cancelledSlotCanBeBookedAgain() throws Exception {
        Doc doc = newDoctor();
        Pat first = newPatient();
        Res booked = book(first, doc.id(), "09:00:00");
        assertEquals(201, booked.status(), booked.body());
        String id = find(booked, "\"id\":(\\d+)");

        assertEquals(200, send("PUT", "/api/appointments/" + id + "/cancel", first.token(), null).status());
        assertEquals(201, book(newPatient(), doc.id(), "09:00:00").status());
    }

    @Test
    void patientCannotCancelSomeoneElsesAppointment() throws Exception {
        Doc doc = newDoctor();
        Res booked = book(newPatient(), doc.id(), "09:00:00");
        String id = find(booked, "\"id\":(\\d+)");

        Pat stranger = newPatient();
        assertEquals(403, send("PUT", "/api/appointments/" + id + "/cancel", stranger.token(), null).status());
    }

    // ---------- concurrency ----------

    @Test
    void simultaneousBookingsOnlyOneWins() throws Exception {
        Doc doc = newDoctor();
        int n = 8;
        List<Pat> patients = new ArrayList<>();
        for (int i = 0; i < n; i++) patients.add(newPatient());

        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch ready = new CountDownLatch(n);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (Pat p : patients) {
            results.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return book(p, doc.id(), "10:00:00").status();
            }));
        }
        ready.await();
        go.countDown();

        int created = 0, conflict = 0;
        for (Future<Integer> f : results) {
            int status = f.get(30, TimeUnit.SECONDS);
            if (status == 201) created++;
            else if (status == 409) conflict++;
        }
        pool.shutdown();

        assertEquals(1, created, "exactly one booking must succeed");
        assertEquals(n - 1, conflict, "all others must get 409");

        Res queue = send("GET", "/api/appointments/queue?doctorId=" + doc.id() + "&date=" + monday,
                doc.token(), null);
        assertEquals(1, count(queue.body(), "\"queueNumber\""));
    }
}