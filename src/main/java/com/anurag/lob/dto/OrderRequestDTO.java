package com.anurag.lob.dto;

import com.anurag.lob.enums.OrderType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class OrderRequestDTO {

    @NotBlank(message = "Cannot be Blank")
    private  String symbol;
    @NotNull
    private OrderType orderType;
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal quantity;
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal price;

    public OrderRequestDTO() {
    }

    public OrderRequestDTO(String symbol, OrderType orderType, BigDecimal quantity, BigDecimal price) {
        this.symbol = symbol;
        this.orderType = orderType;
        this.quantity = quantity;
        this.price = price;
    }


    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public OrderType getOrderType() {
        return orderType;
    }

    public void setOrderType(OrderType orderType) {
        this.orderType = orderType;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
