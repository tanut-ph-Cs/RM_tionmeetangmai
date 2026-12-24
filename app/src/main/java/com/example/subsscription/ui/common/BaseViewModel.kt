package com.example.subsscription.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ฐานของ ViewModel ทุกหน้า
 * - อ่านข้อมูล: แปลง Flow เป็น StateFlow ผูกกับอายุของหน้า (viewModelScope)
 * - เขียนข้อมูล: รันใน appScope เพราะหลายหน้ากดบันทึกแล้วปิดหน้าทันที
 *   ถ้าใช้ viewModelScope งานจะถูกยกเลิกพร้อมหน้าก่อนเขียนลงฐานข้อมูลเสร็จ
 */
abstract class BaseViewModel(private val appScope: CoroutineScope) : ViewModel() {

    protected fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    protected fun write(block: suspend CoroutineScope.() -> Unit): Job = appScope.launch(block = block)
}
