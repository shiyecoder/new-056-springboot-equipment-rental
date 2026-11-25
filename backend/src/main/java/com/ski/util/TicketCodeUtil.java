package com.ski.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * 动态票码工具。
 *
 * 设计要点（对应需求文档 3.1 动态票码 / 3.4 业务规则）：
 * 1) 订单落库时生成 12 位静态票码 ticketCode，作为票的唯一业务标识；
 * 2) 前端每 30 秒向后端取一次动态校验码，格式 TC-{票码}-{窗口号}-{签名}；
 * 3) 签名 = HMAC-SHA256(票码 + 窗口号) 取前 4 字节转 8 位大写十六进制；
 * 4) 检票时校验签名与窗口差，窗口差 ≤ tolerance 视为有效（旧码 5 分钟容错）；
 * 5) 截图外传后窗口过期即失效，解决「一张票截图多人用」的问题。
 */
public final class TicketCodeUtil {

    private static final String ALGO = "HmacSHA256";
    private static final String SECRET = "show-ticket-dynamic-code-2026";
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private TicketCodeUtil() {
    }

    /** 生成 12 位静态票码：4 位批次 + 8 位序号，便于人工读念与核对 */
    public static String issueCode(long seq) {
        String batch = "48";
        return batch + String.format("%010d", seq % 10000000000L);
    }

    /** 当前时间窗口号（默认 30 秒一个窗口） */
    public static long window(long windowSeconds) {
        return System.currentTimeMillis() / 1000 / Math.max(1, windowSeconds);
    }

    /** 计算某窗口的签名 */
    public static String sign(String ticketCode, long window) {
        try {
            Mac mac = Mac.getInstance(ALGO);
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), ALGO));
            byte[] raw = mac.doFinal((ticketCode + "#" + window).getBytes(StandardCharsets.UTF_8));
            char[] out = new char[8];
            for (int i = 0; i < 4; i++) {
                out[i * 2] = HEX[(raw[i] >> 4) & 0x0F];
                out[i * 2 + 1] = HEX[raw[i] & 0x0F];
            }
            return new String(out);
        } catch (Exception e) {
            throw new IllegalStateException("动态票码签名失败", e);
        }
    }

    /** 组装完整动态校验码 */
    public static String dynamicCode(String ticketCode, long window) {
        return "TC-" + ticketCode + "-" + window + "-" + sign(ticketCode, window);
    }

    /**
     * 解析动态校验码。
     *
     * @return 长度 3 的数组 [票码, 窗口号, 签名]；格式不合法返回 null
     */
    public static String[] parse(String code) {
        if (code == null) {
            return null;
        }
        String s = code.trim().toUpperCase();
        if (!s.startsWith("TC-")) {
            return null;
        }
        String[] parts = s.split("-");
        return parts.length == 4 ? new String[]{parts[1], parts[2], parts[3]} : null;
    }

    /** 判断是否为动态校验码格式 */
    public static boolean isDynamic(String code) {
        return code != null && code.trim().toUpperCase().startsWith("TC-");
    }

    /** 校验动态码签名与窗口有效期 */
    public static boolean verify(String code, long windowSeconds, int toleranceWindows) {
        String[] parts = parse(code);
        if (parts == null) {
            return false;
        }
        long win;
        try {
            win = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            return false;
        }
        if (!sign(parts[0], win).equals(parts[2])) {
            return false;
        }
        long now = window(windowSeconds);
        return now - win >= 0 && now - win <= toleranceWindows;
    }

    /** 取出动态码里的静态票码 */
    public static String codeOf(String code) {
        String[] parts = parse(code);
        return parts == null ? code : parts[0];
    }
}
