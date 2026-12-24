package backend.spring.melinkbackend.alarm.service;

import backend.spring.melinkbackend.alarm.dto.AlarmResponse;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// 회원별 SSE 연결을 들고 있다가 알림을 보냄 (탭을 여러 개 열면 연결도 여러 개)
@Service
public class AlarmSseService {

    private static final long TIMEOUT = 30L * 60 * 1000;   // 30분 (끊기면 브라우저가 알아서 다시 연결)

    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    // 연결 만들기
    public SseEmitter subscribe(Long memberId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        emitters.computeIfAbsent(memberId, key -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> remove(memberId, emitter));
        emitter.onTimeout(() -> remove(memberId, emitter));
        emitter.onError(e -> remove(memberId, emitter));

        // 연결 직후 한 번 보내야 브라우저가 연결된 걸 알아챔
        try {
            emitter.send(SseEmitter.event().name("connect").data("connected"));
        } catch (IOException e) {
            remove(memberId, emitter);
        }
        return emitter;
    }

    // 이 회원의 모든 연결(탭)에 알림 보내기
    public void send(Long memberId, AlarmResponse alarm) {
        List<SseEmitter> list = emitters.get(memberId);
        if (list == null) {
            return;   // 지금 접속 안 한 회원 -> 알림함에서 확인
        }

        List<SseEmitter> targets = new ArrayList<>(list);
        for (int i = 0; i < targets.size(); i++) {
            SseEmitter emitter = targets.get(i);
            try {
                emitter.send(SseEmitter.event().name("alarm").data(alarm));
            } catch (IOException | IllegalStateException e) {
                remove(memberId, emitter);
            }
        }
    }

    // 연결이 조용하면 중간에서 끊길 수 있어서 25초마다 빈 신호 보내기
    @Scheduled(fixedRate = 25000)
    public void sendHeartbeat() {
        List<Long> memberIds = new ArrayList<>(emitters.keySet());
        for (int i = 0; i < memberIds.size(); i++) {
            Long memberId = memberIds.get(i);
            List<SseEmitter> list = emitters.get(memberId);
            if (list == null) {
                continue;
            }

            List<SseEmitter> targets = new ArrayList<>(list);
            for (int k = 0; k < targets.size(); k++) {
                SseEmitter emitter = targets.get(k);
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