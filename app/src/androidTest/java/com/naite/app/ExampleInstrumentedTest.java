// app/src/androidTest/java/com/naite/app/ExampleInstrumentedTest.java
package com.naite.app;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

// 기기에서 실행하는 테스트
@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {
    @Test
    public void useAppContext() {
        // 테스트 중인 앱의 Context
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.naite.app", appContext.getPackageName());
    }
}
