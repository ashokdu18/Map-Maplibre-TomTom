package com.example.mapdemowithoutcar

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.example.vehicle.IVehicleData

class VehicleDataService : Service() {

    private val binder = object : IVehicleData.Stub() {
        override fun basicTypes(
            anInt: Int,
            aLong: Long,
            aBoolean: Boolean,
            aFloat: Float,
            aDouble: Double,
            aString: String?
        ) {
            TODO("Not yet implemented")
        }

        override fun getSpeed(): Int {
            return 42
        }

        override fun setDestination(dest: String?) {
            Log.d("AIDL", "Destination set as $dest")
        }
    }
    override fun onBind(intent: Intent): IBinder = binder
}