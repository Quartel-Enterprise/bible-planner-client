package com.quare.bibleplanner.core.provider.billing.data.storekit

fun interface MacStoreCustomerInfoListener {
    fun onCustomerInfoUpdated(customerInfo: MacStoreCustomerInfo)
}
