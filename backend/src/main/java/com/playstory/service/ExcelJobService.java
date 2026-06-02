package com.playstory.service;

import com.playstory.dto.JobResponse;
import com.playstory.entity.ExcelJob;
import com.playstory.exception.JobNotFoundException;
import com.playstory.repository.ExcelJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.ResultSet;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExcelJobService {

    private final ExcelJobRepository excelJobRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.upload-dir}")
    private String uploadDir;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String[] HEADERS = {"ID", "주문자", "상품명", "카테고리", "결제금액(원)", "상태", "주문일시"};
    private static final String SELECT_ALL_ORDERS = "SELECT id, user_name, product_name, category, amount, status, order_date FROM orders ORDER BY id";

    @Transactional
    public ExcelJob createJob() {
        ExcelJob saved = excelJobRepository.save(ExcelJob.create());
        eventPublisher.publishEvent(new JobResponse(saved));
        return saved;
    }

    public void writeExcel(String filePath) throws IOException {
        Files.createDirectories(Path.of(uploadDir));
        Path finalPath = Path.of(filePath);
        Path tmpPath = Path.of(filePath + ".tmp");

        try (OutputStream out = Files.newOutputStream(tmpPath)) {
            Workbook workbook = new Workbook(out, "playstory", "1.0");
            Worksheet ws = workbook.newWorksheet("주문 데이터");
            writeHeader(ws);

            int[] rowNum = {1}; //람다 안에서 변수를 못 바꿔서 배열로
            jdbcTemplate.query(con -> {
                var ps = con.prepareStatement(SELECT_ALL_ORDERS,
                        ResultSet.TYPE_FORWARD_ONLY,
                        ResultSet.CONCUR_READ_ONLY);
                ps.setFetchSize(Integer.MIN_VALUE); //MySQL 스트리밍 방식
                return ps;
            }
            ,rs -> {
                int r = rowNum[0]++;
                writeRow(ws, r, rs);
                if (r % 1000 == 0) {
                    try {
                        ws.flush();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
            });

            workbook.finish();
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(tmpPath);
            throw e;
        }
        moveAtomically(tmpPath, finalPath);
    }

    private void moveAtomically(Path tmpPath, Path finalPath) throws IOException {
        try {
            Files.move(tmpPath, finalPath,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmpPath, finalPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void writeHeader(Worksheet ws) {
        for (int c = 0; c < HEADERS.length; c++) {
            ws.value(0, c, HEADERS[c]);
        }
    }

    private void writeRow(Worksheet ws, int rowNum, ResultSet rs) throws java.sql.SQLException {
        ws.value(rowNum, 0, rs.getLong("id"));
        ws.value(rowNum, 1, rs.getString("user_name"));
        ws.value(rowNum, 2, rs.getString("product_name"));
        ws.value(rowNum, 3, rs.getString("category"));
        ws.value(rowNum, 4, rs.getInt("amount"));
        ws.value(rowNum, 5, rs.getString("status"));
        ws.value(rowNum, 6, rs.getTimestamp("order_date").toLocalDateTime().format(FORMATTER));
    }

    @Transactional(readOnly = true)
    public List<ExcelJob> findAll() {
        //나중에 많아지면 페이징,커서 필요
        return excelJobRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public ExcelJob findById(Long id) {
        return excelJobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }
}
