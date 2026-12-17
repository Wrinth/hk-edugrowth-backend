package com.hkeducation.platform.model.vo;

/**
 * 港鐵站／大型屋苑地理映射視圖對象。
 *
 * @param name      地標名稱
 * @param type      類型：station 港鐵站、estate 屋苑
 * @param district  所屬地區（18 區）
 * @param schoolNet 小學校網編號
 * @author hk-education-platform team
 */
public record LandmarkVO(String name, String type, String district, Integer schoolNet) {
}
