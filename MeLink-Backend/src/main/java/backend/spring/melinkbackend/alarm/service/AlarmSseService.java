package backend.spring.melinkbackend.alarm.service;

import backend.spring.melinkbackend.alarm.dto.AlarmResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// 실시간 알림 연결 관리 (회원 한 명이 탭을 여러 개 열 수 있어서 회원별로 여러 연결을 저장)
@Slf4j
@Service
public class AlarmSseService {

    private static final long TIMEOUT_MILLIS = 30L * 60 * 1000;   // 30분

    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long memberId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MILLIS);

        List<SseEmitter> list = emitters.computeIfAbsent(memberId, key -> new CopyOnWriteArrayList<>());
        list.add(emitter);

        emitter.onCompletion(() -> remove(memberId, emitter));
        emitter.onTimeout(() -> {
            emitter.complete();
            remove(memberId, emitter);
        });
        emitter.onError(e -> remove(memberId, emitter));

        // 연결 직후 한 번 보내야 브라우저가 연결 성공으로 인식함
        try {
            emitter.send(SseEmitter.event().name("connect").data("connected"));
        } catch (IOException | IllegalStateException e) {
            remove(memberId, emitter);
        }
        return emitter;
    }

    // 알림 1개를 그 회원의 모든 탭에 전송
    public void send(Long memberId, AlarmResponse alarm) {
        List<SseEmitter> list = emitters.get(memberId);
        if (list == null) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event().name("alarm").data(alarm));
            } catch (IOException | IllegalStateException e) {
                // 탭을 닫아서 끊긴 연결: 목록에서 빼고 넘어감
                remove(memberId, emitter);
            }
        }
    }

    // 25초마다 ping (프록시나 브라우저가 오래 조용한 연결을 끊지 않도록, 끊긴 연결도 여기서 정리됨)
    @Scheduled(fixedRate = 25000)
    public void sendHeartbeat() {
        for (Map.Entry<Long, List<SseEmitter>> entry : emitters.entrySet()) {
            Long memberId = entry.getKey();
            for (SseEmitter emitter : entry.getValue()) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException e) {
                    remove(memberId, emitter);
                }
            }
        }
    }

    private void remove(Long memberId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(memberId);
        if (list == null) {
            return;
        }
        list.remove(emitter);
        if (list.isEmpty()) {
            emitters.remove(memberId, list);
        }
    }
}