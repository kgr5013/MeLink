package backend.spring.melinkbackend.alarm.service;

import backend.spring.melinkbackend.alarm.domain.AlarmType;
import backend.spring.melinkbackend.alarm.dto.AlarmChildAllergy;
import backend.spring.melinkbackend.alarm.dto.AlarmDeadlineNotice;
import backend.spring.melinkbackend.alarm.dto.AlarmDeadlineTask;
import backend.spring.melinkbackend.alarm.dto.AlarmMealMenu;
import backend.spring.melinkbackend.alarm.mapper.AlarmScheduleMapper;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.meal.service.MealAllergyCodeParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// 정해진 시간에 보내는 알림 (마감 D-1·D-3, 알레르기 급식 전날)
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmScheduleService {

    // 알림 누르면 갈 화면 종류 (alarm-list.js linkOf와 같은 이름)
    private static final String RELATED_TASK = "TASK";
    private static final String RELATED_MEAL = "MEAL";
    private static final String RELATED_LETTER = "LETTER";

    private final AlarmService alarmService;
    private final AlarmScheduleMapper alarmScheduleMapper;
    private final MealAllergyCodeParser mealAllergyCodeParser;
    private final MessageSource messageSource;

    // ===== 마감 알림 (ALARM-009) =====

    // today 기준 마감 알림. D-1은 모든 회원, D-3은 유료 회원만. 만든 알림 수를 돌려줌
    // 할 일은 유료 회원에게만 만들어지므로, 무료 회원의 D-1은 가정통신문 마감일로 알린다.
    public int sendDeadlineAlarms(LocalDate today) {
        return sendDeadlineAlarms(today, 1, false) + sendFreeDeadlineAlarms(today)
                + sendDeadlineAlarms(today, 3, true);
    }

    private int sendFreeDeadlineAlarms(LocalDate today) {
        LocalDate dueDay = today.plusDays(1);
        LocalDateTime todayStart = today.atStartOfDay();
        int count = 0;

        for (AlarmDeadlineNotice notice : alarmScheduleMapper.findFreeDeadlineNotices(
                dueDay.atStartOfDay(), dueDay.plusDays(1).atStartOfDay())) {
            try {
                if (alarmScheduleMapper.existsAlarmSince(notice.getMemberId(), AlarmType.DEADLINE,
                        RELATED_LETTER, notice.getNoticeId(), todayStart)) {
                    continue;
                }
                Locale locale = localeOf(notice.getLanguage());
                String title = isVietnamese(locale) && notice.getTitleVi() != null && !notice.getTitleVi().isBlank()
                        ? notice.getTitleVi() : notice.getTitle();
                alarmService.createAlarm(notice.getMemberId(), AlarmType.DEADLINE,
                        message("alarm.schedule.deadline.d1.letter.title", locale), title,
                        RELATED_LETTER, notice.getNoticeId());
                count++;
            } catch (Exception e) {
                log.warn("[alarm] 무료 회원 마감 알림 생성 실패 (memberId={}, noticeId={}): {}",
                        notice.getMemberId(), notice.getNoticeId(), e.getMessage());
            }
        }
        return count;
    }

    private int sendDeadlineAlarms(LocalDate today, int daysLeft, boolean premiumOnly) {
        LocalDate dueDay = today.plusDays(daysLeft);
        List<AlarmDeadlineTask> tasks = alarmScheduleMapper.findDeadlineTasks(
                dueDay.atStartOfDay(), dueDay.plusDays(1).atStartOfDay(), premiumOnly);

        // 같은 회원 + 같은 가정통신문에서 나온 할 일은 알림 1개로 묶음
        Map<String, List<AlarmDeadlineTask>> groups = new LinkedHashMap<>();
        for (int i = 0; i < tasks.size(); i++) {
            AlarmDeadlineTask task = tasks.get(i);
            String source = task.getNoticeId() != null ? "N" + task.getNoticeId() : "T" + task.getTaskId();
            String key = task.getMemberId() + "-" + source;
            List<AlarmDeadlineTask> group = groups.get(key);
            if (group == null) {
                group = new ArrayList<>();
                groups.put(key, group);
            }
            group.add(task);
        }

        LocalDateTime todayStart = today.atStartOfDay();
        String titleKey = daysLeft == 1 ? "alarm.schedule.deadline.d1.title" : "alarm.schedule.deadline.d3.title";
        int count = 0;

        for (List<AlarmDeadlineTask> group : groups.values()) {
            AlarmDeadlineTask first = group.get(0);
            try {
                if (alarmScheduleMapper.existsAlarmSince(first.getMemberId(), AlarmType.DEADLINE,
                        RELATED_TASK, first.getTaskId(), todayStart)) {
                    continue;
                }
                Locale locale = localeOf(first.getLanguage());
                String content = taskTitle(first, locale);
                if (group.size() > 1) {
                    content = message("alarm.schedule.deadline.more", locale, content, group.size() - 1);
                }
                alarmService.createAlarm(first.getMemberId(), AlarmType.DEADLINE,
                        message(titleKey, locale), content, RELATED_TASK, first.getTaskId());
                count++;
            } catch (Exception e) {
                log.warn("[alarm] 마감 알림 생성 실패 (memberId={}, taskId={}): {}",
                        first.getMemberId(), first.getTaskId(), e.getMessage());
            }
        }
        return count;
    }

    private String taskTitle(AlarmDeadlineTask task, Locale locale) {
        if (isVietnamese(locale) && task.getTaskTitleVi() != null && !task.getTaskTitleVi().isBlank()) {
            return task.getTaskTitleVi();
        }
        return task.getTaskTitle();
    }

    // ===== 알레르기 급식 전날 알림 =====

    // today 기준 내일 급식에 자녀 알레르기 메뉴가 있으면 알림. 만든 알림 수를 돌려줌
    public int sendAllergyMealAlarms(LocalDate today) {
        LocalDate mealDate = today.plusDays(1);
        List<AlarmChildAllergy> children = alarmScheduleMapper.findChildAllergies();

        // 같은 회원 + 같은 학교 자녀들의 알레르기 번호를 합침
        Map<String, AlarmChildAllergy> firstChild = new LinkedHashMap<>();
        Map<String, List<Integer>> allergyNumbers = new HashMap<>();
        for (int i = 0; i < children.size(); i++) {
            AlarmChildAllergy child = children.get(i);
            String key = child.getMemberId() + "-" + child.getSchoolId();
            if (!firstChild.containsKey(key)) {
                firstChild.put(key, child);
                allergyNumbers.put(key, new ArrayList<>());
            }
            List<Integer> numbers = allergyNumbers.get(key);
            List<Integer> parsed;
            try {
                parsed = mealAllergyCodeParser.parse(child.getMemberId(), child.getAllergyCodesEnc());
            } catch (BusinessException e) {
                log.warn("[alarm] 자녀 알레르기 복호화 실패. 해당 건을 제외하고 계속합니다.");
                continue;
            }
            for (int k = 0; k < parsed.size(); k++) {
                if (!numbers.contains(parsed.get(k))) {
                    numbers.add(parsed.get(k));
                }
            }
        }

        Map<Long, List<AlarmMealMenu>> menusBySchool = new HashMap<>();
        LocalDateTime todayStart = today.atStartOfDay();
        int count = 0;

        for (String key : firstChild.keySet()) {
            AlarmChildAllergy child = firstChild.get(key);
            List<Integer> numbers = allergyNumbers.get(key);
            if (numbers.isEmpty()) {
                continue;
            }
            try {
                List<AlarmMealMenu> menus = menusBySchool.get(child.getSchoolId());
                if (menus == null) {
                    menus = alarmScheduleMapper.findMealMenus(child.getSchoolId(), mealDate);
                    menusBySchool.put(child.getSchoolId(), menus);
                }

                Locale locale = localeOf(child.getLanguage());
                Long mealId = null;
                for (int i = 0; i < menus.size(); i++) {
                    AlarmMealMenu menu = menus.get(i);
                    if (!numbers.contains(menu.getAllergyNumber())) {
                        continue;
                    }
                    mealId = menu.getMealId();
                    break;
                }
                if (mealId == null) {
                    continue;
                }
                if (alarmScheduleMapper.existsAlarmSince(child.getMemberId(), AlarmType.MEAL,
                        RELATED_MEAL, mealId, todayStart)) {
                    continue;
                }

                // 알림 기록과 메일에는 자녀의 식품 목록을 남기지 않는다.
                String content = message("alarm.schedule.meal.private", locale);
                alarmService.createAlarm(child.getMemberId(), AlarmType.MEAL,
                        message("alarm.schedule.meal.title", locale), content, RELATED_MEAL, mealId);
                count++;
            } catch (Exception e) {
                log.warn("[alarm] 알레르기 급식 알림 생성 실패 (memberId={}, schoolId={}): {}",
                        child.getMemberId(), child.getSchoolId(), e.getMessage());
            }
        }
        return count;
    }

    // ===== 공통 =====

    private Locale localeOf(String language) {
        if (language != null && language.toLowerCase().startsWith("vi")) {
            return Locale.forLanguageTag("vi");
        }
        return Locale.KOREAN;
    }

    private boolean isVietnamese(Locale locale) {
        return "vi".equals(locale.getLanguage());
    }

    private String message(String key, Locale locale, Object... args) {
        return messageSource.getMessage(key, args, key, locale);
    }
}