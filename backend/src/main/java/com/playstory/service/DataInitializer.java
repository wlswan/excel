package com.playstory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    private static final String[] CATEGORIES = {"스키", "워터파크", "숙박", "테마파크", "골프"};
    private static final String[] STATUSES = {"confirmed", "cancelled", "pending"};
    private static final String[] PRODUCT_PREFIXES = {
        "프리미엄", "스탠다드", "디럭스", "패밀리", "커플", "얼리버드", "특가"
    };
    private static final String[] PRODUCT_SUFFIXES = {
        "패키지", "이용권", "숙박권", "입장권", "할인쿠폰", "1일권", "시즌권"
    };
    private static final String[] LAST_NAMES = {"김", "이", "박", "최", "정", "강", "조", "윤", "장", "임"};
    private static final String[] FIRST_NAMES = {"민준", "서연", "도윤", "서윤", "이준", "지아", "지후", "하은", "준서", "하윤"};

    private static final int TOTAL = 100_000;
    private static final int BATCH_SIZE = 1_000;

    @Override
    public void run(ApplicationArguments args) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders", Integer.class);
        if (count != null && count >= TOTAL) {
            log.info("Seed data already exists ({} rows). Skipping.", count);
            return;
        }

        log.info("Inserting {} seed records...", TOTAL);
        long start = System.currentTimeMillis();

        Random random = new Random(42);
        String sql = "INSERT INTO orders (user_name, product_name, category, amount, status, order_date) VALUES (?,?,?,?,?,?)";

        for (int batch = 0; batch < TOTAL / BATCH_SIZE; batch++) {
            List<Object[]> rows = new ArrayList<>(BATCH_SIZE);
            for (int i = 0; i < BATCH_SIZE; i++) {
                rows.add(new Object[]{
                    LAST_NAMES[random.nextInt(LAST_NAMES.length)] + FIRST_NAMES[random.nextInt(FIRST_NAMES.length)],
                    PRODUCT_PREFIXES[random.nextInt(PRODUCT_PREFIXES.length)] + " " + CATEGORIES[random.nextInt(CATEGORIES.length)] + " " + PRODUCT_SUFFIXES[random.nextInt(PRODUCT_SUFFIXES.length)],
                    CATEGORIES[random.nextInt(CATEGORIES.length)],
                    (random.nextInt(49) + 1) * 10_000,
                    STATUSES[random.nextInt(STATUSES.length)],
                    Timestamp.valueOf(LocalDateTime.now().minusDays(random.nextInt(730)))
                });
            }
            jdbcTemplate.batchUpdate(sql, rows);
        }

        long elapsed = System.currentTimeMillis() - start;
        log.info("Seed data inserted in {}ms", elapsed);
    }
}
