package com.mediparse.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ClientHttpConnector;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@Configuration
public class WebClientConfig {

    public static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    @Bean
    public WebClient aiServiceWebClient(
            ObjectProvider<WebClient.Builder> builderProvider,
            @Value("${mediparse.ai-service.base-url}") String baseUrl,
            @Value("${mediparse.ai-service.internal-token}") String internalToken,
            @Value("${mediparse.ai-service.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${mediparse.ai-service.timeout-ms:30000}") long timeoutMs
    ) {
        WebClient.Builder builder = builderProvider.getIfAvailable(WebClient::builder);
        AtomicReference<ReactorClientHttpConnector> delegate = new AtomicReference<>();
        ClientHttpConnector lazyConnector = (method, uri, requestCallback) -> {
            ReactorClientHttpConnector connector = delegate.get();
            if (connector == null) {
                HttpClient httpClient = HttpClient.create()
                        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMs)
                        .responseTimeout(Duration.ofMillis(timeoutMs))
                        .doOnConnected(conn -> conn
                                .addHandlerLast(new ReadTimeoutHandler(timeoutMs, TimeUnit.MILLISECONDS))
                                .addHandlerLast(new WriteTimeoutHandler(timeoutMs, TimeUnit.MILLISECONDS)));
                delegate.compareAndSet(null, new ReactorClientHttpConnector(httpClient));
                connector = delegate.get();
            }
            return connector.connect(method, uri, requestCallback);
        };

        return builder
                .baseUrl(baseUrl)
                .defaultHeader(INTERNAL_TOKEN_HEADER, internalToken)
                .clientConnector(lazyConnector)
                .build();
    }
}
