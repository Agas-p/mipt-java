import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

public class HttpFileDownloader {
    public static long download(String url, Path target) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream input = response.body()) {
                if (response.statusCode() != 200) {
                    return -1;
                }
                return saveFile(input, target);
            }
        }
    }

    private static long saveFile(InputStream input, Path target) throws IOException {
        Path parent = target.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, "download-", ".tmp");
        try {
            long bytes;
            try (OutputStream output = Files.newOutputStream(temp)) {
                bytes = input.transferTo(output);
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            return bytes;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/data.bin", exchange -> {
            byte[] data = new byte[128 * 1024];
            exchange.sendResponseHeaders(200, data.length);
            try (var output = exchange.getResponseBody()) {
                output.write(data);
            }
        });
        server.createContext("/missing", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        Path directory = Files.createTempDirectory("downloads");
        Path dst = directory.resolve("data.bin");
        Path missingDst = directory.resolve("missing.bin");
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            System.out.println("200 -> скачано байт: " + download(base + "/data.bin", dst));
            long result = download(base + "/missing", missingDst);
            System.out.println("404 -> " + result + ", файл создан: " + Files.exists(missingDst));
        } finally {
            server.stop(0);
            Files.deleteIfExists(dst);
            Files.deleteIfExists(missingDst);
            Files.deleteIfExists(directory);
        }
    }
}
