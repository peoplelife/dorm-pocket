package com.dorm.common.client.ai;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import java.net.URI;
import java.net.http.*;
import java.io.*;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.*;

/** Identity-neutral HTTP mechanics; each entry module owns headers and error mapping. */
public final class AiHttpTransport {
    private static final ScheduledThreadPoolExecutor STREAM_TIMEOUTS = streamTimeouts();
    private AiHttpTransport() {}
    public static HttpClient httpClient(Duration connectTimeout) {
        return HttpClient.newBuilder().connectTimeout(connectTimeout).version(HttpClient.Version.HTTP_1_1).build();
    }
    public static RestClient restClient(String baseUrl, Duration connectTimeout, Duration readTimeout) {
        var factory = new JdkClientHttpRequestFactory(httpClient(connectTimeout));
        factory.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }
    public record JsonResponse(int status, byte[] body) {}
    /** Opens the response before a downstream stream starts; owns an overall deadline. */
    public static StreamResponse streamRequest(HttpClient client, URI uri, byte[] body,
            Map<String,String> headers, Duration remaining) throws TransportException {
        if (remaining.isNegative() || remaining.isZero()) throw new TransportException();
        long started=System.nanoTime();
        var builder=HttpRequest.newBuilder(uri).timeout(remaining).header("Accept","text/event-stream")
                .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofByteArray(body));
        headers.forEach(builder::header);
        var future=client.sendAsync(builder.build(),HttpResponse.BodyHandlers.ofInputStream());
        try {
            var response=future.get(Math.max(1,remaining.toMillis()),TimeUnit.MILLISECONDS);
            return new StreamResponse(response,Math.max(0,remaining.toNanos()-(System.nanoTime()-started)));
        } catch (InterruptedException e) {
            future.cancel(true);Thread.currentThread().interrupt();throw new TransportException();
        } catch (ExecutionException | TimeoutException e) {
            future.cancel(true);throw new TransportException();
        }
    }
    public static final class StreamResponse implements AutoCloseable {
        private final HttpResponse<InputStream> response;
        private final ScheduledFuture<?> timeout;
        private StreamResponse(HttpResponse<InputStream> response,long remainingNanos) {
            this.response=response;
            timeout=STREAM_TIMEOUTS.schedule(()->{
                try { response.body().close(); } catch(IOException ignored) { /* Closing cancels a blocked read. */ }
            },remainingNanos,TimeUnit.NANOSECONDS);
        }
        public int status() { return response.statusCode(); }
        public String contentType() { return response.headers().firstValue("Content-Type").orElse(""); }
        public InputStream body() { return response.body(); }
        @Override public void close() throws IOException { timeout.cancel(false);response.body().close(); }
    }
    private static ScheduledThreadPoolExecutor streamTimeouts() {
        var executor=new ScheduledThreadPoolExecutor(1,task->{var thread=new Thread(task,"ai-http-stream-deadline");thread.setDaemon(true);return thread;});
        executor.setRemoveOnCancelPolicy(true);
        return executor;
    }
    public static JsonResponse jsonRequest(HttpClient client, URI uri, String method, byte[] body,
            Map<String,String> headers, Duration remaining) throws TransportException {
        if (remaining.isNegative() || remaining.isZero()) throw new TransportException();
        var builder = HttpRequest.newBuilder(uri).timeout(remaining).header("Accept","application/json");
        headers.forEach(builder::header);
        if (body != null) builder.header("Content-Type","application/json");
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body));
        var future = client.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
        try {
            var response = future.get(Math.max(1, remaining.toMillis()),TimeUnit.MILLISECONDS);
            if (response.body().length > 262144) throw new TransportException();
            return new JsonResponse(response.statusCode(),response.body());
        } catch (InterruptedException e) {
            future.cancel(true); Thread.currentThread().interrupt(); throw new TransportException();
        } catch (ExecutionException | TimeoutException e) {
            future.cancel(true); throw new TransportException();
        }
    }
    /** Intentionally excludes upstream body, URI, credentials and raw exception text. */
    public static final class TransportException extends Exception {}
}
