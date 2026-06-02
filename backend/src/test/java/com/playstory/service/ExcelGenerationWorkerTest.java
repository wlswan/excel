package com.playstory.service;

import com.playstory.entity.ExcelJob;
import com.playstory.entity.JobStatus;
import com.playstory.repository.ExcelJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExcelGenerationWorkerTest {

    @Mock
    private ExcelJobRepository excelJobRepository;
    @Mock
    private ExcelJobService excelJobService;
    @Mock
    private ExcelJobStatusService excelJobStatusService;

    @InjectMocks
    private ExcelGenerationWorker worker;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(worker, "uploadDir", "/tmp/uploads");
    }

    @Test
    void PENDING이_없으면_아무것도_하지_않는다() throws Exception {
        when(excelJobRepository.findByStatus(JobStatus.PENDING)).thenReturn(List.of());

        worker.processPending();

        verify(excelJobService, never()).writeExcel(anyString());
        verifyNoInteractions(excelJobStatusService);
    }

    @Test
    void PENDING이_여러개면_엑셀은_한번만_생성하고_모두_같은_파일로_완료처리한다() throws Exception {
        ExcelJob j1 = stubJob(1L);
        ExcelJob j2 = stubJob(2L);
        ExcelJob j3 = stubJob(3L);
        when(excelJobRepository.findByStatus(JobStatus.PENDING))
                .thenReturn(List.of(j1, j2, j3));

        worker.processPending();

        // 모두 PROCESSING 으로 전환
        verify(excelJobStatusService).markProcessing(1L);
        verify(excelJobStatusService).markProcessing(2L);
        verify(excelJobStatusService).markProcessing(3L);

        // 엑셀 생성은 딱 한 번
        verify(excelJobService, times(1)).writeExcel(anyString());

        // 세 작업이 모두 같은 파일로 완료 처리되는지 캡처해서 확인
        ArgumentCaptor<String> pathCaptor = ArgumentCaptor.forClass(String.class);
        verify(excelJobStatusService).markDone(eq(1L), pathCaptor.capture());
        verify(excelJobStatusService).markDone(eq(2L), pathCaptor.capture());
        verify(excelJobStatusService).markDone(eq(3L), pathCaptor.capture());
        assertThat(pathCaptor.getAllValues()).containsOnly(pathCaptor.getAllValues().get(0));
    }

    private ExcelJob stubJob(long id) {
        ExcelJob job = mock(ExcelJob.class);
        when(job.getId()).thenReturn(id);
        return job;
    }
}
