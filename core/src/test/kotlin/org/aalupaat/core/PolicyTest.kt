package org.aalupaat.core
import org.junit.Assert.*
import org.junit.Test
class PolicyTest {
    @Test fun batteryBoundaries() { assertEquals(BatteryState.LOW, Policy.battery(20,false)); assertEquals(BatteryState.CRITICAL,Policy.battery(5,false)); assertEquals(BatteryState.NORMAL,Policy.battery(21,false)); assertEquals(BatteryState.UNKNOWN,Policy.battery(-1,false)); assertEquals(BatteryState.CHARGING,Policy.battery(4,true)) }
    @Test fun thermalBoundaries() { assertEquals(HeatState.CRITICAL,Policy.heat(6)); assertEquals(HeatState.HIGH,Policy.heat(3)); assertEquals(HeatState.UNKNOWN,Policy.heat(99)) }
    @Test fun searchAndPin() { val a=AppEntry("org.example/Main","Camera"); assertEquals(listOf(a),Policy.search(listOf(a)," CAMERA ")); assertTrue(Policy.search(listOf(a),"nope").isEmpty()); assertEquals(setOf(a.id),Policy.togglePin(emptySet(),a.id)); assertTrue(Policy.togglePin(setOf(a.id),a.id).isEmpty()) }
    @Test fun fallbackAndLimits() { assertEquals(ThemeChoice.SYSTEM,Policy.theme("corrupt")); assertNull(Policy.retryDelayMs(3)); assertEquals(2000L,Policy.retryDelayMs(2)); assertTrue(Policy.lowStorage(0)); assertFalse(Policy.lowStorage(null)) }
}
