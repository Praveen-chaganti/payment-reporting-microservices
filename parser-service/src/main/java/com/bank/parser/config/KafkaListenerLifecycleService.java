package com.bank.parser.config;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class KafkaListenerLifecycleService {
    private static final Logger log = LoggerFactory.getLogger(KafkaListenerLifecycleService.class);

    private final KafkaListenerEndpointRegistry registry;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "kafka-listener-startup");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean listenersStarted = new AtomicBoolean(false);
    private final long startupDelayMs;
    private final long retryDelayMs;

    public KafkaListenerLifecycleService(
            KafkaListenerEndpointRegistry registry,
            @Value("${app.kafka.listener-startup.initial-delay-ms:5000}") long startupDelayMs,
            @Value("${app.kafka.listener-startup.retry-delay-ms:5000}") long retryDelayMs) {
        this.registry = registry;
        this.startupDelayMs = startupDelayMs;
        this.retryDelayMs = retryDelayMs;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void scheduleKafkaListenerStartup() {
        if (!listenersStarted.compareAndSet(false, true)) {
            return;
        }
        log.info("Scheduling Kafka listeners to start in {} ms", startupDelayMs);
        executor.schedule(this::startListenersSafely, Math.max(startupDelayMs, 0L), TimeUnit.MILLISECONDS);
    }

    private void startListenersSafely() {
        try {
            for (MessageListenerContainer container : registry.getListenerContainers()) {
                if (!container.isRunning()) {
                    log.info("Starting Kafka listener container {}", container.getListenerId());
                    container.start();
                }
            }
            log.info("Kafka listener startup completed");
        } catch (Exception ex) {
            log.warn("Kafka listeners could not be started yet; retrying in {} ms", retryDelayMs, ex);
            executor.schedule(this::startListenersSafely, Math.max(retryDelayMs, 1000L), TimeUnit.MILLISECONDS);
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
