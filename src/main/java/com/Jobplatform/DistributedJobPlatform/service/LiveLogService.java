package com.Jobplatform.DistributedJobPlatform.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
public class LiveLogService extends TextWebSocketHandler {

    // jobId -> list of sessions currently watching that job's logs
    private final Map<String, List<WebSocketSession>> jobSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String jobId = extractJobId(session);
        jobSessions.computeIfAbsent(jobId, k -> new CopyOnWriteArrayList<>()).add(session);
        log.info("WebSocket connected for job [{}], session [{}]", jobId, session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String jobId = extractJobId(session);
        List<WebSocketSession> sessions = jobSessions.get(jobId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                jobSessions.remove(jobId);
            }
        }
        log.info("WebSocket disconnected for job [{}], session [{}]", jobId, session.getId());
    }

    /**
     * Called by JobWorker (and executors, via the worker) at each
     * meaningful step of execution. Pushes the log line to every
     * dashboard session currently watching this specific job.
     * If nobody is watching, this is a harmless no-op.
     */
    public void broadcastLog(UUID jobId, String message) {
        String key = jobId.toString();
        List<WebSocketSession> sessions = jobSessions.get(key);

        if (sessions == null || sessions.isEmpty()) {
            return;
        }

        String formatted = String.format("[%s] %s", LocalDateTime.now(), message);
        TextMessage textMessage = new TextMessage(formatted);

        for (WebSocketSession session : sessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(textMessage);
                }
            } catch (IOException e) {
                log.warn("Failed to send log to session [{}] for job [{}]: {}",
                        session.getId(), jobId, e.getMessage());
            }
        }
    }

    /**
     * Extracts the jobId path variable from the WebSocket URL,
     * e.g. /ws/logs/abc-123-uuid -> "abc-123-uuid"
     */
    private String extractJobId(WebSocketSession session) {
        String path = session.getUri() != null ? session.getUri().getPath() : "";
        String[] parts = path.split("/");
        return parts[parts.length - 1];
    }
}