package com.evoucher.evoucherbe.service;

import com.evoucher.evoucherbe.repository.EVoucherRepository;
import com.evoucher.evoucherbe.repository.SettlementLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EVoucherRevertIdempotencyTest {

    @Mock
    private EVoucherRepository eVoucherRepository;
    @Mock
    private SettlementLogRepository settlementLogRepository;

    @InjectMocks
    private EVoucherServiceImpl eVoucherService;

    @Test
    void revertListVoucher_whenAlreadyDeleted_doesNotThrowAndIsIdempotent() {
        List<String> evs = List.of("EV-ALREADY-DELETED");
        when(eVoucherRepository.findAllByEVIn(evs)).thenReturn(Collections.emptyList());

        assertDoesNotThrow(() -> eVoucherService.revertListVoucher(evs));
        verify(settlementLogRepository, never()).deleteAllByEvIn(any());
        verify(eVoucherRepository, never()).deleteAll(any());
    }

    @Test
    void revertListVoucher_whenEmptyInput_doesNotThrow() {
        assertDoesNotThrow(() -> eVoucherService.revertListVoucher(Collections.emptyList()));
        verify(eVoucherRepository, never()).findAllByEVIn(any());
    }
}
