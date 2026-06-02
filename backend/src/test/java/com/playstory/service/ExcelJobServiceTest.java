package com.playstory.service;

import com.playstory.dto.JobResponse;
import com.playstory.entity.ExcelJob;
import com.playstory.exception.JobNotFoundException;
import com.playstory.repository.ExcelJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExcelJobServiceTest {

    @Mock
    private ExcelJobRepository excelJobRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ExcelJobService excelJobService;

    @TempDir
    Path tempDir;

    private Path finalPath;
    private Path tmpPath;

    @BeforeEach
    void setUp() {
        // @Value 로 주입되는 필드라 직접 세팅
        ReflectionTestUtils.setField(excelJobService, "uploadDir", tempDir.toString());
        finalPath = tempDir.resolve("orders-test.xlsx");
        tmpPath = tempDir.resolve("orders-test.xlsx.tmp");
    }

    @Test
    void writeExcel_정상_생성되면_최종파일만_남고_tmp는_없다() throws Exception {
        // 스트리밍 조회를 흉내내 RowCallbackHandler 에 행 2개를 넘긴다
        doAnswer(invocation -> {
            RowCallbackHandler handler = invocation.getArgument(1);
            handler.processRow(stubRow(1L));
            handler.processRow(stubRow(2L));
            return null;
        }).when(jdbcTemplate).query(any(PreparedStatementCreator.class), any(RowCallbackHandler.class));

        excelJobService.writeExcel(finalPath.toString());

        assertThat(Files.exists(finalPath)).isTrue();
        assertThat(Files.size(finalPath)).isGreaterThan(0);
        assertThat(Files.exists(tmpPath)).isFalse();
    }

    @Test
    void writeExcel_생성중_예외나면_예외전파하고_tmp삭제_최종파일은_안만들어진다() {
        doThrow(new RuntimeException("DB 끊김"))
                .when(jdbcTemplate).query(any(PreparedStatementCreator.class), any(RowCallbackHandler.class));

        assertThatThrownBy(() -> excelJobService.writeExcel(finalPath.toString()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("DB 끊김");

        assertThat(Files.exists(tmpPath)).isFalse();
        assertThat(Files.exists(finalPath)).isFalse();
    }

    @Test
    void createJob_저장하고_이벤트를_발행한다() {
        ExcelJob saved = ExcelJob.create();
        when(excelJobRepository.save(any(ExcelJob.class))).thenReturn(saved);

        ExcelJob result = excelJobService.createJob();

        assertThat(result).isSameAs(saved);
        verify(eventPublisher).publishEvent(any(JobResponse.class));
    }

    private ResultSet stubRow(long id) throws Exception {
        ResultSet rs = org.mockito.Mockito.mock(ResultSet.class);
        when(rs.getLong("id")).thenReturn(id);
        when(rs.getString("user_name")).thenReturn("김민준");
        when(rs.getString("product_name")).thenReturn("프리미엄 스키 패키지");
        when(rs.getString("category")).thenReturn("스키");
        when(rs.getInt("amount")).thenReturn(50000);
        when(rs.getString("status")).thenReturn("confirmed");
        when(rs.getTimestamp("order_date")).thenReturn(Timestamp.valueOf(LocalDateTime.now()));
        return rs;
    }
}
