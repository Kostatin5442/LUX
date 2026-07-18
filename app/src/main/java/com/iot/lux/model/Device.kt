package com.iot.lux.model

data class EAntDevice(

    /**
     * Унікальний ідентифікатор пристрою.
     * Наприклад: A1B2C3
     */
    val id: String,

    /**
     * mDNS hostname.
     * Наприклад: eant-A1B2C3.local
     */
    val host: String,

    /**
     * Назва, яку бачить користувач.
     * Якщо не задана — можна показувати host.
     */
    var displayName: String = "",

    /**
     * Тип пристрою.
     */
    val type: DeviceType = DeviceType.UNKNOWN,

    /**
     * Версія прошивки.
     */
    var firmware: String = "",

    /**
     * Онлайн чи офлайн.
     */
    var online: Boolean = false
)