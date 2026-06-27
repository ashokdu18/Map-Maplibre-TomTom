// IVehicleData.aidl
package com.example.vehicle;

// Declare any non-default types here with import statements

interface IVehicleData {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */
    void basicTypes(int anInt, long aLong, boolean aBoolean, float aFloat,
            double aDouble, String aString);
    int getSpeed();
    void setDestination(String dest);
}