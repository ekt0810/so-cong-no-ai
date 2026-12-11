package com.example.doan24_thu7

/** Local authorization policy; the role always comes from the authenticated account. */
object AccessPolicy {
    fun canOpen(role:Role?,screen:Screen):Boolean = when {
        screen==Screen.LOGIN -> true
        role==null -> false
        screen in setOf(Screen.AUDIT,Screen.CUSTOMER_FORM,Screen.DEVICE,Screen.DEVICE_OFFLINE) -> role==Role.ADMIN
        else -> true
    }
    fun label(role:Role?)=when(role) { Role.ADMIN->"Admin";Role.STAFF->"Người dùng";null->"Chưa đăng nhập" }
}
