package com.aijobscreening.controller;

import com.aijobscreening.util.HttpResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Built-in Core Java Static File Handler.
 * Serves converted pure HTML, CSS, JavaScript, and uploaded PDF assets directly.
 * Allows the entire application to run on a single port (8081) with zero Flask/Python dependencies.
 */
public class StaticFileHandler implements HttpHandler {

    private final File webDir;
    private final File staticDir;
    private final File uploadsDir;

    private static final Map<String, String> MIME_TYPES = new HashMap<>();

    static {
        MIME_TYPES.put("html", "text/html; charset=UTF-8");
        MIME_TYPES.put("htm", "text/html; charset=UTF-8");
        MIME_TYPES.put("css", "text/css; charset=UTF-8");
        MIME_TYPES.put("js", "application/javascript; charset=UTF-8");
        MIME_TYPES.put("json", "application/json; charset=UTF-8");
        MIME_TYPES.put("png", "image/png");
        MIME_TYPES.put("jpg", "image/jpeg");
        MIME_TYPES.put("jpeg", "image/jpeg");
        MIME_TYPES.put("svg", "image/svg+xml");
        MIME_TYPES.put("pdf", "application/pdf");
        MIME_TYPES.put("ico", "image/x-icon");
    }

    public StaticFileHandler() {
        this.webDir = resolveDir("web", "../web");
        this.staticDir = resolveDir("static", "../static");
        this.uploadsDir = resolveDir("uploads", "../uploads");
    }

    private File resolveDir(String localName, String parentName) {
        File f = new File(localName);
        if (f.exists() && f.isDirectory()) return f;
        f = new File(parentName);
        if (f.exists() && f.isDirectory()) return f;
        return new File(localName);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            HttpResponseUtil.sendEmptyResponse(exchange, 204);
            return;
        }

        if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
            HttpResponseUtil.sendErrorResponse(exchange, 405, "Method Not Allowed");
            return;
        }

        URI uri = exchange.getRequestURI();
        String path = uri.getPath();

        // 1. Root redirect or default to index.html
        if (path.equals("/") || path.isEmpty()) {
            path = "/index.html";
        }

        File targetFile = null;

        // 2. Resolve directory source
        if (path.startsWith("/static/")) {
            String rel = path.substring(8);
            targetFile = new File(staticDir, rel);
        } else if (path.startsWith("/uploads/")) {
            String rel = path.substring(9);
            targetFile = new File(uploadsDir, rel);
        } else if (path.startsWith("/web/")) {
            String rel = path.substring(5);
            targetFile = new File(webDir, rel);
        } else {
            // Check in webDir
            String rel = path.startsWith("/") ? path.substring(1) : path;
            if (!rel.contains(".")) {
                rel = rel + ".html"; // route alias e.g. /login -> /login.html
            }
            targetFile = new File(webDir, rel);
        }

        // 3. Security: prevent directory traversal
        try {
            String canonicalPath = targetFile.getCanonicalPath();
            boolean inWeb = canonicalPath.startsWith(webDir.getCanonicalPath());
            boolean inStatic = canonicalPath.startsWith(staticDir.getCanonicalPath());
            boolean inUploads = canonicalPath.startsWith(uploadsDir.getCanonicalPath());

            if (!inWeb && !inStatic && !inUploads) {
                HttpResponseUtil.sendErrorResponse(exchange, 403, "Access Denied");
                return;
            }
        } catch (Exception e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Invalid Path");
            return;
        }

        if (!targetFile.exists() || !targetFile.isFile()) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Page or File Not Found: " + path);
            return;
        }

        // 4. Send File
        String ext = getExtension(targetFile.getName());
        String contentType = MIME_TYPES.getOrDefault(ext.toLowerCase(), "application/octet-stream");

        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");

        long length = targetFile.length();
        exchange.sendResponseHeaders(200, length);

        if (!"HEAD".equalsIgnoreCase(method)) {
            try (FileInputStream fis = new FileInputStream(targetFile);
                 OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, read);
                }
            }
        } else {
            exchange.getResponseBody().close();
        }
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        return idx == -1 ? "" : filename.substring(idx + 1);
    }
}
