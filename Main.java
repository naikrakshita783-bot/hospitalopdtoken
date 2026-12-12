import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
public class Main {
    static List<String> doctors = new CopyOnWriteArrayList<>();
    static List<String> tokens = new CopyOnWriteArrayList<>();
    static List<String> users = new CopyOnWriteArrayList<>();
    static int currentIndex = -1;
    public static void main(String[] args) throws Exception {
        loadAll();
        if (doctors.isEmpty()) {
            doctors.add("Dr. Priya|General|101");
            doctors.add("Dr. Rahul|Child|102");
            doctors.add("Dr. Anitha|Dental|103");
            doctors.add("Dr. Kiran|Eye|104");
            saveDoctors();
        }
        int port = 8080;
        String portEnv = System.getenv("PORT");
        if (portEnv != null) port = Integer.parseInt(portEnv);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", Main::handleHome);
        server.createContext("/api/doctors", Main::handleDoctors);
        server.createContext("/api/tokens", Main::handleTokens);
        server.createContext("/api/users", Main::handleUsers);
        server.createContext("/api/next", Main::handleNext);
        server.setExecutor(null);
        server.start();
        System.out.println("Server Started on port " + port);
    }
    static void handleHome(HttpExchange ex) throws IOException {
        try { String html = Files.readString(Path.of("index.html"), StandardCharsets.UTF_8); send(ex, html, "text/html"); }
        catch (Exception e) { send(ex, "index.html not found", "text/plain"); }
    }
    static void handleDoctors(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("GET")) send(ex, String.join("\n", doctors), "text/plain");
        else if (ex.getRequestMethod().equals("POST")) { String body = readBody(ex); if (!body.trim().isEmpty()) { doctors.add(body.trim()); saveDoctors(); } send(ex, "OK", "text/plain"); }
    }
    static void handleTokens(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("GET")) send(ex, String.join("\n", tokens) + "\n__CURRENT__:" + currentIndex, "text/plain");
        else if (ex.getRequestMethod().equals("POST")) { String body = readBody(ex); if (!body.trim().isEmpty()) { tokens.add(body.trim()); saveTokens(); } send(ex, "OK", "text/plain"); }
    }
    static void handleUsers(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("GET")) send(ex, String.join("\n", users), "text/plain");
        else if (ex.getRequestMethod().equals("POST")) { String body = readBody(ex); if (!body.trim().isEmpty()) { String email = body.split("\\|")[1]; for (String u : users) if (u.split("\\|")[1].equals(email)) { send(ex, "EXISTS", "text/plain"); return; } users.add(body.trim()); saveUsers(); } send(ex, "OK", "text/plain"); }
    }
    static void handleNext(HttpExchange ex) throws IOException {
        if (!tokens.isEmpty() && currentIndex < tokens.size() - 1) { currentIndex++; saveTokens(); }
        send(ex, String.valueOf(currentIndex), "text/plain");
    }
    static void saveDoctors() { saveFile("doctors.txt", doctors); }
    static void saveTokens() { saveFile("tokens.txt", tokens); saveFile("current.txt", List.of(String.valueOf(currentIndex))); }
    static void saveUsers() { saveFile("users.txt", users); }
    static void saveFile(String name, List<String> data) { try { Files.write(Path.of(name), data, StandardCharsets.UTF_8); } catch (Exception e) { } }
    static void loadAll() {
        doctors.addAll(loadFile("doctors.txt")); tokens.addAll(loadFile("tokens.txt")); users.addAll(loadFile("users.txt"));
        try { List<String> c = loadFile("current.txt"); if (!c.isEmpty()) currentIndex = Integer.parseInt(c.get(0).trim()); } catch (Exception e) { }
    }
    static List<String> loadFile(String name) { try { if (Files.exists(Path.of(name))) return Files.readAllLines(Path.of(name), StandardCharsets.UTF_8); } catch (Exception e) { } return new ArrayList<>(); }
    static String readBody(HttpExchange ex) throws IOException { return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8); }
    static void send(HttpExchange ex, String data, String type) throws IOException {
        ex.getResponseHeaders().add("Content-Type", type + "; charset=utf-8");
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        byte[] b = data.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b); ex.getResponseBody().close();
    }
}