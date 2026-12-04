package ai.elthoria.mcp.server;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pure-JDK localhost WebSocket (RFC 6455) to stdio NDJSON bridge for Agent Client Protocol (ACP) v1.
 *
 * <p>Allows browser-based Virtual Tabletops (Foundry VTT, Owlbear Rodeo, Roll20, or custom web VTTs)
 * to connect to {@code kompile acp} over {@code ws://127.0.0.1:<port>/acp?token=<secret>} without
 * requiring Node.js, Python, or third-party WebSocket dependencies.</p>
 */
public final class AcpWebSocketBridge implements AutoCloseable {

    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_HEADER_BYTES = 16_384;
    private static final int MAX_FRAME_BYTES = 2 * 1024 * 1024;
    private static final int DEFAULT_PORT = 9188;

    private final List<String> acpCommand;
    private final Path workingDirectory;
    private final String authToken;
    private final Set<String> allowedOrigins;
    private final ServerSocket serverSocket;
    private final ExecutorService executor = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "elthoria-acp-ws");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean running = new AtomicBoolean(true);

    public AcpWebSocketBridge(
            int port,
            String authToken,
            Set<String> allowedOrigins,
            List<String> acpCommand,
            Path workingDirectory) throws IOException {
        if (acpCommand == null || acpCommand.isEmpty()) {
            throw new IllegalArgumentException("acpCommand must not be empty");
        }
        this.acpCommand = List.copyOf(acpCommand);
        this.workingDirectory = workingDirectory;
        this.authToken = (authToken == null || authToken.isBlank()) ? generateToken() : authToken.trim();
        this.allowedOrigins = allowedOrigins == null ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(allowedOrigins));
        this.serverSocket = new ServerSocket(port, 32, InetAddress.getByName("127.0.0.1"));
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    public String authToken() {
        return authToken;
    }

    public String wsUrl() {
        return "ws://127.0.0.1:" + port() + "/acp";
    }

    public void startAsync() {
        executor.submit(this::acceptLoop);
    }

    private void acceptLoop() {
        while (running.get() && !serverSocket.isClosed()) {
            try {
                Socket client = serverSocket.accept();
                executor.submit(() -> handleConnection(client));
            } catch (IOException accepted) {
                if (running.get() && !serverSocket.isClosed()) {
                    System.err.println("elthoria acp ws accept error: " + accepted.getMessage());
                }
            }
        }
    }

    @Override
    public void close() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        try {
            serverSocket.close();
        } catch (IOException ignored) {
        }
        executor.shutdownNow();
    }

    private void handleConnection(Socket socket) {
        Process child = null;
        try (Socket client = socket) {
            client.setTcpNoDelay(true);
            BufferedInputStream in = new BufferedInputStream(client.getInputStream());
            OutputStream out = client.getOutputStream();

            HttpRequestLine request = readHttpRequest(in);
            if (request == null) {
                return;
            }
            if ("GET".equals(request.method) && "/health".equals(request.path)) {
                writeHttpResponse(out, 200, "OK", "application/json",
                        "{\"status\":\"ok\",\"protocol\":\"acp-v1-ws\"}");
                return;
            }
            if (!"GET".equals(request.method) || !"/acp".equals(request.path)) {
                writeHttpResponse(out, 404, "Not Found", "application/json",
                        "{\"error\":\"not_found\"}");
                return;
            }
            String origin = request.headers.get("origin");
            if (!isAllowedOrigin(origin)) {
                writeHttpResponse(out, 403, "Forbidden", "application/json",
                        "{\"error\":\"origin_not_allowed\"}");
                return;
            }
            String suppliedToken = extractToken(request);
            if (!constantTimeEquals(authToken, suppliedToken)) {
                writeHttpResponse(out, 401, "Unauthorized", "application/json",
                        "{\"error\":\"invalid_token\"}");
                return;
            }
            String wsKey = request.headers.get("sec-websocket-key");
            String upgrade = request.headers.get("upgrade");
            if (wsKey == null || wsKey.isBlank() || upgrade == null || !"websocket".equalsIgnoreCase(upgrade.trim())) {
                writeHttpResponse(out, 400, "Bad Request", "application/json",
                        "{\"error\":\"websocket_upgrade_required\"}");
                return;
            }

            String accept = websocketAccept(wsKey.trim());
            String handshake = "HTTP/1.1 101 Switching Protocols\r\n"
                    + "Upgrade: websocket\r\n"
                    + "Connection: Upgrade\r\n"
                    + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";
            out.write(handshake.getBytes(StandardCharsets.US_ASCII));
            out.flush();

            ProcessBuilder builder = new ProcessBuilder(acpCommand);
            if (workingDirectory != null) {
                builder.directory(workingDirectory.toFile());
            }
            builder.redirectError(ProcessBuilder.Redirect.INHERIT);
            child = builder.start();
            final Process spawned = child;
            final Object writeLock = new Object();

            Thread stdoutPump = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(spawned.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.isBlank()) {
                            continue;
                        }
                        sendWebSocketFrame(out, writeLock, 0x1, line.getBytes(StandardCharsets.UTF_8));
                    }
                } catch (IOException ignored) {
                } finally {
                    try {
                        sendWebSocketFrame(out, writeLock, 0x8, new byte[0]);
                    } catch (IOException ignored) {
                    }
                    try {
                        client.close();
                    } catch (IOException ignored) {
                    }
                }
            }, "elthoria-acp-ws-stdout");
            stdoutPump.setDaemon(true);
            stdoutPump.start();

            try (BufferedWriter childIn = new BufferedWriter(
                    new OutputStreamWriter(spawned.getOutputStream(), StandardCharsets.UTF_8))) {
                ByteArrayOutputStream fragmented = null;
                while (running.get() && !client.isClosed()) {
                    WsFrame frame = readWebSocketFrame(in);
                    if (frame == null) {
                        break;
                    }
                    if (frame.opcode == 0x8) {
                        sendWebSocketFrame(out, writeLock, 0x8, new byte[0]);
                        break;
                    }
                    if (frame.opcode == 0x9) {
                        sendWebSocketFrame(out, writeLock, 0xA, frame.payload);
                        continue;
                    }
                    if (frame.opcode == 0xA) {
                        continue;
                    }
                    if (frame.opcode == 0x1 || frame.opcode == 0x0) {
                        byte[] payloadBytes;
                        if (frame.fin && fragmented == null) {
                            payloadBytes = frame.payload;
                        } else {
                            if (fragmented == null) {
                                fragmented = new ByteArrayOutputStream();
                            }
                            if (fragmented.size() + frame.payload.length > MAX_FRAME_BYTES) {
                                sendWebSocketFrame(out, writeLock, 0x8, new byte[0]);
                                break;
                            }
                            fragmented.write(frame.payload);
                            if (!frame.fin) {
                                continue;
                            }
                            payloadBytes = fragmented.toByteArray();
                            fragmented = null;
                        }
                        String text = new String(payloadBytes, StandardCharsets.UTF_8)
                                .replace('\r', ' ')
                                .replace('\n', ' ')
                                .trim();
                        if (!text.isEmpty()) {
                            childIn.write(text);
                            childIn.newLine();
                            childIn.flush();
                        }
                    }
                }
            }
        } catch (IOException ignored) {
        } finally {
            terminateChild(child);
        }
    }

    private static void terminateChild(Process child) {
        if (child == null) {
            return;
        }
        child.destroy();
        try {
            if (!child.waitFor(2, TimeUnit.SECONDS)) {
                child.destroyForcibly();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            child.destroyForcibly();
        }
    }

    boolean isAllowedOrigin(String origin) {
        if (origin == null || origin.isBlank()) {
            return true;
        }
        String trimmed = origin.trim();
        if (allowedOrigins.contains(trimmed)) {
            return true;
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return false;
            }
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return false;
            }
            return "localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equals(host)
                    || "[::1]".equals(host)
                    || "::1".equals(host);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static String extractToken(HttpRequestLine request) {
        String headerToken = request.headers.get("x-elthoria-acp-token");
        if (headerToken != null && !headerToken.isBlank()) {
            return headerToken.trim();
        }
        String auth = request.headers.get("authorization");
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return auth.substring(7).trim();
        }
        return request.queryParams.get("token");
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    static String websocketAccept(String key) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            byte[] digest = sha1.digest((key + WS_GUID).getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void writeHttpResponse(OutputStream out, int status, String reason, String contentType, String body)
            throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        String header = "HTTP/1.1 " + status + " " + reason + "\r\n"
                + "Content-Type: " + contentType + "\r\n"
                + "Content-Length: " + payload.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.US_ASCII));
        out.write(payload);
        out.flush();
    }

    private static HttpRequestLine readHttpRequest(InputStream in) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        int matched = 0;
        while (raw.size() < MAX_HEADER_BYTES) {
            int b = in.read();
            if (b < 0) {
                return null;
            }
            raw.write(b);
            if ((matched == 0 || matched == 2) && b == '\r') {
                matched++;
            } else if ((matched == 1 || matched == 3) && b == '\n') {
                matched++;
                if (matched == 4) {
                    break;
                }
            } else {
                matched = (b == '\r') ? 1 : 0;
            }
        }
        if (matched != 4) {
            return null;
        }
        String text = raw.toString(StandardCharsets.ISO_8859_1);
        String[] lines = text.split("\r\n");
        if (lines.length == 0) {
            return null;
        }
        String[] parts = lines[0].split(" ");
        if (parts.length < 2) {
            return null;
        }
        String method = parts[0];
        String target = parts[1];
        String path = target;
        Map<String, String> queryParams = new HashMap<>();
        int q = target.indexOf('?');
        if (q >= 0) {
            path = target.substring(0, q);
            String query = target.substring(q + 1);
            for (String pair : query.split("&")) {
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                    String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                    queryParams.putIfAbsent(k, v);
                }
            }
        }
        Map<String, String> headers = new HashMap<>();
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0) {
                String name = lines[i].substring(0, colon).trim().toLowerCase(Locale.ROOT);
                String value = lines[i].substring(colon + 1).trim();
                headers.put(name, value);
            }
        }
        return new HttpRequestLine(method, path, queryParams, headers);
    }

    private static WsFrame readWebSocketFrame(InputStream in) throws IOException {
        int b0 = in.read();
        if (b0 < 0) {
            return null;
        }
        int b1 = in.read();
        if (b1 < 0) {
            throw new EOFException("Truncated WebSocket header");
        }
        boolean fin = (b0 & 0x80) != 0;
        int opcode = b0 & 0x0F;
        boolean masked = (b1 & 0x80) != 0;
        long length = b1 & 0x7F;
        if (length == 126) {
            byte[] ext = readExact(in, 2);
            length = ((ext[0] & 0xFF) << 8) | (ext[1] & 0xFF);
        } else if (length == 127) {
            byte[] ext = readExact(in, 8);
            length = 0;
            for (int i = 0; i < 8; i++) {
                length = (length << 8) | (ext[i] & 0xFFL);
            }
        }
        if (length < 0 || length > MAX_FRAME_BYTES) {
            throw new IOException("WebSocket frame exceeds bound: " + length);
        }
        byte[] maskKey = masked ? readExact(in, 4) : null;
        byte[] payload = readExact(in, (int) length);
        if (masked) {
            for (int i = 0; i < payload.length; i++) {
                payload[i] = (byte) (payload[i] ^ maskKey[i & 3]);
            }
        }
        return new WsFrame(fin, opcode, payload);
    }

    private static void sendWebSocketFrame(OutputStream out, Object lock, int opcode, byte[] payload)
            throws IOException {
        synchronized (lock) {
            out.write(0x80 | (opcode & 0x0F));
            int len = payload.length;
            if (len < 126) {
                out.write(len);
            } else if (len <= 65_535) {
                out.write(126);
                out.write((len >> 8) & 0xFF);
                out.write(len & 0xFF);
            } else {
                out.write(127);
                for (int i = 7; i >= 0; i--) {
                    out.write((int) (((long) len >>> (8 * i)) & 0xFFL));
                }
            }
            out.write(payload);
            out.flush();
        }
    }

    private static byte[] readExact(InputStream in, int length) throws IOException {
        byte[] buf = new byte[length];
        int offset = 0;
        while (offset < length) {
            int read = in.read(buf, offset, length - offset);
            if (read < 0) {
                throw new EOFException("Unexpected EOF in WebSocket frame");
            }
            offset += read;
        }
        return buf;
    }

    private static String generateToken() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void writeReadyFile(Path readyFile, int port, String url, String token) throws IOException {
        Objects.requireNonNull(readyFile);
        if (readyFile.getParent() != null) {
            Files.createDirectories(readyFile.getParent());
        }
        String json = "{\"port\":" + port
                + ",\"url\":\"" + url
                + "\",\"token\":\"" + token + "\"}\n";
        Files.writeString(readyFile, json, StandardCharsets.UTF_8);
        try {
            Files.setPosixFilePermissions(readyFile, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException ignored) {
        }
    }

    private record HttpRequestLine(
            String method,
            String path,
            Map<String, String> queryParams,
            Map<String, String> headers) {
    }

    private record WsFrame(boolean fin, int opcode, byte[] payload) {
    }

    public static void main(String[] args) throws Exception {
        int port = DEFAULT_PORT;
        String token = System.getenv("ELTHORIA_ACP_TOKEN");
        Set<String> origins = new LinkedHashSet<>();
        Path workingDir = null;
        Path readyFile = null;
        List<String> command = new ArrayList<>();

        int i = 0;
        while (i < args.length) {
            String arg = args[i];
            if ("--".equals(arg)) {
                for (int j = i + 1; j < args.length; j++) {
                    command.add(args[j]);
                }
                break;
            }
            switch (arg) {
                case "--port" -> {
                    port = Integer.parseInt(args[++i]);
                    i++;
                }
                case "--token" -> {
                    token = args[++i];
                    i++;
                }
                case "--allow-origin" -> {
                    origins.add(args[++i]);
                    i++;
                }
                case "--working-dir" -> {
                    workingDir = Path.of(args[++i]);
                    i++;
                }
                case "--ready-file" -> {
                    readyFile = Path.of(args[++i]);
                    i++;
                }
                default -> {
                    if (arg.startsWith("--port=")) {
                        port = Integer.parseInt(arg.substring("--port=".length()));
                    } else if (arg.startsWith("--token=")) {
                        token = arg.substring("--token=".length());
                    } else if (arg.startsWith("--allow-origin=")) {
                        origins.add(arg.substring("--allow-origin=".length()));
                    } else if (arg.startsWith("--working-dir=")) {
                        workingDir = Path.of(arg.substring("--working-dir=".length()));
                    } else if (arg.startsWith("--ready-file=")) {
                        readyFile = Path.of(arg.substring("--ready-file=".length()));
                    } else {
                        System.err.println("error: unknown acp ws option: " + arg);
                        System.exit(2);
                    }
                    i++;
                }
            }
        }
        if (command.isEmpty()) {
            System.err.println("Usage: AcpWebSocketBridge [--port N] [--token SECRET] [--allow-origin URL] -- <acp-command...>");
            System.exit(2);
        }

        try (AcpWebSocketBridge bridge = new AcpWebSocketBridge(port, token, origins, command, workingDir)) {
            if (readyFile != null) {
                writeReadyFile(readyFile, bridge.port(), bridge.wsUrl(), bridge.authToken());
            }
            System.out.println("Elthoria ACP v1 WebSocket bridge listening on " + bridge.wsUrl());
            System.out.println("Auth token: " + bridge.authToken());
            System.out.println("Connect URL: " + bridge.wsUrl() + "?token=" + bridge.authToken());
            System.out.flush();

            Runtime.getRuntime().addShutdownHook(new Thread(bridge::close));
            bridge.acceptLoop();
        }
    }
}
