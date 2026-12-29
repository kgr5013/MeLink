package backend.spring.melinkbackend.alarm.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// 알림 메일을 따로 보내기 위해 @Async 사용
@Configuration
@EnableAsync
public class AlarmAsyncConfig {
}