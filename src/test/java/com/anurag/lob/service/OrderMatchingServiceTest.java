
package com.anurag.lob.service;

import com.anurag.lob.entity.Order;
import com.anurag.lob.entity.Trade;
import com.anurag.lob.entity.User;
import com.anurag.lob.enums.OrderStatus;
import com.anurag.lob.enums.OrderType;
import com.anurag.lob.repository.OrderRepository;
import com.anurag.lob.repository.TradeRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderMatchingServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private TradeRepository tradeRepository;

    @InjectMocks
    private OrderMatchingService orderMatchingService;

    // Helper method to create orders with an associated user
    private Order createOrder(
            Long userId,
            OrderType type,
            String quantity,
            String price,
            OrderStatus status
    ) {
        User user = new User();
        user.setId(userId);

        return new Order(
                user,
                "TCS",
                type,
                new BigDecimal(quantity),
                new BigDecimal(quantity),
                new BigDecimal(price),
                status
        );
    }

    // TEST 1: PARTIAL FILL

    @Test
    void shouldPartiallyFillIncomingBuyOrder() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order existingSellOrder = createOrder(
                2L, OrderType.SELL, "2", "1400", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(existingSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                new BigDecimal("3"),
                incomingBuyOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.PARTIALLY_FILLED,
                incomingBuyOrder.getOrderStatus()
        );

        assertEquals(
                BigDecimal.ZERO,
                existingSellOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.FILLED,
                existingSellOrder.getOrderStatus()
        );

        ArgumentCaptor<Trade> captor =
                ArgumentCaptor.forClass(Trade.class);

        verify(tradeRepository).save(captor.capture());

        Trade trade = captor.getValue();

        assertEquals("TCS", trade.getSymbol());
        assertEquals(new BigDecimal("2"), trade.getQuantity());
        assertSame(incomingBuyOrder, trade.getBuyOrder());
        assertSame(existingSellOrder, trade.getSellOrder());
    }

    // TEST 2: NO MATCH

    @Test
    void shouldKeepOrderOpenWhenNoMatchingOrderExists() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order existingSellOrder = createOrder(
                2L, OrderType.SELL, "3", "1600", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(existingSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                new BigDecimal("5"),
                incomingBuyOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.OPEN,
                incomingBuyOrder.getOrderStatus()
        );

        assertEquals(
                new BigDecimal("3"),
                existingSellOrder.getRemainingQuantity()
        );

        verify(tradeRepository, never()).save(any(Trade.class));
    }

    // TEST 3: PRICE-TIME PRIORITY

    @Test
    void shouldMatchEarlierRestingOrderFirstAtSamePrice() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order earlierSellOrder = createOrder(
                2L, OrderType.SELL, "2", "1400", OrderStatus.OPEN
        );

        Order laterSellOrder = createOrder(
                2L, OrderType.SELL, "3", "1400", OrderStatus.OPEN
        );

        // Repository returns orders in price-time priority order.
        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(earlierSellOrder, laterSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                OrderStatus.FILLED,
                incomingBuyOrder.getOrderStatus()
        );

        ArgumentCaptor<Trade> captor =
                ArgumentCaptor.forClass(Trade.class);

        verify(tradeRepository, times(2)).save(captor.capture());

        List<Trade> trades = captor.getAllValues();

        assertSame(earlierSellOrder, trades.get(0).getSellOrder());
        assertSame(laterSellOrder, trades.get(1).getSellOrder());

        assertEquals(new BigDecimal("2"), trades.get(0).getQuantity());
        assertEquals(new BigDecimal("3"), trades.get(1).getQuantity());
    }

    // TEST 4: RESTING ORDER PRICE

    @Test
    void shouldExecuteTradeAtRestingOrderPrice() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order existingSellOrder = createOrder(
                2L, OrderType.SELL, "2", "1400", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(existingSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        ArgumentCaptor<Trade> captor =
                ArgumentCaptor.forClass(Trade.class);

        verify(tradeRepository).save(captor.capture());

        Trade trade = captor.getValue();

        assertEquals(
                new BigDecimal("1400"),
                trade.getPrice()
        );
    }

    // TEST 5: MULTI-ORDER SWEEP

    @Test
    void shouldMatchIncomingOrderAgainstMultipleRestingOrders() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "7", "1500", OrderStatus.ORDER_PLACED
        );

        Order firstSellOrder = createOrder(
                2L, OrderType.SELL, "2", "1400", OrderStatus.OPEN
        );

        Order secondSellOrder = createOrder(
                2L, OrderType.SELL, "3", "1450", OrderStatus.OPEN
        );

        Order thirdSellOrder = createOrder(
                2L, OrderType.SELL, "4", "1500", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(
                        firstSellOrder,
                        secondSellOrder,
                        thirdSellOrder
                ));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                BigDecimal.ZERO,
                incomingBuyOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.FILLED,
                incomingBuyOrder.getOrderStatus()
        );

        assertEquals(
                new BigDecimal("2"),
                thirdSellOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.PARTIALLY_FILLED,
                thirdSellOrder.getOrderStatus()
        );

        ArgumentCaptor<Trade> captor =
                ArgumentCaptor.forClass(Trade.class);

        verify(tradeRepository, times(3)).save(captor.capture());

        List<Trade> trades = captor.getAllValues();

        assertEquals(new BigDecimal("2"), trades.get(0).getQuantity());
        assertEquals(new BigDecimal("3"), trades.get(1).getQuantity());
        assertEquals(new BigDecimal("2"), trades.get(2).getQuantity());
    }

    // TEST 6: FULL FILL

    @Test
    void shouldFullyFillIncomingOrder() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order existingSellOrder = createOrder(
                2L, OrderType.SELL, "5", "1400", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(existingSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                BigDecimal.ZERO,
                incomingBuyOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.FILLED,
                incomingBuyOrder.getOrderStatus()
        );

        assertEquals(
                BigDecimal.ZERO,
                existingSellOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.FILLED,
                existingSellOrder.getOrderStatus()
        );

        verify(tradeRepository, times(1)).save(any(Trade.class));
    }

    // TEST 7: PREVENT SELF-TRADE

    @Test
    void shouldPreventSelfTrade() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order existingSellOrder = createOrder(
                1L, OrderType.SELL, "5", "1400", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(existingSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                new BigDecimal("5"),
                incomingBuyOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.OPEN,
                incomingBuyOrder.getOrderStatus()
        );

        assertEquals(
                new BigDecimal("5"),
                existingSellOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.OPEN,
                existingSellOrder.getOrderStatus()
        );

        verify(tradeRepository, never()).save(any(Trade.class));
    }

    // TEST 8: SKIP OWN ORDER AND MATCH ANOTHER USER'S ORDER

    @Test
    void shouldSkipOwnOrderAndMatchAnotherUsersOrder() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order ownSellOrder = createOrder(
                1L, OrderType.SELL, "2", "1400", OrderStatus.OPEN
        );

        Order anotherUsersSellOrder = createOrder(
                2L, OrderType.SELL, "3", "1450", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(ownSellOrder, anotherUsersSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                new BigDecimal("2"),
                incomingBuyOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.PARTIALLY_FILLED,
                incomingBuyOrder.getOrderStatus()
        );

        assertEquals(
                new BigDecimal("2"),
                ownSellOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.OPEN,
                ownSellOrder.getOrderStatus()
        );

        assertEquals(
                BigDecimal.ZERO,
                anotherUsersSellOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.FILLED,
                anotherUsersSellOrder.getOrderStatus()
        );

        ArgumentCaptor<Trade> captor =
                ArgumentCaptor.forClass(Trade.class);

        verify(tradeRepository, times(1)).save(captor.capture());

        Trade trade = captor.getValue();

        assertSame(incomingBuyOrder, trade.getBuyOrder());
        assertSame(anotherUsersSellOrder, trade.getSellOrder());
        assertEquals(new BigDecimal("3"), trade.getQuantity());
    }

    // TEST 9: ALLOW TRADE BETWEEN DIFFERENT USERS

    @Test
    void shouldAllowTradeBetweenDifferentUsers() {

        Order incomingBuyOrder = createOrder(
                1L, OrderType.BUY, "5", "1500", OrderStatus.ORDER_PLACED
        );

        Order existingSellOrder = createOrder(
                2L, OrderType.SELL, "5", "1400", OrderStatus.OPEN
        );

        when(orderRepository
                .findBySymbolAndOrderTypeAndOrderStatusInOrderByPriceAscCreatedAtAscIdAsc(
                        eq("TCS"), eq(OrderType.SELL), anyList()
                ))
                .thenReturn(List.of(existingSellOrder));

        orderMatchingService.matchOrder(incomingBuyOrder);

        assertEquals(
                BigDecimal.ZERO,
                incomingBuyOrder.getRemainingQuantity()
        );

        assertEquals(
                OrderStatus.FILLED,
                incomingBuyOrder.getOrderStatus()
        );

        verify(tradeRepository, times(1)).save(any(Trade.class));
    }
}
