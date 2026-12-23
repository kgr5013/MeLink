package backend.spring.melinkbackend.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// DB 테스트가 같이 쓰는 준비 코드. 테스트마다 넣은 데이터는 끝나면 되돌려진다.
@SpringBootTest
@Transactional
public abstract class DbTestSupport {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected Long insert(String sql, Object... args) {
        jdbcTemplate.update(sql, args);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    protected int count(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Integer.class, args);
    }

    protected Long insertMember(String name) {
        return insert("INSERT INTO members (email, password_hash, nickname, language, role, status) "
                + "VALUES (?, 'hash', ?, 'vi', 'USER', 'ACTIVE')", name + "@test.com", name);
    }

    protected Long insertSchool(String code, String name) {
        return insert("INSERT INTO schools (school_code, office_code, school_name) VALUES (?, 'J10', ?)", code, name);
    }

    protected void insertFollow(Long memberId, Long schoolId, boolean representative) {
        insert("INSERT INTO school_follows (member_id, school_id, is_representative) VALUES (?, ?, ?)",
                memberId, schoolId, representative);
    }

    protected void makePremium(Long memberId) {
        Long planId = insert("INSERT INTO subscription_plans (plan_name, price, duration_days, is_active) "
                + "VALUES ('TEST-PLAN', 4900, 30, TRUE)");
        insert("INSERT INTO subscriptions (member_id, plan_id, start_date, end_date, status) "
                + "VALUES (?, ?, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 'ACTIVE')", memberId, planId);
    }

    protected void assertFails(ErrorCode expected, ThrowingCallable action) {
        assertThatThrownBy(action)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }
}
