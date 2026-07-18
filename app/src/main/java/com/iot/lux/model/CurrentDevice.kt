package com.iot.lux.model

object CurrentDevice {

    /**
     * Поточний вибраний пристрій.
     */
    var device: EAntDevice? = null

    /**
     * Швидкий доступ до hostname.
     */
    val host: String
        get() = device?.host ?: ""

    /**
     * Назва пристрою.
     */
    val displayName: String
        get() = device?.displayName ?: ""

    /**
     * Тип пристрою.
     */
    val type: DeviceType
        get() = device?.type ?: DeviceType.LAMP

    /**
     * Версія прошивки.
     */
    val firmware: String
        get() = device?.firmware ?: ""

    /**
     * Чи вибраний пристрій.
     */
    val isSelected: Boolean
        get() = device != null

    /**
     * Очистити вибір.
     */
    fun clear() {
        device = null
    }
}