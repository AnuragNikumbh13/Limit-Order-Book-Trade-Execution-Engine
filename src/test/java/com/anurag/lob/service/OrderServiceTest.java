
package com.anurag.lob.service;

import com.anurag.lob.dto.OrderRequestDTO;
import com.anurag.lob.entity.Order;
import com.anurag.lob.entity.User;
import com.anurag.lob.enums.OrderStatus;
import com.anurag.lob.enums.OrderType;
import com.anurag.lob.repository.OrderRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderMatchingService orderMatchingService;

    @InjectMocks
    private OrderService orderService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user, null
                )
        );
    }

    @Test
    void shouldSaveOrderAndTriggerMatchingWhenOrderIsPlaced() {

        // Arrange
        OrderRequestDTO request = new OrderRequestDTO(
                "TCS",
                OrderType.BUY,
                new BigDecimal("5"),
                new BigDecimal("1500")
        );

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        orderService.placeOrder(request);

        // Assert
        verify(orderRepository, times(1)).save(any(Order.class));

        verify(orderMatchingService, times(1))
                .matchOrder(any(Order.class));
    }
}
