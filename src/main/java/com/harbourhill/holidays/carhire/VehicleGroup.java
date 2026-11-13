package com.harbourhill.holidays.carhire;

public enum VehicleGroup {
    ECONOMY("EDMR"),
    COMPACT("CDMR"),
    ESTATE("IWMR"),
    SUV("SFAR");

    private final String acrissCode;

    VehicleGroup(String acrissCode) {
        this.acrissCode = acrissCode;
    }

    public String getAcrissCode() {
        return acrissCode;
    }

    public static VehicleGroup fromName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Vehicle group is required");
        }
        return VehicleGroup.valueOf(name.trim().toUpperCase());
    }
}
