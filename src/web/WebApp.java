package web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Cloud-Ready & Desktop Spatial Daylight 3D Web Engine:
 *  - Java SE 21 Virtual Threads HTTP Server
 *  - Multi-user isolated SessionEngine instances (ConcurrentHashMap)
 *  - Reverse-proxy aware Google OAuth 2.0 + PKCE (S256)
 *  - PBKDF2-HMAC-SHA256 Auth + Brute-Force Lockout + Strict CSP/CSRF
 */
public final class WebApp {

    private WebApp() {}

    public static void main(String[] args) throws Exception {
        String envDataDir = System.getenv("DATA_DIR");
        Path dataDir = Path.of((envDataDir != null && !envDataDir.isBlank()) ? envDataDir.trim() : "data");
        Files.createDirectories(dataDir);

        boolean serverMode = (args.length > 0 && ("--server".equals(args[0]) || "--no-browser".equals(args[0])))
                || System.getenv("PORT") != null
                || Boolean.getBoolean("catch.headless");

        String bindHost = System.getenv("HOST");
        if (bindHost == null || bindHost.isBlank()) {
            bindHost = (System.getenv("PORT") != null || (args.length > 0 && "--server".equals(args[0])))
                    ? "0.0.0.0" : "127.0.0.1";
        }
        final String hostFinal = bindHost;

        int requestedPort = 8765;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            requestedPort = Integer.parseInt(envPort.trim());
        }

        AuthManager auth = new AuthManager(dataDir);
        ConcurrentHashMap<String, SessionEngine> sessions = new ConcurrentHashMap<>();
        HttpClient http = HttpClient.newHttpClient();
        SecureRandom rng = new SecureRandom();

        final HttpServer server = createServer(hostFinal, requestedPort);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        int port = server.getAddress().getPort();
        String envBaseUrl = System.getenv("APP_BASE_URL");
        String defaultBaseUrl = (envBaseUrl != null && !envBaseUrl.isBlank())
                ? envBaseUrl.trim().replaceAll("/+$", "")
                : "http://localhost:" + port;

        server.createContext("/api/health", exchange ->
                sendJson(exchange, 200, Map.of("status", "UP", "runtime", "Java-21-VirtualThreads")));

        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if ("/".equals(path) || "/index.html".equals(path)) {
                sendBytes(exchange, 200, "text/html; charset=UTF-8", loadIndexHtml());
            } else {
                sendJson(exchange, 404, Map.of("error", "Not found"));
            }
        });

        // --- Auth & Google OAuth 2.0 Endpoints ---
        server.createContext("/api/auth/login", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            Map<String, Object> req = readJsonBody(exchange);
            sendJson(exchange, 200, auth.login(str(req.get("username"), ""), str(req.get("password"), "")));
        });

        server.createContext("/api/auth/register", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            Map<String, Object> req = readJsonBody(exchange);
            sendJson(exchange, 200, auth.registerPlayer(str(req.get("username"), ""), str(req.get("password"), "")));
        });

        server.createContext("/api/auth/logout", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            auth.logout(extractToken(exchange));
            sendJson(exchange, 200, Map.of("ok", true));
        });

        server.createContext("/api/auth/me", exchange -> {
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            sendJson(exchange, 200, Map.of(
                    "username", s.username(),
                    "role", s.role().name(),
                    "googleOAuthConfigured", auth.isGoogleOAuthConfigured()
            ));
        });

        server.createContext("/api/auth/google/status", exchange ->
                sendJson(exchange, 200, Map.of("configured", auth.isGoogleOAuthConfigured())));

        server.createContext("/api/auth/google/start", exchange -> {
            String baseUrl = resolveBaseUrl(exchange, defaultBaseUrl);
            if (!auth.isGoogleOAuthConfigured()) {
                redirect(exchange, baseUrl + "/?auth_error=google_not_configured");
                return;
            }
            byte[] verifierBytes = new byte[32];
            rng.nextBytes(verifierBytes);
            String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(verifierBytes);
            byte[] challengeBytes;
            try {
                challengeBytes = MessageDigest.getInstance("SHA-256")
                        .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
            String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes);
            String state = auth.createOAuthState(verifier);
            String redirectUri = baseUrl + "/api/auth/google/callback";

            String authUrl = "https://accounts.google.com/o/oauth2/v2/auth"
                    + "?client_id=" + enc(auth.getGoogleClientId())
                    + "&redirect_uri=" + enc(redirectUri)
                    + "&response_type=code"
                    + "&scope=" + enc("openid email profile")
                    + "&prompt=select_account"
                    + "&state=" + enc(state)
                    + "&code_challenge=" + enc(challenge)
                    + "&code_challenge_method=S256";

            redirect(exchange, authUrl);
        });

        server.createContext("/api/auth/google/callback", exchange -> {
            String baseUrl = resolveBaseUrl(exchange, defaultBaseUrl);
            String query = exchange.getRequestURI().getRawQuery();
            String code = queryParam(query, "code");
            String state = queryParam(query, "state");
            String verifier = auth.consumeOAuthState(state);

            if (code.isEmpty() || verifier == null) {
                redirect(exchange, baseUrl + "/?auth_error=oauth_state_invalid");
                return;
            }

            try {
                String form = "client_id=" + enc(auth.getGoogleClientId())
                        + "&client_secret=" + enc(auth.getGoogleClientSecret())
                        + "&code=" + enc(code)
                        + "&code_verifier=" + enc(verifier)
                        + "&grant_type=authorization_code"
                        + "&redirect_uri=" + enc(baseUrl + "/api/auth/google/callback");

                HttpRequest tokenReq = HttpRequest.newBuilder()
                        .uri(URI.create("https://oauth2.googleapis.com/token"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(form))
                        .build();
                HttpResponse<String> tokenRes = http.send(tokenReq, HttpResponse.BodyHandlers.ofString());
                Map<String, Object> tokenMap = JsonUtil.parseObject(tokenRes.body());
                String accessToken = str(tokenMap.get("access_token"), "");
                if (accessToken.isEmpty()) {
                    redirect(exchange, baseUrl + "/?auth_error=oauth_token_failed");
                    return;
                }

                HttpRequest userReq = HttpRequest.newBuilder()
                        .uri(URI.create("https://www.googleapis.com/oauth2/v3/userinfo"))
                        .header("Authorization", "Bearer " + accessToken)
                        .GET()
                        .build();
                HttpResponse<String> userRes = http.send(userReq, HttpResponse.BodyHandlers.ofString());
                Map<String, Object> userMap = JsonUtil.parseObject(userRes.body());
                String email = str(userMap.get("email"), "");
                String name = str(userMap.get("name"), "");
                boolean emailVerified = Boolean.TRUE.equals(userMap.get("email_verified"));
                if (!emailVerified) {
                    redirect(exchange, baseUrl + "/?auth_error=google_email_unverified");
                    return;
                }

                Map<String, Object> loginRes = auth.loginWithGoogleEmail(email, name, true);
                if (Boolean.TRUE.equals(loginRes.get("ok"))) {
                    redirect(exchange, baseUrl + "/?oauth_token=" + enc(str(loginRes.get("token"), "")));
                } else {
                    redirect(exchange, baseUrl + "/?auth_error=oauth_user_rejected");
                }
            } catch (Exception e) {
                redirect(exchange, baseUrl + "/?auth_error=oauth_exception");
            }
        });

        // --- Multi-User Isolated Game & Psychometrics Endpoints ---
        server.createContext("/api/catalog", exchange -> {
            try {
                AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
                SessionEngine engine = getEngine(sessions, exchange, dataDir);
                Map<String, Object> cat = engine.getCatalog(auth, s);
                cat.put("googleOAuthConfigured", auth.isGoogleOAuthConfigured());
                sendJson(exchange, 200, cat);
            } catch (Throwable t) {
                t.printStackTrace();
                sendJson(exchange, 500, Map.of("error", String.valueOf(t.getMessage())));
            }
        });

        server.createContext("/api/start", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            SessionEngine engine = getEngine(sessions, exchange, dataDir);
            Map<String, Object> req = readJsonBody(exchange);
            sendJson(exchange, 200, engine.startSession(auth, s,
                    str(req.get("mode"), "SINGLE"),
                    str(req.get("paradigmId"), "SPATIAL_MATRIX"),
                    num(req.get("scale"), 0.5)));
        });

        server.createContext("/api/next", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            sendJson(exchange, 200, getEngine(sessions, exchange, dataDir).nextTrial());
        });

        server.createContext("/api/submit", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            Map<String, Object> req = readJsonBody(exchange);
            sendJson(exchange, 200, getEngine(sessions, exchange, dataDir).submitResponse(
                    str(req.get("answer"), ""),
                    num(req.get("rtMs"), 0.0),
                    Boolean.TRUE.equals(req.get("timedOut"))));
        });

        server.createContext("/api/hint", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            sendJson(exchange, 200, getEngine(sessions, exchange, dataDir).requestHint());
        });

        server.createContext("/api/results", exchange ->
                sendJson(exchange, 200, getEngine(sessions, exchange, dataDir).getLastResults()));

        server.createContext("/api/my-history", exchange -> {
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            sendJson(exchange, 200, auth.getPlayerSessionInsights(s));
        });

        server.createContext("/api/leaderboard", exchange ->
                sendJson(exchange, 200, auth.getLeaderboardData()));

        // --- Admin Database, Security & OAuth Endpoints ---
        server.createContext("/api/admin/overview", exchange -> {
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            Map<String, Object> data = auth.getAdminDashboardData(s);
            sendJson(exchange, Boolean.TRUE.equals(data.get("ok")) ? 200 : 403, data);
        });

        server.createContext("/api/admin/trial-stage", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            Map<String, Object> req = readJsonBody(exchange);
            Map<String, Object> res = auth.setTrialStage(s, str(req.get("paradigmId"), ""), Boolean.TRUE.equals(req.get("unlocked")));
            sendJson(exchange, Boolean.TRUE.equals(res.get("ok")) ? 200 : 403, res);
        });

        server.createContext("/api/admin/create-user", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            Map<String, Object> req = readJsonBody(exchange);
            Map<String, Object> res = auth.adminCreateUser(s,
                    str(req.get("username"), ""),
                    str(req.get("password"), ""),
                    str(req.get("role"), "PLAYER"));
            sendJson(exchange, Boolean.TRUE.equals(res.get("ok")) ? 200 : 403, res);
        });

        server.createContext("/api/admin/oauth-config", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            Map<String, Object> req = readJsonBody(exchange);
            Map<String, Object> res = auth.saveGoogleOAuthConfig(s,
                    str(req.get("clientId"), ""),
                    str(req.get("clientSecret"), ""));
            sendJson(exchange, Boolean.TRUE.equals(res.get("ok")) ? 200 : 403, res);
        });

        server.createContext("/api/admin/purge-logs", exchange -> {
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            Map<String, Object> res = auth.clearTelemetryLogs(s);
            sendJson(exchange, Boolean.TRUE.equals(res.get("ok")) ? 200 : 403, res);
        });

        server.createContext("/api/admin/export", exchange -> {
            AuthManager.AuthSession s = auth.authenticate(extractToken(exchange));
            if (s.role() != AuthManager.Role.ADMIN) {
                sendJson(exchange, 403, Map.of("error", "Admin privileges required."));
                return;
            }
            String query = exchange.getRequestURI().getQuery();
            String fileName = (query != null && query.contains("trials.csv")) ? "trials.csv" : "sessions.csv";
            Path target = dataDir.resolve(fileName);
            byte[] content = Files.exists(target)
                    ? Files.readAllBytes(target)
                    : ("No " + fileName + " recorded yet.\n").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            sendBytes(exchange, 200, "text/csv; charset=UTF-8", content);
        });

        server.createContext("/api/shutdown", exchange -> {
            if ("0.0.0.0".equals(hostFinal)) {
                sendJson(exchange, 403, Map.of("error", "Remote shutdown disabled in server mode."));
                return;
            }
            if (!checkOrigin(exchange, defaultBaseUrl)) return;
            sendJson(exchange, 200, Map.of("status", "SHUTTING_DOWN"));
            Thread.startVirtualThread(() -> {
                try { Thread.sleep(200); } catch (InterruptedException ignored) {}
                server.stop(0);
                System.exit(0);
            });
        });

        server.start();
        System.out.println("Catch The Challenge — Online/3D Engine listening on http://" + hostFinal + ":" + port + "/ (Base: " + defaultBaseUrl + ")");

        if (!serverMode) {
            launchAppWindow(defaultBaseUrl + "/");
        }

        Thread.currentThread().join();
    }

    private static SessionEngine getEngine(ConcurrentHashMap<String, SessionEngine> map, HttpExchange ex, Path dataDir) {
        String sid = ex.getRequestHeaders().getFirst("X-Session-Id");
        if (sid == null || sid.isBlank()) {
            String tok = extractToken(ex);
            sid = !tok.isBlank() ? tok : "default";
        }
        return map.computeIfAbsent(sid, k -> new SessionEngine(dataDir));
    }

    private static HttpServer createServer(String host, int port) throws IOException {
        try {
            return HttpServer.create(new InetSocketAddress(host, port), 0);
        } catch (IOException busy) {
            return HttpServer.create(new InetSocketAddress(host, 0), 0);
        }
    }

    private static String resolveBaseUrl(HttpExchange exchange, String fallback) {
        String envBase = System.getenv("APP_BASE_URL");
        if (envBase != null && !envBase.isBlank()) {
            return envBase.trim().replaceAll("/+$", "");
        }
        String host = exchange.getRequestHeaders().getFirst("Host");
        if (host != null && !host.isBlank()) {
            String proto = exchange.getRequestHeaders().getFirst("X-Forwarded-Proto");
            if (proto == null || proto.isBlank()) proto = "http";
            return proto + "://" + host;
        }
        return fallback;
    }

    private static boolean checkOrigin(HttpExchange exchange, String fallbackBaseUrl) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) return true;
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        if (origin != null && !origin.isBlank()) {
            String resolved = resolveBaseUrl(exchange, fallbackBaseUrl);
            String altLocal = resolved.replace("http://localhost:", "http://127.0.0.1:");
            if (!origin.equals(resolved) && !origin.equals(altLocal) && !origin.equals(fallbackBaseUrl)) {
                sendJson(exchange, 403, Map.of("error", "CSRF Origin check failed."));
                return false;
            }
        }
        return true;
    }

    private static void applySecurityHeaders(HttpExchange exchange) {
        Headers h = exchange.getResponseHeaders();
        h.set("X-Content-Type-Options", "nosniff");
        h.set("X-Frame-Options", "DENY");
        h.set("Referrer-Policy", "no-referrer");
        h.set("Cache-Control", "no-store");
        h.set("Content-Security-Policy",
                "default-src 'self'; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com data:; script-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'");
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        applySecurityHeaders(exchange);
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static String extractToken(HttpExchange exchange) {
        String authHdr = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHdr != null && authHdr.startsWith("Bearer ")) {
            return authHdr.substring(7).trim();
        }
        String query = exchange.getRequestURI().getQuery();
        if (query != null && query.contains("token=")) {
            for (String pair : query.split("&")) {
                if (pair.startsWith("token=")) return pair.substring(6);
            }
        }
        return "";
    }

    private static String queryParam(String rawQuery, String key) {
        if (rawQuery == null || rawQuery.isEmpty()) return "";
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(key)) {
                return java.net.URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    private static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    private static void launchAppWindow(String url) {
        String[] chromeCandidates = {
                "/opt/google/chrome/google-chrome",
                "google-chrome",
                "chromium",
                "chromium-browser"
        };
        for (String bin : chromeCandidates) {
            try {
                if (bin.startsWith("/") && !Files.isExecutable(Path.of(bin))) continue;
                ProcessBuilder pb = new ProcessBuilder(
                        bin,
                        "--app=" + url,
                        "--window-size=1440,920",
                        "--class=CatchTheChallenge"
                );
                pb.redirectErrorStream(true);
                pb.start();
                return;
            } catch (IOException ignored) {}
        }

        for (String fallback : new String[]{"firefox", "xdg-open"}) {
            try {
                new ProcessBuilder(fallback, url).start();
                return;
            } catch (IOException ignored) {}
        }
        System.out.println("Open in your browser: " + url);
    }

    private static byte[] loadIndexHtml() throws IOException {
        try (InputStream is = WebApp.class.getResourceAsStream("/web/assets/index.html")) {
            if (is != null) return is.readAllBytes();
        }
        Path local = Path.of("src/web/assets/index.html");
        if (Files.exists(local)) return Files.readAllBytes(local);
        return "<h1>index.html not found</h1>".getBytes(StandardCharsets.UTF_8);
    }

    private static Map<String, Object> readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return JsonUtil.parseObject(body);
        }
    }

    private static void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonUtil.stringify(payload).getBytes(StandardCharsets.UTF_8);
        sendBytes(exchange, status, "application/json; charset=UTF-8", bytes);
    }

    private static void sendBytes(HttpExchange exchange, int status, String contentType, byte[] bytes) throws IOException {
        applySecurityHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        boolean isHead = "HEAD".equalsIgnoreCase(exchange.getRequestMethod());
        exchange.sendResponseHeaders(status, isHead ? -1 : bytes.length);
        if (!isHead) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        } else {
            exchange.close();
        }
    }

    private static String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }

    private static double num(Object o, double def) {
        if (o instanceof Number n) return n.doubleValue();
        return def;
    }
}
