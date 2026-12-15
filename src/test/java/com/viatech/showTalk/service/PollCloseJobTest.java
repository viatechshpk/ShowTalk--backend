package com.viatech.showTalk.service;

import com.viatech.showTalk.realtime.events.PollClosedEvent;
import com.viatech.showTalk.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PollCloseJobTest {

    @Mock private PollRepository pollRepository;
    @Mock private ApplicationEventPublisher publisher;

    @InjectMocks private PollCloseJob pollCloseJob;

    private List<Object[]> twoExpiredPolls;

    @BeforeEach
    public void setUp() {
        twoExpiredPolls = List.of(
                new Object[]{100L, 10L},
                new Object[]{101L, 11L});
    }

    @Test
    public void tc1_CloseExpiredPolls_ClosesAndPublishesEvents() {
        when(pollRepository.findExpiredOpenPolls(any(Instant.class))).thenReturn(twoExpiredPolls);
        when(pollRepository.closeIfOpen(anyLong(), any(Instant.class))).thenReturn(1);

        pollCloseJob.closeExpiredPolls();

        verify(pollRepository).closeIfOpen(eq(100L), any(Instant.class));
        verify(pollRepository).closeIfOpen(eq(101L), any(Instant.class));
        verify(publisher, times(2)).publishEvent(any(PollClosedEvent.class));
    }

    @Test
    public void tc2_CloseExpiredPolls_NoExpiredPolls() {
        when(pollRepository.findExpiredOpenPolls(any(Instant.class))).thenReturn(List.of());

        pollCloseJob.closeExpiredPolls();

        verify(pollRepository, never()).closeIfOpen(anyLong(), any(Instant.class));
        verifyNoInteractions(publisher);
    }

    @Test
    public void tc3_CloseExpiredPolls_AlreadyClosedPublishesNothing() {
        when(pollRepository.findExpiredOpenPolls(any(Instant.class)))
                .thenReturn(List.<Object[]>of(new Object[]{100L, 10L}));
        when(pollRepository.closeIfOpen(eq(100L), any(Instant.class))).thenReturn(0);

        pollCloseJob.closeExpiredPolls();

        verify(pollRepository).closeIfOpen(eq(100L), any(Instant.class));
        verifyNoInteractions(publisher);
    }
}