package backend.spring.melinkbackend.notice.service;

import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

// AI가 놓친 개인정보를 형식으로 찾아 가린다. 문장 속 이름과 주소는 형식이 없어 AI가 가린다.
@Component
public class PersonalInfoMasker {

    private static final Pattern PERSONAL_INFO = Pattern.compile(
            "(?<!\\d)\\d{6}\\s*-\\s*[1-8]\\d{6}(?!\\d)"                      // 주민등록번호
            + "|(?<!\\d)01[016789][-. ]?\\d{3,4}[-. ]?\\d{4}(?!\\d)");       // 휴대전화

    // "담당자 : 홍길동"처럼 이름표 뒤에 오는 이름. "담당자 : 교무부" 같은 부서명은 남긴다.
    private static final Pattern LABELED_NAME = Pattern.compile(
            "((?:담당자|담당교사|담임교사|담임|교사|강사|예금주|성명|이름)[ \\t]*[:：][ \\t]*)"
            + "(?![가-힣]{1,3}[부실과팀](?![가-힣]))[가-힣]{2,4}(?![가-힣])");

    // 신청서 접수처로 쓰이는 공공기관 이메일(korea.kr, *.go.kr)은 남긴다.
    private static final Pattern PRIVATE_EMAIL = Pattern.compile(
            "(?<![A-Za-z0-9._%+-])[A-Za-z0-9._%+-]+@"
            + "(?!(?:korea\\.kr|(?:[A-Za-z0-9-]+\\.)+go\\.kr)(?![A-Za-z0-9-]|\\.[A-Za-z0-9]))"
            + "[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+");

    public String mask(String text) {
        String masked = PERSONAL_INFO.matcher(text).replaceAll("xxx");
        masked = LABELED_NAME.matcher(masked).replaceAll("$1xxx");
        return PRIVATE_EMAIL.matcher(masked).replaceAll("xxx");
    }
}
