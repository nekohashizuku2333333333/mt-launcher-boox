package com.etang.mt_launcher.tool.eink;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * ScreenRefreshHelper 品牌匹配逻辑的本地单元测试(纯 JVM,不依赖 Android 框架)。
 */
public class ScreenRefreshHelperTest {

    @Test
    public void onyxBrand_lowercase_matches() {
        assertTrue(ScreenRefreshHelper.isOnyxBrand("onyx", "unknown"));
    }

    @Test
    public void onyxBrand_mixedCase_matches() {
        assertTrue(ScreenRefreshHelper.isOnyxBrand("Onyx", "ONYX"));
    }

    @Test
    public void onyxManufacturer_matches() {
        assertTrue(ScreenRefreshHelper.isOnyxBrand("unknown", "ONYX"));
    }

    @Test
    public void allwinnerBrand_doesNotMatch() {
        assertFalse(ScreenRefreshHelper.isOnyxBrand("Allwinner", "Allwinner"));
    }

    @Test
    public void genericBrand_doesNotMatch() {
        assertFalse(ScreenRefreshHelper.isOnyxBrand("HUAWEI", "HUAWEI"));
    }

    @Test
    public void nullValues_doNotMatch() {
        assertFalse(ScreenRefreshHelper.isOnyxBrand(null, null));
    }
}
