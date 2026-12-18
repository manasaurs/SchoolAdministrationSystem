package com.school.model;

import java.math.BigDecimal;
import java.time.LocalTime;

public class TransportStop {
    private int stopId;
    private int routeId;
    private String routeName;
    private String stopName;
    private int stopOrder;
    private LocalTime pickupTime;
    private LocalTime dropTime;
    private BigDecimal stopFee;

    public int getStopId() {
        return stopId;
    }

    public void setStopId(int stopId) {
        this.stopId = stopId;
    }

    public int getRouteId() {
        return routeId;
    }

    public void setRouteId(int routeId) {
        this.routeId = routeId;
    }

    public String getRouteName() {
        return routeName;
    }

    public void setRouteName(String routeName) {
        this.routeName = routeName;
    }

    public String getStopName() {
        return stopName;
    }

    public void setStopName(String stopName) {
        this.stopName = stopName;
    }

    public int getStopOrder() {
        return stopOrder;
    }

    public void setStopOrder(int stopOrder) {
        this.stopOrder = stopOrder;
    }

    public LocalTime getPickupTime() {
        return pickupTime;
    }

    public void setPickupTime(LocalTime pickupTime) {
        this.pickupTime = pickupTime;
    }

    public LocalTime getDropTime() {
        return dropTime;
    }

    public void setDropTime(LocalTime dropTime) {
        this.dropTime = dropTime;
    }

    public BigDecimal getStopFee() {
        return stopFee;
    }

    public void setStopFee(BigDecimal stopFee) {
        this.stopFee = stopFee;
    }

    @Override
    public String toString() {
        return stopOrder + ". " + stopName + " (" + stopFee + ")";
    }
}
