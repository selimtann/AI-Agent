package com.selim.agent.service;

import com.selim.agent.exception.AgentException;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@Component
public class LocalHttpTransport {

    public Response get(
            URI uri,
            Map<String, String> headers,
            Duration timeout,
            int maximumCharacters
    ) {
        return send("GET", uri, headers, null, timeout, maximumCharacters);
    }

    public Response postJson(
            URI uri,
            String body,
            Map<String, String> headers,
            Duration timeout,
            int maximumCharacters
    ) {
        return send("POST", uri, headers, body, timeout, maximumCharacters);
    }

    private Response send(
            String method,
            URI uri,
            Map<String, String> headers,
            String body,
            Duration timeout,
            int maximumCharacters
    ) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) uri.toURL().openConnection(Proxy.NO_PROXY);
            connection.setRequestMethod(method);
            connection.setConnectTimeout(Math.toIntExact(timeout.toMillis()));
            connection.setReadTimeout(Math.toIntExact(timeout.toMillis()));
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            headers.forEach(connection::setRequestProperty);

            if (body != null) {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(bytes.length);
                connection.getOutputStream().write(bytes);
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 400
                    ? connection.getErrorStream()
                    : connection.getInputStream();
            String responseBody = stream == null
                    ? ""
                    : readLimited(stream, maximumCharacters);
            return new Response(status, responseBody);
        } catch (AgentException exception) {
            throw exception;
        } catch (SocketTimeoutException exception) {
            throw new AgentException("Yerel HTTP isteği zaman aşımına uğradı.", exception);
        } catch (Exception exception) {
            throw new AgentException("Yerel HTTP isteği tamamlanamadı.", exception);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readLimited(InputStream stream, int maximumCharacters) throws Exception {
        try (stream) {
            byte[] bytes = stream.readNBytes(maximumCharacters + 1);
            if (bytes.length > maximumCharacters) {
                throw new AgentException("Yerel servis yanıtı güvenli boyut sınırını aştı.");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    public record Response(int statusCode, String body) {
    }
}
