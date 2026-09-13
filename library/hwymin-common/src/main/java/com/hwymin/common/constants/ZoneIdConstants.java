package com.hwymin.common.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.ZoneId;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ZoneIdConstants {
    
    public static final ZoneId ASIA_HO_CHI_MINH = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final ZoneId UTC = ZoneId.of("UTC");
    public static final ZoneId GMT_PLUS_7 = ZoneId.of("GMT+7");
}
