package com.example.afetzlemesistemi

object DataRepository {

    private var currentData: SystemData? = null

    fun updateData(data: SystemData?) {
        currentData = data
    }

    fun getData(): SystemData? {
        return currentData
    }

    fun clearData() {
        currentData = null
    }
}