package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class RolePermissionsUiTest {
    @get:Rule val rule=createComposeRule()
    private fun login(vm:DebtViewModel,email:String) { vm.loginEmail=email;vm.loginPassword="190305";vm.login() }
    @Test fun switchingFromAdminToStaffRemovesOtherCustomersFromRenderedList() {
        val vm=DebtViewModel();login(vm,"admin1@gmail.com")
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) { Box(Modifier.padding(16.dp)) { CustomersScreen(vm) } } } }
        rule.onNodeWithText("Nguyễn Văn Hùng").assertExists()
        rule.runOnIdle { vm.logout();login(vm,"nv1@gmail.com") }
        rule.onNodeWithText("Đặng Quốc Bảo").assertExists()
        rule.onNodeWithText("Nguyễn Văn Hùng").assertDoesNotExist()
        rule.onNodeWithText("+ Thêm khách hàng").assertDoesNotExist()
        rule.runOnIdle { vm.open(Screen.AUDIT);assertNotEquals(Screen.AUDIT,vm.screen) }
    }
    @Test fun staffPermissionsPageShowsRoleWithoutOtherAccountList() {
        val vm=DebtViewModel();login(vm,"nv1@gmail.com")
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) { Box(Modifier.padding(16.dp)) { PermissionsScreen(vm) } } } }
        rule.onNodeWithText("Vai trò: Người dùng").assertExists()
        rule.onNodeWithText("admin1@gmail.com").assertDoesNotExist()
        rule.onNodeWithText("Tài khoản đồ án").assertDoesNotExist()
    }
    @Test fun adminPermissionsPageListsRolesAndAccounts() {
        val vm=DebtViewModel();login(vm,"admin1@gmail.com")
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) { Box(Modifier.padding(16.dp)) { PermissionsScreen(vm) } } } }
        rule.onNodeWithText("Vai trò: Admin").assertExists()
        rule.onNodeWithText("Tài khoản đồ án").performScrollTo().assertExists()
        rule.onNodeWithText("nv1@gmail.com").performScrollTo().assertExists()
    }
    @Test fun usernameLoginFieldAcceptsAllThreeNewAccounts() {
        val vm=DebtViewModel()
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) {
            if(vm.isLoggedIn) PermissionsScreen(vm) else LoginScreen(vm)
        } } }
        for(name in listOf("user1","user2","user3")) {
            rule.onNodeWithText("Tài khoản hoặc email").performTextReplacement(name)
            rule.onNodeWithText("Mật khẩu").performTextReplacement("1")
            rule.onNodeWithText("Đăng nhập",useUnmergedTree=true).performScrollTo().performClick()
            rule.onNodeWithText("Vai trò: Người dùng").assertExists()
            rule.runOnIdle { assertEquals(name,vm.currentUser!!.email);assertFalse(vm.isAdmin);vm.logout() }
        }
    }

}
